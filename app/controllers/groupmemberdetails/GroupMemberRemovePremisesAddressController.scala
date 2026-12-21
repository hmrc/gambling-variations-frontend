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
import forms.licencespremises.RemovePremisesAddressFormProvider
import models.{GroupMembersJourney, Mode}
import models.{Mode, UserAnswers}
import navigation.GroupMemberDetailsNavigator
import pages.BusinessNumberOrIndex
import pages.groupmemberdetails.{MemberDetailsChosenPremisesAddressPage, MemberDetailsPremisesPage, MemberDetailsRemovePremisesAddressPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.Results.Ok
import play.api.mvc.{Action, AnyContent, Call, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.PartnerUtils
import views.html.licencespremises.RemovePremisesAddressView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Try}

class GroupMemberRemovePremisesAddressController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: GroupMemberDetailsNavigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: GroupMemberDetailsDataRequiredAction,
  formProvider: RemovePremisesAddressFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: RemovePremisesAddressView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form: Form[Boolean] = formProvider(GroupMembersJourney)

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex)) { implicit request =>
      request.userAnswers.get(MemberDetailsChosenPremisesAddressPage(businessNumberOrIndex)) match {
        case Some(address) =>
          Ok(view(form, GroupMembersJourney, mode, address, routes.GroupMemberRemovePremisesAddressController.onSubmit(index, mode)))
        case None =>
          Redirect(controllers.routes.SystemErrorController.onPageLoad())
      }
    }
  }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = {
    val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)
    (authorise andThen getData andThen requireData(businessNumberOrIndex))
      .async { implicit request =>
        val page = MemberDetailsRemovePremisesAddressPage(businessNumberOrIndex)

        request.userAnswers
          .get(MemberDetailsChosenPremisesAddressPage(businessNumberOrIndex))
          .map { chosenPremisesAddress =>
            form
              .bindFromRequest()
              .fold(
                formWithErrors =>
                  Future.successful(
                    BadRequest(
                      view(formWithErrors,
                           GroupMembersJourney,
                           mode,
                           chosenPremisesAddress,
                           routes.GroupMemberRemovePremisesAddressController.onSubmit(index, mode)
                          )
                    )
                  ),
                value =>
                  for {
                    updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
                    cleanedAnswers <- Future.fromTry(cleanupChosenAddress(businessNumberOrIndex, updatedAnswers, value))
                    _              <- sessionRepository.set(cleanedAnswers)
                  } yield Redirect(navigator.nextPage(page, mode, cleanedAnswers))
              )
              .recover { case _ =>
                Redirect(controllers.routes.SystemErrorController.onPageLoad())
              }
          }
          .getOrElse(Future.successful(Redirect(controllers.routes.SystemErrorController.onPageLoad())))
      }
  }

  private def cleanupChosenAddress(businessNumberOrIndex: BusinessNumberOrIndex, userAnswers: UserAnswers, removeAddress: Boolean): Try[UserAnswers] =
    if (removeAddress) {
      (userAnswers.get(MemberDetailsChosenPremisesAddressPage(businessNumberOrIndex)),
       userAnswers.get(MemberDetailsPremisesPage(businessNumberOrIndex))
      ) match {
        case (Some(address), Some(details)) =>
          val updatedPremises = details.premises.filterNot { premises =>
            premises.address1 == address.address1 &&
            premises.address2 == address.address2 &&
            premises.address3 == address.address3 &&
            premises.address4 == address.address4 &&
            premises.postcode == address.postcode
          }

          if (updatedPremises.size == details.premises.size) {
            Failure(new RuntimeException("Chosen premises address was not found in premises details"))
          } else {
            userAnswers
              .set(MemberDetailsPremisesPage(businessNumberOrIndex), details.copy(premises = updatedPremises))
              .flatMap(_.remove(MemberDetailsChosenPremisesAddressPage(businessNumberOrIndex)))
          }

        case _ =>
          Failure(new RuntimeException("Chosen premises address or premises details are missing"))
      }
    } else {
      userAnswers.remove(MemberDetailsChosenPremisesAddressPage(businessNumberOrIndex))
    }
}
