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

import controllers.actions.*
import forms.partnerdetails.RemoveAdditionalInfoForPartnerAddressYesNoFormProvider
import models.Mode
import navigation.Navigator
import pages.partnerdetails.{PartnerDetailsAdditionalAddressInfoPage, PartnerDetailsChangedPage, PartnerDetailsRemoveAdditionalInfoForPartnerAddressYesNoPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.partnerdetails.PartnerDetailsRemoveAdditionalInfoForPartnerAddressYesNoView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class PartnerDetailsRemoveAdditionalInfoForPartnerAddressYesNoController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  changeTracker: PartnerChangeTracker,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: PartnerDetailsDataRequiredAction,
  formProvider: RemoveAdditionalInfoForPartnerAddressYesNoFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: PartnerDetailsRemoveAdditionalInfoForPartnerAddressYesNoView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form: Form[Boolean] = formProvider()

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      val newIndex = PartnerUtils.parseIndex(index, mode)

      request.userAnswers.get(PartnerDetailsAdditionalAddressInfoPage(newIndex)) match {
        case Some(additionalInformation) =>
          val preparedForm =
            request.userAnswers.get(PartnerDetailsRemoveAdditionalInfoForPartnerAddressYesNoPage(newIndex)).fold(form)(form.fill)

          newIndex match {
            case businessNumber: String =>
              changeTracker
                .markClicked(request.userAnswers, businessNumber)
                .map(_ => Ok(view(preparedForm, index, mode, additionalInformation)))
            case _: Int =>
              Future.successful(Ok(view(preparedForm, index, mode, additionalInformation)))
          }

        case None =>
          Future.successful(Redirect(controllers.routes.SystemErrorController.onPageLoad()))
      }
    }

  // TODO maybe not cause its a flag page?
  def onSubmit(index: String, mode: Mode): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      val newIndex = PartnerUtils.parseIndex(index, mode)

      request.userAnswers.get(PartnerDetailsAdditionalAddressInfoPage(newIndex)) match {
        case Some(additionalInformation) =>
          form
            .bindFromRequest()
            .fold(
              formWithErrors =>
                Future.successful(
                  BadRequest(
                    view(formWithErrors, index, mode, additionalInformation)
                  )
                ),
              value =>
                for {
                  updatedAnswers <- Future.fromTry(
                                      request.userAnswers.set(
                                        PartnerDetailsRemoveAdditionalInfoForPartnerAddressYesNoPage(newIndex),
                                        value
                                      )
                                    )
                  _ <- sessionRepository.set(updatedAnswers)
                } yield Redirect(
                  navigator.nextPage(
                    PartnerDetailsRemoveAdditionalInfoForPartnerAddressYesNoPage(newIndex),
                    mode,
                    updatedAnswers
                  )
                )
            )

        case None =>
          Future.successful(
            Redirect(controllers.routes.SystemErrorController.onPageLoad())
          )
      }
    }
}
