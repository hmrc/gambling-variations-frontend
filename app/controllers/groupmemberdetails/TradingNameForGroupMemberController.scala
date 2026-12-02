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
import models.{NormalMode, TradingNameForGroupMember}
import navigation.Navigator
import pages.FlagPage
import pages.groupmemberdetails.{MemberDetailsTradingNamePage, RemoveTradingNameForGroupMemberPage, TradingNameForGroupMemberPage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.groupmemberdetails.TradingNameForGroupMemberView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class TradingNameForGroupMemberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: TradingNameForGroupMemberFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: TradingNameForGroupMemberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(businessPartnerNumber: String, remove: Boolean): Action[AnyContent] =
    (authorise andThen getData andThen requireData(businessPartnerNumber)) { implicit request =>
      val page = questionPage(businessPartnerNumber, remove)
      val form = formProvider(page.toString)
      val preparedForm = request.userAnswers.get(page).fold(form)(form.fill)

      Ok(view(preparedForm, page.toString, routes.TradingNameForGroupMemberController.onSubmit(businessPartnerNumber, remove)))
    }

  def onSubmit(businessPartnerNumber: String, remove: Boolean): Action[AnyContent] =
    (authorise andThen getData andThen requireData(businessPartnerNumber)).async { implicit request =>
      val page = questionPage(businessPartnerNumber, remove)
      val submitCall = routes.TradingNameForGroupMemberController.onSubmit(businessPartnerNumber, remove)

      formProvider(page.toString)
        .bindFromRequest()
        .fold(
          formWithErrors => Future.successful(BadRequest(view(formWithErrors, page.toString, submitCall))),
          value =>
            for {
              flaggedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
              updatedAnswers <- if (remove && value == TradingNameForGroupMember.Yes) {
                                  Future.fromTry(flaggedAnswers.remove(MemberDetailsTradingNamePage(businessPartnerNumber)))
                                } else {
                                  Future.successful(flaggedAnswers)
                                }
              _ <- sessionRepository.set(updatedAnswers)
            } yield Redirect(navigator.nextPage(page, NormalMode, updatedAnswers))
        )
    }

  private def questionPage(businessPartnerNumber: String, remove: Boolean): FlagPage[TradingNameForGroupMember] =
    if (remove) RemoveTradingNameForGroupMemberPage(businessPartnerNumber) else TradingNameForGroupMemberPage(businessPartnerNumber)
}
