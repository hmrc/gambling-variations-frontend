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

import models.BusinessType.Corporatebody
import models.{Address, BusinessType, SoleProprietorName}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.Json.*
import play.api.libs.json.{JsNull, Json}

class SubmitVariationsRequestSpec extends AnyFreeSpec with Matchers {

  "SubmitVariationsRequest.writes" - {

    "write the business type as its code at the root and business name under businessNameSection" in {
      val submission =
        SubmitVariationsRequest(businessName =
          Some(SubmittedBusinessName(BusinessType.Corporatebody, businessName = Some("New Duff Beer Ltd"), soleProprietor = None))
        )

      Json.toJson(submission) mustBe Json.obj("businessType" -> 2, "businessNameSection" -> Json.obj("businessName" -> "New Duff Beer Ltd"))
    }

    "write a sole proprietor's name, without a middle name" in {
      val name = SoleProprietorName("Mr", "Homer", None, "Simpson")
      val submission = SubmitVariationsRequest(businessName = Some(SubmittedBusinessName(BusinessType.Soleproprietor, Some(name))))

      Json.toJson(submission) mustBe Json.obj(
        "businessType"        -> 1,
        "businessNameSection" -> Json.obj("soleProprietor" -> Json.obj("title" -> "Mr", "firstName" -> "Homer", "lastName" -> "Simpson"))
      )
    }

    "write the business name and contact details side by side" in {
      SubmitVariationsRequest(
        businessName   = Some(SubmittedBusinessName(BusinessType.Partnership, businessName = Some("Duff Beer Partners"))),
        contactDetails = Some(SubmittedContactDetails(businessEmailAddress = Some("homer@duffbeer.com")))
      )
    }

    "write a changed trading name on its own, without a business type" in {
      val submission = SubmitVariationsRequest(tradingName = Some(SubmittedTradingName(Some("New Trading Name"))))

      Json.toJson(submission) mustBe Json.obj("businessNameSection" -> Json.obj("tradingName" -> "New Trading Name"))
    }

    "write a removed trading name as null, which the backend reads as a deletion" in {
      val submission = SubmitVariationsRequest(tradingName = Some(SubmittedTradingName(None)))

      Json.toJson(submission) mustBe Json.obj("businessNameSection" -> Json.obj("tradingName" -> JsNull))
    }

    "write the business name and trading name under the businessNameSection" in {
      val submission = SubmitVariationsRequest(
        businessName = Some(SubmittedBusinessName(Corporatebody, None, Some("New Co Ltd"))),
        tradingName  = Some(SubmittedTradingName(Some("New Trading Name")))
      )

      Json.toJson(submission) mustBe Json.obj(
        "businessType" -> 2,
        "businessNameSection" -> Json.obj(
          "businessName" -> "New Co Ltd",
          "tradingName"  -> "New Trading Name"
        )
      )
    }

    "write the business address under the businessAddressSection" in {
      val submission = SubmitVariationsRequest(
        businessAddress = Some(
          SubmittedBusinessAddress(businessAddressUk =
            Some(Address("1 High Street", Some("Long Benton"), Some("Newcastle"), Some("Tyneside"), Some("NE1 1AA"), None))
          )
        )
      )

      Json.toJson(submission) mustBe Json.obj(
        "businessAddressSection" -> Json.obj(
          "businessAddressUk" -> Json.obj(
            "address1" -> "1 High Street",
            "address2" -> "Long Benton",
            "address3" -> "Newcastle",
            "address4" -> "Tyneside",
            "postcode" -> "NE1 1AA"
          )
        )
      )
    }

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

    "write the licences and premises under licencesPremisesSection" in {
      val section = SubmittedLicencesPremises(SubmittedLicences(bingo = Some(true)), Nil, "byPost")

      Json.toJson(SubmitVariationsRequest(licencesPremises = Some(section))) mustBe
        Json.obj("licencesPremisesSection" -> Json.obj("bingo" -> true, "licencesPremises" -> "byPost"))
    }

    "write the return periods at the top level" in {
      Json.toJson(SubmitVariationsRequest(returnPeriods = Some(SubmittedReturnPeriods.Standard(1)))) mustBe Json.obj("chooseReturnPeriods" -> 1)
    }

    "write controlling body details under controllingBodyDetails" in {
      val controllingBody = SubmittedControllingBody(
        isRepMemSameAsCb      = Some(false),
        businessPartnerNumber = Some("0100053066"),
        typeOfControllingBody = Some(BusinessType.LimitedLiabilityPartnership),
        businessName          = Some("Updated Business Name"),
        tradingName           = Some("Updated Trading Name"),
        crn                   = Some("AC123456")
      )

      val submission = SubmitVariationsRequest(
        controllingBody = Some(controllingBody)
      )

      Json.toJson(submission) mustBe Json.obj(
        "controllingBodyDetails" -> Json.obj(
          "isRepMemSameAsCb"      -> false,
          "businessPartnerNumber" -> "0100053066",
          "typeOfControllingBody" -> 5,
          "businessName"          -> "Updated Business Name",
          "tradingName"           -> "Updated Trading Name",
          "crn"                   -> "AC123456"
        )
      )
    }

    "write representative member as controlling body" in {
      val submission = SubmitVariationsRequest(
        controllingBody = Some(
          SubmittedControllingBody(
            isRepMemSameAsCb = Some(true)
          )
        )
      )

      Json.toJson(submission) mustBe Json.obj(
        "controllingBodyDetails" -> Json.obj(
          "isRepMemSameAsCb" -> true
        )
      )
    }

    "write controlling body and return periods together" in {
      val submission = SubmitVariationsRequest(
        controllingBody = Some(
          SubmittedControllingBody(
            isRepMemSameAsCb      = Some(false),
            typeOfControllingBody = Some(BusinessType.Corporatebody),
            businessName          = Some("New Corporate Body Ltd")
          )
        ),
        returnPeriods = Some(
          SubmittedReturnPeriods.Standard(2)
        )
      )

      Json.toJson(submission) mustBe Json.obj(
        "controllingBodyDetails" -> Json.obj(
          "isRepMemSameAsCb"      -> false,
          "typeOfControllingBody" -> 2,
          "businessName"          -> "New Corporate Body Ltd"
        ),
        "chooseReturnPeriods" -> 2
      )
    }

    "leave out controlling body details when not provided" in {
      val submission = SubmitVariationsRequest(
        controllingBody = None
      )

      Json.toJson(submission) mustBe Json.obj()
    }

  }

