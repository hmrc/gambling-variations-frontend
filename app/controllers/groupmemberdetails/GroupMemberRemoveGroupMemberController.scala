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
import forms.groupmemberdetails.GroupMemberRemoveGroupMemberFormProvider
import models.{Mode, UserAnswers}
import navigation.GroupMemberDetailsNavigator
import pages.groupmemberdetails.{MemberDetailsBusinessNamePage, MemberDetailsGroupMemberPage, MemberDetailsRemoveGroupMemberPage, TradingNameForGroupMemberPage}
import pages.{BusinessNumberOrIndex, FlagPage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.groupmemberdetails.GroupMemberRemoveGroupMemberView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class GroupMemberRemoveGroupMemberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: GroupMemberRemoveGroupMemberFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: GroupMemberRemoveGroupMemberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(index: String, mode: Mode, remove: Boolean): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val page = questionPage(businessNumberOrIndex, remove)
      val form = formProvider()
      val preparedForm = request.userAnswers.get(page).fold(form)(form.fill)
      val name = groupMemberToRemove(page, request.userAnswers)

      Ok(view(preparedForm, mode, index, name))

    }

  }

  def onSubmit(index: String, mode: Mode, remove: Boolean): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>
      val page = questionPage(businessNumberOrIndex, remove)

      businessName(request.userAnswers, businessNumberOrIndex) match {
        case Some(name) =>
          formProvider()
            .bindFromRequest()
            .fold(
              formWithErrors => Future.successful(BadRequest(view(formWithErrors, mode, index, groupMemberToRemove(page, request.userAnswers)))),
              wantToRemove =>
                for {
                  flaggedAnswers <- Future.fromTry(request.userAnswers.set(page, wantToRemove))
                  updatedAnswers <- if (remove && wantToRemove) {
                                      Future.fromTry(flaggedAnswers.remove(MemberDetailsGroupMemberPage(businessNumberOrIndex)))
                                    } else {
                                      Future.successful(flaggedAnswers)
                                    }
                  _ <- sessionRepository.set(updatedAnswers)
                } yield Redirect(navigator.nextPage(MemberDetailsRemoveGroupMemberPage(businessNumberOrIndex), mode, updatedAnswers))
            )

        case None =>
          Future.successful(Redirect(routes.PageNotFoundController.onPageLoad()))
      }
    }
  }

  private def businessName(userAnswers: UserAnswers, index: BusinessNumberOrIndex): Option[String] =
    userAnswers
      .get(MemberDetailsBusinessNamePage(index))
      .orElse(Some("Missing Group Member"))

  private def questionPage(businessNumberOrIndex: BusinessNumberOrIndex, remove: Boolean): FlagPage[Boolean] =
    if (remove) MemberDetailsRemoveGroupMemberPage(businessNumberOrIndex) else TradingNameForGroupMemberPage(businessNumberOrIndex)

  private def groupMemberToRemove(page: FlagPage[Boolean], answers: UserAnswers): Option[String] = page match {
    case MemberDetailsRemoveGroupMemberPage(index) => answers.get(MemberDetailsGroupMemberPage(index))
    case _                                         => None
  }

}
