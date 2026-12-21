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

package controllers.businessaddress

import config.FrontendAppConfig
import controllers.actions.*
import models.Address
import models.addresslookup.{ConfigBooleanValues, SectionConfig}
import models.addresslookup.labels.AddressLookupSectionLabels
import pages.businessaddress.*
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.AddressLookupService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.FlagsUtil.checkIfChanged
import controllers.AddressLookupHelper.*
import controllers.AddressLookupHelper.UkOrInternationalHelper.*
import play.api.Logging

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class BusinessAddressLookupController @Inject() (
  override val messagesApi: MessagesApi,
  addressLookupService: AddressLookupService,
  sessionRepository: SessionRepository,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: BusinessAddressDataRequiredAction,
  appConfig: FrontendAppConfig,
  val controllerComponents: MessagesControllerComponents
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with Logging
    with I18nSupport {

  def initialise(isUkMode: Boolean): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      def addressLookupUrl: Future[String] = addressLookupService.initJourney(
        SectionConfig(
          callback = appConfig.host + controllers.businessaddress.routes.BusinessAddressLookupController.callback("").url.stripSuffix("?id="),
          labels   = AddressLookupSectionLabels.businessAddress,
          booleans = ConfigBooleanValues(ukMode = isUkMode, showOrganisation = false, showSearchAgain = true)
        )
      )
      for {
        // we remove the journey flag to ensure user doesn't navigate out and back, accidentally flagging incorrectly
        userAnswersWithoutUkModeFlag <- Future.fromTry(request.userAnswers.remove(isUkJourneyAddressLookupPage))
        userAnswersWithUkModeFlag    <- Future.fromTry(userAnswersWithoutUkModeFlag.set(isUkJourneyAddressLookupPage, isUkMode))
        url                          <- addressLookupUrl
        _                            <- sessionRepository.set(userAnswersWithUkModeFlag)
      } yield Redirect(url)
    }

  def callback(id: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      request.userAnswers
        .get(isUkJourneyAddressLookupPage)
        .fold {
          logger.error("[ERROR][ADDRESS LOOKUP] Cannot determine whether in Uk or Non-UK user journey")
          logger.error("[ERROR][ADDRESS LOOKUP] Please check initialise process to ensure Uk or Non-Uk mode is saved")
          Future.successful(Redirect(controllers.routes.SystemErrorController.onPageLoad().url))
        } { isUkMode =>
          addressLookupService.retrieveAddress(id).flatMap { address =>
            val formattedAddress = address.mapToUkAddress
            val countryPage = getUkOrNonUkPage(isUk = isUkMode, ukPage = BusinessAddressUkPage, nonUkPage = BusinessAddressNonUkPage)
            val countryPageToRemove = getCountryPageToRemove(isUk = isUkMode, ukPage = BusinessAddressUkPage, nonUkPage = BusinessAddressNonUkPage)
            val isChanged = checkIfChanged(
              formattedAddress,
              request.userAnswers,
              countryPage,
              BusinessAddressChangesPage
            )
            for {
              userAnswersWithAddress <- Future.fromTry(
                                          request.userAnswers
                                            .set(countryPage, formattedAddress)
                                            .flatMap(_.remove(countryPageToRemove))
                                            .flatMap(_.set(BusinessAddressIsleMOrChannelFlagPage, isIomOrCiAddress(formattedAddress)))
                                            .flatMap(_.set(BusinessAddressSubmittedPage, true))
                                            .flatMap(_.set(BusinessAddressChangesPage, isChanged))
                                            .flatMap(_.remove(isUkJourneyAddressLookupPage))
                                        )
              _ <- sessionRepository.set(userAnswersWithAddress)
            } yield Redirect(controllers.businessaddress.routes.CheckBusinessAddressController.onPageLoad())
          }
        }
    }
}
