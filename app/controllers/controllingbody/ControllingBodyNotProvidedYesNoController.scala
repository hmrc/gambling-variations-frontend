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
import forms.controllingbody.ControllingBodyNotProvidedYesNoFormProvider
import models.{Mode, UserAnswers}
import navigation.Navigator
import pages.controllingbody.{ControllingBodyChangesPage, ControllingBodyDetailsPages, ControllingBodyIsRepMemSameAsCbPage, ControllingBodyJourneyPages, ControllingBodyNotProvidedYesNoPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.controllingbody.ControllingBodyNotProvidedYesNoView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Success, Try}

class ControllingBodyNotProvidedYesNoController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireGroupMembers: GroupMembersDataRequiredAction,
  loadedAnswers: LoadedAnswersAction,
  requireData: ControllingBodyDetailsDataRequiredAction,
  formProvider: ControllingBodyNotProvidedYesNoFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: ControllingBodyNotProvidedYesNoView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form: Form[Boolean] = formProvider()

  // The question names the representative member, whose name is loaded by the Group Members section
  private val loadData = authorise andThen getData andThen requireGroupMembers andThen loadedAnswers andThen requireData

  def onPageLoad(mode: Mode): Action[AnyContent] =
    loadData { implicit request =>
      RepresentativeMember
        .name(request.userAnswers)
        .map { businessName =>
          val preparedForm = request.userAnswers.get(ControllingBodyNotProvidedYesNoPage) match {
            case None        => form
            case Some(value) => form.fill(value)
          }
          Ok(view(preparedForm, mode, businessName))
        }
        .getOrElse(Redirect(routes.SystemErrorController.onPageLoad()))
    }

  def onSubmit(mode: Mode): Action[AnyContent] = loadData.async { implicit request =>
    RepresentativeMember
      .name(request.userAnswers)
      .map { businessName =>
        form
          .bindFromRequest()
          .fold(
            formWithErrors => Future.successful(BadRequest(view(formWithErrors, mode, businessName))),
            value =>
              for {
                updatedAnswers <- Future.fromTry(request.userAnswers.set(ControllingBodyNotProvidedYesNoPage, value))
                changedAnswers <- Future.fromTry(updatedAnswers.set(ControllingBodyChangesPage, value))
                finalAnswer    <- Future.fromTry(withoutCurrentControllingBody(changedAnswers, value))
                _              <- sessionRepository.set(finalAnswer)
              } yield Redirect(navigator.nextPage(ControllingBodyNotProvidedYesNoPage, mode, finalAnswer))
          )
      }
      .getOrElse {
        Future.successful(Redirect(routes.SystemErrorController.onPageLoad()))
      }
  }

  // The details of the current controlling body and the state of its journey are removed on both answers. Yes makes
  // the representative member the controlling body. No starts the journey to add a new controlling body, whose screens
  // must not show the details or the screener answers of the current one, and the flag stays false until the new
  // details are complete on the check page.
  private def withoutCurrentControllingBody(answers: UserAnswers, representativeMemberIsControllingBody: Boolean): Try[UserAnswers] = {
    val flagged = if (representativeMemberIsControllingBody) answers.set(ControllingBodyIsRepMemSameAsCbPage, true) else Success(answers)
    (ControllingBodyDetailsPages.all ++ ControllingBodyJourneyPages.all).foldLeft(flagged) { (updatedAnswers, page) =>
      updatedAnswers.flatMap(_.remove(page))
    }
  }
}
