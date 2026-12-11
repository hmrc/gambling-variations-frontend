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
  def withoutBusinessDetails: SubmittedPartner = copy(
    partnerDetailsBusinessType             = None,
    partnerDetailsSoleProprietor           = None,
    partnerDetailsBusinessName             = None,
    partnerDetailsDateOfBirth              = None,
    partnerDetailsNino                     = None,
    partnerDetailsCrn                      = None,
    partnerDetailsIsBusinessIncorporatedUk = None,
    partnerDetailsDateOfIncorporation      = None,
    partnerDetailsCountryOfIncorporation   = None,
    partnerDetailsForeignCorporateRef      = None
  )
}

object SubmittedPartner {
  given format: OFormat[SubmittedPartner] = Json.format[SubmittedPartner]
}
