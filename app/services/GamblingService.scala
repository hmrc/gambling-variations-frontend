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

package services

import connectors.GamblingConnector
import models.UserAnswers
import models.licencespremises.LicencesPremisesAnswers.provideAddressesAnswer
import models.submissions.{SubmitVariationsRequest, SubmitVariationsResponse, SubmittedBusinessAddress, SubmittedBusinessName, SubmittedContactDetails, SubmittedLicences, SubmittedLicencesPremises, SubmittedPartner, SubmittedPremises, SubmittedTradingName}
import pages.BusinessTypePage
import pages.businessaddress.BusinessAddressSection
import pages.businessname.{BusinessNamePage, SoleProprietorPage, TradingNamePage}
import pages.contactdetails.BusinessContactDetailsSection
import pages.licencespremises.{LicencesPremisesSection, PremisesPage}
import pages.partnerdetails.ExistingPartnerDetailsSection
import play.api.libs.json.JsObject
import queries.NewPartnersQuery
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class GamblingService @Inject() (
  connector: GamblingConnector
)(using ExecutionContext) {

  // Posts sections the user changed. When nothing's changed, no need for a backend call.
  def submitVariations(mgdRegNumber: String, userAnswers: UserAnswers)(using HeaderCarrier): Future[Option[SubmitVariationsResponse]] = {
    val request = SubmitVariationsRequest(
      businessName     = businessName(userAnswers),
      tradingName      = tradingName(userAnswers),
      businessAddress  = businessAddress(userAnswers),
      contactDetails   = contactDetails(userAnswers),
      licencesPremises = licencesPremises(mgdRegNumber, userAnswers),
      partners         = partners(userAnswers)
    )

    if (request.isEmpty) Future.successful(None)
    else connector.submitVariations(mgdRegNumber = mgdRegNumber, submission = request).map(Some(_))
  }

  // The whole name, with the business type, when the sole proprietor and or business name changed.
  private def businessName(userAnswers: UserAnswers): Option[SubmittedBusinessName] =
    if (VariationChanges.businessName(userAnswers))
      userAnswers
        .get(BusinessTypePage)
        .map(SubmittedBusinessName(_, userAnswers.get(SoleProprietorPage), userAnswers.get(BusinessNamePage)))
    else None

  private def tradingName(userAnswers: UserAnswers): Option[SubmittedTradingName] = {
    Option.when(VariationChanges.tradingName(userAnswers))(SubmittedTradingName(userAnswers.get(TradingNamePage)))
  }

  // The whole section since iForms replaces the whole element; mgdRegNum is ignored.
  private def businessAddress(userAnswers: UserAnswers): Option[SubmittedBusinessAddress] =
    if (VariationChanges.businessAddress(userAnswers))
      userAnswers.data.asOpt(BusinessAddressSection.path.read[SubmittedBusinessAddress])
    else None

  // The whole section since iForms replaces the whole element
  private def contactDetails(userAnswers: UserAnswers): Option[SubmittedContactDetails] =
    if (VariationChanges.contactDetails(userAnswers))
      userAnswers.data.asOpt(BusinessContactDetailsSection.path.read[SubmittedContactDetails])
    else None

  // Licences and Premises whole as any change sends both. Each of the premises carries the reg number.
  private def licencesPremises(mgdRegNumber: String, userAnswers: UserAnswers): Option[SubmittedLicencesPremises] =
    if (VariationChanges.licencesPremises(userAnswers))
      userAnswers.data.asOpt(LicencesPremisesSection.path.read[SubmittedLicences]).map { licences =>
        SubmittedLicencesPremises(
          licences         = licences,
          premises         = userAnswers.get(PremisesPage).toSeq.flatMap(_.premises).map(SubmittedPremises(mgdRegNumber, _)),
          licencesPremises = userAnswers.provideAddressesAnswer.toString
        )
      }
    else None

  // Every partner once any changed (Confluence point 5): changed and new ones whole, the others without
  // their business details. A new partner has no business partner number.
  private def partners(userAnswers: UserAnswers): Option[Seq[SubmittedPartner]] =
    Option.when(VariationChanges.partners(userAnswers)) {
      val changed = VariationChanges.changedPartners(userAnswers).toSet
      val existing = ExistingPartnerDetailsSection.path
        .asSingleJson(userAnswers.data)
        .asOpt[JsObject]
        .toSeq
        .flatMap(_.fields)
        .flatMap { case (bpn, json) =>
          json.asOpt[SubmittedPartner].map(partner => if (changed(bpn)) partner else partner.withoutBusinessDetails)
        }
      val newPartners = userAnswers.get(NewPartnersQuery).map(_.value).getOrElse(Nil)
      val added = VariationChanges.completedNewPartners(userAnswers).flatMap(index => newPartners(index).asOpt[SubmittedPartner])

      existing ++ added
    }
}
