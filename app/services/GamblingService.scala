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
import models.submissions.{SubmitVariationsRequest, SubmitVariationsResponse, SubmittedBusinessAddress, SubmittedBusinessName, SubmittedCancellation, SubmittedContactDetails, SubmittedTradingName}
import pages.{BusinessTypePage, GroupMemberPage}
import pages.businessaddress.BusinessAddressSection
import pages.businessname.{BusinessNamePage, SoleProprietorPage, TradingNamePage}
import pages.cancellation.{CancelRegistrationDatePage, ChangeGroupRegistrationNumberPage, ReasonForCancellationPage}
import pages.contactdetails.BusinessContactDetailsSection
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class GamblingService @Inject() (
  connector: GamblingConnector
)(using ExecutionContext) {

  // Posts sections the user changed. When nothing's changed, no need for a backend call.
  def submitVariations(mgdRegNumber: String, userAnswers: UserAnswers)(using HeaderCarrier): Future[Option[SubmitVariationsResponse]] = {
    val request = SubmitVariationsRequest(
      businessName    = businessName(userAnswers),
      tradingName     = tradingName(userAnswers),
      businessAddress = businessAddress(userAnswers),
      contactDetails  = contactDetails(userAnswers)
    )
    submit(mgdRegNumber, request)
  }

  // Posted separately to Variations
  def submitCancellation(mgdRegNumber: String,
                         userAnswers: UserAnswers
                        )(using HeaderCarrier): Future[Option[SubmitVariationsResponse]] = // TODO: OptionT ?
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
