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

package models.groupmemberdetails

import models.BusinessTradeClass
import models.licencespremises.PremisesDetails
import play.api.libs.json.{JsObject, Json}

import java.time.LocalDate

// The example payload of I1.37 Get Member Details with Premises, and the member details it is read as
object MemberDetailsFixtures {

  val businessPartnerNumber: String = "0100053091"

  val payload: JsObject = Json
    .parse(
      """{
      |  "mgdRegNumber": "XWM00000001020",
      |  "businessPartnerNumber": "0100053091",
      |  "businessName": "BRUCE HOPKINS LIMITED",
      |  "tradingName": " Trading name 1",
      |  "crn": "",
      |  "dateOfIncorporation": "2020-02-15",
      |  "countryOfIncorporation": "Spain",
      |  "foreignCorporateRef": "",
      |  "utr": 5202020208,
      |  "vrn": 127207785,
      |  "tradeClass": 1,
      |  "businessActivityDesc": "",
      |  "phoneNumber": "",
      |  "mobilePhoneNumber": "",
      |  "faxNumber": "",
      |  "emailAddr": "",
      |  "adi": "",
      |  "address1": "Address 1",
      |  "address2": "Address 2",
      |  "address3": "Address 3",
      |  "address4": "",
      |  "postcode": "",
      |  "isIomOrCiFlag": "0",
      |  "haveGamblingLicenceNo": "1",
      |  "gamblingLicenceNo": "123-456789-A-123456-789",
      |  "heldByLandlord": "1",
      |  "localAuthority": "1",
      |  "familyEntertainment": "0",
      |  "clubGaming": "0",
      |  "clubLicence": "1",
      |  "prizeGaming": "0",
      |  "onPremises": "1",
      |  "clubPremises": "0",
      |  "regCert": "0",
      |  "bookmaking": "0",
      |  "bingo": "0",
      |  "amusement": "0",
      |  "serveAlcohol": "0",
      |  "premisesNotCovered": "0",
      |  "previousMgdrn1": "XAM00000000327",
      |  "previousMgdrn2": "XNM00000000457",
      |  "previousMgdrn3": "XHM00000000177",
      |  "associatedMgdrn1": "XYM00000000287",
      |  "associatedMgdrn2": "",
      |  "associatedMgdrn3": "",
      |  "dateOfJoining": "2013-02-01",
      |  "dateOfLeaving": "2023-03-01",
      |  "isRepMemSameAsCb": "0",
      |  "isUkIncorporated": "0",
      |  "isRepMemberOfGroup": "1",
      |  "systemDate": "2026-05-31",
      |  "premises": [
      |    {
      |      "mgdRegNumber": "XCM00000001236",
      |      "address1": " 1.Dalford court ",
      |      "address2": " TeLford ",
      |      "address3": " Shropshire ",
      |      "address4": " ",
      |      "postcode": "TF3 2BP",
      |      "systemDate": "2026-06-31"
      |    },
      |    {
      |      "mgdRegNumber": "XCM00000001236",
      |      "address1": " 2.Dalford court ",
      |      "address2": " TeLford ",
      |      "address3": " Shropshire ",
      |      "address4": " ",
      |      "postcode": "TF3 2BP",
      |      "systemDate": "2026-06-31"
      |    }
      |  ]
      |}""".stripMargin
    )
    .as[JsObject]

  val memberDetails: MemberDetails = MemberDetails(
    entity = MemberEntity(
      businessName           = Some("BRUCE HOPKINS LIMITED"),
      tradingName            = Some("Trading name 1"),
      crn                    = None,
      dateOfIncorporation    = Some(LocalDate.of(2020, 2, 15)),
      countryOfIncorporation = Some("Spain"),
      foreignCorporateRef    = None,
      utr                    = Some("5202020208"),
      vrn                    = Some("127207785"),
      isUkIncorporated       = Some(false),
      isRepMemSameAsCb       = Some(false),
      dateOfJoining          = Some(LocalDate.of(2013, 2, 1)),
      dateOfLeaving          = Some(LocalDate.of(2023, 3, 1)),
      isRepMemberOfGroup     = Some(true)
    ),
    contact = MemberContact(
      address1              = Some("Address 1"),
      address2              = Some("Address 2"),
      address3              = Some("Address 3"),
      address4              = None,
      postcode              = None,
      additionalInformation = None,
      iomOrCiFlag           = Some(false),
      phoneNumber           = None,
      mobilePhoneNumber     = None,
      faxNumber             = None,
      emailAddr             = None
    ),
    trading = MemberTrading(
      tradeClass                    = Some(BusinessTradeClass.Amusementorgamingmachinesupplier),
      businessActivityDesc          = None,
      previousRegistrationNumbers   = Seq("XAM00000000327", "XNM00000000457", "XHM00000000177"),
      associatedRegistrationNumbers = Seq("XYM00000000287")
    ),
    licences = MemberLicences(
      haveGamblingLicenceNo = Some(true),
      gamblingLicenceNo     = Some("123-456789-A-123456-789"),
      heldByLandlord        = Some(true),
      localAuthority        = Some(true),
      familyEntertainment   = Some(false),
      clubGaming            = Some(false),
      clubLicence           = Some(true),
      prizeGaming           = Some(false),
      onPremises            = Some(true),
      clubPremises          = Some(false),
      regCert               = Some(false),
      bookmaking            = Some(false),
      bingo                 = Some(false),
      amusement             = Some(false),
      serveAlcohol          = Some(false),
      premisesNotCovered    = Some(false)
    ),
    premises = Seq(
      PremisesDetails("XCM00000001236", Some("1.Dalford court"), Some("TeLford"), Some("Shropshire"), None, Some("TF3 2BP"), None),
      PremisesDetails("XCM00000001236", Some("2.Dalford court"), Some("TeLford"), Some("Shropshire"), None, Some("TF3 2BP"), None)
    )
  )

  // What the backend returns for a member it holds nothing about
  val noMember: MemberDetails = Json.obj("mgdRegNumber" -> "XWM00000001020").as[MemberDetails]
}
