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

package views.licencespremises

import base.SpecBase
import forms.licencespremises.PremisesAddressListFormProvider
import models.{Address, GroupMembersJourney, LicensePremisesJourney, UserAnswers}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.scalatest.matchers.must.Matchers.*
import pages.licencespremises.PremisesPage
import play.api.i18n.Messages
import play.api.libs.json.{JsArray, Json}
import play.api.mvc.Call
import play.api.test.FakeRequest
import viewmodels.licencespremises.PremisesAddressListViewModel
import views.html.licencespremises.PremisesAddressListView

import java.time.LocalDate

class PremisesAddressListViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    protected val view: PremisesAddressListView = app.injector.instanceOf[PremisesAddressListView]

    implicit protected val request: play.api.mvc.Request[?] = FakeRequest()

    implicit val messages: Messages =
      app.injector.instanceOf[play.api.i18n.MessagesApi].preferred(request)

    private val userAnswers = UserAnswers(
      id = userAnswersId,
      data = Json.obj(
        "licencesPremisesSection" -> Json.obj(
          "mgdRegNum" -> "XGM000001761",
          "premisesDetails" -> Json.obj(
            "totalRows" -> 1000,
            "premises" -> Json.arr(
              Json.obj(
                "mgdRegNumber" -> "XGM000001761",
                "address1"     -> "123 Road",
                "address2"     -> "Avenue",
                "address3"     -> "London",
                "postcode"     -> "E8 1EA",
                "systemDate"   -> LocalDate.now()
              ),
              Json.obj(
                "mgdRegNumber" -> "XGM000001761",
                "address1"     -> "456 Road",
                "address2"     -> "Avenue",
                "address3"     -> "London",
                "postcode"     -> "E8 2EA",
                "systemDate"   -> LocalDate.now()
              ),
              Json.obj(
                "mgdRegNumber" -> "XGM000001761",
                "address1"     -> "789 Road",
                "address2"     -> "Avenue",
                "address3"     -> "London",
                "postcode"     -> "E8 3EA",
                "systemDate"   -> LocalDate.now()
              )
            )
          )
        )
      )
    )
    private val oneHundredUserAnswers = UserAnswers(
      id = userAnswersId,
      data = Json.obj(
        "licencesPremisesSection" -> Json.obj(
          "mgdRegNum" -> "XGM000001761",
          "premisesDetails" -> Json.obj(
            "premises" -> Json
              .toJson(
                Seq.fill(100)(
                  Json.obj(
                    "address1" -> "123 Road",
                    "address2" -> "Avenue",
                    "address3" -> "London",
                    "postcode" -> "E8 1EA"
                  )
                )
              )
              .as[JsArray]
          )
        )
      )
    )
    private val formProvider = new PremisesAddressListFormProvider()
    private val form = formProvider(LicensePremisesJourney)
    private val formWithErrors = form.bind(Map.empty[String, String])

    private val addressList = userAnswers.get(PremisesPage).fold(Seq.empty)(list => list.premises)
    private val addressListOneHundred = oneHundredUserAnswers.get(PremisesPage).fold(Seq.empty)(list => list.premises)

    protected val maxPremises = 100

    private val submitCall = controllers.licencespremises.routes.PremisesAddressListController.onSubmit()
    private val continueCall = controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()

    private def licencesPremisesView(form: play.api.data.Form[Boolean], addresses: Seq[Address], isSubmitted: Boolean) =
      view(
        form,
        LicensePremisesJourney,
        PremisesAddressListViewModel.from(addresses),
        maxPremises,
        isSubmitted,
        returnsToCheckPage = true,
        submitCall,
        continueCall
      )(request, messages)

    private val html = licencesPremisesView(form, addressList, true)
    private val htmlNotSubmitted = licencesPremisesView(form, addressList, false)
    private val htmlWith100 = licencesPremisesView(form, addressListOneHundred, true)
    private val htmlWithError = licencesPremisesView(formWithErrors, addressList, true)

    val doc: Document = Jsoup.parse(html.body)
    val docNotSubmitted: Document = Jsoup.parse(htmlNotSubmitted.body)
    val doc100: Document = Jsoup.parse(htmlWith100.body)
    val docWithFormErrors: Document = Jsoup.parse(htmlWithError.body)
  }

  "OtherLicencesAndPermitsGBView" - {

    "must render page correctly for under 100 records" in new Setup {

      doc.title must include(messages("premisesAddressList.title"))
      doc.title must include(messages("changeRegistrationDetails.caption"))
      doc.select("h1").text() mustEqual messages("premisesAddressList.heading")
      doc.select(".govuk-hint").text mustEqual messages("premisesAddressList.hint")
      doc.text must include(messages("premisesAddressList.question.add"))
      doc.text must include(messages("premisesAddressList.message.submit"))
      doc.text must include(messages("premisesAddressList.yesLabel"))
      doc.text must include(messages("premisesAddressList.noLabel"))
      doc.select(".govuk-hint").text mustEqual messages("premisesAddressList.hint")
      doc.select("button.govuk-button").text must include(messages("site.continue"))
    }

    "must not show submit message one arrival records" in new Setup {
      doc.text must not include "premisesAddressList.message.submit"
    }

    "must render page correctly for 100 records" in new Setup {
      doc100.text must include("Showing 1 to 100 of 100 records")
      doc100.text must include(messages("premisesAddressList.max"))
      doc100.text must not include (messages("premisesAddressList.question.add"))
      doc100.text must not include (messages("premisesAddressList.hint"))
      doc100.text must not include (messages("premisesAddressList.yesLabel"))
      doc100.text must not include (messages("premisesAddressList.noLabel"))

      doc100.select(".govuk-button").attr("href") mustEqual
        controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad().url
    }

    "must show error message when form has errors" in new Setup {
      docWithFormErrors.text must include(messages("premisesAddressList.error.required"))
    }
  }

  "in the group member journey" - {

    trait GroupMemberSetup extends Setup {

      protected val groupMemberForm = new PremisesAddressListFormProvider()(GroupMembersJourney)

      private def addresses(count: Int): Seq[(Address, Int)] =
        Seq.tabulate(count)(index => (Address(s"$index Road", Some("Avenue"), None, None, Some("E8 1EA"), None), index))

      def groupMemberDoc(count: Int, returnsToCheckPage: Boolean, form: play.api.data.Form[Boolean] = groupMemberForm): Document =
        Jsoup.parse(
          view(
            form,
            GroupMembersJourney,
            PremisesAddressListViewModel.from(addresses(count), _ => "#", _ => "#"),
            maxPremises,
            isSubmitted = false,
            returnsToCheckPage,
            Call("POST", "/submit"),
            Call("GET", "#")
          ).body
        )
    }

    "must show the group member copy and send the form to the given call" in new GroupMemberSetup {
      val page: Document = groupMemberDoc(1, returnsToCheckPage = true)

      page.title must include(messages("groupMemberDetailsPremisesAddressList.title"))
      page.select("h1").text() mustEqual messages("groupMemberDetailsPremisesAddressList.heading")
      page.select("legend").text mustEqual messages("groupMemberDetailsPremisesAddressList.question.add")
      page.select(".govuk-hint").text mustEqual messages("groupMemberDetailsPremisesAddressList.hint")
      page.text must include(messages("groupMemberDetailsPremisesAddressList.yesLabel"))
      page.select("form").attr("action") mustEqual "/submit"
      page.text must not include messages("premisesAddressList.message.submit")
    }

    "must offer to return to the check page in the change journey" in new GroupMemberSetup {
      groupMemberDoc(1, returnsToCheckPage = true).select("label[for=addPremisesAddress-no]").text mustEqual
        messages("groupMemberDetailsPremisesAddressList.noLabel")
    }

    "must offer a plain No in the add journey" in new GroupMemberSetup {
      groupMemberDoc(1, returnsToCheckPage = false).select("label[for=addPremisesAddress-no]").text mustEqual messages("site.no")
    }

    "must not show the record count, which comes with the pagination" in new GroupMemberSetup {
      groupMemberDoc(99, returnsToCheckPage = true).text must not include "Showing"
    }

    "must show every address and the limit, with Continue going to the given call, when the list is full" in new GroupMemberSetup {
      val page: Document = groupMemberDoc(maxPremises, returnsToCheckPage = true)

      page.select(".govuk-summary-list__row").size mustBe maxPremises
      page.text must include(messages("groupMemberDetailsPremisesAddressList.max"))
      page.select("input[type=radio]").size mustBe 0
      page.select("a.govuk-button").attr("href") mustEqual "#"
    }

    "must show the group member error when nothing is selected" in new GroupMemberSetup {
      groupMemberDoc(1, returnsToCheckPage = true, groupMemberForm.bind(Map.empty[String, String])).select(".govuk-error-summary").text must include(
        messages("groupMemberDetailsPremisesAddressList.error.required")
      )
    }
  }
}
