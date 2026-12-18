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
import forms.licencespremises.PremisesNotCoveredYesNoFormProvider
import models.{GroupMembersJourney, LicensePremisesJourney, NormalMode}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.running
import views.html.licencespremises.PremisesNotCoveredYesNoView

class PremisesNotCoveredYesNoViewSpec extends SpecBase {

  private val form = new PremisesNotCoveredYesNoFormProvider()(LicensePremisesJourney)

  "PremisesNotCoveredYesNoView" - {

    "render the page correctly" in {

      val application = applicationBuilder().build()

      running(application) {

        val view = application.injector.instanceOf[PremisesNotCoveredYesNoView]

        val html = view(form, LicensePremisesJourney, NormalMode, Call("GET", "/"))(FakeRequest(), messages(application))

        val document: Document = Jsoup.parse(html.toString)

        document.title() must include(
          messages(application)("premisesNotCoveredYesNo.title")
        )

        document.select("h1").select(".govuk-fieldset__heading").text() mustEqual
          messages(application)("premisesNotCoveredYesNo.heading")

        document.select("span").select(".govuk-caption-l").text() mustEqual
          messages(application)("changeRegistrationDetails.caption")

        document.getElementById("value").attr("value") mustEqual "true"

        document.getElementById("value-no").attr("value") mustEqual "false"

        document.select(".govuk-button").text() mustEqual
          messages(application)("site.continue")
      }
    }

    "render an error summary when there are form errors" in {

      val application = applicationBuilder().build()

      running(application) {

        val view = application.injector.instanceOf[PremisesNotCoveredYesNoView]

        val boundForm = form.bind(Map("value" -> ""))

        val html = view(boundForm, LicensePremisesJourney, NormalMode, Call("GET", "/"))(FakeRequest(), messages(application))

        val document: Document = Jsoup.parse(html.toString)

        document.select(".govuk-error-summary").size() mustEqual 1

        document.body().text() must include(
          messages(application)("premisesNotCoveredYesNo.error.required")
        )
      }
    }

    "render the group member copy in the group member journey" in {

      val application = applicationBuilder().build()

      running(application) {

        val view = application.injector.instanceOf[PremisesNotCoveredYesNoView]

        val boundForm = new PremisesNotCoveredYesNoFormProvider()(GroupMembersJourney).bind(Map("value" -> ""))

        val html = view(boundForm, GroupMembersJourney, NormalMode, Call("GET", "/"))(FakeRequest(), messages(application))

        val document: Document = Jsoup.parse(html.toString)

        document.title() must include(
          messages(application)("groupMemberDetailsPremisesNotCoveredYesNo.title")
        )

        document.select("h1").select(".govuk-fieldset__heading").text() mustEqual
          messages(application)("groupMemberDetailsPremisesNotCoveredYesNo.heading")

        document.select(".govuk-hint").text() mustEqual
          messages(application)("groupMemberDetailsPremisesNotCoveredYesNo.hint")

        document.select(".govuk-error-summary").text() must include(
          messages(application)("groupMemberDetailsPremisesNotCoveredYesNo.error.required")
        )
      }
    }

    "post the form to the given action" in {

      val application = applicationBuilder().build()

      running(application) {

        val view = application.injector.instanceOf[PremisesNotCoveredYesNoView]

        val html = view(form, GroupMembersJourney, NormalMode, Call("POST", "/some-action"))(FakeRequest(), messages(application))

        Jsoup.parse(html.toString).select("form").attr("action") mustEqual "/some-action"
      }
    }

    Seq(LicensePremisesJourney, GroupMembersJourney).foreach { journey =>
      s"have a message for every key it uses in the journey $journey" in {

        val application = applicationBuilder().build()

        running(application) {

          val view = application.injector.instanceOf[PremisesNotCoveredYesNoView]

          val boundForm = new PremisesNotCoveredYesNoFormProvider()(journey).bind(Map("value" -> ""))

          val html = view(boundForm, journey, NormalMode, Call("GET", "/"))(FakeRequest(), messages(application))

          // A key without a message is rendered as the key itself. The keys of the Licences and Premises journey start in lower case.
          html.toString.toLowerCase must not include "premisesnotcoveredyesno."
        }
      }
    }
  }
}
