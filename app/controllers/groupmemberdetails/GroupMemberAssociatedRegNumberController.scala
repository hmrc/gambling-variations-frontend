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
import forms.shared.RegistrationNumberFormProvider
import models.Journey.GroupMembersJourney
import models.requests.DataRequest
import models.{Mode, UserAnswers}
import navigation.GroupMemberDetailsNavigator
import pages.*
import pages.groupmemberdetails.{MemberDetailsAssociatedRegistrationNumbersPage, MemberDetailsChosenAssociateRegNumberPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.*
import play.twirl.api.Html
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import viewmodels.InputWidth.Fixed20
import views.html.shared.TextInputView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class GroupMemberAssociatedRegNumberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: RegistrationNumberFormProvider,
  navigator: GroupMemberDetailsNavigator,
  val controllerComponents: MessagesControllerComponents,
  view: TextInputView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  private val inputKey = "AssociatedRegNumber"

  private val fieldName = "value"
  private val hint: Option[String] = Some(s"$inputKey.hint")
  private val inputWidth = Fixed20

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val page = MemberDetailsAssociatedRegistrationNumbersPage(businessNumberOrIndex)

      val (existingList, maybeEditing) =
        getExistingRegistrationNumbers(businessNumberOrIndex, request.userAnswers)

      val form = formProvider()(GroupMembersJourney, inputKey)

      val preparedForm =
        maybeEditing.fold(form)(form.fill)

      Ok(
        view(
          preparedForm,
          GroupMembersJourney,
          inputKey,
          routes.GroupMemberAssociatedRegNumberController.onSubmit(index, mode),
          hint  = hint,
          width = inputWidth
        )
      )
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val page = MemberDetailsAssociatedRegistrationNumbersPage(businessNumberOrIndex)
      val chosenPage = MemberDetailsChosenAssociateRegNumberPage(businessNumberOrIndex)

      val (existingList, maybeEditing) =
        getExistingRegistrationNumbers(businessNumberOrIndex, request.userAnswers)

      formProvider()(GroupMembersJourney, inputKey)
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(
              BadRequest(renderView(formWithErrors, index, mode))
            ),
          value =>
            if (isDuplicate(value, existingList, maybeEditing)) {
              Future.successful(
                BadRequest(renderDuplicateError(value, index, mode))
              )
            } else {
              saveRegistrationNumbers(page, chosenPage, existingList, maybeEditing, value, mode)
            }
        )
    }
  }

  private def getExistingRegistrationNumbers(businessNumberOrIndex: BusinessNumberOrIndex,
                                             userAnswers: UserAnswers
                                            ): (Seq[String], Option[String]) = {

    val page = MemberDetailsAssociatedRegistrationNumbersPage(businessNumberOrIndex)

    val existingList = userAnswers.get(page).getOrElse(Seq.empty)

    val maybeEditing =
      userAnswers
        .get(MemberDetailsChosenAssociateRegNumberPage(businessNumberOrIndex))
        .filter(existingList.contains)

    (existingList, maybeEditing)
  }

  private def isDuplicate(value: String, existingList: Seq[String], maybeEditing: Option[String]): Boolean =
    existingList.contains(value) && !maybeEditing.contains(value)

  private def renderView(form: Form[String], index: String, mode: Mode)(implicit request: Request[?]): Html =
    view(
      form,
      GroupMembersJourney,
      inputKey,
      routes.GroupMemberAssociatedRegNumberController.onSubmit(index, mode),
      hint  = hint,
      width = inputWidth
    )

  private def renderDuplicateError(value: String, index: String, mode: Mode)(implicit request: Request[?]): Html =
    renderView(
      formProvider()(GroupMembersJourney, inputKey)
        .fill(value)
        .withError(fieldName, GroupMembersJourney.messageKey(s"$inputKey.error.duplicate")),
      index,
      mode
    )

  private def saveRegistrationNumbers(
    page: MemberDetailsAssociatedRegistrationNumbersPage,
    chosenPage: MemberDetailsChosenAssociateRegNumberPage,
    existingList: Seq[String],
    maybeEditing: Option[String],
    value: String,
    mode: Mode
  )(implicit request: DataRequest[AnyContent]): Future[Result] = {

    val updatedList = maybeEditing match {
      case Some(oldValue) =>
        existingList.map {
          case v if v == oldValue => value
          case v                  => v
        }

      case None =>
        existingList :+ value
    }

    for {
      updatedAnswers <- Future.fromTry(request.userAnswers.set(page, updatedList))
      updatedAnswers <- Future.fromTry(updatedAnswers.remove(chosenPage))
      _              <- sessionRepository.set(updatedAnswers)
    } yield Redirect(navigator.nextPage(page, mode, updatedAnswers))
  }

}
