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
import models.{CheckMode, Mode, NormalMode, UserAnswers}
import pages.groupmemberdetails.RemoveMemberDetailsLicenceNumberPage
import play.api.mvc.Call

class GroupMemberRemoveLicenceNumberNavigatorSpec extends SpecBase {

  private val navigator = new GroupMemberDetailsNavigator
  private val answers = UserAnswers("id")

  private val businessPartnerNumber = "0100001762"

  "GroupMemberDetailsNavigator" - {

    "from the remove licence number screen" - {

      Seq[(String, RemoveMemberDetailsLicenceNumberPage, Mode)](
        ("add journey", RemoveMemberDetailsLicenceNumberPage(0), NormalMode),
        ("change journey", RemoveMemberDetailsLicenceNumberPage(businessPartnerNumber), CheckMode)
      ).foreach { case (journey, page, mode) =>
        Seq(true, false).foreach { answer =>
          s"must go to the placeholder link in the $journey when the answer is $answer" in {
            val userAnswers = answers.set(page, answer).success.value
            navigator.nextPage(page, mode, userAnswers) mustBe Call("GET", "#")
          }
        }
      }
    }
  }
}
