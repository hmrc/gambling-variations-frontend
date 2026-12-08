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

package models.controllingbody

import models.BusinessType.*
import models.{Address, BusinessType, ContactDetails, ContactNumber, SoleProprietorName}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatest.OptionValues
import play.api.libs.json.{JsNull, JsObject, JsValue, Json}

import java.time.LocalDate

class ControllingBodyDetailsSpec extends AnyFreeSpec with Matchers with OptionValues {

  private val mgdRegNumber = "XGM00000001762"

  private val contactFields: JsObject = Json.obj(
    "address1"          -> "Address 1",
    "address2"          -> "Address 2",
    "address3"          -> "Address 3",
    "address4"          -> "Address 4",
    "postcode"          -> "postcode",
    "country"           -> "Spain",
    "adi"               -> "adi",
    "isIomOrCiFlag"     -> "0",
    "phoneNumber"       -> "9999",
    "mobilePhoneNumber" -> "8888",
    "faxNumber"         -> "7777",
    "emailAddr"         -> "emailAddr@example.com"
  )

  private val contactDetails = ContactDetails(
    mgdRegNumber          = mgdRegNumber,
    nameLine1             = None,
    nameLine2             = None,
    correspondenceAddress = Some(Address("Address 1", Some("Address 2"), Some("Address 3"), Some("Address 4"), Some("postcode"), Some("Spain"))),
    additionalInformation = Some("adi"),
    iomOrCiFlag           = Some(false),
    contactNumber         = Some(ContactNumber(Some("9999"), Some("8888"))),
    faxNumber             = Some("7777"),
    emailAddr             = Some("emailAddr@example.com")
  )

  private val noContactDetails = ContactDetails(mgdRegNumber, None, None, None, None, None, None, None, None)

  // Every field that I1.36 returns, as the stub returns them for a controlling body of its own
  private def response(businessType: BusinessType, isRepMemSameAsCb: String = "0"): JsObject =
    Json.obj(
      "mgdRegNumber"           -> mgdRegNumber,
      "businessPartnerNumber"  -> "0100001762",
      "dateOfJoining"          -> "2013-02-01",
      "dateOfLeaving"          -> "2023-03-01",
      "solePropTitle"          -> "Mr",
      "solePropFirstName"      -> "First",
      "solePropMiddleName"     -> "Middle",
      "solePropLastName"       -> "Last",
      "businessName"           -> "Business name",
      "tradingName"            -> "Trading name",
      "dateOfBirth"            -> "1998-06-24",
      "nino"                   -> "AB123456C",
      "utr"                    -> 5177008741L,
      "vrn"                    -> 252525279L,
      "crn"                    -> "12345678",
      "dateOfIncorporation"    -> "2020-02-15",
      "countryOfIncorporation" -> "Spain",
      "foreignCorporateRef"    -> "foreignCorporateRef",
      "typeOfControllingBody"  -> businessType.code,
      "isRepMemSameAsCb"       -> isRepMemSameAsCb,
      "isUkIncorporated"       -> "0",
      "systemDate"             -> "2026-12-01"
    ) ++ contactFields

  private def read(json: JsValue): ControllingBody = json.as[ControllingBody]

