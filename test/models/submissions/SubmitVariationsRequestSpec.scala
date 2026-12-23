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
import models.{Address, BusinessTradeClass, BusinessType, SoleProprietorName}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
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

    "write the business name alongside contact details" in {
      val submission = SubmitVariationsRequest(
        businessName   = Some(SubmittedBusinessName(BusinessType.Partnership, businessName = Some("Duff Beer Partners"))),
        contactDetails = Some(SubmittedContactDetails(businessEmailAddress = Some("homer@duffbeer.com")))
      )

      Json.toJson(submission) mustBe Json.obj(
        "businessType"                  -> 4,
        "businessNameSection"           -> Json.obj("businessName" -> "Duff Beer Partners"),
        "businessContactDetailsSection" -> Json.obj("businessEmailAddress" -> "homer@duffbeer.com")
      )
    }

    "write the cancellation at the top level" in {
      val submission = SubmitVariationsRequest(cancellation = Some(SubmittedCancellation.disband(LocalDate.of(2026, 12, 25))))

      Json.toJson(submission) mustBe Json.obj("isGroupMember" -> true, "cancelGroupRegistrationDate" -> "2026-12-25")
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

    "write trading details under the mgdTradeDetailsSection" in {
      val submission = SubmitVariationsRequest(
        tradingDetails = Some(
          SubmittedTradingDetails(true, BusinessTradeClass.Familyentertainmentcentre, None, Seq("xdg1"), Seq("xdd1"))
        )
      )

      Json.toJson(submission) mustBe Json.obj(
        "isBusinessSeasonal" -> true,
        "businessTradeClass" -> 3,
        "otherTradeClass"    -> null,
        "mgdTradeDetailsSection" -> Json.obj(
          "previousRegNumbersSection" -> Json.obj(
            "previousRegistrationNumbers" -> Seq("xdg1")
          ),
          "associatedRegNumbersSection" -> Json.obj(
            "associatedRegistrationNumbers" -> Seq("xdd1")
          )
        )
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

    "write the correspondence details with one address, leaving out all that are None" in {
      val submission = SubmitVariationsRequest(correspondenceDetails =
        Some(
          SubmittedCorrespondenceDetails(
            correspondenceName          = "Correspondence name 1",
            correspondenceAddress       = Address("address line 1", Some("address line 2"), None, None, Some("NE1 1AA"), None),
            iomOrCiFlag                 = Some(false),
            correspondenceContactNumber = SubmittedContactNumber(phoneNumber = Some("1111 2222"))
          )
        )
      )

      Json.toJson(submission) mustBe Json.obj(
        "correspondenceName"    -> "Correspondence name 1",
        "correspondenceAddress" -> Json.obj("address1" -> "address line 1", "address2" -> "address line 2", "postcode" -> "NE1 1AA"),
        "iomOrCiFlag"           -> false,
        "correspondenceContactNumber" -> Json.obj(
          "phoneNumber" -> "1111 2222"
        )
      )
    }

    "write every correspondence field at the key the backend reads" in {
      val submission = SubmitVariationsRequest(correspondenceDetails =
        Some(
          SubmittedCorrespondenceDetails(
            correspondenceName           = "Correspondence name 1",
            correspondenceAdditionalName = Some("Correspondence name 2"),
            correspondenceAddress = Address("address line 1",
                                            Some("address line 2"),
                                            Some("address line 3"),
                                            Some("address line 4"),
                                            postcode = Some("NE1 1AA"),
                                            Some("France")
                                           ),
            iomOrCiFlag                         = Some(false),
            correspondenceAdditionalInformation = Some("penthouse"),
            correspondenceContactNumber         = SubmittedContactNumber(Some("1111"), Some("2222")),
            correspondenceFaxNumber             = Some("3333"),
            correspondenceEmail                 = Some("qwerty@abc.com")
          )
        )
      )

      Json.toJson(submission) mustBe Json.obj(
        "correspondenceName"           -> "Correspondence name 1",
        "correspondenceAdditionalName" -> "Correspondence name 2",
        "correspondenceAddress" -> Json.obj(
          "address1" -> "address line 1",
          "address2" -> "address line 2",
          "address3" -> "address line 3",
          "address4" -> "address line 4",
          "postcode" -> "NE1 1AA",
          "country"  -> "France"
        ),
        "iomOrCiFlag"                         -> false,
        "correspondenceAdditionalInformation" -> "penthouse",
        "correspondenceContactNumber" -> Json.obj(
          "phoneNumber"       -> "1111",
          "mobilePhoneNumber" -> "2222"
        ),
        "correspondenceFaxNumber" -> "3333",
        "correspondenceEmail"     -> "qwerty@abc.com"
      )
    }

    "write the correspondence details along with another section - contact details section" in {
      val correspondence = SubmittedCorrespondenceDetails(
        correspondenceName          = "Correspondence name 1",
        correspondenceAddress       = Address("1 main street", None, None, Some("Newcastle"), Some("NE1 1AA"), None),
        correspondenceContactNumber = SubmittedContactNumber(Some("11111"))
      )
      val submission = SubmitVariationsRequest(
        contactDetails        = Some(SubmittedContactDetails(businessEmailAddress = Some("homer@duffbeer.com"))),
        correspondenceDetails = Some(correspondence)
      )

      Json.toJson(submission) mustBe Json.obj(
        "businessContactDetailsSection" -> Json.obj(
          "businessEmailAddress" -> "homer@duffbeer.com"
        ),
        "correspondenceName" -> "Correspondence name 1",
        "correspondenceAddress" -> Json.obj(
          "address1" -> "1 main street",
          "address4" -> "Newcastle",
          "postcode" -> "NE1 1AA"
        ),
        "correspondenceContactNumber" -> Json.obj(
          "phoneNumber" -> "11111"
        )
      )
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

    "be false when a cancellation is set" in {
      SubmitVariationsRequest(cancellation = Some(SubmittedCancellation(isGroupMember = false))).isEmpty mustBe false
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

    "be false when correspondence details are set" in {
      val detail = SubmittedCorrespondenceDetails(
        correspondenceName          = "Homer",
        correspondenceAddress       = Address("Via del Corso", None, None, None, Some("Roma"), Some("Italy")),
        correspondenceContactNumber = SubmittedContactNumber(Some("55555"))
      )

      SubmitVariationsRequest(correspondenceDetails = Some(detail)).isEmpty mustBe false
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
