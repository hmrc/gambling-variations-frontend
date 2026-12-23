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
import forms.businesscontactdetails.FaxNumberFormProvider
import models.Journey.GroupMembersJourney
import models.Mode
import navigation.GroupMemberDetailsNavigator
import pages.groupmemberdetails.MemberDetailsFaxNumberPage
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Request}
import play.twirl.api.HtmlFormat
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.correspondencedetails.CorrespondenceFaxNumberView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class GroupMemberFaxNumberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: FaxNumberFormProvider,
  val controllerComponents: MessagesControllerComponents,
  correspondenceFaxNumberView: CorrespondenceFaxNumberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  private val form: Form[String] = formProvider("groupMemberDetailsFaxNumber")

  private def view(form: Form[String], index: String, mode: Mode)(implicit request: Request[?]): HtmlFormat.Appendable =
    correspondenceFaxNumberView(form, GroupMembersJourney, routes.GroupMemberFaxNumberController.onSubmit(index, mode))

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val preparedForm = request.userAnswers.get(MemberDetailsFaxNumberPage(businessNumberOrIndex)).fold(form)(form.fill)

      Ok(view(preparedForm, index, mode))
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsFaxNumberPage(businessNumberOrIndex)

      form
        .bindFromRequest()
        .fold(
          formWithErrors => Future.successful(BadRequest(view(formWithErrors, index, mode))),
          value =>
            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
              _              <- sessionRepository.set(updatedAnswers)
            } yield Redirect(navigator.nextPage(page, mode, updatedAnswers))
        )
    }
  }
}
