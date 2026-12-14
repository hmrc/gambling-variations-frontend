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

package controllers.correspondencedetails

import config.FrontendAppConfig
import controllers.actions.*
import models.Address
import models.addresslookup.{ConfigBooleanValues, SectionConfig}
import models.addresslookup.labels.AddressLookupSectionLabels
import pages.correspondencedetails.{CorrespondenceAddressIsleMOrChannelFlagPage, CorrespondenceAddressNonUkPage, CorrespondenceAddressUkPage, CorrespondenceDetailsChangesPage, CorrespondenceDetailsSubmittedPage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.AddressLookupService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.FlagsUtil.checkIfChanged

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class CorrespondenceAddressLookupController @Inject() (
  override val messagesApi: MessagesApi,
  addressLookupService: AddressLookupService,
  sessionRepository: SessionRepository,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: CorrespondenceDetailsDataRequiredAction,
  appConfig: FrontendAppConfig,
  val controllerComponents: MessagesControllerComponents
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def initialise(): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      addressLookupService
        .initJourney(
          SectionConfig(
            callback =
              appConfig.host + controllers.correspondencedetails.routes.CorrespondenceAddressLookupController.callback("").url.stripSuffix("?id="),
            labels   = AddressLookupSectionLabels.correspondenceAddress,
            booleans = ConfigBooleanValues(ukMode = true, showOrganisation = false, showSearchAgain = true)
          )
        )
        .map(Redirect(_))
    }

  def callback(id: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      addressLookupService
        .retrieveAddress(id)
        .flatMap(address =>
          for {
            formattedAddress <- Future.successful(address.mapToUkAddress)
            isChanged = checkIfChanged(
                          formattedAddress,
                          request.userAnswers,
                          CorrespondenceAddressUkPage,
                          CorrespondenceDetailsChangesPage
                        )
            userAnswersWithAddress <- Future.fromTry(
                                        request.userAnswers
                                          .set(CorrespondenceAddressUkPage, formattedAddress)
                                          .flatMap(_.remove(CorrespondenceAddressNonUkPage))
                                          .flatMap(_.set(CorrespondenceAddressIsleMOrChannelFlagPage, isIomOrCiAddress(formattedAddress)))
                                          .flatMap(_.set(CorrespondenceDetailsSubmittedPage, true))
                                          .flatMap(_.set(CorrespondenceDetailsChangesPage, isChanged))
                                      )
            _ <- sessionRepository.set(userAnswersWithAddress)
          } yield Redirect(controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad())
        )
    }

  private def isIomOrCiAddress(address: Address): Boolean =
    address.postcode.exists { postcode =>
      val normalised = postcode.trim.toUpperCase

      normalised.startsWith("IM") ||
      normalised.startsWith("JE") ||
      normalised.startsWith("GY")
    }
}
