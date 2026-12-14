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

import models.{Address, BusinessType, ContactNumber, SoleProprietorName}
import play.api.libs.json.{Json, OFormat}

import java.time.LocalDate

// The controlling body's correspondence address and contact details.
final case class SubmittedBusinessEntityContact(
  correspondenceAddress: Option[Address] = None,
  additionalInformation: Option[String] = None,
  iomOrCiFlag: Option[Boolean] = None,
  contactNumber: Option[ContactNumber] = None,
  faxNumber: Option[String] = None,
  emailAddr: Option[String] = None
)

object SubmittedBusinessEntityContact {
  given format: OFormat[SubmittedBusinessEntityContact] =
    Json.format[SubmittedBusinessEntityContact]
}

final case class SubmittedControllingBody(
  isRepMemSameAsCb: Option[Boolean] = None,
  businessPartnerNumber: Option[String] = None,
  typeOfControllingBody: Option[BusinessType] = None,
  soleProprietor: Option[SoleProprietorName] = None,
  businessName: Option[String] = None,
  tradingName: Option[String] = None,
  dateOfBirth: Option[LocalDate] = None,
  nino: Option[String] = None,
  utr: Option[String] = None,
  vrn: Option[String] = None,
  crn: Option[String] = None,
  isUkIncorporated: Option[Boolean] = None,
  dateOfIncorporation: Option[LocalDate] = None,
  countryOfIncorporation: Option[String] = None,
  foreignCorporateRef: Option[String] = None,
  dateOfJoining: Option[LocalDate] = None,
  dateOfLeaving: Option[LocalDate] = None,
  correspondenceSection: Option[SubmittedBusinessEntityContact] = None
)

object SubmittedControllingBody {
  given format: OFormat[SubmittedControllingBody] =
    Json.format[SubmittedControllingBody]
}
