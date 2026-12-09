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
import forms.licencespremises.LicenceDetailsLandlordLicenceYesNoFormProvider
import models.{GroupMembersJourney, Mode}
import navigation.GroupMemberDetailsNavigator
import pages.groupmemberdetails.MemberDetailsLicenceHeldByLandlordPage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.licencespremises.LicenceDetailsLandlordLicenceYesNoView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

// GR-LI-TP, whether the group member is a pub tenant whose landlord holds the alcohol licence. It shares the view and the form
// provider with the Licences and Premises screen. The index is the business partner number of an existing member in the change
// journey (CheckMode), and the position of a new member in the add journey (NormalMode).
class GroupMemberDetailsLandlordLicenceYesNoController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: LicenceDetailsLandlordLicenceYesNoFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: LicenceDetailsLandlordLicenceYesNoView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      // The screen spec asks for No to be preselected when there is no answer
      val answer = request.userAnswers.get(MemberDetailsLicenceHeldByLandlordPage(businessNumberOrIndex)).getOrElse(false)

      Ok(
        view(formProvider(GroupMembersJourney).fill(answer),
             GroupMembersJourney,
             mode,
             routes.GroupMemberDetailsLandlordLicenceYesNoController.onSubmit(index, mode)
            )
      )
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsLicenceHeldByLandlordPage(businessNumberOrIndex)

      formProvider(GroupMembersJourney)
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(
              BadRequest(
                view(formWithErrors, GroupMembersJourney, mode, routes.GroupMemberDetailsLandlordLicenceYesNoController.onSubmit(index, mode))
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
