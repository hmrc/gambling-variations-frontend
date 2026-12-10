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

import play.api.libs.json.{Json, OFormat}

// The licences as the backend reads them: field names are the backend's (and session's) keys.
final case class SubmittedLicences(
  haveGamblingLicenceNo: Option[Boolean] = None,
  gamblingLicenceNo: Option[String] = None,
  heldByLandlord: Option[Boolean] = None,
  localAuthority: Option[Boolean] = None,
  familyEntertainment: Option[Boolean] = None,
  clubGaming: Option[Boolean] = None,
  clubLicence: Option[Boolean] = None,
  prizeGaming: Option[Boolean] = None,
  onPremises: Option[Boolean] = None,
  clubPremises: Option[Boolean] = None,
  regCert: Option[Boolean] = None,
  bookmaking: Option[Boolean] = None,
  bingo: Option[Boolean] = None,
  amusement: Option[Boolean] = None,
  serveAlcohol: Option[Boolean] = None,
  premisesNotCovered: Option[Boolean] = None
)

object SubmittedLicences {
  given format: OFormat[SubmittedLicences] = Json.format[SubmittedLicences]
}
