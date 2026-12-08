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

package controllers.cancellation

import controllers.Execution.trampoline
import controllers.actions.*
import models.{NormalMode, UserAnswers}
import navigation.Navigator
import pages.GroupMemberPage
import pages.cancellation.{RegistrationCancellationConfirmationReferencePage, RegistrationCancellationDeclarationPage}
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, Call, MessagesControllerComponents}
import repositories.SessionRepository
import services.GamblingService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.cancellation.RegistrationCancellationDeclarationView

import java.time.{Clock, LocalDate}
import javax.inject.Inject
import scala.concurrent.Future
import scala.util.control.NonFatal

class RegistrationCancellationDeclarationController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: BusinessDetailsDataRequiredAction,
  clock: Clock,
  gamblingService: GamblingService,
  val controllerComponents: MessagesControllerComponents,
  view: RegistrationCancellationDeclarationView
) extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(): Action[AnyContent] = (authorise andThen getData andThen requireData) { implicit request =>
    request.userAnswers.get(GroupMemberPage) match {
      case Some(isGroupMemberFlag) => Ok(view(isGroupMemberFlag))
      case None                    => Redirect(controllers.routes.SystemErrorController.onPageLoad().url)
    }
  }

  def onSubmit(): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      gamblingService
        .submitCancellation(request.mgdRegNum, request.userAnswers)
        .flatMap {
          case None =>
            logger.warn(s"Cancellation not submitted for ${request.mgdRegNum}: cancellation answers incomplete")
            Future.successful(Redirect(checkYourAnswers(request.userAnswers)))
          case Some(response) =>
            for {
              updatedAnswers <- Future.fromTry(
                                  request.userAnswers
                                    .set(RegistrationCancellationDeclarationPage, LocalDate.now(clock))
                                    .flatMap(_.set(RegistrationCancellationConfirmationReferencePage, response.acknowledgementReference))
                                )
              _ <- sessionRepository.set(updatedAnswers)
            } yield Redirect(navigator.nextPage(RegistrationCancellationDeclarationPage, NormalMode, updatedAnswers))
        }
        .recover { case NonFatal(e) =>
          logger.error(s"Failed to submit cancellation for ${request.mgdRegNum}", e)
          Redirect(controllers.routes.SystemErrorController.onPageLoad())
        }
    }

  private def checkYourAnswers(answers: UserAnswers): Call =
    if (answers.get(GroupMemberPage).contains(true))
      routes.CheckRegistrationCancellationDetailsController.onPageLoadGroup()
    else
      routes.CheckRegistrationCancellationDetailsController.onPageLoad()
}
