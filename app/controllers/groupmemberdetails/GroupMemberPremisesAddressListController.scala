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
import forms.licencespremises.PremisesAddressListFormProvider
import models.{Address, CheckMode, GroupMembersJourney, Mode, UserAnswers}
import navigation.GroupMemberDetailsNavigator
import pages.BusinessNumberOrIndex
import pages.groupmemberdetails.{MemberDetailsAddPremisesAddressPage, MemberDetailsPremisesPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, Messages, MessagesApi}
import play.api.mvc.{Action, AnyContent, Call, MessagesControllerComponents, Request}
import play.twirl.api.HtmlFormat
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import viewmodels.licencespremises.PremisesAddressListViewModel
import views.html.licencespremises.PremisesAddressListView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

// The premises addresses of the group member, with the question whether to add another one. It shares the view and the form provider
// with the Licences and Premises screen. The index is the business partner number of an existing member in the change journey
// (CheckMode), and the position of a new member in the add journey (NormalMode).
//
// The list is shown only when it has an address, as an empty list is never part of the add to a list pattern.
class GroupMemberPremisesAddressListController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: PremisesAddressListFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: PremisesAddressListView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  private val maxPremisesAddresses = 100

  private val form: Form[Boolean] = formProvider(GroupMembersJourney)

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val preparedForm = request.userAnswers.get(MemberDetailsAddPremisesAddressPage(businessNumberOrIndex)).fold(form)(form.fill)

      val premises = orderedPremises(request.userAnswers, businessNumberOrIndex)

      if (premises.isEmpty) {
        Redirect(controllers.routes.PageNotFoundController.onPageLoad())
      } else {
        Ok(listView(preparedForm, premises, index, mode))
      }
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsAddPremisesAddressPage(businessNumberOrIndex)

      val premises = orderedPremises(request.userAnswers, businessNumberOrIndex)

      if (premises.isEmpty) {
        Future.successful(Redirect(controllers.routes.PageNotFoundController.onPageLoad()))
      } else {
        form
          .bindFromRequest()
          .fold(
            formWithErrors => Future.successful(BadRequest(listView(formWithErrors, premises, index, mode))),
            value =>
              for {
                updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
                _              <- sessionRepository.set(updatedAnswers)
              } yield Redirect(navigator.nextPage(page, mode, updatedAnswers))
          )
      }
    }
  }

  // TODO: Link Change to GR-LI-ADLK-F, Remove to GR-LI-AD-RM, and Continue on a full list to GR-CYA, when those links are built.
  private def listView(form: Form[Boolean], premises: Seq[(Address, Int)], index: String, mode: Mode)(implicit
    request: Request[?],
    messages: Messages
  ): HtmlFormat.Appendable =
    view(
      form,
      GroupMembersJourney,
      PremisesAddressListViewModel.from(premises, changeUrl = _ => "#", removeUrl = _ => "#"),
      maxPremisesAddresses,
      isSubmitted        = false,
      returnsToCheckPage = mode == CheckMode,
      submitCall         = routes.GroupMemberPremisesAddressListController.onSubmit(index, mode),
      continueCall       = Call("GET", "#")
    )

  // Each address with its position in the stored list, ordered by the first address line. Case is ignored, so that the order does not
  // depend on how the address was typed.
  private def orderedPremises(answers: UserAnswers, businessNumberOrIndex: BusinessNumberOrIndex): Seq[(Address, Int)] =
    answers
      .get(MemberDetailsPremisesPage(businessNumberOrIndex))
      .fold(Seq.empty)(_.premises.zipWithIndex)
      .sortBy((address, _) => address.address1.toLowerCase)
}
