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
import controllers.groupmemberdetails.routes.TradingNameForGroupMemberController
import models.{CheckMode, NormalMode, UserAnswers}
import pages.groupmemberdetails.MemberDetailsBusinessNamePage

class GroupMemberBusinessNameNavigatorSpec extends SpecBase {

  private val navigator = new GroupMemberDetailsNavigator
  private val answers = UserAnswers("id")

  private val businessPartnerNumber = "0100001762"

  "GroupMemberDetailsNavigator" - {

    "from the business name" - {

      "must go to the trading screener in the add journey" in {
        val userAnswers = answers.set(MemberDetailsBusinessNamePage(0), "1234").success.value
        navigator.nextPage(MemberDetailsBusinessNamePage(0), NormalMode, userAnswers) mustBe
          TradingNameForGroupMemberController.onPageLoad("0", NormalMode, remove = false)
      }

      "must go to the trading screener in the change journey" in {
        val userAnswers = answers.set(MemberDetailsBusinessNamePage(businessPartnerNumber), "1234").success.value
        navigator.nextPage(MemberDetailsBusinessNamePage(businessPartnerNumber), CheckMode, userAnswers) mustBe
          TradingNameForGroupMemberController.onPageLoad(businessPartnerNumber, CheckMode, remove = false)
      }
    }
  }
}
