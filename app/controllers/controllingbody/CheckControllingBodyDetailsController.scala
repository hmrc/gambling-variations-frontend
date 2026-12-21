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

import controllers.actions.{AuthorisedAction, ControllingBodyDetailsDataRequiredAction, DataRetrievalAction}
import pages.controllingbody.{ControllingBodyChangeFlowPage, ControllingBodyCheckDetailsShownPage, ControllingBodyIsRepMemSameAsCbPage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.controllingbody.CheckControllingBodyDetailsViewModel
import views.html.controllingbody.CheckControllingBodyDetailsView
import repositories.SessionRepository

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

/** CB-CYA: check your controlling body details. */
class CheckControllingBodyDetailsController @Inject() (
  override val messagesApi: MessagesApi,
  val controllerComponents: MessagesControllerComponents,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: ControllingBodyDetailsDataRequiredAction,
  sessionRepository: SessionRepository,
  view: CheckControllingBodyDetailsView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  // Records the first time the page is shown, so that the navigation can tell a page opened from here from one reached on the way to here
  def onPageLoad: Action[AnyContent] = (authorise andThen getData andThen requireData).async { implicit request =>
    val page = Ok(view(CheckControllingBodyDetailsViewModel.from(request.userAnswers)))

    if (request.userAnswers.get(ControllingBodyCheckDetailsShownPage).contains(true)) {
      Future.successful(page)
    } else {
      for {
        updatedAnswers <- Future.fromTry(request.userAnswers.set(ControllingBodyCheckDetailsShownPage, true))
        _              <- sessionRepository.set(updatedAnswers)
      } yield page
    }
  }

  def onSubmit: Action[AnyContent] = (authorise andThen getData andThen requireData).async { implicit request =>
    val viewModel = CheckControllingBodyDetailsViewModel.from(request.userAnswers)

    if (viewModel.isMissingMandatoryDetails) {
      Future.successful(Redirect(viewModel.continueUrl))
    } else {
      for {
        updatedAnswers <- Future.fromTry(request.userAnswers.set(ControllingBodyChangeFlowPage, true))
        // A controlling body of its own is only recorded once its details are complete, so that a journey left halfway
        // does not leave the representative member without a controlling body
        updatedAnswers <- Future.fromTry(updatedAnswers.set(ControllingBodyIsRepMemSameAsCbPage, false))
        _              <- sessionRepository.set(updatedAnswers)
      } yield Redirect(viewModel.continueUrl)
    }
  }
}
