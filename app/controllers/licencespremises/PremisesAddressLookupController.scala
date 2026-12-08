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

package controllers.licencespremises

import config.FrontendAppConfig
import controllers.actions.*
import models.{Address, UserAnswers}
import models.addresslookup.{ConfigBooleanValues, SectionConfig}
import models.addresslookup.labels.AddressLookupSectionLabels
import models.licencespremises.Premises
import pages.licencespremises.*
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.AddressLookupService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.FlagsUtil.checkIfChanged
import views.html.CheckAddressFormatView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class PremisesAddressLookupController @Inject() (
  override val messagesApi: MessagesApi,
  addressLookupService: AddressLookupService,
  sessionRepository: SessionRepository,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  appConfig: FrontendAppConfig,
  requireData: LicencesPremisesDataRequiredAction,
  view: CheckAddressFormatView,
  val controllerComponents: MessagesControllerComponents
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  private val callbackUrl = appConfig.host + controllers.licencespremises.routes.PremisesAddressLookupController.callback("").url.stripSuffix("?id=")
  private val continueUrl = controllers.licencespremises.routes.PremisesAddressListController.onPageLoad().url

  def initialise(premisesAddressIndex: Option[Int]): Action[AnyContent] = {
    (authorise andThen getData andThen requireData).async { implicit request =>
      // we save the url to use within the flatmap, so we can gracefully save the premises address list index then yield a redirect
      val addressLookupUrl: Future[String] = addressLookupService
        .initJourney(
          SectionConfig(
            callback = callbackUrl,
            labels   = AddressLookupSectionLabels.premisesAddress,
            booleans = ConfigBooleanValues(ukMode = true, showOrganisation = false, showSearchAgain = true)
          )
        )
      // for Premises Address List we need to know the index of the address we're changing, so we save to User Answers
      // and then retrieve in the callback function
      if (premisesAddressIndex.isDefined && premisesAddressIndex.get >= 0) {
        for {
          // we use .get here since we have already established the index exists above
          // we remove any previous index from the session in case users attempt to initialise without following this journey
          answers             <- Future.fromTry(request.userAnswers.remove(PremisesAddressIndexPage))
          answersWithNewIndex <- Future.fromTry(answers.set(PremisesAddressIndexPage, premisesAddressIndex.get))
          _                   <- sessionRepository.set(answersWithNewIndex)
          redirect            <- addressLookupUrl.map(Redirect(_))
        } yield redirect
      } else {
        addressLookupUrl.map(Redirect(_))
      }
    }
  }

  def callback(id: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      val ua = request.userAnswers
      val premisesAddressList: Seq[Address] = ua.get(PremisesPage).map(premisesDetails => premisesDetails.premises).getOrElse(Seq.empty)
      val index = ua.get(PremisesAddressIndexPage)
      addressLookupService
        .retrieveAddress(id)
        .flatMap(address =>
          if (isAddressSuspectedFormatted(address)) {
            Future.successful(
              Ok(view(address, controllers.licencespremises.routes.PremisesAddressLookupController.initialise(index).url, continueUrl))
            )
          } else {
            for {
              // update the address list with the individual address
              newAddressList <- appendNewAddress(ua, premisesAddressList, address)
              isChanged      <- Future.successful(checkIfChanged(Premises(newAddressList), ua, PremisesPage, LicencesPremisesDetailsChangesPage))
              userAnswersWithAddress <- Future.fromTry(
                                          ua.set(PremisesPage, Premises(newAddressList))
                                            .flatMap(_.set(PremisesAddressIsleMOrChannelFlagPage, isIomOrCiAddress(address)))
                                            .flatMap(_.set(LicencesPremisesDetailsSubmittedPage, true))
                                            .flatMap(_.set(LicencesPremisesDetailsChangesPage, isChanged))
                                        )
              finalAnswers <- Future.fromTry(userAnswersWithAddress.remove(PremisesAddressIndexPage))
              _            <- sessionRepository.set(finalAnswers)
            } yield Redirect(continueUrl)
          }
        )
        .recover { case _ =>
          logger.error("Failed to retrieve the address from the service using the provided id")
          Redirect(controllers.routes.SystemErrorController.onPageLoad())
        }
    }

    def redirectToCheckFormatView(id: String, premisesAddressIndex: Option[Int]): Action[AnyContent] =
      (authorise andThen getData andThen requireData).async { implicit request =>
        addressLookupService.retrieveAddress(id) match {
          case Some(address) => Ok(view(address, controllers.licencespremises.routes.PremisesAddressLookupController.initialise(premisesAddressIndex).url, continueUrl)))
          case _ => Redirect(controllers.routes.SystemErrorController.onPageLoad().url)
        }
      }
}

private def isIomOrCiAddress(address: Address): Boolean =
  address.postcode.exists { postcode =>
    val normalised = postcode.trim.toUpperCase

    normalised.startsWith("IM") ||
    normalised.startsWith("JE") ||
    normalised.startsWith("GY")
  }

/** If there's no index, it means that the address has been added in the add flow, and therefore can be appended rather than replace its predecessor
  */
private def appendNewAddress(ua: UserAnswers, addressList: Seq[Address], address: Address): Future[Seq[Address]] =
  ua.get(PremisesAddressIndexPage)
    .fold(
      Future.successful(addressList :+ address)
    )(index => Future.successful(addressList.updated(index, address)))

private def isAddressSuspectedFormatted(address: Address): Boolean = {
  val anyLineIsMaxLength: Boolean = address.address1.length == 27 ||
    address.address2.get.length == 27 ||
    address.address3.get.length == 27 ||
    address.address4.get.length == 18

  val anyLineIsMissing: Boolean = address.address2.isEmpty ||
    address.address3.isEmpty ||
    address.address4.isEmpty ||
    address.postcode.isEmpty

  anyLineIsMaxLength || anyLineIsMissing
}
