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
import forms.licencespremises.RemovePremisesDetailsYesNoFormProvider
import models.licencespremises.LicencesAndPremisesRadioOptions.{ByPost, Online}
import models.{GroupMembersJourney, Mode, UserAnswers}
import navigation.GroupMemberDetailsNavigator
import pages.BusinessNumberOrIndex
import pages.groupmemberdetails.{MemberDetailsLicencesPremisesPage, MemberDetailsPremisesPage, MemberDetailsRemovePremisesDetailsYesNoPage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.licencespremises.RemovePremisesDetailsYesNoView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Success, Try}

// Warns that providing the premises addresses of a group member by post removes the premises already provided, and asks whether
// to go ahead. It shares the view and the form provider with the Licences and Premises screen. The index is the business partner
// number of an existing member in the change journey (CheckMode), and the position of a new member in the add journey (NormalMode).
class GroupMemberDetailsRemovePremisesDetailsYesNoController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: RemovePremisesDetailsYesNoFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: RemovePremisesDetailsYesNoView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val form = formProvider(GroupMembersJourney)
      val preparedForm = request.userAnswers.get(MemberDetailsRemovePremisesDetailsYesNoPage(businessNumberOrIndex)).fold(form)(form.fill)

      Ok(view(preparedForm, GroupMembersJourney, routes.GroupMemberDetailsRemovePremisesDetailsYesNoController.onSubmit(index, mode)))
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsRemovePremisesDetailsYesNoPage(businessNumberOrIndex)

      formProvider(GroupMembersJourney)
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(
              BadRequest(
                view(formWithErrors, GroupMembersJourney, routes.GroupMemberDetailsRemovePremisesDetailsYesNoController.onSubmit(index, mode))
              )
            ),
          value =>
            for {
              answersWithMethod <- Future.fromTry(withMethod(request.userAnswers, businessNumberOrIndex, removePremises = value))
              updatedAnswers    <- Future.fromTry(answersWithMethod.set(page, value))
              saved             <- sessionRepository.set(updatedAnswers)
            } yield
              if (saved) Redirect(navigator.nextPage(page, mode, updatedAnswers))
              else Redirect(controllers.routes.SystemErrorController.onPageLoad())
        )
    }
  }

  // Confirming switches the method to by post and removes the premises, declining keeps the premises and the online method, as in
  // the Licences and Premises section. Only an existing member can have premises, a new member has none to remove.
  private def withMethod(answers: UserAnswers, businessNumberOrIndex: BusinessNumberOrIndex, removePremises: Boolean): Try[UserAnswers] =
    if (removePremises) {
      val withoutPremises = businessNumberOrIndex match {
        case businessPartnerNumber: String => answers.remove(MemberDetailsPremisesPage(businessPartnerNumber))
        case _: Int                        => Success(answers)
      }
      withoutPremises.flatMap(_.set(MemberDetailsLicencesPremisesPage(businessNumberOrIndex), ByPost))
    } else {
      answers.set(MemberDetailsLicencesPremisesPage(businessNumberOrIndex), Online)
    }
}
