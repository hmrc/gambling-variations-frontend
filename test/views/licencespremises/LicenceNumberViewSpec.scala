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
import forms.licencespremises.LicenceNumberFormProvider
import models.{GroupMembersJourney, Journey, LicensePremisesJourney}
import models.NormalMode
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.scalatest.matchers.must.Matchers.*
import play.api.mvc.Call
import play.api.test.FakeRequest
import views.html.licencespremises.LicenceNumberView
import play.api.test.Helpers.running

class LicenceNumberViewSpec extends SpecBase {

  trait Setup(journey: Journey) {

    private val application = applicationBuilder().build()

    private val view = application.injector.instanceOf[LicenceNumberView]

    private val form = new LicenceNumberFormProvider()(journey)

    private val html =
      view(
        form,
        journey,
        NormalMode,
        Call("GET", "/")
      )(FakeRequest(), messages(application))

    val document: Document = Jsoup.parse(html.toString)

    val appMessages = messages(application)
  }

  "LicenceNumberView" - {

    "Licence premises journey" - {

      "render the page correctly" in new Setup(LicensePremisesJourney) {

        document.title() must include(
          appMessages(LicensePremisesJourney.messageKey("LicenceNumber.title"))
        )

        document.select("h1").select(".govuk-label--l").text() mustEqual
          appMessages(LicensePremisesJourney.messageKey("LicenceNumber.heading"))

        document.select(".govuk-caption-l").text() mustEqual
          appMessages("changeRegistrationDetails.caption")

        document.select(".govuk-button").text() mustEqual
          appMessages("site.continue")
      }

      "render an error summary when there are form errors" in {

        val application = applicationBuilder().build()

        running(application) {

          val journey = LicensePremisesJourney
          val view = application.injector.instanceOf[LicenceNumberView]

          val form =
            new LicenceNumberFormProvider()(journey)
              .bind(Map("gamblingLicenceNo" -> ""))

          val html =
            view(
              form,
              journey,
              NormalMode,
              Call("GET", "/")
            )(FakeRequest(), messages(application))

          val document = Jsoup.parse(html.toString)

          document.select(".govuk-error-summary").size() mustEqual 1

          document.body().text() must include(
            messages(application)(journey.messageKey("LicenceNumber.error.required"))
          )
        }
      }
    }

    "Group member journey" - {

      "render the group member copy in the " in new Setup(GroupMembersJourney) {

        document.title() must include(
          appMessages(GroupMembersJourney.messageKey("LicenceNumber.title"))
        )

        document.select("h1").select(".govuk-label--l").text() mustEqual
          appMessages(GroupMembersJourney.messageKey("LicenceNumber.heading"))

        document.select(".govuk-caption-l").text() mustEqual
          appMessages("changeRegistrationDetails.caption")
      }

      "render an error summary when there are form errors" in {

        val application = applicationBuilder().build()

        running(application) {

          val journey = GroupMembersJourney
          val view = application.injector.instanceOf[LicenceNumberView]

          val form =
            new LicenceNumberFormProvider()(journey)
              .bind(Map("gamblingLicenceNo" -> ""))

          val html =
            view(
              form,
              journey,
              NormalMode,
              Call("GET", "/")
            )(FakeRequest(), messages(application))

          val document = Jsoup.parse(html.toString)

          document.select(".govuk-error-summary").size() mustEqual 1

          document.body().text() must include(
            messages(application)(journey.messageKey("LicenceNumber.error.required"))
          )
        }
      }
    }
  }
}
