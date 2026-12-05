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
import forms.controllingbody.RemoveControllingBodyNINumberFormProvider
import models.BusinessType.Soleproprietor
import models.{Mode, UserAnswers}
import navigation.Navigator
import pages.controllingbody.{ControllingBodyBusinessTypePage, ControllingBodyChangesPage, ControllingBodyNinoPage, ControllingBodySubmittedPage, RemoveControllingBodyNINumberPage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.controllingbody.RemoveControllingBodyNINumberView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.Try

class RemoveControllingBodyNINumberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  formProvider: RemoveControllingBodyNINumberFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: RemoveControllingBodyNINumberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  private val checkCanChange = LockablePageFilter(ControllingBodyNinoPage)

  val form = formProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData andThen checkCanChange) { implicit request =>

    val preparedForm = request.userAnswers.get(RemoveControllingBodyNINumberPage) match {
      case None        => form
      case Some(value) => form.fill(value)
    }
    val ua = request.userAnswers

    ua.get(ControllingBodyNinoPage)
      .fold(Redirect(controllers.routes.SystemErrorController.onPageLoad()))(nino =>
        ua.get(ControllingBodyBusinessTypePage) match {
          case Some(Soleproprietor) => Ok(view(preparedForm, nino))
          case _                    => Redirect(controllers.routes.SystemErrorController.onPageLoad())
        }
      )
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData andThen checkCanChange).async { implicit request =>
    request.userAnswers
      .get(ControllingBodyNinoPage)
      .fold(Future.successful(Redirect(controllers.routes.SystemErrorController.onPageLoad().url)))(nino =>
        form
          .bindFromRequest()
          .fold(
            formWithErrors => Future.successful(BadRequest(view(formWithErrors, nino))),
            remove =>
              for {
                updatedAnswers <- Future.fromTry(updateUserAnswers(request.userAnswers, remove))
                _              <- sessionRepository.set(updatedAnswers)
              } yield Redirect(navigator.nextPage(RemoveControllingBodyNINumberPage, mode, updatedAnswers))
          )
      )
  }

  private def updateUserAnswers(userAnswers: UserAnswers, remove: Boolean): Try[UserAnswers] = {
    val isChanged = remove || userAnswers.get(ControllingBodyChangesPage).contains(true)

    for {
      updatedAnswers <- userAnswers.set(RemoveControllingBodyNINumberPage, remove)
      updatedAnswers <- if (remove) updatedAnswers.remove(ControllingBodyNinoPage) else Try(updatedAnswers)
      updatedAnswers <- updatedAnswers.set(ControllingBodySubmittedPage, true)
      updatedAnswers <- updatedAnswers.set(ControllingBodyChangesPage, isChanged)
    } yield updatedAnswers
  }
}
