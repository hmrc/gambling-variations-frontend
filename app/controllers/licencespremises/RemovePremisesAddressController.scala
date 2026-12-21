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
import forms.licencespremises.RemovePremisesAddressFormProvider
import models.Journey.LicensePremisesJourney
import models.{Address, Mode, UserAnswers}
import navigation.Navigator
import pages.licencespremises.*
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.Results.Ok
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.licencespremises.RemovePremisesAddressView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Try}

class RemovePremisesAddressController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: LicencesPremisesDataRequiredAction,
  formProvider: RemovePremisesAddressFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: RemovePremisesAddressView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form: Form[Boolean] = formProvider(LicensePremisesJourney)

  def onPageLoad(premisesAddressIndex: Int, mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData) { implicit request =>
    premisesAddress(request.userAnswers, premisesAddressIndex) match {
      case Some(address) =>
        Ok(view(form, LicensePremisesJourney, mode, address, routes.RemovePremisesAddressController.onSubmit(premisesAddressIndex)))
      case None =>
        Redirect(controllers.routes.SystemErrorController.onPageLoad())
    }
  }

  def onSubmit(premisesAddressIndex: Int, mode: Mode): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      premisesAddress(request.userAnswers, premisesAddressIndex)
        .map { chosenPremisesAddress =>
          form
            .bindFromRequest()
            .fold(
              formWithErrors =>
                Future.successful(
                  BadRequest(
                    view(
                      formWithErrors,
                      LicensePremisesJourney,
                      mode,
                      chosenPremisesAddress,
                      routes.RemovePremisesAddressController.onSubmit(premisesAddressIndex)
                    )
                  )
                ),
              value =>
                for {
                  updatedAnswers              <- Future.fromTry(updateUserAnswers(request.userAnswers, premisesAddressIndex, value))
                  updatedAnswersWithSubmitted <- Future.fromTry(updatedAnswers.set(LicencesPremisesDetailsSubmittedPage, true))
                  finalAnswer                 <- Future.fromTry(updatedAnswersWithSubmitted.set(LicencesPremisesDetailsChangesPage, value))
                  _                           <- sessionRepository.set(finalAnswer)
                } yield Redirect(navigator.nextPage(RemovePremisesAddressPage, mode, finalAnswer))
            )
            .recover { case ex =>
              Redirect(controllers.routes.SystemErrorController.onPageLoad())
            }
        }
        .getOrElse(Future.successful(Redirect(controllers.routes.SystemErrorController.onPageLoad())))
    }

  // The index is the position of the address in the stored premises list, which can differ from the order a screen shows it in
  private def premisesAddress(userAnswers: UserAnswers, premisesAddressIndex: Int): Option[Address] =
    userAnswers.get(PremisesPage).flatMap(_.premises.lift(premisesAddressIndex))

  private def updateUserAnswers(userAnswers: UserAnswers, premisesAddressIndex: Int, value: Boolean): Try[UserAnswers] = {
    for {
      updatedAnswers <- userAnswers.set(RemovePremisesAddressPage, value)

      result <- {
        if (!value) {
          Try(updatedAnswers)
        } else {
          userAnswers.get(PremisesPage) match {
            case Some(details) if details.premises.isDefinedAt(premisesAddressIndex) =>
              val updatedDetails = details.copy(premises = details.premises.patch(premisesAddressIndex, Nil, 1))
              updatedAnswers.set(PremisesPage, updatedDetails)
            case _ =>
              Failure(new RuntimeException("No premises address at the chosen index"))
          }
        }
      }
    } yield result
  }
}
