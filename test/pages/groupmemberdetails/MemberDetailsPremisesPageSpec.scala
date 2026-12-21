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
import models.licencespremises.Premises
import org.scalatestplus.play.PlaySpec
import play.api.libs.json.{JsPath, Json}

class MemberDetailsPremisesPageSpec extends PlaySpec with GroupMemberDetailsHelper {

  private val existingPremisesMemberData = Json.obj(
    "groupMemberDetailsSection" -> Json.obj(
      businessPartnerNumber1 -> Json.obj(
        "premisesDetails" -> Json.toJson(premises1)
      ),
      businessPartnerNumber2 -> Json.obj(
        "premisesDetails" -> Json.toJson(premises2)
      )
    )
  )

  private val newPremisesMemberData = Json.obj(
    "newGroupMemberDetailsSection" -> Json.arr(
      Json.obj("premisesDetails" -> Json.toJson(premises1)),
      Json.obj("premisesDetails" -> Json.toJson(premises2))
    )
  )

  "existing group members" must {

    "have the correct path" in {
      MemberDetailsPremisesPage(businessPartnerNumber1).path mustEqual
        (JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber1 \ "premisesDetails")
    }

    "have the correct toString value" in {
      MemberDetailsPremisesPage(businessPartnerNumber1).toString mustEqual "premisesDetails"
    }

    "read and write values for the correct business partner" in {
      MemberDetailsPremisesPage(businessPartnerNumber1).path
        .asSingleJson(existingPremisesMemberData)
        .validate[Premises]
        .get mustEqual premises1

      MemberDetailsPremisesPage(businessPartnerNumber2).path
        .asSingleJson(existingPremisesMemberData)
        .validate[Premises]
        .get mustEqual premises2
    }
  }

  "new group members" must {

    "have the correct path" in {
      MemberDetailsPremisesPage(newMemberIndex1).path mustEqual
        (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \ "premisesDetails")
    }

    "have the correct toString value" in {
      MemberDetailsPremisesPage(newMemberIndex1).toString mustEqual "premisesDetails"
    }

    "read and write values for the correct index" in {
      MemberDetailsPremisesPage(newMemberIndex1).path
        .asSingleJson(newPremisesMemberData)
        .validate[Premises]
        .get mustEqual premises1

      MemberDetailsPremisesPage(newMemberIndex2).path
        .asSingleJson(newPremisesMemberData)
        .validate[Premises]
        .get mustEqual premises2
    }
  }
}
