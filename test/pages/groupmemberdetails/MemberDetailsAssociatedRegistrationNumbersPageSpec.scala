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

class MemberDetailsAssociatedRegistrationNumbersPageSpec extends PlaySpec with GroupMemberDetailsHelper {

  private val existingAssociatedRegNumbersData =
    userAnswersOfExistingGroupMemberDetails
      .set(
        MemberDetailsAssociatedRegistrationNumbersPage(businessPartnerNumber1),
        associatedRegNumbers1
      )
      .success
      .value
      .set(
        MemberDetailsAssociatedRegistrationNumbersPage(businessPartnerNumber2),
        associatedRegNumbers2
      )
      .success
      .value
      .data

  private val newAssociatedRegNumbersData =
    userAnswersOfNewGroupMemberDetails
      .set(
        MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1),
        associatedRegNumbers1
      )
      .success
      .value
      .set(
        MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex2),
        associatedRegNumbers2
      )
      .success
      .value
      .data

  "existing group members" must {

    "have the correct path" in {
      MemberDetailsAssociatedRegistrationNumbersPage(businessPartnerNumber1).path mustEqual
        (JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber1 \
          "mgdTradeDetailsSection" \ "associatedRegNumbersSection" \ "associatedRegistrationNumbers")
    }

    "have the correct toString value" in {
      MemberDetailsAssociatedRegistrationNumbersPage(businessPartnerNumber1).toString mustEqual
        "associatedRegistrationNumbers"
    }

    "read and write values for the correct business partner" in {
      MemberDetailsAssociatedRegistrationNumbersPage(businessPartnerNumber1).path
        .asSingleJson(existingAssociatedRegNumbersData)
        .validate[Seq[String]]
        .get mustEqual associatedRegNumbers1

      MemberDetailsAssociatedRegistrationNumbersPage(businessPartnerNumber2).path
        .asSingleJson(existingAssociatedRegNumbersData)
        .validate[Seq[String]]
        .get mustEqual associatedRegNumbers2
    }
  }

  "new group members" must {

    "have the correct path" in {
      MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1).path mustEqual
        (JsPath \ "newGroupMemberDetailsSection" \ newMemberIndex1 \
          "mgdTradeDetailsSection" \ "associatedRegNumbersSection" \ "associatedRegistrationNumbers")
    }

    "have the correct toString value" in {
      MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1).toString mustEqual
        "associatedRegistrationNumbers"
    }

    "read and write values for the correct index" in {
      MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1).path
        .asSingleJson(newAssociatedRegNumbersData)
        .validate[Seq[String]]
        .get mustEqual associatedRegNumbers1

      MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex2).path
        .asSingleJson(newAssociatedRegNumbersData)
        .validate[Seq[String]]
        .get mustEqual associatedRegNumbers2
    }
  }
}
