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

import controllers.actions.*
import forms.licencespremises.RemovePremisesDetailsYesNoFormProvider
import models.{LicensePremisesJourney, Mode}
import models.licencespremises.LicencesPremisesAnswers.*
import navigation.Navigator
import models.licencespremises.LicencesAndPremisesRadioOptions.{ByPost, Online}
import pages.licencespremises.{LicencesPremisesPage, PremisesPage, RemovePremisesDetailsYesNoPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.licencespremises.RemovePremisesDetailsYesNoView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class RemovePremisesDetailsYesNoController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: LicencesPremisesDataRequiredAction,
  formProvider: RemovePremisesDetailsYesNoFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: RemovePremisesDetailsYesNoView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form: Form[Boolean] = formProvider(LicensePremisesJourney)

  def onPageLoad(mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData) { implicit request =>
    val preparedForm = request.userAnswers.get(RemovePremisesDetailsYesNoPage) match {
      case None        => form
      case Some(value) => form.fill(value)
    }

    Ok(view(preparedForm, LicensePremisesJourney, routes.RemovePremisesDetailsYesNoController.onSubmit()))
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData).async { implicit request =>

    form
      .bindFromRequest()
      .fold(
        formWithErrors =>
          Future.successful(BadRequest(view(formWithErrors, LicensePremisesJourney, routes.RemovePremisesDetailsYesNoController.onSubmit()))),
        value =>
          // Confirming switches the method to by post and removes the premises, declining keeps the premises and the online method
          for {
            updatedAnswers <- if (value) {
                                Future.fromTry(request.userAnswers.remove(PremisesPage).flatMap(_.set(LicencesPremisesPage, ByPost)))
                              } else {
                                Future.fromTry(request.userAnswers.set(LicencesPremisesPage, Online))
                              }
            updatedAnswers <- Future.fromTry(updatedAnswers.set(RemovePremisesDetailsYesNoPage, value))
            updatedAnswers <- Future.fromTry(updatedAnswers.withLicencesPremisesFlags(isChanged = value))
            _              <- sessionRepository.set(updatedAnswers)
          } yield Redirect(navigator.nextPage(RemovePremisesDetailsYesNoPage, mode, updatedAnswers))
      )
  }
}
