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

import models.{BusinessType, SoleProprietorName}
import play.api.libs.json.{Json, OFormat}

import java.time.LocalDate

// A partner as the backend reads it: field names are the backend's (and the session's) keys.
// A new partner has no business partner number; a deleted one has a date of leaving.
// https://confluence.tools.tax.service.gov.uk/spaces/RBD/pages/1398703303/I5.2.2.7+Partner+Details
final case class SubmittedPartner(
  partnerDetailsBusinessPartnerNumber: Option[String] = None,
  partnerDetailsBusinessType: Option[BusinessType] = None,
  partnerDetailsSoleProprietor: Option[SoleProprietorName] = None,
  partnerDetailsBusinessName: Option[String] = None,
  partnerDetailsTradingName: Option[String] = None,
  partnerDetailsDateOfBirth: Option[LocalDate] = None,
  partnerDetailsNino: Option[String] = None,
  partnerDetailsUtr: Option[String] = None,
  partnerDetailsVrn: Option[String] = None,
  partnerDetailsCrn: Option[String] = None,
  partnerDetailsIsBusinessIncorporatedUk: Option[Boolean] = None,
  partnerDetailsDateOfIncorporation: Option[LocalDate] = None,
  partnerDetailsCountryOfIncorporation: Option[String] = None,
  partnerDetailsForeignCorporateRef: Option[String] = None,
  partnerDetailsDateOfJoining: Option[LocalDate] = None,
  partnerDetailsDateOfLeaving: Option[LocalDate] = None,
  partnerDetailsCorrespondenceDetailsSection: Option[SubmittedPartnerContact] = None
) {
  def withoutBusinessDetails: SubmittedPartner =
    SubmittedPartner.clearBusinessDetails(this)

  def cleanUp: Option[SubmittedPartner] =
    partnerDetailsBusinessType.map { businessType =>
      SubmittedPartner.clearIrrelevantFields(
        businessType,
        ukIncorporated = partnerDetailsIsBusinessIncorporatedUk.contains(true)
      )(this)
    }
}

object SubmittedPartner {
  private type Clear = SubmittedPartner => SubmittedPartner

  private def all(clears: Clear*): Clear = clears.reduce(_ andThen _)

  // Field groups
  private val individual: Clear =
    _.copy(partnerDetailsSoleProprietor = None, partnerDetailsDateOfBirth = None)

  private val incorporatedUkFlag: Clear =
    _.copy(partnerDetailsIsBusinessIncorporatedUk = None)

  private val ukIncorporation: Clear =
    _.copy(partnerDetailsDateOfIncorporation = None, partnerDetailsCrn = None)

  private val foreignIncorporation: Clear =
    _.copy(partnerDetailsCountryOfIncorporation = None, partnerDetailsForeignCorporateRef = None)

  private val unincorporated: Clear =
    all(individual, incorporatedUkFlag, ukIncorporation, foreignIncorporation)

  private val clearBusinessDetails: Clear = all(
    individual,
    incorporatedUkFlag,
    ukIncorporation,
    foreignIncorporation,
    _.copy(
      partnerDetailsBusinessType = None,
      partnerDetailsBusinessName = None,
      partnerDetailsNino         = None
    )
  )

  private def clearIrrelevantFields(businessType: BusinessType, ukIncorporated: Boolean): Clear =
    businessType match {
      case BusinessType.Soleproprietor =>
        all(incorporatedUkFlag, ukIncorporation, foreignIncorporation)
      case BusinessType.Corporatebody if ukIncorporated =>
        all(individual, foreignIncorporation)
      case BusinessType.Corporatebody =>
        all(individual, ukIncorporation)
      case BusinessType.Unincorporatedbody =>
        unincorporated
      case BusinessType.Partnership =>
        all(unincorporated, _.copy(partnerDetailsUtr = None))
      case BusinessType.LimitedLiabilityPartnership =>
        all(individual, incorporatedUkFlag, foreignIncorporation)
    }

  given format: OFormat[SubmittedPartner] = Json.format[SubmittedPartner]
}
