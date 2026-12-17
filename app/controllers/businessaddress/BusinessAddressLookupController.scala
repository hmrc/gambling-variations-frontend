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
import pages.QuestionPage
import play.api.Logging
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.FlagsUtil.checkIfChanged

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
      val addressLookupUrl = addressLookupService
        .initJourney(
          SectionConfig(
            callback = appConfig.host + controllers.businessaddress.routes.BusinessAddressLookupController.callback("").url.stripSuffix("?id="),
            labels   = AddressLookupSectionLabels.businessAddress,
            booleans = ConfigBooleanValues(ukMode = isUkMode, showOrganisation = false, showSearchAgain = true)
          )
        )
      for {
        answers               <- Future.fromTry(request.userAnswers.remove(isChangingToUkPage))
        answersWithUkModeFlag <- Future.fromTry(answers.set(isChangingToUkPage, isUkMode))
        _                     <- sessionRepository.set(answersWithUkModeFlag)
        redirect              <- addressLookupUrl.map(Redirect(_))
      } yield redirect
    }

  def callback(id: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      request.userAnswers
        .get(isChangingToUkPage)
        .fold(
          Future.successful(Redirect(controllers.routes.SystemErrorController.onPageLoad().url))
        )(isUkMode =>
          for {
            address <- addressLookupService.retrieveAddress(id)
            formattedAddress = address.mapToUkAddress
            isChanged = checkIfChanged(
                          formattedAddress,
                          request.userAnswers,
                          countryPage(isUkMode),
                          BusinessAddressChangesPage
                        )
            userAnswersWithAddress <- Future.fromTry(
                                        request.userAnswers
                                          .set(countryPage(isUkMode), formattedAddress)
                                          .flatMap(_.remove(countryPageToRemove(isUkMode)))
                                          .flatMap(_.set(BusinessAddressIsleMOrChannelFlagPage, isIomOrCiAddress(formattedAddress)))
                                          .flatMap(_.set(BusinessAddressSubmittedPage, true))
                                          .flatMap(_.set(BusinessAddressChangesPage, isChanged))
                                          .flatMap(_.remove(isChangingToUkPage))
                                      )
            _ <- sessionRepository.set(userAnswersWithAddress)
          } yield Redirect(controllers.businessaddress.routes.CheckBusinessAddressController.onPageLoad())
        )
    }

  private def isIomOrCiAddress(address: Address): Boolean =
    address.postcode.exists { postcode =>
      val normalised = postcode.trim.toUpperCase

      normalised.startsWith("IM") ||
      normalised.startsWith("JE") ||
      normalised.startsWith("GY")
    }

  private def countryPage(isUk: Boolean): QuestionPage[Address] = {
    if (isUk) {
      BusinessAddressUkPage
    } else {
      BusinessAddressNonUkPage
    }
  }

  private def countryPageToRemove(isUk: Boolean): QuestionPage[Address] = {
    if (isUk) {
      BusinessAddressNonUkPage
    } else {
      BusinessAddressUkPage
    }
  }
}
