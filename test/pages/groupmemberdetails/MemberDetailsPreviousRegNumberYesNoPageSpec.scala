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

class MemberDetailsPreviousRegNumberYesNoPageSpec extends PlaySpec with GroupMemberDetailsHelper {

  "MemberDetailsPreviousRegNumberYesNoPage" should {

    "existing group members" should {

      "must have the correct path" in {
        MemberDetailsPreviousRegNumberYesNoPage(businessPartnerNumber1).path mustEqual
          (JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber1 \ "previousRegNumberYesNo")
      }

      "must have the correct toString value" in {
        MemberDetailsPreviousRegNumberYesNoPage(businessPartnerNumber1).toString mustEqual
          "previousRegNumberYesNo"
      }

      "must be able to read values for the correct business partner" in {
        val json = Json.obj(
          "groupMemberDetailsSection" -> Json.obj(
            businessPartnerNumber1 -> Json.obj(
              "previousRegNumberYesNo" -> Json.toJson(true)
            ),
            businessPartnerNumber2 -> Json.obj(
              "previousRegNumberYesNo" -> Json.toJson(false)
            )
          )
        )

        MemberDetailsPreviousRegNumberYesNoPage(businessPartnerNumber1).path.asSingleJson(json).validate[Boolean].get mustEqual true

        MemberDetailsPreviousRegNumberYesNoPage(businessPartnerNumber2).path.asSingleJson(json).validate[Boolean].get mustEqual false
      }
    }

    "new group members" should {

      "must have the correct path" in {
        MemberDetailsPreviousRegNumberYesNoPage(newMemberIndex1).path mustEqual
          (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \ "previousRegNumberYesNo")
      }

      "must have the correct toString value" in {
        MemberDetailsPreviousRegNumberYesNoPage(newMemberIndex1).toString mustEqual
          "previousRegNumberYesNo"
      }

      "must be able to read values for the correct index" in {
        val json = Json.obj(
          "newGroupMemberDetailsSection" -> Json.arr(
            Json.obj("previousRegNumberYesNo" -> Json.toJson(true)),
            Json.obj("previousRegNumberYesNo" -> Json.toJson(false))
          )
        )

        MemberDetailsPreviousRegNumberYesNoPage(newMemberIndex1).path.asSingleJson(json).validate[Boolean].get mustEqual true

        MemberDetailsPreviousRegNumberYesNoPage(newMemberIndex2).path.asSingleJson(json).validate[Boolean].get mustEqual false
      }
    }

    "cleanup" should {

      "must remove previous registration numbers when the answer is false" in {
        val userAnswers = userAnswersOfNewGroupMemberDetails
          .set(MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex1), previousRegNumbers1)
          .success
          .value

        val result = MemberDetailsPreviousRegNumberYesNoPage(newMemberIndex1)
          .cleanup(Some(false), userAnswers)

        result.success.value.get(
          MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex1)
        ) mustBe None
      }

      "must retain previous registration numbers when the answer is true" in {
        val userAnswers = userAnswersOfNewGroupMemberDetails
          .set(MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex1), previousRegNumbers1)
          .success
          .value

        val result = MemberDetailsPreviousRegNumberYesNoPage(newMemberIndex1)
          .cleanup(Some(true), userAnswers)

        result.success.value.get(
          MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex1)
        ) mustBe Some(previousRegNumbers1)
      }

      "must retain previous registration numbers when the answer is not provided" in {
        val userAnswers = userAnswersOfNewGroupMemberDetails
          .set(MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex1), previousRegNumbers1)
          .success
          .value

        val result = MemberDetailsPreviousRegNumberYesNoPage(newMemberIndex1)
          .cleanup(None, userAnswers)

        result.success.value.get(
          MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex1)
        ) mustBe Some(previousRegNumbers1)
      }
    }
  }
}
