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
import forms.shared.YesNoScreenerFormProvider
import models.{GroupMembersJourney, Mode}
import navigation.GroupMemberDetailsNavigator
import pages.groupmemberdetails.MemberDetailsAssociatedRegNumberYesNoPage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.shared.YesNoScreenerView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class GroupMemberAssociatedRegNumberScreenerController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: YesNoScreenerFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: YesNoScreenerView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  private val screenerKey: String = "AssociatedRegNumberScreener"
  val form = formProvider(GroupMembersJourney, screenerKey)

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val preparedForm = request.userAnswers.get(MemberDetailsAssociatedRegNumberYesNoPage(businessNumberOrIndex)).fold(form)(form.fill)

      Ok(view(preparedForm, GroupMembersJourney, screenerKey, mode, routes.GroupMemberAssociatedRegNumberScreenerController.onSubmit(index, mode)))
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsAssociatedRegNumberYesNoPage(businessNumberOrIndex)

      formProvider(GroupMembersJourney, screenerKey)
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(
              BadRequest(
                view(formWithErrors,
                     GroupMembersJourney,
                     screenerKey,
                     mode,
                     routes.GroupMemberAssociatedRegNumberScreenerController.onSubmit(index, mode)
                    )
              )
            ),
          value =>
            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
              _              <- sessionRepository.set(updatedAnswers)
            } yield Redirect(navigator.nextPage(page, mode, updatedAnswers))
        )
    }
  }
}
