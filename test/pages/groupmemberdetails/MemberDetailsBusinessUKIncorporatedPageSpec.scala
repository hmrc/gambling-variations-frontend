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

package pages.groupmemberdetails

import controllers.groupmemberdetails.GroupMemberDetailsHelper
import org.scalatestplus.play.PlaySpec
import play.api.libs.json.JsPath

class MemberDetailsBusinessUKIncorporatedPageSpec extends PlaySpec with GroupMemberDetailsHelper {

  "existing group members" must {

    "have the correct path" in {
      MemberDetailsIsUkIncorporatedPage(businessPartnerNumber1).path mustEqual
        (JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber1 \ "isUkIncorporated")
    }

    "have the correct toString value" in {
      MemberDetailsIsUkIncorporatedPage(businessPartnerNumber1).toString mustEqual "isUkIncorporated"
    }
  }

  "new group members" must {

    "have the correct path" in {
      MemberDetailsIsUkIncorporatedPage(newMemberIndex1).path mustEqual
        (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \ "isUkIncorporated")
    }

    "have the correct toString value" in {
      MemberDetailsIsUkIncorporatedPage(newMemberIndex1).toString mustEqual "isUkIncorporated"
    }
  }
}
