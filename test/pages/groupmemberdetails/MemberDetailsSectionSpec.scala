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
import play.api.libs.json.{JsObject, JsPath, Json}

class MemberDetailsSectionSpec extends PlaySpec with GroupMemberDetailsHelper {

  "NewMemberDetailsSection" must {

    "have the correct key" in {
      NewMemberDetailsSection.key mustBe "newGroupMemberDetails"
    }
  }

  "ExistingMemberDetailsSection" must {

    "have the correct key for a business partner number" in {
      ExistingMemberDetailsSection(businessPartnerNumber1).key mustBe
        s"groupMemberDetails/$businessPartnerNumber1"
    }

    "have the correct path for a business partner number" in {
      ExistingMemberDetailsSection(businessPartnerNumber1).path mustBe
        (JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber1)
    }

    "use the correct path for different business partner numbers" in {
      ExistingMemberDetailsSection(businessPartnerNumber1).path
        .asSingleJson(existingMemberData)
        .as[JsObject] mustBe Json.obj(
        "businessName" -> businessName1
      )

      ExistingMemberDetailsSection(businessPartnerNumber2).path
        .asSingleJson(existingMemberData)
        .as[JsObject] mustBe Json.obj(
        "businessName" -> businessName2
      )
    }
  }
}
