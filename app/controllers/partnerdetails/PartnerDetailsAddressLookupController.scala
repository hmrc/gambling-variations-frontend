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

package controllers.partnerdetails

import config.FrontendAppConfig
import controllers.actions.*
import models.addresslookup.labels.AddressLookupSectionLabels
import models.addresslookup.{ConfigBooleanValues, SectionConfig}
import models.{Address, NormalMode}
import pages.partnerdetails.PartnerDetailsAddressSectionPage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.AddressLookupService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.partnerdetails.{ExistingPartner, NewPartner, Partner}

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class PartnerDetailsAddressLookupController @Inject() (
  override val messagesApi: MessagesApi,
  addressLookupService: AddressLookupService,
  sessionRepository: SessionRepository,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: PartnerDetailsDataRequiredAction,
  appConfig: FrontendAppConfig,
  val controllerComponents: MessagesControllerComponents
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def initialise(index: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      val callbackUrl = appConfig.host +
        controllers.partnerdetails.routes.PartnerDetailsAddressLookupController
          .callback(index, "")
          .url
          .stripSuffix("&id=")

      addressLookupService
        .initJourney(
          SectionConfig(
            callback = callbackUrl,
            labels   = AddressLookupSectionLabels.partnerDetailsAddress,
            booleans = ConfigBooleanValues(ukMode = true, showOrganisation = false, showSearchAgain = true)
          )
        )
        .map(Redirect(_))
    }

  def callback(index: String, id: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      for {
        address <- addressLookupService.retrieveAddress(id)
        answers <- Future.fromTry(request.userAnswers.set(PartnerDetailsAddressSectionPage(0), address.mapToUkAddress))
        _       <- sessionRepository.set(answers)
      } yield Partner.indexParser(index, answers) match {
        case Right(NewPartner(newIndex, _)) =>
          Redirect(
            controllers.partnerdetails.routes.PartnerDetailsAdditionalAddressInfoController
              .onPageLoad(newIndex.toString, NormalMode)
          )

        case Right(ExistingPartner(businessPartnerNumber)) =>
          Redirect(
            controllers.partnerdetails.routes.PartnerDetailsCheckYourAnswersController
              .onPageLoad(businessPartnerNumber.toString)
          )

        case Left(_) =>
          Redirect(controllers.routes.SystemErrorController.onPageLoad())
      }
    }
}
