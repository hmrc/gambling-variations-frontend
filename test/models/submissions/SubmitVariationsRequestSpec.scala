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

package models.submissions

import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.Json

class SubmitVariationsRequestSpec extends AnyFreeSpec with Matchers {

  "SubmitVariationsRequest.writes" - {

    "write the contact details under businessContactDetailsSection, the key the backend reads" in {

      val submission = SubmitVariationsRequest(
        contactDetails = Some(
          SubmittedContactDetails(
            businessContactNumber = Some(SubmittedContactNumber(phoneNumber = Some("111 111 111"), mobilePhoneNumber = Some("222 222 222"))),
            businessFaxNumber     = Some("333 333 333"),
            businessEmailAddress  = Some("you-cant-always-get-what-you-want@rollingstones.co.uk")
          )
        )
      )
      Json.toJson(submission) mustBe Json.parse(
        """
          |{
          | "businessContactDetailsSection": {
          |   "businessContactNumber": {
          |      "phoneNumber": "111 111 111",
          |      "mobilePhoneNumber": "222 222 222"
          |   },
          |   "businessFaxNumber": "333 333 333",
          |   "businessEmailAddress": "you-cant-always-get-what-you-want@rollingstones.co.uk"
          | }
          |}
          |""".stripMargin
      )
    }

    "leave out contact details fields that are None, such as removed fax number or no mobile" in {

      val submission = SubmitVariationsRequest(
        contactDetails = Some(
          SubmittedContactDetails(
            businessContactNumber = Some(SubmittedContactNumber(phoneNumber = Some("111 111 111"))),
            businessFaxNumber     = None,
            businessEmailAddress  = Some("you-cant-always-get-what-you-want@rollingstones.co.uk")
          )
        )
      )
      Json.toJson(submission) mustBe Json.parse(
        """
          |{
          | "businessContactDetailsSection": {
          |   "businessContactNumber": {
          |      "phoneNumber": "111 111 111"
          |   },
          |   "businessEmailAddress": "you-cant-always-get-what-you-want@rollingstones.co.uk"
          | }
          |}
          |""".stripMargin
      )
    }

    "write an empty object when there are no contact details" in {
      val submission = SubmitVariationsRequest(
        contactDetails = None
      )
      Json.toJson(submission) mustBe Json.obj()
    }
  }

  "SubmitVariationsRequest.isEmpty" - {

    "be true when no section is set" in {
      SubmitVariationsRequest().isEmpty mustBe true
    }

    "be false when contact details are set" in {
      SubmitVariationsRequest(contactDetails = Some(SubmittedContactDetails(businessEmailAddress = Some("new@hmrc.gov.uk")))).isEmpty mustBe false
    }
  }
}
