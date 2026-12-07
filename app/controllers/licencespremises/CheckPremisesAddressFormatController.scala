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

package controllers.licencespremises

import controllers.actions.*
import models.Address
import pages.FormattedAddressPage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.AddressLookupService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.CheckAddressFormatView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class CheckPremisesAddressFormatController @Inject() (
  override val messagesApi: MessagesApi,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  addressLookupService: AddressLookupService,
  val controllerComponents: MessagesControllerComponents,
  view: CheckAddressFormatView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(addressId: String, addressLookupCallbackUrl: String, continueUrl: String): Action[AnyContent] = (authorise andThen getData
    andThen requireData).async { implicit request =>
    for {
      address <- addressLookupService.retrieveAddress(addressId)
      answers <- Future.fromTry(request.userAnswers.set(FormattedAddressPage, address))
    } yield Ok(view(addressLookupCallbackUrl, continueUrl, address))
  }
}
