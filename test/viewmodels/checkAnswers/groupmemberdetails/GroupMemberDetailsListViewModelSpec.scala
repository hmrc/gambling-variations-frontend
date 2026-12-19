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
import org.scalatest.TryValues
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import pages.groupmemberdetails.*
import pages.groupmembers.*

import java.time.{Instant, LocalDate}
import scala.util.Try

class GroupMemberDetailsListViewModelSpec extends AnyFreeSpec with Matchers with TryValues {

  import GroupMemberDetailsListViewModelSpec.*

  private val today = LocalDate.of(2026, 12, 18)
  private val maxMembers = 100

  private def viewModel(answers: UserAnswers, max: Int = maxMembers): GroupMemberDetailsListViewModel =
    GroupMemberDetailsListViewModel(answers, today, max)

  private def row(model: GroupMemberDetailsListViewModel, name: String): GroupMemberListRow =
    model.members.find(_.businessName == name).get

  "GroupMemberDetailsListViewModel" - {

    "must list the members the backend returned, sorted by business name ignoring case" in {

      val answers = loaded(member("1", "charlie Ltd"), member("2", "Alpha Ltd"), member("3", "Bravo Ltd"))

      viewModel(answers).members.map(_.businessName) mustBe Seq("Alpha Ltd", "Bravo Ltd", "charlie Ltd")
    }

    "must show the company registration number as the company reference" in {

      val answers = loaded(member("1", "Alpha Ltd", crn = Some("12345678"), foreignRef = Some("FOR123")))

      row(viewModel(answers), "Alpha Ltd").companyReference mustBe Some("12345678")
    }

    "must show the foreign corporate reference when there is no company registration number" in {

      val answers = loaded(member("1", "Alpha Ltd", foreignRef = Some("FOR123")))

      row(viewModel(answers), "Alpha Ltd").companyReference mustBe Some("FOR123")
    }

    "status" - {

      "must be Joined for a member that joined in the past or today" in {

        val answers = loaded(member("1", "Alpha Ltd", joined = Some(today.minusYears(1))), member("2", "Bravo Ltd", joined = Some(today)))
        val model = viewModel(answers)

        row(model, "Alpha Ltd").status mustBe Some(GroupMemberStatus("groupMemberDetailsList.status.joined", today.minusYears(1)))
        row(model, "Bravo Ltd").status mustBe Some(GroupMemberStatus("groupMemberDetailsList.status.joined", today))
      }

      "must be Due to join for a member that joins in the future" in {

        val answers = loaded(member("1", "Alpha Ltd", joined = Some(today.plusDays(1))))

        row(viewModel(answers), "Alpha Ltd").status mustBe Some(GroupMemberStatus("groupMemberDetailsList.status.dueToJoin", today.plusDays(1)))
      }

      "must be Due to leave for a member that leaves in the future, also when it joins in the future" in {

        val answers = loaded(
          member("1", "Alpha Ltd", joined = Some(today.minusYears(1)), left = Some(today.plusDays(1))),
          member("2", "Bravo Ltd", joined = Some(today.plusDays(1)), left   = Some(today.plusDays(2)))
        )
        val model = viewModel(answers)

        row(model, "Alpha Ltd").status mustBe Some(GroupMemberStatus("groupMemberDetailsList.status.dueToLeave", today.plusDays(1)))
        row(model, "Bravo Ltd").status mustBe Some(GroupMemberStatus("groupMemberDetailsList.status.dueToLeave", today.plusDays(2)))
      }

      "must be empty for a member with no dates" in {

        row(viewModel(loaded(member("1", "Alpha Ltd"))), "Alpha Ltd").status mustBe None
      }
    }

    "must not list a member that has left or leaves today" in {

      val answers = loaded(
        member("1", "Alpha Ltd"),
        member("2", "Left Ltd", left    = Some(today.minusDays(1))),
        member("3", "Leaving Ltd", left = Some(today))
      )

      viewModel(answers).members.map(_.businessName) mustBe Seq("Alpha Ltd")
    }

    "removal" - {

      "must allow a member to be removed when more than 2 members are not due to leave" in {

        val answers = loaded(member("1", "Alpha Ltd"), member("2", "Bravo Ltd"), member("3", "Charlie Ltd"))
        val model = viewModel(answers)

        model.members.map(_.canRemove) mustBe Seq(true, true, true)
        model.showActionColumn mustBe true
      }

      "must not allow any member to be removed when only 2 members are not due to leave" in {

        val answers = loaded(
          member("1", "Alpha Ltd"),
          member("2", "Bravo Ltd"),
          member("3", "Charlie Ltd", left = Some(today.plusDays(1))),
          member("4", "Delta Ltd", left   = Some(today.plusDays(1)))
        )
        val model = viewModel(answers)

        model.members.map(_.canRemove) mustBe Seq(false, false, false, false)
        model.showActionColumn mustBe false
      }

      "must not count a member that has left towards the minimum" in {

        val answers = loaded(member("1", "Alpha Ltd"), member("2", "Bravo Ltd"), member("3", "Left Ltd", left = Some(today.minusDays(1))))

        viewModel(answers).showActionColumn mustBe false
      }

      "must not allow the representative member to be removed" in {

        val answers = loaded(member("1", "Alpha Ltd", isRep = true), member("2", "Bravo Ltd"), member("3", "Charlie Ltd"))
        val model = viewModel(answers)

        row(model, "Alpha Ltd").canRemove mustBe false
        row(model, "Bravo Ltd").canRemove mustBe true
      }

      "must not allow a member that is due to leave to be removed" in {

        val answers = loaded(
          member("1", "Alpha Ltd"),
          member("2", "Bravo Ltd"),
          member("3", "Charlie Ltd"),
          member("4", "Delta Ltd", joined = Some(today.plusDays(1)), left = Some(today.plusDays(2)))
        )
        val model = viewModel(answers)

        row(model, "Delta Ltd").canRemove mustBe false
        row(model, "Alpha Ltd").canRemove mustBe true
      }
    }

    "adding" - {

      "must allow a member to be added below the maximum" in {

        viewModel(loaded(member("1", "Alpha Ltd"), member("2", "Bravo Ltd")), max = 3).canAddMember mustBe true
      }

      "must not allow a member to be added at the maximum" in {

        viewModel(loaded(member("1", "Alpha Ltd"), member("2", "Bravo Ltd"), member("3", "Charlie Ltd")), max = 3).canAddMember mustBe false
      }

      "must not count a member that is due to leave towards the maximum" in {

        val answers = loaded(member("1", "Alpha Ltd"), member("2", "Bravo Ltd"), member("3", "Charlie Ltd", left = Some(today.plusDays(1))))

        viewModel(answers, max = 3).canAddMember mustBe true
      }

      "must count a member that is being added towards the maximum" in {

        val answers = withNewMember(loaded(member("1", "Alpha Ltd"), member("2", "Bravo Ltd")), 0, "New Ltd")

        viewModel(answers, max = 3).canAddMember mustBe false
      }
    }

    "representative member" - {

      "must be the member flagged by the backend, with its company reference" in {

        val answers = loaded(member("1", "Alpha Ltd"), member("2", "Bravo Ltd", isRep = true, crn = Some("12345678")))

        viewModel(answers).representativeMember mustBe Some(RepresentativeMemberSummary("Bravo Ltd", Some("12345678"), "#"))
      }

      "must be empty when no member is flagged" in {

        viewModel(loaded(member("1", "Alpha Ltd"))).representativeMember mustBe None
      }
    }

    "members being added" - {

      "must be listed with the members the backend returned, and can be removed" in {

        val answers = withNewMember(
          loaded(member("1", "Bravo Ltd"), member("2", "Delta Ltd")),
          0,
          "Charlie Ltd",
          crn    = Some("87654321"),
          joined = Some(today.plusDays(10))
        )
        val model = viewModel(answers)

        model.members.map(_.businessName) mustBe Seq("Bravo Ltd", "Charlie Ltd", "Delta Ltd")
        row(model, "Charlie Ltd").companyReference mustBe Some("87654321")
        row(model, "Charlie Ltd").status mustBe Some(GroupMemberStatus("groupMemberDetailsList.status.dueToJoin", today.plusDays(10)))
        row(model, "Charlie Ltd").canRemove mustBe true
      }

      "must not be listed before they have a business name" in {

        val answers = loaded(member("1", "Alpha Ltd")).set(MemberDetailsCrnPage(0), "87654321").success.value

        viewModel(answers).members.map(_.businessName) mustBe Seq("Alpha Ltd")
      }
    }

    "a member whose details have been loaded" - {

      "must be shown with the details as the screens of the member left them" in {

        val answers = loaded(member("1", "Alpha Ltd", crn = Some("12345678"), joined = Some(today.minusYears(1))))
          .withSectionLoaded(GroupMemberDetailsSection("1"), Instant.EPOCH)
          .setOriginal(MemberDetailsBusinessNamePage("1"), "Alpha Ltd")
          .flatMap(_.setOriginal(MemberDetailsCrnPage("1"), "12345678"))
          .flatMap(_.setOriginal(MemberDetailsDateOfJoiningPage("1"), today.minusYears(1)))
          .flatMap(_.set(MemberDetailsBusinessNamePage("1"), "Alpha Renamed Ltd"))
          .flatMap(_.remove(MemberDetailsCrnPage("1")))
          .flatMap(_.set(MemberDetailsForeignCorporateRefPage("1"), "FOR123"))
          .success
          .value

        val alpha = viewModel(answers).members.head
        alpha.businessName mustBe "Alpha Renamed Ltd"
        alpha.companyReference mustBe Some("FOR123")
      }
    }

    "changes" - {

      "must be false when nothing has changed" in {

        viewModel(loaded(member("1", "Alpha Ltd"))).hasChanges mustBe false
      }

      "must be true when a member is being added" in {

        viewModel(withNewMember(loaded(member("1", "Alpha Ltd")), 0, "New Ltd")).hasChanges mustBe true
      }

      "must be true when the details of a member have changed" in {

        val answers = loaded(member("1", "Alpha Ltd"))
          .withSectionLoaded(GroupMemberDetailsSection("1"), Instant.EPOCH)
          .setOriginal(MemberDetailsBusinessNamePage("1"), "Alpha Ltd")
          .flatMap(_.set(MemberDetailsDateOfLeavingPage("1"), today.plusDays(1)))
          .success
          .value

        viewModel(answers).hasChanges mustBe true
      }

      "must be false when the details of a member were loaded but not changed" in {

        val answers = loaded(member("1", "Alpha Ltd"))
          .withSectionLoaded(GroupMemberDetailsSection("1"), Instant.EPOCH)
          .setOriginal(MemberDetailsBusinessNamePage("1"), "Alpha Ltd")
          .success
          .value

        viewModel(answers).hasChanges mustBe false
      }
    }
  }
}

