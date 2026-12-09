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
import forms.controllingbody.DateOfIncorporationFormProvider
import forms.groupmemberdetails.GroupMemberDateOfIncorporationFormProvider
import models.BusinessType.{Corporatebody, LimitedLiabilityPartnership}
import models.{Mode, NormalMode}
import navigation.{GroupMemberDetailsNavigator, Navigator}
import pages.controllingbody.{ControllingBodyBusinessTypePage, ControllingBodyChangesPage, ControllingBodyDateOfIncorporationPage, ControllingBodySubmittedPage}
import pages.groupmemberdetails.MemberDetailsDateOfIncorporationPage
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.FlagsUtil.checkIfChanged
import utils.PartnerUtils
import views.html.controllingbody.DateOfIncorporationView
import views.html.groupmemberdetails.GroupMemberDateOfIncorporationView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class GroupMemberDateOfIncorporationController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: GroupMemberDateOfIncorporationFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: GroupMemberDateOfIncorporationView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val page = MemberDetailsDateOfIncorporationPage(businessNumberOrIndex)
      val form = formProvider()

      val preparedForm = request.userAnswers.get(page).fold(form)(form.fill)
      Ok(view(preparedForm, mode, index))
    }

  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsDateOfIncorporationPage(businessNumberOrIndex)

      formProvider()
        .bindFromRequest()
        .fold(
          formWithErrors => Future.successful(BadRequest(view(formWithErrors, mode, index))),
          value =>
            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
              saved          <- sessionRepository.set(updatedAnswers)
            } yield {
              if (saved) { Redirect(navigator.nextPage(page, mode, updatedAnswers)) }
              else {
                Redirect(routes.SystemErrorController.onPageLoad())
              }
            }
        )
    }
  }
}
