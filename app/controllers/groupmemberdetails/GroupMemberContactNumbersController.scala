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
import forms.businesscontactdetails.BusinessContactNumberFormProvider
import models.Journey.GroupMembersJourney
import models.Mode
import navigation.GroupMemberDetailsNavigator
import pages.groupmemberdetails.MemberDetailsContactNumberPage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.correspondencedetails.CorrespondenceContactNumberView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class GroupMemberContactNumbersController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: BusinessContactNumberFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: CorrespondenceContactNumberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  private val form = formProvider("groupMemberDetailsContactNumber")

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val preparedForm = request.userAnswers
        .get(MemberDetailsContactNumberPage(businessNumberOrIndex))
        .fold(form)(form.fill)

      Ok(view(preparedForm, GroupMembersJourney, mode, routes.GroupMemberContactNumbersController.onSubmit(index, mode)))
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsContactNumberPage(businessNumberOrIndex)

      val boundForm = form.bindFromRequest()

      val validatedForm =
        if (
          boundForm("phoneNumber").value.forall(_.trim.isEmpty) &&
          boundForm("mobileNumber").value.forall(_.trim.isEmpty)
        ) {
          boundForm.withError(
            "phoneNumber",
            "groupMemberDetailsContactNumber.error.phoneNumber.required"
          )
        } else {
          boundForm
        }

      validatedForm.fold(
        formWithErrors =>
          Future.successful(
            BadRequest(
              view(
                formWithErrors,
                GroupMembersJourney,
                mode,
                routes.GroupMemberContactNumbersController.onSubmit(index, mode)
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
