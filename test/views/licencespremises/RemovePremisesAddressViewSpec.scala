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
import forms.licencespremises.RemovePremisesAddressFormProvider
import models.{Address, GroupMembersJourney, Journey, LicensePremisesJourney, NormalMode}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.select.Elements
import play.api.i18n.Messages
import play.api.mvc.Call
import play.api.test.FakeRequest
import utils.AddressFormatter
import views.html.licencespremises.RemovePremisesAddressView

class RemovePremisesAddressViewSpec extends SpecBase {

  private val chosenAddress: Address = Address(
    address1 = "Flat 1",
    address2 = Some("10 Market Calle"),
    address3 = Some("Madrid"),
    address4 = None,
    postcode = Some("28085"),
    country  = None
  )

  private val call: Call = Call("GET", "/")

  trait Setup {
    val application = applicationBuilder().build()

    val view = application.injector.instanceOf[RemovePremisesAddressView]

    implicit val request: play.api.mvc.Request[?] = FakeRequest()

    implicit val messages: Messages =
      application.injector
        .instanceOf[play.api.i18n.MessagesApi]
        .preferred(request)

    def render(journey: Journey): Document = {
      val journeyForm = new RemovePremisesAddressFormProvider()(journey)

      val html = view(
        journeyForm,
        journey,
        NormalMode,
        chosenAddress,
        call
      )(request, messages)

      Jsoup.parse(html.toString)
    }
  }

  "RemovePremisesAddressView" - {

    "render the page correctly for the licence premises journey" in new Setup {

      val doc = render(LicensePremisesJourney)

      val expectedTitle =
        messages(LicensePremisesJourney.messageKey("RemovePremisesAddress.title"))

      val expectedHeading =
        messages(LicensePremisesJourney.messageKey("RemovePremisesAddress.heading"))

      doc.title must include(expectedTitle)

      doc.select(".govuk-caption-l").text() mustEqual
        messages("changeRegistrationDetails.caption")

      doc.select(".govuk-hint").text() must include(
        "Flat 1 10 Market Calle"
      )

      val legend: Elements = doc.select("legend.govuk-fieldset__legend")

      legend.text() mustEqual expectedHeading

      doc.select("button.govuk-button").text() mustEqual
        messages("site.continue")
    }

    "render the page correctly for the group members journey" in new Setup {

      val doc = render(GroupMembersJourney)

      val expectedTitle =
        messages(GroupMembersJourney.messageKey("RemovePremisesAddress.title"))

      val expectedHeading =
        messages(GroupMembersJourney.messageKey("RemovePremisesAddress.heading"))

      doc.title must include(expectedTitle)

      doc.select(".govuk-caption-l").text() mustEqual
        messages("changeRegistrationDetails.caption")

      doc.select(".govuk-hint").text() must include(
        "Flat 1 10 Market Calle"
      )

      val legend: Elements = doc.select("legend.govuk-fieldset__legend")

      legend.text() mustEqual expectedHeading

      doc.select("button.govuk-button").text() mustEqual
        messages("site.continue")
    }

    "render the premises address correctly" in new Setup {

      val doc = render(LicensePremisesJourney)

      val addressLines: Seq[String] = AddressFormatter.format(chosenAddress)

      val renderedAddress: String =
        doc.select(".govuk-hint").text()

      addressLines.foreach { line =>
        renderedAddress must include(line)
      }
    }

    Journey.values.foreach { journey =>
      s"have a message for every key it uses in the journey $journey" in new Setup {

        val doc = render(journey)

        val expectedTitle =
          messages(journey.messageKey("RemovePremisesAddress.title"))

        val expectedHeading =
          messages(journey.messageKey("RemovePremisesAddress.heading"))

        doc.title must include(expectedTitle)

        doc.select("legend.govuk-fieldset__legend").text() mustEqual
          expectedHeading

        doc.text() must not include "RemovePremisesAddress.title"
        doc.text() must not include "RemovePremisesAddress.heading"
        doc.text() must not include "removePremisesAddress."
        doc.text() must not include "licenceDetailsremovePremisesAddress."
        doc.text() must not include "groupMemberDetailsremovePremisesAddress."
      }
    }
  }
}
