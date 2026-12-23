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
import models.ContactNumber
import org.scalatestplus.play.PlaySpec
import play.api.libs.json.{JsPath, Json}

class MemberDetailsContactNumberPageSpec extends PlaySpec with GroupMemberDetailsHelper {

  private val existingContactNumberMemberData = Json.obj(
    "groupMemberDetailsSection" -> Json.obj(
      businessPartnerNumber1 -> Json.obj(
        "correspondenceSection" -> Json.obj(
          "contactNumber" -> Json.toJson(contactNumber1)
        )
      ),
      businessPartnerNumber2 -> Json.obj(
        "correspondenceSection" -> Json.obj(
          "contactNumber" -> Json.toJson(contactNumber2)
        )
      )
    )
  )

  private val newContactNumberMemberData = Json.obj(
    "newGroupMemberDetailsSection" -> Json.arr(
      Json.obj(
        "correspondenceSection" -> Json.obj(
          "contactNumber" -> Json.toJson(newMemberContactNumber1)
        )
      ),
      Json.obj(
        "correspondenceSection" -> Json.obj(
          "contactNumber" -> Json.toJson(newMemberContactNumber2)
        )
      )
    )
  )

  private val newContactNumberMemberDataWithSecondMember = newContactNumberMemberData

  "existing group members" must {

    "have the correct path" in {
      MemberDetailsContactNumberPage(businessPartnerNumber1).path mustEqual
        (JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber1 \ "correspondenceSection" \ "contactNumber")
    }

    "have the correct toString value" in {
      MemberDetailsContactNumberPage(businessPartnerNumber1).toString mustEqual "contactNumber"
    }

    "read and write values for the correct business partner" in {
      MemberDetailsContactNumberPage(businessPartnerNumber1).path
        .asSingleJson(existingContactNumberMemberData)
        .validate[ContactNumber]
        .get mustEqual contactNumber1

      MemberDetailsContactNumberPage(businessPartnerNumber2).path
        .asSingleJson(existingContactNumberMemberData)
        .validate[ContactNumber]
        .get mustEqual contactNumber2
    }
  }

  "new group members" must {

    "have the correct path" in {
      MemberDetailsContactNumberPage(newMemberIndex1).path mustEqual
        (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \ "correspondenceSection" \ "contactNumber")
    }

    "have the correct toString value" in {
      MemberDetailsContactNumberPage(newMemberIndex1).toString mustEqual "contactNumber"
    }

    "read and write values for the correct index" in {
      MemberDetailsContactNumberPage(newMemberIndex1).path
        .asSingleJson(newContactNumberMemberDataWithSecondMember)
        .validate[ContactNumber]
        .get mustEqual newMemberContactNumber1

      MemberDetailsContactNumberPage(newMemberIndex2).path
        .asSingleJson(newContactNumberMemberDataWithSecondMember)
        .validate[ContactNumber]
        .get mustEqual newMemberContactNumber2
    }
  }
}
