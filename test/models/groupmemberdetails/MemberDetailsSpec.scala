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

import models.groupmemberdetails.MemberDetailsFixtures.*
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.*

class MemberDetailsSpec extends AnyFreeSpec with Matchers {

  "MemberDetails must" - {

    "read the example payload of the specification" in {
      payload.validate[MemberDetails] mustBe JsSuccess(memberDetails)
    }

    "trim texts and read an empty or blank text as a missing value" in {
      val json = payload ++ Json.obj("businessName" -> "  Member Ltd  ", "tradingName" -> "   ", "crn" -> " 123 ")

      val entity = json.as[MemberDetails].entity

      entity.businessName mustBe Some("Member Ltd")
      entity.tradingName mustBe None
      entity.crn mustBe Some("123")
    }

    "read a member with nothing but the registration number as holding nothing" in {
      noMember mustBe MemberDetails(
        MemberEntity(None, None, None, None, None, None, None, None, None, None, None, None, None),
        MemberContact(None, None, None, None, None, None, None, None, None, None, None),
        MemberTrading(None, None, Nil, Nil),
        MemberLicences(None, None, None, None, None, None, None, None, None, None, None, None, None, None, None, None),
        Nil
      )
    }

    "read the UTR and the VRN as texts, also when they are sent as texts" in {
      val json = payload ++ Json.obj("utr" -> "1234567890", "vrn" -> "")

      val entity = json.as[MemberDetails].entity

      entity.utr mustBe Some("1234567890")
      entity.vrn mustBe None
    }

    "read an empty date as a missing value" in {
      (payload ++ Json.obj("dateOfLeaving" -> "")).as[MemberDetails].entity.dateOfLeaving mustBe None
    }

    "fail on an invalid date of the member" in {
      (payload ++ Json.obj("dateOfJoining" -> "2013-02-31")).validate[MemberDetails].isError mustBe true
    }

    "read the Isle of Man or Channel Islands flag as a yes or no" in {
      (payload ++ Json.obj("isIomOrCiFlag" -> "1")).as[MemberDetails].contact.iomOrCiFlag mustBe Some(true)
      (payload ++ Json.obj("isIomOrCiFlag" -> "")).as[MemberDetails].contact.iomOrCiFlag mustBe None
    }

    "fail on an Isle of Man or Channel Islands flag other than 0 or 1" in {
      (payload ++ Json.obj("isIomOrCiFlag" -> "Y")).validate[MemberDetails].isError mustBe true
    }

    "read the other yes or no fields as yes or no, and fail on a value other than 0 or 1" in {
      val yesNoKeys = Seq(
        "isUkIncorporated",
        "isRepMemSameAsCb",
        "isRepMemberOfGroup",
        "haveGamblingLicenceNo",
        "heldByLandlord",
        "localAuthority",
        "familyEntertainment",
        "clubGaming",
        "clubLicence",
        "prizeGaming",
        "onPremises",
        "clubPremises",
        "regCert",
        "bookmaking",
        "bingo",
        "amusement",
        "serveAlcohol",
        "premisesNotCovered"
      )

      yesNoKeys.foreach { key =>
        withClue(key) {
          (payload ++ Json.obj(key -> "")).validate[MemberDetails].isSuccess mustBe true
          (payload ++ Json.obj(key -> "Y")).validate[MemberDetails].isError mustBe true
        }
      }
      (payload ++ Json.obj("isUkIncorporated" -> "1")).as[MemberDetails].entity.isUkIncorporated mustBe Some(true)
      (payload ++ Json.obj("isUkIncorporated" -> "")).as[MemberDetails].entity.isUkIncorporated mustBe None
    }

    "fail on an unknown trade class" in {
      (payload ++ Json.obj("tradeClass" -> 10)).validate[MemberDetails].isError mustBe true
    }

    "keep the order of the registration numbers and leave out the empty ones" in {
      val json = payload ++ Json.obj("previousMgdrn1" -> "", "previousMgdrn2" -> "XNM00000000457", "previousMgdrn3" -> "XHM00000000177")

      json.as[MemberDetails].trading.previousRegistrationNumbers mustBe Seq("XNM00000000457", "XHM00000000177")
    }

    "read a member without the premises list as having no premises" in {
      (payload - "premises").as[MemberDetails].premises mustBe Nil
    }

    "not read the system date of a premises, which the specification shows as an invalid date" in {
      memberDetails.premises.map(_.systemDate) mustBe Seq(None, None)
    }
  }
}
