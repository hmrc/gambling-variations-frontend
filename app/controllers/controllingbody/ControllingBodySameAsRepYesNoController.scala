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

package controllers.controllingbody

import controllers.actions.*
import controllers.routes
import forms.controllingbody.ControllingBodySameAsRepYesNoFormProvider
import models.Mode
import navigation.Navigator
import pages.controllingbody.{ControllingBodyIsRepMemSameAsCbPage, ControllingBodySameAsRepYesNoPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.controllingbody.ControllingBodySameAsRepYesNoView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ControllingBodySameAsRepYesNoController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireBusinessName: BusinessNameDataRequiredAction,
  loadedAnswers: LoadedAnswersAction,
  requireData: ControllingBodyDetailsDataRequiredAction,
  formProvider: ControllingBodySameAsRepYesNoFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: ControllingBodySameAsRepYesNoView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form: Form[Boolean] = formProvider()

  // The representative member's name is loaded by the Business Name section
  private val loadData = authorise andThen getData andThen requireBusinessName andThen loadedAnswers andThen requireData

  def onPageLoad(mode: Mode): Action[AnyContent] =
    loadData { implicit request =>
      // The page is only for a representative member that is the controlling body, also when this url is opened directly
      (request.userAnswers.get(ControllingBodyIsRepMemSameAsCbPage), RepresentativeMember.name(request.userAnswers)) match {
        case (Some(true), Some(name)) =>
          val preparedForm = request.userAnswers.get(ControllingBodySameAsRepYesNoPage) match {
            case None        => form
            case Some(value) => form.fill(value)
          }
          Ok(view(preparedForm, mode, name))
        case (Some(false), _) => Redirect(controllers.controllingbody.routes.ControllingBodyChangeScreenerController.onPageLoad().url)
        case _                => Redirect(routes.SystemErrorController.onPageLoad().url)
      }
    }

  def onSubmit(mode: Mode): Action[AnyContent] = loadData.async { implicit request =>
    RepresentativeMember
      .name(request.userAnswers)
      .map { name =>
        form
          .bindFromRequest()
          .fold(
            formWithErrors => Future.successful(BadRequest(view(formWithErrors, mode, name))),
            value =>
              for {
                updatedAnswers <- Future.fromTry(request.userAnswers.set(ControllingBodySameAsRepYesNoPage, value))
                _              <- sessionRepository.set(updatedAnswers)
              } yield Redirect(navigator.nextPage(ControllingBodySameAsRepYesNoPage, mode, updatedAnswers))
          )
      }
      .getOrElse {
        Future.successful(Redirect(routes.SystemErrorController.onPageLoad()))
      }
  }
}
