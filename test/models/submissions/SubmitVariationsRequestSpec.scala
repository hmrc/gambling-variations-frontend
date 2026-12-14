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

import models.BusinessType.{Corporatebody, Partnership}
import models.{Address, BusinessType, SoleProprietorName}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.Json.*
import play.api.libs.json.{JsNull, Json}

import java.time.LocalDate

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

    "write partner details" in {

      val contact = SubmittedPartnerContact(
        Some(Address("1 address", Some("2 address"), None, None, Some("AD34 4FD"), None)),
        Some("add"),
        Some("N"),
        Some(SubmittedContactNumber(Some("02071234567"), Some("07700123456"))),
        Some("02071234568"),
        Some("john.doe@example.com")
      )

      val firstPartner = SubmittedPartner(
        partnerDetailsBusinessPartnerNumber        = Some("0100017841"),
        partnerDetailsBusinessType                 = Some(Corporatebody),
        partnerDetailsBusinessName                 = Some("Corporate Body Name"),
        partnerDetailsTradingName                  = Some("Corporate Trading Name"),
        partnerDetailsUtr                          = Some("4444444444"),
        partnerDetailsCrn                          = Some("01234556"),
        partnerDetailsDateOfIncorporation          = Some(LocalDate.of(2012, 10, 29)),
        partnerDetailsDateOfJoining                = Some(LocalDate.of(2013, 2, 1)),
        partnerDetailsCorrespondenceDetailsSection = Some(contact)
      )

      val secondPartner =
        firstPartner.copy(partnerDetailsBusinessPartnerNumber = Some("0100017842")).withoutBusinessDetails

      val newlyAddedPartner = firstPartner.copy(
        partnerDetailsBusinessPartnerNumber = None,
        partnerDetailsBusinessType          = Some(Partnership),
        partnerDetailsUtr                   = None,
        partnerDetailsCrn                   = None,
        partnerDetailsDateOfIncorporation   = None
      )

      val request = SubmitVariationsRequest(
        partners = Some(List(firstPartner, secondPartner, newlyAddedPartner))
      )

      // Fields written for every partner
      val commonJson = Json.obj(
        "partnerDetailsTradingName"   -> "Corporate Trading Name",
        "partnerDetailsDateOfJoining" -> "2013-02-01",
        "partnerDetailsCorrespondenceDetailsSection" -> Json.obj(
          "correspondenceAddress" -> Json.obj(
            "address1" -> "1 address",
            "address2" -> "2 address",
            "postcode" -> "AD34 4FD"
          ),
          "additionalInformation" -> "add",
          "iomOrCiFlag"           -> "N",
          "contactNumber" -> Json.obj(
            "phoneNumber"       -> "02071234567",
            "mobilePhoneNumber" -> "07700123456"
          ),
          "faxNumber" -> "02071234568",
          "emailAddr" -> "john.doe@example.com"
        )
      )

      val expected = Json.obj(
        "partners" -> Json.arr(
          commonJson ++ Json.obj(
            "partnerDetailsBusinessPartnerNumber" -> "0100017841",
            "partnerDetailsBusinessType"          -> 2,
            "partnerDetailsBusinessName"          -> "Corporate Body Name",
            "partnerDetailsUtr"                   -> "4444444444",
            "partnerDetailsCrn"                   -> "01234556",
            "partnerDetailsDateOfIncorporation"   -> "2012-10-29"
          ),
          commonJson ++ Json.obj(
            "partnerDetailsBusinessPartnerNumber" -> "0100017842",
            "partnerDetailsUtr"                   -> "4444444444"
          ),
          commonJson ++ Json.obj(
            "partnerDetailsBusinessType" -> 4,
            "partnerDetailsBusinessName" -> "Corporate Body Name"
          )
        )
      )

      Json.toJson(request) mustBe expected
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
  }
}
