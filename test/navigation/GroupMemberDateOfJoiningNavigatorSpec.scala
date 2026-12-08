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
import pages.groupmemberdetails.MemberDetailsDateOfJoiningPage
import play.api.mvc.Call

import java.time.LocalDate

class GroupMemberDateOfJoiningNavigatorSpec extends SpecBase {

  private val navigator = new GroupMemberDetailsNavigator
  private val date = LocalDate.of(2024, 9, 4)

  "GroupMemberDetailsNavigator" - {

    "from GR-DJ" - {

      "must go to # in the add journey" in {
        val userAnswers = UserAnswers("id").set(MemberDetailsDateOfJoiningPage(0), date).success.value
        navigator.nextPage(MemberDetailsDateOfJoiningPage(0), NormalMode, userAnswers) mustBe Call("GET", "#")
      }

      "must go to # in the change journey" in {
        val userAnswers = UserAnswers("id").set(MemberDetailsDateOfJoiningPage("0100001762"), date).success.value
        navigator.nextPage(MemberDetailsDateOfJoiningPage("0100001762"), CheckMode, userAnswers) mustBe Call("GET", "#")
      }
    }
  }
}
