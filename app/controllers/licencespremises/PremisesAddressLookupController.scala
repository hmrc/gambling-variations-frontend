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
  val controllerComponents: MessagesControllerComponents
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def initialise(premisesAddressIndex: Option[Int]): Action[AnyContent] = {
    (authorise andThen getData andThen requireData).async { implicit request =>
      // we save the url to use within the flatmap, so we can gracefully save the premises address list index then yield a redirect
      val addressLookupUrl: Future[String] = addressLookupService
        .initJourney(
          SectionConfig(
            callback = appConfig.host + controllers.licencespremises.routes.PremisesAddressLookupController.callback("").url.stripSuffix("?id="),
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
        val ua: UserAnswers = request.userAnswers
        val list: Option[Premises] = ua.get(PremisesPage)
        val index: Int = list match {
          case Some(list) => list.premises.length
          case None       => 0
        }
        for {
          answers  <- Future.fromTry(ua.set(PremisesAddressIndexPage, index))
          _        <- sessionRepository.set(answers)
          redirect <- addressLookupUrl.map(Redirect(_))
        } yield redirect
      }
    }
  }

  def callback(id: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      val ua = request.userAnswers
      val premisesAddressList: Seq[Address] = ua.get(PremisesPage).map(premisesDetails => premisesDetails.premises).getOrElse(Seq.empty)

      addressLookupService
        .retrieveAddress(id)
        .flatMap(rawAddress =>
          /** we check if the raw address has an organisation, and, if so, we redirect to the format page to warn the user the organisation has been
            * formatted out
            */
          if (rawAddress.organisation.nonEmpty) {
            Future.successful(
              Redirect(controllers.licencespremises.routes.CheckPremisesAddressFormatController.onPageLoad(id).url.stripSuffix("?id="))
            )
          } else {
            for {
              // first we format to the address class with the method mapToUkAddress
              formattedAddress <- Future.successful(rawAddress.mapToUkAddress)
              // then update the address list with the individual address
              newAddressList <- appendNewAddress(ua, premisesAddressList, formattedAddress)
              // then the standard address checks
              isChanged <- Future.successful(checkIfChanged(Premises(newAddressList), ua, PremisesPage, LicencesPremisesDetailsChangesPage))
              // then we add the address to session and set the associated flags
              userAnswersWithAddress <- Future.fromTry(
                                          ua.set(PremisesPage, Premises(newAddressList))
                                            .flatMap(_.set(PremisesAddressIsleMOrChannelFlagPage, isIomOrCiAddress(formattedAddress)))
                                            .flatMap(_.set(LicencesPremisesDetailsSubmittedPage, true))
                                            .flatMap(_.set(LicencesPremisesDetailsChangesPage, isChanged))
                                        )
              finalAnswers <- Future.fromTry(userAnswersWithAddress.remove(PremisesAddressIndexPage))
              _            <- sessionRepository.set(finalAnswers)
            } yield Redirect(controllers.licencespremises.routes.PremisesAddressListController.onPageLoad().url)
          }
        )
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

}
