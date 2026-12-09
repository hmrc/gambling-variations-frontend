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
import models.{CheckMode, NormalMode, UserAnswers}
import pages.groupmemberdetails.MemberDetailsCrnPage
import play.api.mvc.Call

class GroupMemberCompanyRegistrationNumberNavigatorSpec extends SpecBase {

  private val navigator = new GroupMemberDetailsNavigator
  private val answers = UserAnswers("id")

  "GroupMemberDetailsNavigator" - {

    "from GR-CR" - {

      "must go to # in the add journey" in {
        val userAnswers = answers.set(MemberDetailsCrnPage(0), "AC123456").success.value
        navigator.nextPage(MemberDetailsCrnPage(0), NormalMode, userAnswers) mustBe Call("GET", "#")
      }

      "must go to # in the change journey" in {
        val userAnswers = answers.set(MemberDetailsCrnPage("0100001762"), "AC123456").success.value
        navigator.nextPage(MemberDetailsCrnPage("0100001762"), CheckMode, userAnswers) mustBe Call("GET", "#")
      }
    }
  }
}
