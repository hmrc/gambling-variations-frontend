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
import forms.licencespremises.LicencesPremisesFormProvider
import models.licencespremises.LicencesAndPremisesRadioOptions
import models.licencespremises.LicencesAndPremisesRadioOptions.ByPost
import models.{GroupMembersJourney, Mode, UserAnswers}
import navigation.GroupMemberDetailsNavigator
import pages.BusinessNumberOrIndex
import pages.groupmemberdetails.{MemberDetailsLicencesPremisesPage, MemberDetailsPremisesPage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.licencespremises.LicencesPremisesView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

// How the premises addresses of the group member will be provided, online or by post. It shares the view and the form provider
// with the Licences and Premises screen. The index is the business partner number of an existing member in the change journey
// (CheckMode), and the position of a new member in the add journey (NormalMode).
class GroupMemberDetailsLicencesPremisesController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: LicencesPremisesFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: LicencesPremisesView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val preparedForm = formProvider(GroupMembersJourney).fill(provideAddressesAnswer(request.userAnswers, businessNumberOrIndex))

      Ok(view(preparedForm, GroupMembersJourney, routes.GroupMemberDetailsLicencesPremisesController.onSubmit(index, mode)))
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsLicencesPremisesPage(businessNumberOrIndex)

      formProvider(GroupMembersJourney)
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(
              BadRequest(view(formWithErrors, GroupMembersJourney, routes.GroupMemberDetailsLicencesPremisesController.onSubmit(index, mode)))
            ),
          value =>
            // Choosing by post would remove the premises already provided, so the user must confirm that first and nothing is saved until then
            if (value == ByPost && premisesCount(request.userAnswers, businessNumberOrIndex) > 0) {
              Future.successful(Redirect(routes.GroupMemberDetailsRemovePremisesDetailsYesNoController.onPageLoad(index, mode)))
            } else {
              for {
                updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
                saved          <- sessionRepository.set(updatedAnswers)
              } yield
                if (saved) Redirect(navigator.nextPage(page, mode, updatedAnswers))
                else Redirect(controllers.routes.SystemErrorController.onPageLoad())
            }
        )
    }
  }

  // The method is derived from the premises when it has not been answered, as in the Licences and Premises section, so that by post
  // is preselected when the member has no premises. Only an existing member can have premises, a new member has none yet.
  private def provideAddressesAnswer(answers: UserAnswers, businessNumberOrIndex: BusinessNumberOrIndex): LicencesAndPremisesRadioOptions =
    answers
      .get(MemberDetailsLicencesPremisesPage(businessNumberOrIndex))
      .getOrElse(LicencesAndPremisesRadioOptions.derivedFrom(premisesCount(answers, businessNumberOrIndex)))

  private def premisesCount(answers: UserAnswers, businessNumberOrIndex: BusinessNumberOrIndex): Int =
    businessNumberOrIndex match {
      case businessPartnerNumber: String => answers.get(MemberDetailsPremisesPage(businessPartnerNumber)).map(_.premises.size).getOrElse(0)
      case _: Int                        => 0
    }
}
