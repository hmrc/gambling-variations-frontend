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
import controllers.groupmemberdetails.routes.{GroupMemberDetailsLandlordLicenceYesNoController, GroupMemberLicenceNumberController}
import models.{CheckMode, NormalMode, UserAnswers}
import pages.groupmemberdetails.MemberDetailsHaveGamblingLicenceNoPage

class GroupMemberLicenceNumberScreenerNavigatorSpec extends SpecBase {

  private val navigator = new GroupMemberDetailsNavigator
  private val answers = UserAnswers("id")

  private val businessPartnerNumber = "0100001762"

  "GroupMemberDetailsNavigator" - {

    "from the licence number screener" - {

      "must go to the licence number screen in the add journey when the answer is Yes" in {
        val userAnswers = answers.set(MemberDetailsHaveGamblingLicenceNoPage(0), true).success.value
        navigator.nextPage(MemberDetailsHaveGamblingLicenceNoPage(0), NormalMode, userAnswers) mustBe
          GroupMemberLicenceNumberController.onPageLoad("0", NormalMode)
      }

      "must go to the licence number screen in the change journey when the answer is Yes" in {
        val userAnswers = answers.set(MemberDetailsHaveGamblingLicenceNoPage(businessPartnerNumber), true).success.value
        navigator.nextPage(MemberDetailsHaveGamblingLicenceNoPage(businessPartnerNumber), CheckMode, userAnswers) mustBe
          GroupMemberLicenceNumberController.onPageLoad(businessPartnerNumber, CheckMode)
      }

      "must go to the pub tenant screen in the add journey when the answer is No" in {
        val userAnswers = answers.set(MemberDetailsHaveGamblingLicenceNoPage(0), false).success.value
        navigator.nextPage(MemberDetailsHaveGamblingLicenceNoPage(0), NormalMode, userAnswers) mustBe
          GroupMemberDetailsLandlordLicenceYesNoController.onPageLoad("0", NormalMode)
      }

      "must go to the pub tenant screen in the change journey when the answer is No" in {
        val userAnswers = answers.set(MemberDetailsHaveGamblingLicenceNoPage(businessPartnerNumber), false).success.value
        navigator.nextPage(MemberDetailsHaveGamblingLicenceNoPage(businessPartnerNumber), CheckMode, userAnswers) mustBe
          GroupMemberDetailsLandlordLicenceYesNoController.onPageLoad(businessPartnerNumber, CheckMode)
      }
    }
  }
}
