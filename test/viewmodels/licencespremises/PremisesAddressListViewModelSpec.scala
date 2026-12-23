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

package viewmodels.licencespremises

import base.SpecBase
import forms.licencespremises.PremisesAddressListFormProvider
import models.{Address, LicensePremisesJourney, UserAnswers}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import pages.licencespremises.PremisesPage
import play.api.Application
import play.api.i18n.Messages
import play.api.libs.json.Json
import play.api.test.FakeRequest
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryList
import views.html.licencespremises.PremisesAddressListView

import java.time.LocalDate

class PremisesAddressListViewModelSpec extends SpecBase {

  trait Setup {
    val app: Application = applicationBuilder().build()
    implicit val request: play.api.mvc.Request[?] = FakeRequest()
    implicit val messages: Messages =
      app.injector
        .instanceOf[play.api.i18n.MessagesApi]
        .preferred(request)
    private val userAnswers = UserAnswers(
      id = userAnswersId,
      data = Json.obj(
        "licencesPremisesSection" -> Json.obj(
          "mgdRegNum" -> "XGM000001761",
          "premisesDetails" -> Json.obj(
            "premises" -> Json.arr(
              Json.obj(
                "address1" -> "123 Road",
                "address2" -> "Avenue",
                "address3" -> "Hackney",
                "address4" -> "London",
                "postcode" -> "E8 1EA"
              ),
              Json.obj(
                "address1" -> "456 Road",
                "address2" -> "Avenue",
                "address3" -> "Hackney",
                "address4" -> "London",
                "postcode" -> "E8 2EA"
              ),
              Json.obj(
                "mgdRegNumber" -> "XGM000001761",
                "address1"     -> "789 Road",
                "address2"     -> "Avenue",
                "address3"     -> "Hackney",
                "address4"     -> "London",
                "postcode"     -> "E8 3EA",
                "systemDate"   -> LocalDate.now()
              )
            )
          )
        )
      )
    )
    private val formProvider = new PremisesAddressListFormProvider()

    private val maxPremisesNumber = 100
    private val addressList = userAnswers.get(PremisesPage).fold(Seq.empty)(list => list.premises)
    private val view = app.injector.instanceOf[PremisesAddressListView]
    private val formWithErrors = formProvider(LicensePremisesJourney).bind(Map.empty[String, String])
    val viewModel: SummaryList = PremisesAddressListViewModel.from(addressList)
    private val html = view(
      formWithErrors,
      LicensePremisesJourney,
      viewModel,
      maxPremisesNumber,
      false,
      true,
      controllers.licencespremises.routes.PremisesAddressListController.onSubmit(),
      controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
    )(request, messages)
    val doc: Document = Jsoup.parse(html.body)
  }

  "PremisesAddressList" - {
    "from" - {
      "should render correct view content from a SummaryList" in new Setup {
        viewModel.rows.head.key.classes      must include("govuk-!-display-none")
        viewModel.rows.head.value.classes    must include("govuk-!-width-one-half")
        viewModel.rows.head.value.toString   must include("123 Road, Avenue, Hackney, London, E8 1EA")
        viewModel.rows(1).value.toString     must include("456 Road, Avenue, Hackney, London, E8 2EA")
        viewModel.rows(2).value.toString     must include("789 Road, Avenue, Hackney, London, E8 3EA")
        viewModel.rows.head.actions.toString must include(messages("site.change"))
        viewModel.rows(1).actions.toString   must include(messages("site.change"))
        viewModel.rows(1).actions.toString   must include(messages("site.change"))
        viewModel.rows.head.actions.toString must include(messages("site.remove"))
        viewModel.rows(1).actions.toString   must include(messages("site.remove"))
        viewModel.rows(2).actions.toString   must include(messages("site.remove"))
      }

      "should link the Licences and Premises change to the address lookup at the stored position" in new Setup {
        viewModel.rows(1).actions.value.items.head.href mustEqual
          controllers.licencespremises.routes.PremisesAddressLookupController.initialise(Some(1)).url
      }

      "should link the Licences and Premises remove to the remove screen at the stored position" in new Setup {
        viewModel.rows(1).actions.value.items(1).href mustEqual
          controllers.licencespremises.routes.RemovePremisesAddressController.onPageLoad(1).url
      }

      "should keep the given order and make the links from the stored positions" in new Setup {
        private val ordered = Seq(
          (Address("B Road", None, None, None, Some("E8 2EA"), None), 0),
          (Address("A Road", None, None, None, Some("E8 1EA"), None), 1)
        )

        private val rows = PremisesAddressListViewModel.from(ordered, index => s"/change/$index", index => s"/remove/$index").rows

        rows.map(_.value.content.asHtml.toString) mustBe Seq("B Road, E8 2EA", "A Road, E8 1EA")
        rows.map(_.actions.value.items.map(_.href)) mustBe Seq(Seq("/change/0", "/remove/0"), Seq("/change/1", "/remove/1"))
        rows.head.actions.value.items.flatMap(_.visuallyHiddenText) mustBe Seq("B Road, E8 2EA", "B Road, E8 2EA")
      }

    }
  }
}
