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

package controllers.groupmemberdetails

import models.{CheckMode, ContactNumber, Mode, NormalMode, UserAnswers}
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsBusinessNamePage}
import play.api.libs.json.{JsObject, Json}
import play.api.mvc.Call
import models.Address
import models.licencespremises.Premises

import java.time.Instant

trait GroupMemberDetailsHelper {

  val businessPartnerNumber1: String = "0100001762"
  val businessPartnerNumber2: String = "0100053092"

  val newMemberIndex1: Int = 0
  val newMemberIndex2: Int = 1

  val normal: Mode = NormalMode
  val check: Mode = CheckMode

  val mgdRegNumber: String = "XGM00000001762"

  val businessName1: String = "BRUCE HOPKINS LIMITED"
  val businessName2: String = "ANOTHER BUSINESS LIMITED"

  val newMemberBusinessName1: String = "Name0"
  val newMemberBusinessName2: String = "Name1"

  val countryOfIncorporation1: String = "ValidCountry1"
  val countryOfIncorporation2: String = "ValidCountry2"
  val newMemberCountryOfIncorporation1: String = "ValidCountry3"
  val newMemberCountryOfIncorporation2: String = "ValidCountry4"

  val foreignCorporateReference1: String = "ValidRef1"
  val foreignCorporateReference2: String = "ValidRef2"
  val newMemberForeignCorporateReference1: String = "ValidRef3"
  val newMemberForeignCorporateReference2: String = "ValidRef4"

  val licenceNumber1: String = "123-456789-A-123456-001"
  val licenceNumber2: String = "987-654321-B-654321-002"

  val newMemberLicenceNumber1: String = "111-222333-C-444555-003"
  val newMemberLicenceNumber2: String = "222-333444-D-555666-004"

  val premises1: Premises = Premises(
    Seq(
      Address(
        address1 = "1.Dalford court",
        address2 = Some("TeLford"),
        address3 = Some("Shropshire"),
        address4 = None,
        postcode = Some("TF3 2BP"),
        country  = None
      )
    )
  )

  val premises2: Premises = Premises(
    Seq(
      Address(
        address1 = "2.Dalford court",
        address2 = Some("TeLford"),
        address3 = Some("Shropshire"),
        address4 = None,
        postcode = Some("TF3 2BP"),
        country  = None
      )
    )
  )

  val contactNumber1 = ContactNumber(
    phoneNumber       = Some("01234567890"),
    mobilePhoneNumber = None
  )

  val contactNumber2 = ContactNumber(
    phoneNumber       = None,
    mobilePhoneNumber = Some("07123456789")
  )

  val newMemberContactNumber1 = ContactNumber(
    phoneNumber       = Some("02012345678"),
    mobilePhoneNumber = None
  )

  val newMemberContactNumber2 = ContactNumber(
    phoneNumber       = None,
    mobilePhoneNumber = Some("07987654321")
  )

  val associatedRegNumbers1: Seq[String] = Seq(
    "XRM00000000574",
    "XRM00000000612"
  )

  val associatedRegNumbers2: Seq[String] = Seq(
    "XRM00000000710"
  )

  val emptyData: JsObject = Json.obj()

  lazy val onwardRoute: Call = Call("GET", "/foo")

  val existingMemberData: JsObject = Json.obj(
    "groupMemberDetailsSection" -> Json.obj(
      businessPartnerNumber1 -> Json.obj(
        "businessName" -> businessName1
      ),
      businessPartnerNumber2 -> Json.obj(
        "businessName" -> businessName2
      )
    )
  )

  val newMemberData: JsObject = Json.obj(
    "newGroupMemberDetailsSection" -> Json.arr(
      Json.obj("businessName" -> businessName1),
      Json.obj("businessName" -> businessName2)
    )
  )

  val existingCountryMemberData: JsObject = Json.obj(
    "groupMemberDetailsSection" -> Json.obj(
      businessPartnerNumber1 -> Json.obj(
        "countryOfIncorporation" -> countryOfIncorporation1
      ),
      businessPartnerNumber2 -> Json.obj(
        "countryOfIncorporation" -> countryOfIncorporation2
      )
    )
  )

  val existingCorpRefMemberData: JsObject = Json.obj(
    "groupMemberDetailsSection" -> Json.obj(
      businessPartnerNumber1 -> Json.obj(
        "foreignCorporateRef" -> foreignCorporateReference1
      ),
      businessPartnerNumber2 -> Json.obj(
        "foreignCorporateRef" -> foreignCorporateReference2
      )
    )
  )

  val newCountryMemberData: JsObject = Json.obj(
    "newGroupMemberDetailsSection" -> Json.arr(
      Json.obj("countryOfIncorporation" -> newMemberCountryOfIncorporation1),
      Json.obj("countryOfIncorporation" -> newMemberCountryOfIncorporation2)
    )
  )

  val newCorpRefMemberData: JsObject = Json.obj(
    "newGroupMemberDetailsSection" -> Json.arr(
      Json.obj("foreignCorporateRef" -> newMemberForeignCorporateReference1),
      Json.obj("foreignCorporateRef" -> newMemberForeignCorporateReference2)
    )
  )

  val userAnswersOfExistingGroupMemberDetails: UserAnswers =
    UserAnswers(mgdRegNumber, existingMemberData)
      .withSectionLoaded(
        GroupMemberDetailsSection(businessPartnerNumber1),
        Instant.parse("2026-12-03T21:57:30.720Z")
      )

  val existingLicenceMemberData: JsObject = Json.obj(
    "groupMemberDetailsSection" -> Json.obj(
      businessPartnerNumber1 -> Json.obj(
        "gamblingLicenceNo" -> licenceNumber1
      ),
      businessPartnerNumber2 -> Json.obj(
        "gamblingLicenceNo" -> licenceNumber2
      )
    )
  )

  val newLicenceMemberData: JsObject = Json.obj(
    "newGroupMemberDetailsSection" -> Json.arr(
      Json.obj("gamblingLicenceNo" -> newMemberLicenceNumber1),
      Json.obj("gamblingLicenceNo" -> newMemberLicenceNumber2)
    )
  )

  val newGroupMemberUserAnswers: UserAnswers =
    userAnswersOfNewGroupMemberDetails

  val userAnswersOfNewGroupMemberDetails: UserAnswers =
    UserAnswers(mgdRegNumber)
      .set(MemberDetailsBusinessNamePage(newMemberIndex1), newMemberBusinessName1)
      .success
      .value
      .set(MemberDetailsBusinessNamePage(newMemberIndex2), newMemberBusinessName2)
      .success
      .value
}