  "SubmitVariationsRequest.isEmpty" - {

    "be true when no section is set" in {
      SubmitVariationsRequest().isEmpty mustBe true
    }

    "be false when business name is set" in {
      SubmitVariationsRequest(businessName = Some(SubmittedBusinessName(BusinessType.Corporatebody))).isEmpty mustBe false
    }

    "be false when trading name is set" in {
      SubmitVariationsRequest(tradingName = Some(SubmittedTradingName(None))).isEmpty mustBe false
    }

    "be false when business address is set" in {
      SubmitVariationsRequest(businessAddress = Some(SubmittedBusinessAddress(None))).isEmpty mustBe false
    }

    "be false when contact details are set" in {
      SubmitVariationsRequest(contactDetails = Some(SubmittedContactDetails(businessEmailAddress = Some("new@hmrc.gov.uk")))).isEmpty mustBe false
    }

    "be false when licences and premises are set" in {
      SubmitVariationsRequest(licencesPremises = Some(SubmittedLicencesPremises(SubmittedLicences(), Nil, "online"))).isEmpty mustBe false
    }

    "be false when return periods are set" in {
      SubmitVariationsRequest(returnPeriods = Some(SubmittedReturnPeriods.CeaseNonStandard)).isEmpty mustBe false
    }

    "be false when controlling body details are set" in {
      SubmitVariationsRequest(
        controllingBody = Some(
          SubmittedControllingBody(
            isRepMemSameAsCb = Some(true)
          )
        )
      ).isEmpty mustBe false
    }

  }
}
