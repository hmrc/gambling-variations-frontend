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
import forms.controllingbody.ControllingBodyAddNINumberYesNoFormProvider
import models.BusinessType.Soleproprietor
import models.Mode
import navigation.Navigator
import pages.controllingbody.{ControllingBodyAddNINumberYesNoPage, ControllingBodyBusinessTypePage, ControllingBodyNinoPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.controllingbody.ControllingBodyAddNINumberYesNoView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ControllingBodyAddNINumberYesNoController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: ControllingBodyDetailsDataRequiredAction,
  formProvider: ControllingBodyAddNINumberYesNoFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: ControllingBodyAddNINumberYesNoView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  private val checkCanChange = LockablePageFilter(ControllingBodyNinoPage)

  private val form: Form[Boolean] = formProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData andThen checkCanChange) { implicit request =>

    request.userAnswers.get(ControllingBodyBusinessTypePage) match {
      case Some(Soleproprietor) =>
        val preparedForm = request.userAnswers.get(ControllingBodyAddNINumberYesNoPage).fold(form)(form.fill)

        Ok(view(preparedForm))
      case _ => Redirect(controllers.routes.SystemErrorController.onPageLoad())
    }
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData andThen checkCanChange).async { implicit request =>

    form
      .bindFromRequest()
      .fold(
        formWithErrors => Future.successful(BadRequest(view(formWithErrors))),
        value =>
          for {
            updatedAnswers <- Future.fromTry(request.userAnswers.set(ControllingBodyAddNINumberYesNoPage, value))
            saved          <- sessionRepository.set(updatedAnswers)
          } yield {
            saved match {
              case true =>
                Redirect(
                  navigator.nextPage(ControllingBodyAddNINumberYesNoPage,
                                     mode,
                                     updatedAnswers,
                                     isPageChanged = !request.userAnswers.get(ControllingBodyAddNINumberYesNoPage).contains(value)
                                    )
                )
              case false => Redirect(controllers.routes.SystemErrorController.onPageLoad())
            }
          }
      )
  }
}
