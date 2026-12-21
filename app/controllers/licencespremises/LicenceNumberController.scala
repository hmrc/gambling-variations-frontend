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
import forms.licencespremises.LicenceNumberFormProvider
import models.Journey.LicensePremisesJourney
import models.Mode
import navigation.Navigator
import pages.licencespremises.{HaveGamblingLicenceNoPage, LicenceNumberPage, LicencesPremisesDetailsChangesPage, LicencesPremisesDetailsSubmittedPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.FlagsUtil.checkIfChanged
import views.html.licencespremises.LicenceNumberView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class LicenceNumberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: LicencesPremisesDataRequiredAction,
  formProvider: LicenceNumberFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: LicenceNumberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form: Form[String] = formProvider(LicensePremisesJourney)

  def onPageLoad(mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData) { implicit request =>
    val preparedForm = request.userAnswers
      .get(LicenceNumberPage)
      .fold(form)(form.fill)

    Ok(view(preparedForm, LicensePremisesJourney, mode, routes.LicenceNumberController.onSubmit()))
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData).async { implicit request =>

    form
      .bindFromRequest()
      .fold(
        formWithErrors =>
          Future.successful(BadRequest(view(formWithErrors, LicensePremisesJourney, mode, routes.LicenceNumberController.onSubmit()))),
        value => {
          val isChanged: Boolean =
            checkIfChanged(value, request.userAnswers, LicenceNumberPage, LicencesPremisesDetailsChangesPage)

          for {
            answersWithLicenceNumber <- Future.fromTry(request.userAnswers.set(LicenceNumberPage, value))
            answersWithLicenceFlag   <- Future.fromTry(answersWithLicenceNumber.set(HaveGamblingLicenceNoPage, true))
            answersWithSubmitted     <- Future.fromTry(answersWithLicenceFlag.set(LicencesPremisesDetailsSubmittedPage, true))
            updatedAnswers           <- Future.fromTry(answersWithSubmitted.set(LicencesPremisesDetailsChangesPage, isChanged))
            _                        <- sessionRepository.set(updatedAnswers)
          } yield Redirect(navigator.nextPage(LicenceNumberPage, mode, updatedAnswers))
        }
      )
  }
}
