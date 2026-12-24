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
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import org.scalatestplus.play.PlaySpec
import play.api.libs.json.{JsPath, Json}

class MemberDetailsAssociatedRegNumberYesNoPageSpec extends PlaySpec with GroupMemberDetailsHelper {

  "MemberDetailsAssociatedRegNumberYesNoPage" should {

    "existing group members" should {

      "must have the correct path" in {
        MemberDetailsAssociatedRegNumberYesNoPage(businessPartnerNumber1).path mustEqual
          (JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber1 \ "associatedRegNumberYesNo")
      }

      "must have the correct toString value" in {
        MemberDetailsAssociatedRegNumberYesNoPage(businessPartnerNumber1).toString mustEqual
          "associatedRegNumberYesNo"
      }

      "must be able to read values for the correct business partner" in {
        val json = Json.obj(
          "groupMemberDetailsSection" -> Json.obj(
            businessPartnerNumber1 -> Json.obj(
              "associatedRegNumberYesNo" -> Json.toJson(true)
            ),
            businessPartnerNumber2 -> Json.obj(
              "associatedRegNumberYesNo" -> Json.toJson(false)
            )
          )
        )

        MemberDetailsAssociatedRegNumberYesNoPage(businessPartnerNumber1).path.asSingleJson(json).validate[Boolean].get mustEqual true

        MemberDetailsAssociatedRegNumberYesNoPage(businessPartnerNumber2).path.asSingleJson(json).validate[Boolean].get mustEqual false
      }
    }

    "new group members" should {

      "must have the correct path" in {
        MemberDetailsAssociatedRegNumberYesNoPage(newMemberIndex1).path mustEqual
          (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \ "associatedRegNumberYesNo")
      }

      "must have the correct toString value" in {
        MemberDetailsAssociatedRegNumberYesNoPage(newMemberIndex1).toString mustEqual
          "associatedRegNumberYesNo"
      }

      "must be able to read values for the correct index" in {
        val json = Json.obj(
          "newGroupMemberDetailsSection" -> Json.arr(
            Json.obj("associatedRegNumberYesNo" -> Json.toJson(true)),
            Json.obj("associatedRegNumberYesNo" -> Json.toJson(false))
          )
        )

        MemberDetailsAssociatedRegNumberYesNoPage(newMemberIndex1).path.asSingleJson(json).validate[Boolean].get mustEqual true

        MemberDetailsAssociatedRegNumberYesNoPage(newMemberIndex2).path.asSingleJson(json).validate[Boolean].get mustEqual false
      }
    }

    "cleanup" should {

      "must remove associated registration numbers when the answer is false" in {
        val userAnswers = userAnswersOfNewGroupMemberDetails
          .set(MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1), associatedRegNumbers1)
          .success
          .value

        val result = MemberDetailsAssociatedRegNumberYesNoPage(newMemberIndex1)
          .cleanup(Some(false), userAnswers)

        result.success.value.get(
          MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1)
        ) mustBe None
      }

      "must retain associated registration numbers when the answer is true" in {
        val userAnswers = userAnswersOfNewGroupMemberDetails
          .set(MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1), associatedRegNumbers1)
          .success
          .value

        val result = MemberDetailsAssociatedRegNumberYesNoPage(newMemberIndex1)
          .cleanup(Some(true), userAnswers)

        result.success.value.get(
          MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1)
        ) mustBe Some(associatedRegNumbers1)
      }

      "must retain associated registration numbers when the answer is not provided" in {
        val userAnswers = userAnswersOfNewGroupMemberDetails
          .set(MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1), associatedRegNumbers1)
          .success
          .value

        val result = MemberDetailsAssociatedRegNumberYesNoPage(newMemberIndex1)
          .cleanup(None, userAnswers)

        result.success.value.get(
          MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1)
        ) mustBe Some(associatedRegNumbers1)
      }
    }
  }
}
