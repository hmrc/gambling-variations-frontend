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

import controllers.actions.{AuthorisedAction, DataRetrievalAction, GroupMemberDetailsDataRequiredAction}
import controllers.routes
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.groupmemberdetails.CheckGroupMemberDetailsViewModel
import views.html.groupmemberdetails.CheckGroupMemberDetailsView

import javax.inject.Inject

/** Check your group member details, for a group member that is being added and so is identified by its index. */
class CheckGroupMemberDetailsController @Inject() (
  override val messagesApi: MessagesApi,
  val controllerComponents: MessagesControllerComponents,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  view: CheckGroupMemberDetailsView
) extends FrontendBaseController
    with I18nSupport {

  // The index is that of a member being added, as in the add flow of the other group member screens. An existing member, identified by its
  // business partner number, is to be shown on a route of its own, since both are numbers.
  // TODO: Add the route for an existing group member when the change flow is built.
  def onPageLoad(index: String): Action[AnyContent] =
    index.toIntOption match {
      case Some(memberIndex) =>
        (authorise andThen getData andThen requireData(memberIndex)) { implicit request =>
          Ok(view(CheckGroupMemberDetailsViewModel.from(request.userAnswers, memberIndex)))
        }
      case None =>
        authorise {
          Redirect(routes.PageNotFoundController.onPageLoad())
        }
    }
}
