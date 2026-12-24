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
import play.api.libs.json.JsPath

class MemberDetailsPreviousRegistrationNumbersPageSpec extends PlaySpec with GroupMemberDetailsHelper {

  private val existingPreviousRegNumbersData =
    userAnswersOfExistingGroupMemberDetails
      .set(
        MemberDetailsPreviousRegistrationNumbersPage(businessPartnerNumber1),
        previousRegNumbers1
      )
      .success
      .value
      .set(
        MemberDetailsPreviousRegistrationNumbersPage(businessPartnerNumber2),
        previousRegNumbers2
      )
      .success
      .value
      .data

  private val newPreviousRegNumbersData =
    userAnswersOfNewGroupMemberDetails
      .set(
        MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex1),
        previousRegNumbers1
      )
      .success
      .value
      .set(
        MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex2),
        previousRegNumbers2
      )
      .success
      .value
      .data

  "existing group members" must {

    "have the correct path" in {
      MemberDetailsPreviousRegistrationNumbersPage(businessPartnerNumber1).path mustEqual
        (JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber1 \
          "mgdTradeDetailsSection" \ "previousRegNumbersSection" \ "previousRegistrationNumbers")
    }

    "have the correct toString value" in {
      MemberDetailsPreviousRegistrationNumbersPage(businessPartnerNumber1).toString mustEqual
        "previousRegistrationNumbers"
    }

    "read and write values for the correct business partner" in {
      MemberDetailsPreviousRegistrationNumbersPage(businessPartnerNumber1).path
        .asSingleJson(existingPreviousRegNumbersData)
        .validate[Seq[String]]
        .get mustEqual previousRegNumbers1

      MemberDetailsPreviousRegistrationNumbersPage(businessPartnerNumber2).path
        .asSingleJson(existingPreviousRegNumbersData)
        .validate[Seq[String]]
        .get mustEqual previousRegNumbers2
    }
  }

  "new group members" must {

    "have the correct path" in {
      MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex1).path mustEqual
        (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \
          "mgdTradeDetailsSection" \ "previousRegNumbersSection" \ "previousRegistrationNumbers")
    }

    "have the correct toString value" in {
      MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex1).toString mustEqual
        "previousRegistrationNumbers"
    }

    "read and write values for the correct index" in {
      MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex1).path
        .asSingleJson(newPreviousRegNumbersData)
        .validate[Seq[String]]
        .get mustEqual previousRegNumbers1

      MemberDetailsPreviousRegistrationNumbersPage(newMemberIndex2).path
        .asSingleJson(newPreviousRegNumbersData)
        .validate[Seq[String]]
        .get mustEqual previousRegNumbers2
    }
  }
}