  "The controlling body read from I1.36" - {

    "must be the representative member when the flag is 1, and the details sent with it must not be read" in {
      read(response(Corporatebody, isRepMemSameAsCb = "1")) mustBe RepresentativeMemberIsControllingBody
      read(Json.obj("mgdRegNumber" -> mgdRegNumber, "isRepMemSameAsCb" -> "1")) mustBe RepresentativeMemberIsControllingBody
    }

    "must read a sole proprietor with the details a sole proprietor is asked for" in {
      read(response(Soleproprietor)) mustBe SoleProprietorControllingBodyDetails(
        businessPartnerNumber = Some("0100001762"),
        dateOfJoining         = Some(LocalDate.of(2013, 2, 1)),
        dateOfLeaving         = Some(LocalDate.of(2023, 3, 1)),
        soleProprietorName    = Some(SoleProprietorName("Mr", "First", Some("Middle"), "Last")),
        businessName          = Some("Business name"),
        tradingName           = Some("Trading name"),
        dateOfBirth           = Some(LocalDate.of(1998, 6, 24)),
        nino                  = Some("AB123456C"),
        utr                   = Some("5177008741"),
        vrn                   = Some("252525279"),
        contactDetails        = contactDetails
      )
    }

    Seq(Corporatebody, Unincorporatedbody, Partnership, LimitedLiabilityPartnership).foreach { businessType =>
      s"must read a $businessType with the details a business is asked for" in {
        read(response(businessType)) mustBe BusinessControllingBodyDetails(
          businessType           = businessType,
          businessPartnerNumber  = Some("0100001762"),
          dateOfJoining          = Some(LocalDate.of(2013, 2, 1)),
          dateOfLeaving          = Some(LocalDate.of(2023, 3, 1)),
          businessName           = Some("Business name"),
          tradingName            = Some("Trading name"),
          isUkIncorporated       = Some(false),
          dateOfIncorporation    = Some(LocalDate.of(2020, 2, 15)),
          crn                    = Some("12345678"),
          countryOfIncorporation = Some("Spain"),
          foreignCorporateRef    = Some("foreignCorporateRef"),
          utr                    = Some("5177008741"),
          vrn                    = Some("252525279"),
          contactDetails         = contactDetails
        )
      }
    }

    "must read the type of the controlling body, not the type of the registered business" in {
      val json = Json.obj("isRepMemSameAsCb" -> "0", "typeOfControllingBody" -> Partnership.code, "businessType" -> Corporatebody.code)

      read(json) match {
        case details: ControllingBodyDetails => details.businessType mustBe Partnership
        case other                           => fail(s"Expected the details of a controlling body, got $other")
      }
    }

    "must read a controlling body with only its type as one without details" in {
      read(Json.obj("mgdRegNumber" -> mgdRegNumber, "isRepMemSameAsCb" -> "0", "typeOfControllingBody" -> Corporatebody.code)) mustBe
        BusinessControllingBodyDetails(Corporatebody, None, None, None, None, None, None, None, None, None, None, None, None, noContactDetails)
    }

    "must trim the texts and read an empty text as missing" in {
      val json = Json.obj(
        "mgdRegNumber"          -> mgdRegNumber,
        "isRepMemSameAsCb"      -> " 0 ",
        "typeOfControllingBody" -> Soleproprietor.code,
        "solePropFirstName"     -> "  Jane ",
        "solePropLastName"      -> "Smith",
        "businessName"          -> "   ",
        "tradingName"           -> "",
        "dateOfBirth"           -> "",
        "utr"                   -> " 1234567890 ",
        "vrn"                   -> "",
        "address1"              -> " ",
        "phoneNumber"           -> "",
        "mobilePhoneNumber"     -> " 07890 ",
        "isIomOrCiFlag"         -> " "
      )

      read(json) mustBe SoleProprietorControllingBodyDetails(
        businessPartnerNumber = None,
        dateOfJoining         = None,
        dateOfLeaving         = None,
        soleProprietorName    = Some(SoleProprietorName("", "Jane", None, "Smith")),
        businessName          = None,
        tradingName           = None,
        dateOfBirth           = None,
        nino                  = None,
        utr                   = Some("1234567890"),
        vrn                   = None,
        contactDetails        = noContactDetails.copy(contactNumber = Some(ContactNumber(None, Some("07890"))))
      )
    }

    "must read a sole proprietor without any part of the name as one without a name" in {
      read(Json.obj("isRepMemSameAsCb" -> "0", "typeOfControllingBody" -> Soleproprietor.code)) match {
        case details: SoleProprietorControllingBodyDetails => details.soleProprietorName mustBe None
        case other                                         => fail(s"Expected a sole proprietor, got $other")
      }
    }

    Seq("1" -> true, "0" -> false).foreach { case (flag, expected) =>
      s"must read the Isle of Man or Channel Islands flag $flag as $expected" in {
        val json = Json.obj("isRepMemSameAsCb" -> "0", "typeOfControllingBody" -> Corporatebody.code, "isIomOrCiFlag" -> flag)

        read(json) match {
          case details: ControllingBodyDetails => details.contactDetails.iomOrCiFlag.value mustBe expected
          case other                           => fail(s"Expected the details of a controlling body, got $other")
        }
      }
    }

    "must fail" - {

      Seq(
        "without the flag"                                    -> Json.obj("mgdRegNumber" -> ""),
        "with a blank flag"                                   -> Json.obj("isRepMemSameAsCb" -> " ", "typeOfControllingBody" -> Corporatebody.code),
        "with a flag outside 0 and 1"                         -> Json.obj("isRepMemSameAsCb" -> "2", "typeOfControllingBody" -> Corporatebody.code),
        "without the type of its own"                         -> response(Corporatebody).-("typeOfControllingBody"),
        "with a null type"                                    -> Json.obj("isRepMemSameAsCb" -> "0", "typeOfControllingBody" -> JsNull),
        "with an unknown type"                                -> Json.obj("isRepMemSameAsCb" -> "0", "typeOfControllingBody" -> 99),
        "with an invalid UK incorporated flag"                -> (response(Corporatebody) ++ Json.obj("isUkIncorporated" -> "Y")),
        "with an invalid Isle of Man or Channel Islands flag" -> (response(Corporatebody) ++ Json.obj("isIomOrCiFlag" -> "Y")),
        "with an invalid date"                                -> (response(Corporatebody) ++ Json.obj("dateOfJoining" -> "01/02/2013"))
      ).foreach { case (description, json) =>
        description in {
          json.validate[ControllingBody].isError mustBe true
        }
      }
    }
  }
}
