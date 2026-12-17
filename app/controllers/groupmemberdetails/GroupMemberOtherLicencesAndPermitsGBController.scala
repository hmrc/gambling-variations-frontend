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
import forms.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGBFormProvider
import models.{Mode, UserAnswers}
import models.groupmemberdetails.*
import models.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGBWithIndex.*
import navigation.GroupMemberDetailsNavigator
import pages.groupmemberdetails.*
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import viewmodels.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGBViewModel
import views.html.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGBView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.Try

class GroupMemberOtherLicencesAndPermitsGBController @Inject()(
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: GroupMemberOtherLicencesAndPermitsGBFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: GroupMemberOtherLicencesAndPermitsGBView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form: Form[Set[GroupMemberOtherLicencesAndPermitsGB]] = formProvider()

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>

      val licencesAndPermits = GroupMemberOtherLicencesAndPermitsGBWithIndex(index, mode)

      val preparedForm = form.fill(licencesAndPermits.getSelectedLicencesAndPermits(request.userAnswers))

      Ok(
        view(
          preparedForm,
          mode,
          index,
          GroupMemberOtherLicencesAndPermitsGBViewModel(preparedForm)
        )
      )
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    (authorise andThen getData andThen requireData(businessNumberOrIndex)).async { implicit request =>

      val ua: UserAnswers = request.userAnswers

      val licencesAndPermits = GroupMemberOtherLicencesAndPermitsGBWithIndex(index, mode)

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
                  GroupMemberOtherLicencesAndPermitsGBViewModel(formWithErrors)
                )
              )
            ),
          values =>
            for {
              answersWithValues <- Future.fromTry(updateValuesAndCombine(values, ua, index, mode))
              updatedAnswers <- Future.fromTry(
                answersWithValues.withMemberDetailsFlags(
                  isChanged = values != licencesAndPermits.getSelectedLicencesAndPermits(ua)
                )
              )
              _ <- sessionRepository.set(updatedAnswers)
            } yield Redirect(
              navigator.nextPage(
                MemberDetailsNoOtherLicencesAndPermitsGBPage(businessNumberOrIndex),
                mode,
                updatedAnswers
              )
            )
        )
    }
  }

  private def updateValuesAndCombine(
                                      formValues: Set[GroupMemberOtherLicencesAndPermitsGB],
                                      ua: UserAnswers,
                                      index: String,
                                      mode: Mode
                                    ): Try[UserAnswers] = {

    def returnIfSelected(value: GroupMemberOtherLicencesAndPermitsGB): Boolean =
      formValues.contains(value)

    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    for {
      ua1 <- ua.set(MemberDetailsLicenceClubGamingPage(businessNumberOrIndex), returnIfSelected(clubGaming))
      ua2 <- ua1.set(MemberDetailsLicenceClubMachinePage(businessNumberOrIndex), returnIfSelected(clubMachine))
      ua3 <- ua2.set(MemberDetailsLicenceClubPremisesPage(businessNumberOrIndex), returnIfSelected(clubPremises))
      ua4 <- ua3.set(MemberDetailsLicenceFamilyEntertainmentPage(businessNumberOrIndex), returnIfSelected(familyEntertainment))
      ua5 <- ua4.set(MemberDetailsLicenceLocalAuthorityPage(businessNumberOrIndex), returnIfSelected(localAuthority))
      ua6 <- ua5.set(MemberDetailsLicenceOnPremisesPage(businessNumberOrIndex), returnIfSelected(onPremises))
      ua7 <- ua6.set(MemberDetailsLicencePrizeGamingPage(businessNumberOrIndex), returnIfSelected(prizeGaming))
      ua8 <- ua7.set(MemberDetailsNoOtherLicencesAndPermitsGBPage(businessNumberOrIndex), returnIfSelected(noOtherLicencesAndPermits))
    } yield ua8
  }
}
