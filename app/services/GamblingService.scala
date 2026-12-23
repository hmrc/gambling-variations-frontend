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
import models.licencespremises.LicencesPremisesAnswers.provideAddressesAnswer
import models.submissions.*
import models.{BusinessType, UserAnswers}
import pages.{BusinessTypePage, GroupMemberPage}
import pages.businessaddress.BusinessAddressSection
import pages.businessname.{BusinessNamePage, SoleProprietorPage, TradingNamePage}
import pages.cancellation.{CancelRegistrationDatePage, ChangeGroupRegistrationNumberPage, ReasonForCancellationPage}
import pages.contactdetails.BusinessContactDetailsSection
import pages.controllingbody.ControllingBodySection
import pages.correspondencedetails.*
import pages.licencespremises.{LicencesPremisesSection, PremisesPage}
import pages.partnerdetails.ExistingPartnerDetailsSection
import pages.returnperiods.{ChooseReturnPeriodsPage, GamblingReturnPeriodsPage, NonStandardPeriodDatePages}
import pages.tradingdetails.associatedregnumbers.AssociatedRegistrationNumbersPage
import pages.tradingdetails.previousregnumbers.{PreviousRegistrationNumbersListPage, UnsubmittedPreviousRegNumbersPage}
import pages.tradingdetails.{BusinessTradeClassPage, IsSeasonalBusinessPage, OtherTradeClassPage}
import play.api.libs.json.JsObject
import queries.NewPartnersQuery
import services.VariationChanges.ReturnPeriodsChange
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class GamblingService @Inject() (
  connector: GamblingConnector
)(using ExecutionContext) {

  // Posts sections the user changed. When nothing's changed, no need for a backend call.
  def submitVariations(mgdRegNumber: String, userAnswers: UserAnswers)(using HeaderCarrier): Future[Option[SubmitVariationsResponse]] = {
    val request = SubmitVariationsRequest(
      businessName          = businessName(userAnswers),
      tradingName           = tradingName(userAnswers),
      businessAddress       = businessAddress(userAnswers),
      contactDetails        = contactDetails(userAnswers),
      correspondenceDetails = correspondenceDetails(userAnswers),
      licencesPremises      = licencesPremises(mgdRegNumber, userAnswers),
      returnPeriods         = returnPeriods(userAnswers),
      tradingDetails        = tradingDetails(userAnswers),
      partners              = partners(userAnswers),
      controllingBody       = controllingBody(userAnswers)
    )
    submit(mgdRegNumber, request)
  }

  // Posted separately to Variations
  def submitCancellation(mgdRegNumber: String, userAnswers: UserAnswers)(using HeaderCarrier): Future[Option[SubmitVariationsResponse]] =
    submit(mgdRegNumber, SubmitVariationsRequest(cancellation = cancellation(userAnswers)))

  // When nothing's sent, no need to call backend.
  private def submit(mgdRegNumber: String, request: SubmitVariationsRequest)(using HeaderCarrier): Future[Option[SubmitVariationsResponse]] =
    if (request.isEmpty) Future.successful(None)
    else connector.submitVariations(mgdRegNumber = mgdRegNumber, submission = request).map(Some(_))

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

  // The complete controlling body section, including unchanged original values.
  private def controllingBody(userAnswers: UserAnswers): Option[SubmittedControllingBody] =
    if (VariationChanges.controllingBody(userAnswers))
      userAnswers.data
        .asOpt(ControllingBodySection.path.read[SubmittedControllingBody])
        .filter(body =>
          body.isRepMemSameAsCb.contains(true) ||
            body.typeOfControllingBody.isDefined
        )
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

  private def tradingDetails(userAnswers: UserAnswers): Option[SubmittedTradingDetails] = userAnswers
    .get(BusinessTradeClassPage)
    .flatMap(businessTradeClass =>
      Option.when(VariationChanges.tradingDetails(userAnswers))(
        SubmittedTradingDetails(
          isBusinessSeasonal = userAnswers.get(IsSeasonalBusinessPage).contains(true),
          businessTradeClass = businessTradeClass,
          otherTradeClass    = userAnswers.get(OtherTradeClassPage),
          previousRegistrationNumbers =
            userAnswers.get(PreviousRegistrationNumbersListPage).getOrElse(Nil) ++ userAnswers.get(UnsubmittedPreviousRegNumbersPage).getOrElse(Nil),
          associatedRegistrationNumbers = userAnswers.get(AssociatedRegistrationNumbersPage).getOrElse(Nil)
        )
      )
    )

  // The stagger chosen, else the registered one (extending non-standard periods goes straight to the end dates).
  // Non-standard periods without an end date are not sent: the backend would read them as a standard stagger.
  // TODO: frontend pages and logic seem overly complicated - check with Ashutosh.
  private def returnPeriods(userAnswers: UserAnswers): Option[SubmittedReturnPeriods] = {
    def stagger = userAnswers.get(ChooseReturnPeriodsPage).orElse(userAnswers.get(GamblingReturnPeriodsPage).flatMap(_.returnPeriodsId))
    def periodEndDates = (1 to 8).flatMap(period => userAnswers.get(NonStandardPeriodDatePages(period)))

    VariationChanges.returnPeriods(userAnswers).flatMap {
      case ReturnPeriodsChange.CeaseNonStandard => Some(SubmittedReturnPeriods.CeaseNonStandard)
      case ReturnPeriodsChange.ChangeStandard   => stagger.map(SubmittedReturnPeriods.Standard(_))
      case ReturnPeriodsChange.ChangeNonStandard =>
        Option.when(periodEndDates.nonEmpty)(periodEndDates).flatMap(dates => stagger.map(SubmittedReturnPeriods.NonStandard(_, dates)))
    }
  }

  // The whole section with one address; not sent without a name, address or telephone.
  private def correspondenceDetails(userAnswers: UserAnswers): Option[SubmittedCorrespondenceDetails] =
    if (VariationChanges.correspondenceDetails(userAnswers))
      for {
        name    <- userAnswers.get(CorrespondenceNamePage)
        address <- userAnswers.get(CorrespondenceAddressUkPage).orElse(userAnswers.get(CorrespondenceAddressNonUkPage))
        phone   <- userAnswers.get(CorrespondenceContactNumberPage).filter(num => num.phoneNumber.isDefined || num.mobilePhoneNumber.isDefined)
      } yield SubmittedCorrespondenceDetails(
        correspondenceName                  = name,
        correspondenceAdditionalName        = userAnswers.get(CorrespondenceAdditionalNamePage),
        correspondenceAddress               = address,
        iomOrCiFlag                         = userAnswers.get(CorrespondenceAddressIsleMOrChannelFlagPage),
        correspondenceAdditionalInformation = userAnswers.get(CorrespondenceAdditionalInformationPage),
        correspondenceContactNumber         = SubmittedContactNumber(phone.phoneNumber, phone.mobilePhoneNumber),
        correspondenceFaxNumber             = userAnswers.get(CorrespondenceFaxNumberPage),
        correspondenceEmail                 = userAnswers.get(CorrespondenceEmailPage)
      )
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

      existing ++ added.flatMap(_.cleanUp)
    }

  private def cancellation(userAnswers: UserAnswers): Option[SubmittedCancellation] =
    userAnswers.get(GroupMemberPage).flatMap { isGroupMember =>
      if (isGroupMember)
        userAnswers.get(CancelRegistrationDatePage).map(SubmittedCancellation.disband)
      else
        for {
          date   <- userAnswers.get(CancelRegistrationDatePage)
          reason <- userAnswers.get(ReasonForCancellationPage)
        } yield SubmittedCancellation.deRegister(date, reason, userAnswers.get(ChangeGroupRegistrationNumberPage))
    }
}
