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

package viewmodels.businessaddress

import base.SpecBase
import models.Address
import pages.*
import pages.businessaddress.{BusinessAddressAdditionalInformationPage, BusinessAddressUkPage}
import play.api.Application
import play.api.i18n.Messages
import play.api.test.FakeRequest
import uk.gov.hmrc.govukfrontend.views.Aliases.Text
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.businessaddress.BusinessAddressAdditionalInfoRow

class BusinessAddressAdditionalInfoRowSpec extends SpecBase {

  trait Setup {
    val app: Application = applicationBuilder().build()
    implicit val request: play.api.mvc.Request[?] = FakeRequest()
    implicit val messages: Messages =
      app.injector
        .instanceOf[play.api.i18n.MessagesApi]
        .preferred(request)

  }

  "BusinessAddressAdditionalInfoRow" - {

    "must render summary list row with correct data" in new Setup {
      private val addressUa: Address = Address("address1", Some("address2"), Some("address3"), Some("address4"), Some("postcode"), Some("country"))

      private val ua = emptyUserAnswers
        .set(BusinessAddressUkPage, addressUa)
        .success
        .value
        .set(BusinessAddressAdditionalInformationPage, "This is some additional info use it wisely")
        .success
        .value

      private val result: SummaryListRow = BusinessAddressAdditionalInfoRow.from(ua)
      private val changeRoute: String = controllers.businessaddress.routes.BusinessAddressAdditionalInfoController.onPageLoad().url
      private val removalRoute: String = controllers.businessaddress.routes.RemoveBusinessAddressAddInfoController.onPageLoad().url
      result.key.content mustEqual Text(messages("checkBusinessAddress.label.addInfo"))
      result.value.content mustEqual Text("This is some additional info use it wisely")
      result.actions.get.items.head.href mustEqual changeRoute
      result.actions.get.items(1).href mustEqual removalRoute
    }

    "must render not provided message if no data" in new Setup {
      private val addressUa: Address = Address("address1", Some("address2"), Some("address3"), Some("address4"), Some("postcode"), Some("country"))

      private val ua = emptyUserAnswers
        .set(BusinessAddressUkPage, addressUa)
        .success
        .value

      private val result: SummaryListRow = BusinessAddressAdditionalInfoRow.from(ua)

      result.key.content mustEqual Text(messages("checkBusinessAddress.label.addInfo"))
      result.value.content mustEqual Text(messages("site.notProvided"))
    }
  }
}
