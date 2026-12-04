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
import forms.groupmemberdetails.MemberTradingNameFormProvider
import models.NormalMode
import navigation.Navigator
import pages.groupmemberdetails.MemberDetailsTradingNamePage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.groupmemberdetails.MemberTradingNameView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class MemberTradingNameController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: MemberTradingNameFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: MemberTradingNameView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  private val form = formProvider()

  def onPageLoad(businessPartnerNumber: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData(businessPartnerNumber)) { implicit request =>
      val preparedForm = request.userAnswers.get(MemberDetailsTradingNamePage(businessPartnerNumber)).fold(form)(form.fill)
      Ok(view(preparedForm, businessPartnerNumber))
    }

  def onSubmit(businessPartnerNumber: String): Action[AnyContent] =
    (authorise andThen getData andThen requireData(businessPartnerNumber)).async { implicit request =>
      val page = MemberDetailsTradingNamePage(businessPartnerNumber)
      form
        .bindFromRequest()
        .fold(
          formWithErrors => Future.successful(BadRequest(view(formWithErrors, businessPartnerNumber))),
          value =>
            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
              saved          <- sessionRepository.set(updatedAnswers)
            } yield saved match {
              case true  => Redirect(navigator.nextPage(page, NormalMode, updatedAnswers))
              case false => Redirect(controllers.routes.SystemErrorController.onPageLoad())
            }
        )
    }
}
