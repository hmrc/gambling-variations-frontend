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

import controllers.*
import controllers.actions.*
import forms.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIFormProvider
import models.{Mode, UserAnswers}
import models.groupmemberdetails.*
import models.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIWithIndex.*
import navigation.GroupMemberDetailsNavigator
import pages.groupmemberdetails.*
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import viewmodels.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIViewModel
import views.html.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.Try

class GroupMemberOtherLicencesAndPermitsNIController @Inject() (
 override val messagesApi: MessagesApi,
 sessionRepository: SessionRepository,
 navigator: GroupMemberDetailsNavigator,
 authorise: AuthorisedAction,
 getData: DataRetrievalAction,
 requireData: GroupMemberDetailsDataRequiredAction,
 formProvider: GroupMemberOtherLicencesAndPermitsNIFormProvider,
 val controllerComponents: MessagesControllerComponents,
 view: GroupMemberOtherLicencesAndPermitsNIView
                                                               )(implicit ec: ExecutionContext)
  extends FrontendBaseController
    with I18nSupport {

  val form: Form[Set[GroupMemberOtherLicencesAndPermitsNI]] = formProvider()

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val licencesAndPermits = GroupMemberOtherLicencesAndPermitsNIWithIndex(index, mode)

      val preparedForm = form.fill(licencesAndPermits.getSelectedLicencesAndPermits(request.userAnswers))

      Ok(
        view(
          preparedForm,
          mode,
          index,
          GroupMemberOtherLicencesAndPermitsNIViewModel(preparedForm)
        )
      )
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val ua: UserAnswers = request.userAnswers

      val licencesAndPermits = GroupMemberOtherLicencesAndPermitsNIWithIndex(index, mode)

      val groupMemberAnswers = GroupMemberAnswers(index, mode)
      import groupMemberAnswers.{withMemberDetailsFlags}

      form
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(
              BadRequest(
                view(
                  formWithErrors,
                  mode,
                  index,
                  GroupMemberOtherLicencesAndPermitsNIViewModel(formWithErrors)
                )
              )
            ),
          values =>
            for {
              answersWithValues <- Future.fromTry(updateValuesAndCombine(values, ua, index, mode))
              updatedAnswers    <- Future.fromTry(
                answersWithValues.withMemberDetailsFlags(
                  isChanged = values != licencesAndPermits.getSelectedLicencesAndPermits(ua)
                )
              )
              _                 <- sessionRepository.set(updatedAnswers)
            } yield Redirect(
              navigator.nextPage(
                MemberDetailsNoOtherLicencesAndPermitsNIPage(businessNumberOrIndex),
                mode,
                updatedAnswers
              )
            )
        )
    }
  }

  private def updateValuesAndCombine(
                                      formValues: Set[GroupMemberOtherLicencesAndPermitsNI],
                                      ua: UserAnswers,
                                      index: String,
                                      mode: Mode
                                    ): Try[UserAnswers] = {

    def returnIfSelected(value: GroupMemberOtherLicencesAndPermitsNI): Boolean =
      formValues.contains(value)

    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    for {
      ua1 <- ua.set(MemberDetailsLicenceAmusementPage(businessNumberOrIndex), returnIfSelected(amusement))
      ua2 <- ua1.set(MemberDetailsLicenceBingoPage(businessNumberOrIndex), returnIfSelected(bingo))
      ua3 <- ua2.set(MemberDetailsLicenceBookmakingPage(businessNumberOrIndex), returnIfSelected(bookmaking))
      ua4 <- ua3.set(MemberDetailsLicenceServeAlcoholPage(businessNumberOrIndex), returnIfSelected(serveAlcohol))
      ua5 <- ua4.set(MemberDetailsLicenceRegCertPage(businessNumberOrIndex), returnIfSelected(regCert))
      ua6 <- ua5.set(MemberDetailsNoOtherLicencesAndPermitsNIPage(businessNumberOrIndex), returnIfSelected(noOtherLicencesAndPermits))
    } yield ua6
  }
}
