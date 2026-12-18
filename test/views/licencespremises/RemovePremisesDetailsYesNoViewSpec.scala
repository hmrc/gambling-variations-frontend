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
import controllers.licencespremises.routes
import forms.licencespremises.RemovePremisesDetailsYesNoFormProvider
import models.{GroupMembersJourney, LicensePremisesJourney}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.running
import views.html.licencespremises.RemovePremisesDetailsYesNoView

class RemovePremisesDetailsYesNoViewSpec extends SpecBase {

  private val form = new RemovePremisesDetailsYesNoFormProvider()(LicensePremisesJourney)

  "RemovePremisesDetailsYesNoView" - {

    "render the page correctly" in {

      val application = applicationBuilder().build()

      running(application) {

        val view = application.injector.instanceOf[RemovePremisesDetailsYesNoView]

        val html = view(
          form,
          LicensePremisesJourney,
          routes.RemovePremisesDetailsYesNoController.onSubmit()
        )(FakeRequest(), messages(application))

        val document: Document = Jsoup.parse(html.toString)

        document.title() must include(
          messages(application)("removePremisesDetailsYesNo.title")
        )

        document.select("h1").text() mustEqual
          messages(application)("removePremisesDetailsYesNo.heading")

        document.body().text() must include(
          messages(application)("changeRegistrationDetails.caption")
        )

        document.body().text() must include(
          messages(application)("removePremisesDetailsYesNo.p1")
        )

        document.body().text() must include(
          messages(application)("removePremisesDetailsYesNo.confirmationPrompt")
        )

        document.getElementById("value").attr("value") mustEqual "true"

        document.getElementById("value-no").attr("value") mustEqual "false"
      }
    }

    "render an error summary when there are form errors" in {

      val application = applicationBuilder().build()

      running(application) {

        val view = application.injector.instanceOf[RemovePremisesDetailsYesNoView]

        val boundForm = form.bind(Map("value" -> ""))

        val html = view(
          boundForm,
          LicensePremisesJourney,
          routes.RemovePremisesDetailsYesNoController.onSubmit()
        )(FakeRequest(), messages(application))

        val document: Document = Jsoup.parse(html.toString)

        document.select(".govuk-error-summary").size() mustEqual 1

        document.body().text() must include(
          messages(application)("removePremisesDetailsYesNo.error.required")
        )
      }
    }

    "render the group member copy in the group member journey" in {

      val application = applicationBuilder().build()

      running(application) {

        val view = application.injector.instanceOf[RemovePremisesDetailsYesNoView]
        val boundForm = new RemovePremisesDetailsYesNoFormProvider()(GroupMembersJourney).bind(Map("value" -> ""))
        val document = Jsoup.parse(view(boundForm, GroupMembersJourney, Call("POST", "/some-action"))(FakeRequest(), messages(application)).toString)

        document.title() must include(messages(application)("groupMemberDetailsRemovePremisesDetailsYesNo.title"))
        document.select("h1").text() mustEqual messages(application)("groupMemberDetailsRemovePremisesDetailsYesNo.heading")
        document.body().text() must include(messages(application)("groupMemberDetailsRemovePremisesDetailsYesNo.p1"))
        document.select("legend").text() mustEqual messages(application)("groupMemberDetailsRemovePremisesDetailsYesNo.confirmationPrompt")
        document.select(".govuk-error-summary__list a").text() mustEqual
          messages(application)("groupMemberDetailsRemovePremisesDetailsYesNo.error.required")
        document.select("form").attr("action") mustEqual "/some-action"
      }
    }

    Seq(LicensePremisesJourney, GroupMembersJourney).foreach { journey =>
      s"have a message for every key it uses in the journey $journey" in {

        val application = applicationBuilder().build()

        running(application) {
          val boundForm = new RemovePremisesDetailsYesNoFormProvider()(journey).bind(Map("value" -> ""))
          val view = application.injector.instanceOf[RemovePremisesDetailsYesNoView]
          val html = view(boundForm, journey, Call("GET", "/"))(FakeRequest(), messages(application))

          // A key without a message is rendered as the key itself. The keys of the Licences and Premises journey start in lower case.
          html.toString.toLowerCase must not include "removepremisesdetailsyesno."
        }
      }
    }
  }
}
