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
import forms.groupmemberdetails.TradingNameForGroupMemberFormProvider
import models.{Mode, UserAnswers}
import navigation.GroupMemberDetailsNavigator
import pages.{BusinessNumberOrIndex, FlagPage}
import pages.groupmemberdetails.{MemberDetailsTradingNamePage, RemoveTradingNameForGroupMemberPage, TradingNameForGroupMemberPage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.groupmemberdetails.TradingNameForGroupMemberView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class TradingNameForGroupMemberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: TradingNameForGroupMemberFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: TradingNameForGroupMemberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(index: String, mode: Mode, remove: Boolean): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>
      val page = questionPage(businessNumberOrIndex, remove)
      val form = formProvider(page.toString)
      val preparedForm = request.userAnswers.get(page).fold(form)(form.fill)

      val submitCall = routes.TradingNameForGroupMemberController.onSubmit(index, mode, remove)
      Ok(view(preparedForm, page.toString, submitCall, tradingNameToRemove(page, request.userAnswers)))
    }
  }

  def onSubmit(index: String, mode: Mode, remove: Boolean): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>
      val page = questionPage(businessNumberOrIndex, remove)
      val submitCall = routes.TradingNameForGroupMemberController.onSubmit(index, mode, remove)

      formProvider(page.toString)
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(BadRequest(view(formWithErrors, page.toString, submitCall, tradingNameToRemove(page, request.userAnswers)))),
          value =>
            for {
              flaggedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
              updatedAnswers <- if (remove && value) {
                                  Future.fromTry(flaggedAnswers.remove(MemberDetailsTradingNamePage(businessNumberOrIndex)))
                                } else {
                                  Future.successful(flaggedAnswers)
                                }
              saved <- sessionRepository.set(updatedAnswers)
            } yield {
              if (saved) {
                Redirect(navigator.nextPage(page, mode, updatedAnswers))
              } else {
                Redirect(controllers.routes.SystemErrorController.onPageLoad())
              }
            }
        )
    }
  }

  private def questionPage(businessNumberOrIndex: BusinessNumberOrIndex, remove: Boolean): FlagPage[Boolean] =
    if (remove) RemoveTradingNameForGroupMemberPage(businessNumberOrIndex) else TradingNameForGroupMemberPage(businessNumberOrIndex)

  private def tradingNameToRemove(page: FlagPage[Boolean], answers: UserAnswers): Option[String] = page match {
    case RemoveTradingNameForGroupMemberPage(index) => answers.get(MemberDetailsTradingNamePage(index))
    case _                                          => None
  }
}
