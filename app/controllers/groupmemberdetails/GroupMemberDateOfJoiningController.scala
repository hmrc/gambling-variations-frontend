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
import forms.groupmemberdetails.GroupMemberDateOfJoiningFormProvider
import models.Mode
import navigation.GroupMemberDetailsNavigator
import pages.groupmemberdetails.MemberDetailsDateOfJoiningPage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.DateTimeFormats.dateTimeHintFormat
import utils.PartnerUtils
import views.html.groupmemberdetails.GroupMemberDateOfJoiningView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

// GR-DJ. The index is the business partner number of an existing member in the change journey (CheckMode),
// and the position of a new member in the add journey (NormalMode).
class GroupMemberDateOfJoiningController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: GroupMemberDateOfJoiningFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: GroupMemberDateOfJoiningView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val form = formProvider()
      val preparedForm = request.userAnswers.get(MemberDetailsDateOfJoiningPage(businessNumberOrIndex)).fold(form)(form.fill)

      Ok(view(preparedForm, mode, index, hintDate))
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsDateOfJoiningPage(businessNumberOrIndex)

      formProvider()
        .bindFromRequest()
        .fold(
          formWithErrors => Future.successful(BadRequest(view(formWithErrors, mode, index, hintDate))),
          value =>
            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
              saved          <- sessionRepository.set(updatedAnswers)
            } yield
              if (saved) Redirect(navigator.nextPage(page, mode, updatedAnswers))
              else Redirect(routes.SystemErrorController.onPageLoad())
        )
    }
  }

  private def hintDate: String = formProvider.firstInvalidDate.format(dateTimeHintFormat)
}
