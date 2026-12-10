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

import models.Address
import play.api.libs.json.{JsObject, Json, OWrites}

// No country: the backend doesn't read it.
final case class SubmittedPremises(
  mgdRegNumber: String,
  address1: String,
  address2: Option[String] = None,
  address3: Option[String] = None,
  address4: Option[String] = None,
  postcode: Option[String] = None
)

object SubmittedPremises {
  given writes: OWrites[SubmittedPremises] = Json.writes[SubmittedPremises]

  def apply(mgdRegNumber: String, address: Address): SubmittedPremises =
    SubmittedPremises(mgdRegNumber, address.address1, address.address2, address.address3, address.address4, address.postcode)

  // The backend's premisesDetails, or nothing when there are none.
  def premisesDetails(premises: Seq[SubmittedPremises]): JsObject =
    if (premises.isEmpty) Json.obj()
    else Json.obj("premisesDetails" -> Json.obj("premises" -> premises))
}
