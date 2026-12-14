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

import controllers.actions.*
import models.{Address, AddressWithOrganisation, UserAnswers}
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

class CheckPremisesAddressFormatController @Inject() (
  override val messagesApi: MessagesApi,
  addressLookupService: AddressLookupService,
  sessionRepository: SessionRepository,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: LicencesPremisesDataRequiredAction,
  view: CheckAddressFormatView,
  val controllerComponents: MessagesControllerComponents
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(id: String, premisesAddressIndex: Option[Int]): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      request.userAnswers
        .get(PremisesAddressIndexPage)
        .fold(
          Future.successful(Redirect(controllers.routes.SystemErrorController.onPageLoad()))
        )(index =>
          for {
            addressLookupUrlWithIndex <-
              Future.successful(controllers.licencespremises.routes.PremisesAddressLookupController.initialise(Some(index)).url)
            address <- addressLookupService.retrieveAddress(id)
          } yield Ok(view(id, address, addressLookupUrlWithIndex))
        )
    }

  def callback(id: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      val ua = request.userAnswers
      val premisesAddressList: Seq[Address] = ua.get(PremisesPage).map(premisesDetails => premisesDetails.premises).getOrElse(Seq.empty)
      addressLookupService.retrieveAddress(id) match
        case addressWithOrganisation: AddressWithOrganisation =>
          val address =
            // we need to check if the second line is empty or not, and can move the details down accordingly
            if (addressWithOrganisation.isMandatoryEmpty) {
              addressWithOrganisation.mapOrganisationToSecondLineUk
            } else {
              addressWithOrganisation.mapToUkAddress
            }
        case address: Address =>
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
          } yield Redirect(controllers.licencespremises.routes.PremisesAddressListController.onPageLoad().url)

        case address: Address =>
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
          } yield Redirect(controllers.licencespremises.routes.PremisesAddressListController.onPageLoad().url)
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
