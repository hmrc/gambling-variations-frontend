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

package models.licencespremises

import models.BackendFlag
import play.api.libs.json.{Format, Json, OWrites, Reads}

case class LicencesAndPremises(mgdRegNumber: String,
                               haveGamblingLicenceNo: Option[Boolean],
                               gamblingLicenceNo: Option[String],
                               heldByLandlord: Option[Boolean],
                               localAuthority: Option[Boolean],
                               familyEntertainment: Option[Boolean],
                               clubGaming: Option[Boolean],
                               clubLicence: Option[Boolean],
                               prizeGaming: Option[Boolean],
                               onPremises: Option[Boolean],
                               clubPremises: Option[Boolean],
                               regCert: Option[Boolean],
                               bookmaking: Option[Boolean],
                               bingo: Option[Boolean],
                               amusement: Option[Boolean],
                               serveAlcohol: Option[Boolean],
                               premisesNotCovered: Option[Boolean],
                               premisesDetails: Option[PremisesDetailsResponse]
                              )

object LicencesAndPremises {
  // The backend represents booleans using "1" or "0"
  implicit val backendFlagFormat: Format[Boolean] = BackendFlag.flagFormat

  implicit val reads: Reads[LicencesAndPremises] = Json.reads[LicencesAndPremises]
  implicit val writes: OWrites[LicencesAndPremises] = Json.writes[LicencesAndPremises]
}
