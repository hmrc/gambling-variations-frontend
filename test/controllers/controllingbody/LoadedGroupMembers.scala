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

package controllers.controllingbody

import models.UserAnswers
import pages.groupmembers.{GroupMemberBusinessNamePage, GroupMemberDateOfLeavingPage, GroupMemberIsRepMemberOfGroupPage, GroupMembersSection}

import java.time.{Instant, LocalDate}
import scala.util.Try

// Answers in which the group members have already been loaded from the backend. The representative member of a group
// is named from them, since the registration of a group holds no name of its own.
object LoadedGroupMembers {

  val representativeMemberName = "Representative Member Ltd"

  // One member, flagged as the representative member
  def apply(answers: UserAnswers): UserAnswers =
    withMembers(answers, member("0100000001", representativeMemberName, isRepMember = true)).get

  // Another member comes first, and the representative member has left the group, so only the flag decides the name
  def withOtherMemberFirst(answers: UserAnswers): UserAnswers =
    withMembers(
      answers,
      member("0100000001", "Other Member Ltd", isRepMember       = false),
      member("0100000002", representativeMemberName, isRepMember = true, left = Some(LocalDate.of(2020, 12, 31)))
    ).get

  // A member that is not the representative member, so no member can be named
  def withoutRepresentativeMember(answers: UserAnswers): UserAnswers =
    withMembers(answers, member("0100000001", "Other Member Ltd", isRepMember = false)).get

  private def member(businessPartnerNumber: String, name: String, isRepMember: Boolean, left: Option[LocalDate] = None)(
    answers: UserAnswers
  ): Try[UserAnswers] =
    for {
      answers <- answers.setOriginal(GroupMemberBusinessNamePage(businessPartnerNumber), name)
      answers <- answers.setOriginal(GroupMemberIsRepMemberOfGroupPage(businessPartnerNumber), isRepMember)
      answers <- answers.setOriginalIfDefined(GroupMemberDateOfLeavingPage(businessPartnerNumber), left)
    } yield answers

  private def withMembers(answers: UserAnswers, members: (UserAnswers => Try[UserAnswers])*): Try[UserAnswers] =
    members.foldLeft(Try(answers.withSectionLoaded(GroupMembersSection, Instant.EPOCH)))(_ flatMap _)
}
