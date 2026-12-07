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

package controllers.partnerdetails

import controllers.actions.*
import forms.businesscontactdetails.FaxNumberFormProvider
import models.Mode
import navigation.Navigator
import pages.partnerdetails.{PartnerDetailsChangePartnerFaxNumberPage, PartnerDetailsChangedPage, PartnerDetailsCorrespondenceFaxNumberPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.FlagsUtil.checkIfChanged
import utils.PartnerUtils
import views.html.partnerdetails.PartnerDetailsChangeFaxNumberView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class PartnerDetailsChangePartnerFaxNumberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  changeTracker: PartnerChangeTracker,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: PartnerDetailsDataRequiredAction,
  formProvider: FaxNumberFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: PartnerDetailsChangeFaxNumberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form: Form[String] = formProvider("partnerDetailsFaxNumber")

  def onPageLoad(index: String, mode: Mode): Action[AnyContent] =
    (authorise andThen getData andThen requireData).async { implicit request =>
      val newIndex = PartnerUtils.parseIndex(index, mode)

      val preparedForm =
        request.userAnswers.get(PartnerDetailsCorrespondenceFaxNumberPage(newIndex)).fold(form)(form.fill)

      changeTracker
        .markClicked(request.userAnswers, newIndex)
        .map(_ => Ok(view(preparedForm, index, mode)))
    }

  def onSubmit(index: String, mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData).async { implicit request =>
    val newIndex = PartnerUtils.parseIndex(index, mode)
    form
      .bindFromRequest()
      .fold(
        formWithErrors => Future.successful(BadRequest(view(formWithErrors, index, mode))),
        value =>

          val isChanged: Boolean = checkIfChanged(value,
                                                  request.userAnswers,
                                                  PartnerDetailsCorrespondenceFaxNumberPage(newIndex),
                                                  PartnerDetailsChangePartnerFaxNumberPage(newIndex)
                                                 )

          val isChangedFlag =
            checkIfChanged(value, request.userAnswers, PartnerDetailsCorrespondenceFaxNumberPage(newIndex), PartnerDetailsChangedPage) // TODO added
          for {
            updatedAnswers <- Future.fromTry(request.userAnswers.set(PartnerDetailsCorrespondenceFaxNumberPage(newIndex), value))
            // TODO: do we need this?
            updatedAnswers <- Future.fromTry(updatedAnswers.set(PartnerDetailsChangePartnerFaxNumberPage(newIndex), isChanged))
            updatedAnswers <- Future.fromTry(updatedAnswers.set(PartnerDetailsChangedPage, isChangedFlag)) // TODO added
            _              <- sessionRepository.set(updatedAnswers)
          } yield Redirect(navigator.nextPage(PartnerDetailsCorrespondenceFaxNumberPage(newIndex), mode, updatedAnswers))
      )
  }
}
