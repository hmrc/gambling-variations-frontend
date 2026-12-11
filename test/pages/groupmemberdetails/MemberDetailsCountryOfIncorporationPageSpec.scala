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

class MemberDetailsCountryOfIncorporationPageSpec extends PlaySpec with GroupMemberDetailsHelper {

  "existing group members" must {

    "have the correct path" in {
      MemberDetailsCountryOfIncorporationPage(countryOfIncorporation1).path mustEqual
        (JsPath \ "groupMemberDetailsSection" \ countryOfIncorporation1 \ "countryOfIncorporation")
    }

    "have the correct toString value" in {
      MemberDetailsCountryOfIncorporationPage(countryOfIncorporation1).toString mustEqual "countryOfIncorporation"
    }

    "read and write values for the correct business partner" in {
      MemberDetailsCountryOfIncorporationPage(businessPartnerNumber1).path
        .asSingleJson(existingCountryMemberData)
        .validate[String]
        .get mustEqual countryOfIncorporation1

      MemberDetailsCountryOfIncorporationPage(businessPartnerNumber2).path
        .asSingleJson(existingCountryMemberData)
        .validate[String]
        .get mustEqual countryOfIncorporation2
    }
  }

  "new group members" must {

    "have the correct path" in {
      MemberDetailsCountryOfIncorporationPage(newMemberIndex1).path mustEqual
        (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \ "countryOfIncorporation")
    }

    "have the correct toString value" in {
      MemberDetailsCountryOfIncorporationPage(newMemberIndex1).toString mustEqual "countryOfIncorporation"
    }

    "read and write values for the correct index" in {
      MemberDetailsCountryOfIncorporationPage(newMemberIndex1).path
        .asSingleJson(newCountryMemberData)
        .validate[String]
        .get mustEqual newMemberCountryOfIncorporation1

      MemberDetailsCountryOfIncorporationPage(newMemberIndex2).path
        .asSingleJson(newCountryMemberData)
        .validate[String]
        .get mustEqual newMemberCountryOfIncorporation2
    }
  }
}
