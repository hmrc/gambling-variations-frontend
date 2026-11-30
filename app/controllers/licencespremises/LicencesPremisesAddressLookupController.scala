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
import models.licencespremises.PremisesDetails
import pages.IsleMOrChannelFlagPage
import pages.licencespremises.*
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.AddressLookupService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController

import java.time.LocalDate
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class LicencesPremisesAddressLookupController @Inject() (
  override val messagesApi: MessagesApi,
  addressLookupService: AddressLookupService,
  sessionRepository: SessionRepository,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  appConfig: FrontendAppConfig,
  requireData: LicencesPremisesDataRequiredAction,
  val controllerComponents: MessagesControllerComponents
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def initialise(premisesAddressIndex: Option[Int]): Action[AnyContent] = {
    (authorise andThen getData andThen requireData).async { implicit request =>
      // we save the url to use within the flatmap, so we can gracefully save the premises address list index then yield a redirect
      val addressLookupUrl: Future[String] = addressLookupService
        .initJourney(
          SectionConfig(
            callback =
              appConfig.host + controllers.licencespremises.routes.LicencesPremisesAddressLookupController.callback("").url.stripSuffix("?id="),
            labels   = AddressLookupSectionLabels.premisesAddress,
            booleans = ConfigBooleanValues(ukMode = true, showOrganisation = false, showSearchAgain = true)
          )
        )
      // for Premises Address List we need to know the index of the address we're changing, so we save to User Answers
      // and then retrieve in the callback function
      if (premisesAddressIndex.isDefined && premisesAddressIndex.get >= 0) {
        for {
          // we use .get here since we have already established the index exists above
          answersWithIndex <- Future.fromTry(request.userAnswers.set(PremisesAddressIndexPage, premisesAddressIndex.get))
          _                <- sessionRepository.set(answersWithIndex)
          redirect         <- addressLookupUrl.map(Redirect(_))
        } yield redirect
      } else {
        addressLookupUrl.map(Redirect(_))
      }
    }
  }

  def callback(id: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      val ua = request.userAnswers
      val premisesAddressList: Seq[PremisesDetails] = ua.get(PremisesAddressListPage).getOrElse(Seq.empty)
      for {
        address <- addressLookupService.retrieveAddress(id)
        // :TODO Decide whether PremisesDetails needs to exist as opposed to having Address only
        premisesAddress <- Future.successful(
                             PremisesDetails(ua.id,
                                             Some(address.address1),
                                             address.address2,
                                             address.address3,
                                             address.address4,
                                             address.postcode,
                                             Some(LocalDate.now())
                                            )
                           )
        // update the address list with the individual address
        newAddressList <- appendNewAddress(ua, premisesAddressList, premisesAddress)
        userAnswersWithAddress <- Future.fromTry(
                                    ua.set(PremisesAddressListPage, newAddressList)
                                      .flatMap(_.set(IsleMOrChannelFlagPage, isIomOrCiAddress(address)))
                                      .flatMap(_.set(LicencesPremisesDetailsSubmittedPage, true))
                                      .flatMap(_.set(LicencesPremisesDetailsChangesPage, newAddressList != premisesAddressList))
                                  )
        finalAnswers <- Future.fromTry(userAnswersWithAddress.remove(PremisesAddressIndexPage))
        _            <- sessionRepository.set(finalAnswers)
      } yield Redirect(controllers.licencespremises.routes.PremisesAddressListController.onPageLoad())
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
  private def appendNewAddress(ua: UserAnswers, addressList: Seq[PremisesDetails], address: PremisesDetails): Future[Seq[PremisesDetails]] =
    ua.get(PremisesAddressIndexPage)
      .fold(
        Future.successful(addressList :+ address)
      )(index => Future.successful(addressList.updated(index, address)))
}
