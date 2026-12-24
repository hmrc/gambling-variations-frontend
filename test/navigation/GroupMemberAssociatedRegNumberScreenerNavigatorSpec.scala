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

package navigation

import base.SpecBase
import controllers.groupmemberdetails.routes.GroupMemberLicenceNumberScreenerController
import models.{CheckMode, NormalMode, UserAnswers}
import pages.groupmemberdetails.{GroupMemberFaxScreenerPage, MemberDetailsAssociatedRegNumberYesNoPage}
import play.api.mvc.Call

class GroupMemberAssociatedRegNumberScreenerNavigatorSpec extends SpecBase {

  private val navigator = new GroupMemberDetailsNavigator
  private val answers = UserAnswers("id")

  "GroupMemberDetailsNavigator" - {

    "from the group member associated registration number screener" - {

      // TODO : update assert condition to GR-AS-ADD page
      "must navigate to the add associate number page when the answer is Yes in the add journey" in {
        val page = MemberDetailsAssociatedRegNumberYesNoPage(0)
        val userAnswers = answers.set(page, true).success.value

        navigator.nextPage(page, NormalMode, userAnswers) mustBe
          Call("GET", "#")
      }

      // TODO : update assert condition to GR-AS-ADD page
      "must navigate to the add associate number page when the answer is Yes in the change journey" in {
        val page = MemberDetailsAssociatedRegNumberYesNoPage("0100001762")
        val userAnswers = answers.set(page, true).success.value

        navigator.nextPage(page, CheckMode, userAnswers) mustBe
          Call("GET", "#")
      }

      "must navigate to the licence number screener when the answer is No in the add journey" in {
        val page = MemberDetailsAssociatedRegNumberYesNoPage(0)
        val userAnswers = answers.set(page, false).success.value

        navigator.nextPage(page, NormalMode, userAnswers) mustBe
          GroupMemberLicenceNumberScreenerController.onPageLoad("0", NormalMode)
      }

      "must navigate to the licence number screener when the answer is No in the change journey" in {
        val page = MemberDetailsAssociatedRegNumberYesNoPage("0100001762")
        val userAnswers = answers.set(page, false).success.value

        navigator.nextPage(page, CheckMode, userAnswers) mustBe
          GroupMemberLicenceNumberScreenerController.onPageLoad("0100001762", CheckMode)
      }
    }
  }
}
