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
import play.api.libs.json.{JsPath, Json}

class MemberDetailsChosenPreviousRegNumberPageSpec extends PlaySpec with GroupMemberDetailsHelper {

  "MemberDetailsChosenPreviousRegNumberPage" should {

    "existing group members" should {

      "have the correct path" in {
        MemberDetailsChosenPreviousRegNumberPage(businessPartnerNumber1).path mustEqual
          (JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber1 \ "chosenPreviousRegNumber")
      }

      "have the correct toString value" in {
        MemberDetailsChosenPreviousRegNumberPage(businessPartnerNumber1).toString mustEqual
          "chosenPreviousRegNumber"
      }

      "be able to read and write values for the correct business partner" in {
        val json = Json.obj(
          "groupMemberDetailsSection" -> Json.obj(
            businessPartnerNumber1 -> Json.obj(
              "chosenPreviousRegNumber" -> Json.toJson(previousRegNumbers1.head)
            ),
            businessPartnerNumber2 -> Json.obj(
              "chosenPreviousRegNumber" -> Json.toJson(previousRegNumbers2.head)
            )
          )
        )

        MemberDetailsChosenPreviousRegNumberPage(businessPartnerNumber1).path
          .asSingleJson(json)
          .validate[String]
          .get mustEqual previousRegNumbers1.head

        MemberDetailsChosenPreviousRegNumberPage(businessPartnerNumber2).path
          .asSingleJson(json)
          .validate[String]
          .get mustEqual previousRegNumbers2.head
      }
    }

    "new group members" should {

      "have the correct path" in {
        MemberDetailsChosenPreviousRegNumberPage(newMemberIndex1).path mustEqual
          (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \ "chosenPreviousRegNumber")
      }

      "have the correct toString value" in {
        MemberDetailsChosenPreviousRegNumberPage(newMemberIndex1).toString mustEqual
          "chosenPreviousRegNumber"
      }

      "be able to read and write values for the correct index" in {
        val json = Json.obj(
          "newGroupMemberDetailsSection" -> Json.arr(
            Json.obj(
              "chosenPreviousRegNumber" -> Json.toJson(previousRegNumbers1.head)
            ),
            Json.obj(
              "chosenPreviousRegNumber" -> Json.toJson(previousRegNumbers2.head)
            )
          )
        )

        MemberDetailsChosenPreviousRegNumberPage(newMemberIndex1).path.asSingleJson(json).validate[String].get mustEqual previousRegNumbers1.head

        MemberDetailsChosenPreviousRegNumberPage(newMemberIndex2).path.asSingleJson(json).validate[String].get mustEqual previousRegNumbers2.head
      }
    }
  }
}
