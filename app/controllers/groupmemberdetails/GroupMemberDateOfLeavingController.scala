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

package controllers.groupmemberdetails

import controllers.actions.*
import controllers.routes
import forms.groupmemberdetails.GroupMemberDateOfLeavingFormProvider
import models.Mode
import navigation.GroupMemberDetailsNavigator
import pages.groupmemberdetails.{MemberDetailsBusinessNamePage, MemberDetailsDateOfLeavingPage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.DateTimeFormats.dateTimeHintFormat
import utils.PartnerUtils
import views.html.groupmemberdetails.GroupMemberDateOfLeavingView

import java.time.{Clock, LocalDate}
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

// GR-RM-DA. The index is the business partner number of an existing member in the change journey (CheckMode),
// and the position of a new member in the add journey (NormalMode).
class GroupMemberDateOfLeavingController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: GroupMemberDateOfLeavingFormProvider,
  val controllerComponents: MessagesControllerComponents,
  clock: Clock,
  view: GroupMemberDateOfLeavingView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      request.userAnswers.get(MemberDetailsBusinessNamePage(businessNumberOrIndex)) match {
        case Some(name) =>
          val limit = firstInvalidDate
          val form = formProvider(limit)
          val preparedForm = request.userAnswers.get(MemberDetailsDateOfLeavingPage(businessNumberOrIndex)).fold(form)(form.fill)
          Ok(view(preparedForm, mode, index, name, limit.format(dateTimeHintFormat)))

        case None =>
          Redirect(routes.PageNotFoundController.onPageLoad())
      }
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      request.userAnswers.get(MemberDetailsBusinessNamePage(businessNumberOrIndex)) match {
        case Some(name) =>
          val page = MemberDetailsDateOfLeavingPage(businessNumberOrIndex)
          val limit = firstInvalidDate
          formProvider(limit)
            .bindFromRequest()
            .fold(
              formWithErrors => Future.successful(BadRequest(view(formWithErrors, mode, index, name, limit.format(dateTimeHintFormat)))),
              value =>
                for {
                  updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
                  _              <- sessionRepository.set(updatedAnswers)
                } yield Redirect(navigator.nextPage(page, mode, updatedAnswers))
            )

        case None =>
          Future.successful(Redirect(routes.PageNotFoundController.onPageLoad()))
      }
    }
  }

  private def firstInvalidDate: LocalDate = LocalDate.now(clock).plusDays(15)
}
