/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package viewmodels.checkAnswers.groupmemberdetails

import models.UserAnswers
import pages.groupmemberdetails.*
import pages.groupmembers.*
import play.api.libs.json.{JsArray, JsObject}

import java.time.LocalDate

final case class GroupMemberStatus(messageKey: String, date: LocalDate)

final case class GroupMemberListRow(
  businessName: String,
  companyReference: Option[String],
  status: Option[GroupMemberStatus],
  canRemove: Boolean,
  detailsUrl: String,
  removeUrl: String
)

final case class RepresentativeMemberSummary(businessName: String, companyReference: Option[String], detailsUrl: String)

/** The list of group members, with the members added in this session among those the backend returned.
  *
  * @param canAddMember
  *   false when the group has reached the maximum number of members that are not due to leave
  * @param hasChanges
  *   true when a member has been added, changed or removed in this session
  */
final case class GroupMemberDetailsListViewModel(
  representativeMember: Option[RepresentativeMemberSummary],
  members: Seq[GroupMemberListRow],
  canAddMember: Boolean,
  hasChanges: Boolean
) {

  // The action column is left out when no member can be removed, so that the table has no empty column
  def showActionColumn: Boolean = members.exists(_.canRemove)
}

object GroupMemberDetailsListViewModel {

  // A group must keep more than this number of members that are not due to leave
  private val minimumActiveMembers = 2

  // TODO: Link to the screens of the member when the journeys through the list are built
  private val placeholderUrl = "#"

  private final case class Member(
    businessName: String,
    companyReference: Option[String],
    isRepMember: Boolean,
    dateOfJoining: Option[LocalDate],
    dateOfLeaving: Option[LocalDate]
  ) {

    // A member is no longer listed from the day it leaves the group
    def isListed(today: LocalDate): Boolean = dateOfLeaving.forall(_.isAfter(today))

    // Only a member that is not due to leave counts towards the minimum and the maximum size of the group
    def isActive: Boolean = dateOfLeaving.isEmpty

    // A date of leaving takes precedence over a date of joining
    def status(today: LocalDate): Option[GroupMemberStatus] =
      dateOfLeaving
        .map(GroupMemberStatus("groupMemberDetailsList.status.dueToLeave", _))
        .orElse(dateOfJoining.map { date =>
          if (date.isAfter(today)) GroupMemberStatus("groupMemberDetailsList.status.dueToJoin", date)
          else GroupMemberStatus("groupMemberDetailsList.status.joined", date)
        })
  }

  def apply(answers: UserAnswers, today: LocalDate, maxActiveMembers: Int): GroupMemberDetailsListViewModel = {

    val existingMembers = existingMemberKeys(answers).flatMap(existingMember(answers, _))
    val newMembers = (0 until newMemberCount(answers)).flatMap(newMember(answers, _))

    val listedMembers = (existingMembers ++ newMembers).filter(_.isListed(today)).sortBy(_.businessName.toLowerCase)
    val activeMembers = listedMembers.count(_.isActive)

    val rows = listedMembers.map { member =>
      GroupMemberListRow(
        businessName     = member.businessName,
        companyReference = member.companyReference,
        status           = member.status(today),
        canRemove        = !member.isRepMember && member.isActive && activeMembers > minimumActiveMembers,
        detailsUrl       = placeholderUrl,
        removeUrl        = placeholderUrl
      )
    }

    GroupMemberDetailsListViewModel(
      representativeMember = existingMembers
        .find(_.isRepMember)
        .map(member => RepresentativeMemberSummary(member.businessName, member.companyReference, placeholderUrl)),
      members      = rows,
      canAddMember = activeMembers < maxActiveMembers,
      hasChanges = newMembers.nonEmpty ||
        answers.hasChanges(GroupMembersSection) ||
        existingMemberKeys(answers).exists(key => answers.hasChanges(GroupMemberDetailsSection(key)))
    )
  }

  // The members the backend returned are keyed by business partner number. Their details are read from the member's
  // own section once it has been loaded, since that is where the screens of the member write, and from the list of
  // members otherwise.
  private def existingMember(answers: UserAnswers, businessPartnerNumber: String): Option[Member] =
    if (answers.isLoaded(GroupMemberDetailsSection(businessPartnerNumber))) {
      answers.get(MemberDetailsBusinessNamePage(businessPartnerNumber)).map { businessName =>
        Member(
          businessName = businessName,
          companyReference = answers
            .get(MemberDetailsCrnPage(businessPartnerNumber))
            .orElse(answers.get(MemberDetailsForeignCorporateRefPage(businessPartnerNumber))),
          isRepMember   = answers.get(MemberDetailsIsRepMemberOfGroupPage(businessPartnerNumber)).contains(true),
          dateOfJoining = answers.get(MemberDetailsDateOfJoiningPage(businessPartnerNumber)),
          dateOfLeaving = answers.get(MemberDetailsDateOfLeavingPage(businessPartnerNumber))
        )
      }
    } else {
      answers.get(GroupMemberBusinessNamePage(businessPartnerNumber)).map { businessName =>
        Member(
          businessName = businessName,
          companyReference = answers
            .get(GroupMemberCrnPage(businessPartnerNumber))
            .orElse(answers.get(GroupMemberForeignCorporateRefPage(businessPartnerNumber))),
          isRepMember   = answers.get(GroupMemberIsRepMemberOfGroupPage(businessPartnerNumber)).contains(true),
          dateOfJoining = answers.get(GroupMemberDateOfJoiningPage(businessPartnerNumber)),
          dateOfLeaving = answers.get(GroupMemberDateOfLeavingPage(businessPartnerNumber))
        )
      }
    }

  // A member that is being added is listed once it has a business name
  private def newMember(answers: UserAnswers, index: Int): Option[Member] =
    answers.get(MemberDetailsBusinessNamePage(index)).map { businessName =>
      Member(
        businessName     = businessName,
        companyReference = answers.get(MemberDetailsCrnPage(index)).orElse(answers.get(MemberDetailsForeignCorporateRefPage(index))),
        isRepMember      = false,
        dateOfJoining    = answers.get(MemberDetailsDateOfJoiningPage(index)),
        dateOfLeaving    = None
      )
    }

  // A page addresses a single member, so the business partner numbers are read from the section itself
  private def existingMemberKeys(answers: UserAnswers): Seq[String] =
    GroupMembersSection.path.asSingleJson(answers.data).asOpt[JsObject].fold(Seq.empty[String])(_.fields.map(_._1).toSeq)

  private def newMemberCount(answers: UserAnswers): Int =
    NewMemberDetailsSection.path.asSingleJson(answers.data).asOpt[JsArray].fold(0)(_.value.size)
}