object GroupMemberDetailsListViewModelSpec {

  def member(
    businessPartnerNumber: String,
    name: String,
    crn: Option[String] = None,
    foreignRef: Option[String] = None,
    isRep: Boolean = false,
    joined: Option[LocalDate] = None,
    left: Option[LocalDate] = None
  )(answers: UserAnswers): Try[UserAnswers] =
    for {
      answers <- answers.setOriginal(GroupMemberBusinessNamePage(businessPartnerNumber), name)
      answers <- answers.setOriginalIfDefined(GroupMemberCrnPage(businessPartnerNumber), crn)
      answers <- answers.setOriginalIfDefined(GroupMemberForeignCorporateRefPage(businessPartnerNumber), foreignRef)
      answers <- answers.setOriginal(GroupMemberIsRepMemberOfGroupPage(businessPartnerNumber), isRep)
      answers <- answers.setOriginalIfDefined(GroupMemberDateOfJoiningPage(businessPartnerNumber), joined)
      answers <- answers.setOriginalIfDefined(GroupMemberDateOfLeavingPage(businessPartnerNumber), left)
    } yield answers

  // The answers as the loader of the list of members leaves them
  def loaded(members: (UserAnswers => Try[UserAnswers])*): UserAnswers =
    members.foldLeft(Try(UserAnswers("id").withSectionLoaded(GroupMembersSection, Instant.EPOCH)))(_ flatMap _).get

  def withNewMember(
    answers: UserAnswers,
    index: Int,
    name: String,
    crn: Option[String] = None,
    joined: Option[LocalDate] = None
  ): UserAnswers =
    (for {
      answers <- answers.set(MemberDetailsBusinessNamePage(index), name)
      answers <- crn.fold(Try(answers))(answers.set(MemberDetailsCrnPage(index), _))
      answers <- joined.fold(Try(answers))(answers.set(MemberDetailsDateOfJoiningPage(index), _))
    } yield answers).get
}
