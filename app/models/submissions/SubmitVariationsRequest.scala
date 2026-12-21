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

import play.api.libs.json.{JsObject, Json, OWrites}

// The variations posted to the backend: one field per section, None when the user has not changed it.
final case class SubmitVariationsRequest(
  businessName: Option[SubmittedBusinessName] = None,
  tradingName: Option[SubmittedTradingName] = None,
  businessAddress: Option[SubmittedBusinessAddress] = None,
  contactDetails: Option[SubmittedContactDetails] = None,
  licencesPremises: Option[SubmittedLicencesPremises] = None,
  returnPeriods: Option[SubmittedReturnPeriods] = None,
  controllingBody: Option[SubmittedControllingBody] = None,
  correspondenceDetails: Option[SubmittedCorrespondenceDetails] = None,
  tradingDetails: Option[SubmittedTradingDetails] = None,
  partners: Option[Seq[SubmittedPartner]] = None,
  cancellation: Option[SubmittedCancellation] = None
) {
  // Each section's JSON at the key the backend reads.
  // deep-merge as business name and trading name end up in businessNameSection
  private[submissions] def sections: Seq[Option[JsObject]] = Seq(
    businessName.map(Json.toJsObject(_)),
    tradingName.map(Json.toJsObject(_)),
    businessAddress.map(address => Json.obj("businessAddressSection" -> address)),
    contactDetails.map(details => Json.obj("businessContactDetailsSection" -> details)),
    licencesPremises.map(section => Json.obj("licencesPremisesSection" -> section)),
    returnPeriods.map(Json.toJsObject(_)),
    correspondenceDetails.map(Json.toJsObject(_)),
    tradingDetails.map(Json.toJsObject(_)),
    partners.map(list => Json.obj("partners" -> list)),
    cancellation.map(Json.toJsObject(_)),
    controllingBody.map(details => Json.obj("controllingBodyDetails" -> details))
  )

  def isEmpty: Boolean = sections.forall(_.isEmpty)
}

object SubmitVariationsRequest {

  // deepMerge, as later sections can share a key (e.g. business name and trading name share businessNameSection)
  given writes: OWrites[SubmitVariationsRequest] =
    OWrites(_.sections.flatten.foldLeft(Json.obj())(_ deepMerge _))
}
