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

class MemberDetailsForeignCorporateReferencePageSpec extends PlaySpec with GroupMemberDetailsHelper {

  "existing group members" must {

    "have the correct path" in {
      MemberDetailsForeignCorporateRefPage(foreignCorporateReference1).path mustEqual
        (JsPath \ "groupMemberDetailsSection" \ foreignCorporateReference1 \ "foreignCorporateRef")
    }

    "have the correct toString value" in {
      MemberDetailsForeignCorporateRefPage(foreignCorporateReference1).toString mustEqual "foreignCorporateRef"
    }

    "read and write values for the correct business partner" in {
      MemberDetailsForeignCorporateRefPage(businessPartnerNumber1).path
        .asSingleJson(existingCorpRefMemberData)
        .validate[String]
        .get mustEqual foreignCorporateReference1

      MemberDetailsForeignCorporateRefPage(businessPartnerNumber2).path
        .asSingleJson(existingCorpRefMemberData)
        .validate[String]
        .get mustEqual foreignCorporateReference2
    }
  }

  "new group members" must {

    "have the correct path" in {
      MemberDetailsForeignCorporateRefPage(newMemberIndex1).path mustEqual
        (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \ "foreignCorporateRef")
    }

    "have the correct toString value" in {
      MemberDetailsForeignCorporateRefPage(newMemberIndex1).toString mustEqual "foreignCorporateRef"
    }

    "read and write values for the correct index" in {
      MemberDetailsForeignCorporateRefPage(newMemberIndex1).path
        .asSingleJson(newCorpRefMemberData)
        .validate[String]
        .get mustEqual newMemberForeignCorporateReference1

      MemberDetailsForeignCorporateRefPage(newMemberIndex2).path
        .asSingleJson(newCorpRefMemberData)
        .validate[String]
        .get mustEqual newMemberForeignCorporateReference2
    }
  }
}
