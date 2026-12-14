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
import forms.licencespremises.PremisesNotCoveredYesNoFormProvider
import models.{GroupMembersJourney, Mode}
import navigation.GroupMemberDetailsNavigator
import pages.groupmemberdetails.MemberDetailsLicencePremisesNotCoveredPage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.licencespremises.PremisesNotCoveredYesNoView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

// Whether the group member has other premises that are not covered by licences or permits. It shares the view and the form provider
// with the Licences and Premises screen. The index is the business partner number of an existing member in the change journey
// (CheckMode), and the position of a new member in the add journey (NormalMode).
class GroupMemberDetailsPremisesNotCoveredYesNoController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: PremisesNotCoveredYesNoFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: PremisesNotCoveredYesNoView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val form = formProvider(GroupMembersJourney)
      val preparedForm = request.userAnswers.get(MemberDetailsLicencePremisesNotCoveredPage(businessNumberOrIndex)).fold(form)(form.fill)

      Ok(view(preparedForm, GroupMembersJourney, mode, routes.GroupMemberDetailsPremisesNotCoveredYesNoController.onSubmit(index, mode)))
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsLicencePremisesNotCoveredPage(businessNumberOrIndex)

      formProvider(GroupMembersJourney)
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(
              BadRequest(
                view(formWithErrors, GroupMembersJourney, mode, routes.GroupMemberDetailsPremisesNotCoveredYesNoController.onSubmit(index, mode))
              )
            ),
          value =>
            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
              saved          <- sessionRepository.set(updatedAnswers)
            } yield
              if (saved) Redirect(navigator.nextPage(page, mode, updatedAnswers))
              else Redirect(controllers.routes.SystemErrorController.onPageLoad())
        )
    }
  }
}
