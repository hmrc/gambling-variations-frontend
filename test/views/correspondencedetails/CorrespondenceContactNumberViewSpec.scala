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

package views.correspondencedetails

import base.SpecBase
import forms.businesscontactdetails.BusinessContactNumberFormProvider
import models.{Journey, NormalMode}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.scalatest.matchers.must.Matchers.*
import play.api.i18n.Messages
import play.api.test.FakeRequest
import views.html.correspondencedetails.CorrespondenceContactNumberView
import models.Journey.{CorrespondenceJourney, GroupMembersJourney}
import play.api.mvc.Call

class CorrespondenceContactNumberViewSpec extends SpecBase {

  private val call: Call = Call("POST", "/")

  private val journeys: Seq[Journey] = Seq(GroupMembersJourney, CorrespondenceJourney)

  trait Setup {

    val application = applicationBuilder().build()

    val view =
      application.injector.instanceOf[CorrespondenceContactNumberView]

    implicit val request: play.api.mvc.Request[?] = FakeRequest()

    implicit val messages: Messages =
      application.injector
        .instanceOf[play.api.i18n.MessagesApi]
        .preferred(request)

    val form =
      new BusinessContactNumberFormProvider()("groupMemberDetailsContactNumber")

    def render(journey: Journey): Document = {
      val html = view(
        form,
        journey,
        NormalMode,
        call
      )(request, messages)

      Jsoup.parse(html.toString)
    }
  }

  "CorrespondenceContactNumberView" - {

    journeys.foreach { journey =>

      s"render the page correctly for $journey" in new Setup {

        val doc = render(journey)

        val expectedTitle =
          messages(journey.messageKey("ContactNumber.title"))

        val expectedHeading =
          messages(journey.messageKey("ContactNumber.heading"))

        doc.title must include(expectedTitle)

        doc.select(".govuk-caption-l").text() mustEqual
          messages("changeRegistrationDetails.caption")

        doc.select("h1.govuk-heading-l").text() mustEqual expectedHeading

        doc.select("button.govuk-button").text() mustEqual
          messages("site.continue")
      }

      s"render the phone number and mobile number fields for $journey" in new Setup {

        val doc = render(journey)

        doc.select("#phoneNumber").size mustBe 1
        doc.select("#mobileNumber").size mustBe 1

        doc.select("#phoneNumber").attr("autocomplete") mustEqual "tel"
        doc.select("#mobileNumber").attr("autocomplete") mustEqual "tel"

        doc.select("#phoneNumber").attr("inputmode") mustEqual "tel"
        doc.select("#mobileNumber").attr("inputmode") mustEqual "tel"
      }

      s"render the correct labels for $journey" in new Setup {

        val doc = render(journey)

        doc.select("label[for=phoneNumber]").text() mustEqual
          messages(journey.messageKey("ContactNumber.phoneNumber"))

        doc.select("label[for=mobileNumber]").text() mustEqual
          messages(journey.messageKey("ContactNumber.mobileNumber"))
      }

      s"render the explanatory paragraph for $journey" in new Setup {

        val doc = render(journey)

        val expectedParagraph =
          messages(journey.messageKey("ContactNumber.p1"))

        doc.select("main p").text() must include(expectedParagraph)
      }

      s"render the error summary for $journey" in new Setup {

        val formWithErrors =
          form.withError(
            "phoneNumber",
            journey.messageKey("ContactNumber.error.phoneNumber.required")
          )

        val html = view(
          formWithErrors,
          journey,
          NormalMode,
          call
        )(request, messages)

        val doc = Jsoup.parse(html.toString)

        doc.select(".govuk-error-summary").size mustBe 1

        doc.select(".govuk-error-summary__list a").text() must include(
          messages(journey.messageKey("ContactNumber.error.phoneNumber.required"))
        )
      }

      s"not render an error summary when there are no errors for $journey" in new Setup {

        val doc = render(journey)

        doc.select(".govuk-error-summary").size mustBe 0
      }

      s"have a message for every key it uses in $journey" in new Setup {

        val doc = render(journey)

        val expectedTitle =
          messages(journey.messageKey("ContactNumber.title"))

        val expectedHeading =
          messages(journey.messageKey("ContactNumber.heading"))

        doc.title must include(expectedTitle)

        doc.select("h1.govuk-heading-l").text() mustEqual expectedHeading

        doc.text() must not include regex(
          ".*(?i)(contactNumber\\.(title|heading|p1|phoneNumber|mobileNumber)).*"
        )
      }
    }
  }
}
