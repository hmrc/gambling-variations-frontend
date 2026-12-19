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

import config.FrontendAppConfig
import controllers.actions.*
import forms.groupmemberdetails.AddAnotherGroupMemberFormProvider
import models.requests.DataRequest
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, Call, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.groupmemberdetails.GroupMemberDetailsListViewModel
import views.html.groupmemberdetails.GroupMemberDetailsListView

import java.time.{Clock, LocalDate}
import javax.inject.Inject

// The list of group members, where members are added, changed and removed
class GroupMemberDetailsListController @Inject() (
  override val messagesApi: MessagesApi,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMembersDataRequiredAction,
  formProvider: AddAnotherGroupMemberFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: GroupMemberDetailsListView,
  appConfig: FrontendAppConfig,
  clock: Clock
) extends FrontendBaseController
    with I18nSupport {

  // TODO: Yes goes to the business name of a new member, and No to the change registration details page.
  private val onwardRoute = Call("GET", "#")

  def onPageLoad(): Action[AnyContent] =
    (authorise andThen getData andThen requireData) { implicit request =>
      Ok(view(formProvider(), viewModel))
    }

  // The question is only asked while the group can take another member, so there is nothing to answer otherwise
  def onSubmit(): Action[AnyContent] =
    (authorise andThen getData andThen requireData) { implicit request =>
      val model = viewModel

      if (model.canAddMember) {
        formProvider()
          .bindFromRequest()
          .fold(
            formWithErrors => BadRequest(view(formWithErrors, model)),
            _ => Redirect(onwardRoute)
          )
      } else {
        Redirect(onwardRoute)
      }
    }

  private def viewModel(using request: DataRequest[?]): GroupMemberDetailsListViewModel =
    GroupMemberDetailsListViewModel(request.userAnswers, LocalDate.now(clock), appConfig.maxGroupMembers)
}
