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

class MemberDetailsLicenceNumberPageSpec extends PlaySpec with GroupMemberDetailsHelper {

  "existing group members" must {

    "have the correct path" in {
      MemberDetailsLicenceNumberPage(businessPartnerNumber1).path mustEqual
        (JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber1 \ "gamblingLicenceNo")
    }

    "have the correct toString value" in {
      MemberDetailsLicenceNumberPage(businessPartnerNumber1).toString mustEqual "gamblingLicenceNo"
    }

    "read and write values for the correct business partner" in {
      MemberDetailsLicenceNumberPage(businessPartnerNumber1).path
        .asSingleJson(existingLicenceMemberData)
        .validate[String]
        .get mustEqual licenceNumber1

      MemberDetailsLicenceNumberPage(businessPartnerNumber2).path
        .asSingleJson(existingLicenceMemberData)
        .validate[String]
        .get mustEqual licenceNumber2
    }
  }

  "new group members" must {

    "have the correct path" in {
      MemberDetailsLicenceNumberPage(newMemberIndex1).path mustEqual
        (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \ "gamblingLicenceNo")
    }

    "have the correct toString value" in {
      MemberDetailsLicenceNumberPage(newMemberIndex1).toString mustEqual "gamblingLicenceNo"
    }

    "read and write values for the correct index" in {
      MemberDetailsLicenceNumberPage(newMemberIndex1).path
        .asSingleJson(newLicenceMemberData)
        .validate[String]
        .get mustEqual newMemberLicenceNumber1

      MemberDetailsLicenceNumberPage(newMemberIndex2).path
        .asSingleJson(newLicenceMemberData)
        .validate[String]
        .get mustEqual newMemberLicenceNumber2
    }
  }
}
