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

package viewmodels.checkAnswers.partnerdetails

import base.SpecBase
import controllers.partnerdetails.PartnerDetailsHelper
import models.BusinessType.{Corporatebody, LimitedLiabilityPartnership, Partnership, Soleproprietor, Unincorporatedbody}
import models.{ContactNumber, ModifiedAnswers, SoleProprietorName, UserAnswers}
import pages.BusinessNumberOrIndex
import pages.partnerdetails.*
import play.api.libs.json.Reads
import viewmodels.checkAnswers.partnerdetails.PartnerMandatoryDetails.sharedMandatoryFields

import java.time.LocalDate

class PartnerMandatoryDetailsSpec extends SpecBase with PartnerDetailsHelper {

  private val idx: BusinessNumberOrIndex = newPartnersIndex1

  private def answersFor(businessType: Int = 1, isUk: Boolean = true): UserAnswers =
    UserAnswers(
      id = mgdRegNumber,
      modified = ModifiedAnswers(
        cleanedDataNewPartners(
          phoneNumber            = Some(testPhoneNumber),
          nino                   = Some(testNino),
          vrn                    = Some(testVRN),
          utr                    = Some(testUtr),
          fcr                    = Some(testFCR),
          crn                    = Some(testCRN),
          dateOfIncorporation    = Some(testDateOfIncorporationAsString),
          countryOfIncorporation = Some(testCountryOfIncorporation),
          isIncorporatedInTheUK  = Some(isUk),
          hasAnsweredAllQuestion = Some(true),
          soleProprietorDob      = testSolePropDOB,
          soleProprietorDetails  = testSoleProprietor,
          businessType           = businessType
        )
      )
    )

  "PartnerMandatoryDetails" - {

    "required" - {

      val shared = sharedMandatoryFields(idx).map(_.page.toString)

      "soleproprietor" in {
        val userAnswers = answersFor()

        val expected =
          Seq("partnerDetailsBusinessType", "partnerDetailsSoleProprietor", "partnerDetailsDateOfBirth", "partnerDetailsUtr").concat(shared)

        PartnerMandatoryDetails.required(userAnswers, newPartnersIndex1).map(_.page.toString) mustBe expected
      }

      "corporatebody - uk" in {

        val userAnswers = answersFor(2)

        val expected =
          Seq(
            "partnerDetailsBusinessType",
            "partnerDetailsBusinessName",
            "partnerDetailsIsBusinessIncorporatedUk",
            "partnerDetailsDateOfIncorporation",
            "partnerDetailsCrn",
            "partnerDetailsUtr"
          ).concat(shared)

        PartnerMandatoryDetails.required(userAnswers, newPartnersIndex1).map(_.page.toString) mustBe expected

      }

      "corporatebody - non uk" in {
        val userAnswers = answersFor(2, false)

        val expected =
          Seq(
            "partnerDetailsBusinessType",
            "partnerDetailsBusinessName",
            "partnerDetailsIsBusinessIncorporatedUk",
            "partnerDetailsCountryOfIncorporation",
            "partnerDetailsForeignCorporateRef",
            "partnerDetailsUtr"
          ).concat(shared)

        PartnerMandatoryDetails.required(userAnswers, newPartnersIndex1).map(_.page.toString) mustBe expected
      }

      "unincorporatedbody" in {

        val userAnswers = answersFor(3)

        val expected =
          Seq("partnerDetailsBusinessType", "partnerDetailsBusinessName", "partnerDetailsUtr").concat(shared)

        PartnerMandatoryDetails.required(userAnswers, newPartnersIndex1).map(_.page.toString) mustBe expected
      }

      "partnership" in {
        val userAnswers = answersFor(4)

        val expected =
          Seq("partnerDetailsBusinessType", "partnerDetailsBusinessName").concat(shared)

        PartnerMandatoryDetails.required(userAnswers, newPartnersIndex1).map(_.page.toString) mustBe expected
      }

      "llp" in {
        val userAnswers = answersFor(5)

        val expected =
          Seq("partnerDetailsBusinessType",
              "partnerDetailsBusinessName",
              "partnerDetailsDateOfIncorporation",
              "partnerDetailsCrn",
              "partnerDetailsUtr"
             ).concat(shared)

        PartnerMandatoryDetails.required(userAnswers, newPartnersIndex1).map(_.page.toString) mustBe expected
      }
    }

  }
}
