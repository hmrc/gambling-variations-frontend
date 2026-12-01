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

package controllers

import controllers.Execution.trampoline
import controllers.actions.*
import forms.DeclarationSubmittedFormProvider
import models.NormalMode
import navigation.Navigator
import pages.{DeclarationPage, GroupMemberPage}
import play.api.Logging
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.GamblingService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.DeclarationView

import javax.inject.Inject
import scala.concurrent.Future
import scala.util.control.NonFatal

class DeclareAndSubmitController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: BusinessDetailsDataRequiredAction,
  formProvider: DeclarationSubmittedFormProvider,
  gamblingService: GamblingService,
  val controllerComponents: MessagesControllerComponents,
  view: DeclarationView
) extends FrontendBaseController
    with I18nSupport
    with Logging {

  val form: Form[Boolean] = formProvider()

  def onPageLoad: Action[AnyContent] = (authorise andThen getData andThen requireData) { implicit request =>
    request.userAnswers
      .get(GroupMemberPage)
      .fold(Redirect(routes.SystemErrorController.onPageLoad()))(isGroupMember => Ok(view(form, isGroupMember)))
  }

  def onSubmit: Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      gamblingService
        .submitVariations(request.mgdRegNum, request.userAnswers)
        .flatMap {
          case None =>
            logger.warn(s"Variations not submitted for ${request.mgdRegNum}: no section has changed")
            Future.successful(Redirect(routes.ChangeRegistrationDetailsController.onPageLoad()))
          case Some(response) =>
            val submittedAnswers = request.userAnswers.submitted(response)
            sessionRepository
              .set(submittedAnswers)
              .map(_ => Redirect(navigator.nextPage(DeclarationPage, NormalMode, submittedAnswers)))
        }
        .recover { case NonFatal(e) =>
          logger.error(s"Failed to submit variations for mgdRegNum ${request.mgdRegNum}", e)
          Redirect(routes.SystemErrorController.onPageLoad())
        }
    }
}
