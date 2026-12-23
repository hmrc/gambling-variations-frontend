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

package controllers.tradingdetails

import controllers.actions.*
import forms.tradingdetails.BusinessTradeClassFormProvider
import models.Journey.TradeClassJourney
import models.{BusinessTradeClass, CheckMode, Mode, NormalMode}
import navigation.Navigator
import pages.tradingdetails.*
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Request}
import play.twirl.api.HtmlFormat
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.FlagsUtil.checkIfChanged
import views.html.tradingdetails.BusinessTradeClassView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class BusinessTradeClassController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  mgdTradeDetailsDataRequired: MgdTradeDetailsDataRequiredAction,
  formProvider: BusinessTradeClassFormProvider,
  val controllerComponents: MessagesControllerComponents,
  businessTradeClassView: BusinessTradeClassView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  private val form: Form[BusinessTradeClass] = formProvider(TradeClassJourney)

  private def view(form: Form[BusinessTradeClass])(implicit request: Request[?]): HtmlFormat.Appendable =
    businessTradeClassView(form, TradeClassJourney, routes.BusinessTradeClassController.onSubmit())

  def onPageLoad(mode: Mode): Action[AnyContent] =
    (authorise andThen getData andThen mgdTradeDetailsDataRequired) { implicit request =>

      val preparedForm = request.userAnswers.get(BusinessTradeClassPage) match {
        case None        => form
        case Some(value) => form.fill(value)
      }

      Ok(view(preparedForm))
    }

  def onSubmit(mode: Mode): Action[AnyContent] =
    (authorise andThen getData andThen mgdTradeDetailsDataRequired).async { implicit request =>

      form
        .bindFromRequest()
        .fold(
          formWithErrors => Future.successful(BadRequest(view(formWithErrors))),
          value =>
            val isChanged: Boolean =
              checkIfChanged(value, request.userAnswers, BusinessTradeClassPage, TradingDetailsChangesPage)
            for {
              updatedAnswers <- Future.fromTry(
                                  request.userAnswers
                                    .set(BusinessTradeClassPage, value)
                                    .flatMap(_.set(TradingDetailsChangeFlagPage, true))
                                )
              updatedAnswers <- Future.fromTry(updatedAnswers.set(TradingDetailsChangesPage, isChanged))
              _              <- sessionRepository.set(updatedAnswers)
            } yield {

              val next = {
                mode match {
                  case NormalMode =>
                    value match {

                      case BusinessTradeClass.Other =>
                        controllers.tradingdetails.routes.OtherTradeClassController.onPageLoad()

                      case _ =>
                        navigator.nextPage(BusinessTradeClassPage, mode, updatedAnswers)
                    }

                  case CheckMode =>
                    value match {

                      case BusinessTradeClass.Other =>
                        controllers.tradingdetails.routes.OtherTradeClassController.onPageLoad()

                      case _ =>
                        controllers.tradingdetails.routes.CheckTradingDetailsController.onPageLoad()
                    }
                }
              }
              Redirect(next)
            }
        )
    }

}
