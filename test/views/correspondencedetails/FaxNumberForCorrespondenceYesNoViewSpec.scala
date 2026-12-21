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
import forms.correspondencedetails.FaxNumberForCorrespondenceYesNoFormProvider
import models.{CorrespondenceJourney, GroupMembersJourney, Journey}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.scalatest.matchers.must.Matchers.*
import play.api.i18n.Messages
import play.api.mvc.Call
import play.api.test.FakeRequest
import views.html.correspondencedetails.FaxNumberForCorrespondenceYesNoView

class FaxNumberForCorrespondenceYesNoViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    private val view = app.injector.instanceOf[FaxNumberForCorrespondenceYesNoView]

    implicit private val request: play.api.mvc.Request[?] = FakeRequest()

    implicit val messages: Messages =
      app.injector.instanceOf[play.api.i18n.MessagesApi].preferred(request)

    private val formProvider = new FaxNumberForCorrespondenceYesNoFormProvider()

    def render(journey: Journey, call: Call = Call("POST", "/"), data: Option[Map[String, String]] = None): Document = {
      val form = formProvider(journey)
      val html = view(data.fold(form)(d => form.bind(d)), journey, call)(request, messages)
      Jsoup.parse(html.body)
    }

    val doc: Document = render(CorrespondenceJourney)

  }

  "FaxNumberForCorrespondenceYesNoView" - {

    "must render page correctly" in new Setup {

      doc.title must include(messages("faxNumberForCorrespondenceYesNo.title"))

      doc.select("span").select(".govuk-caption-l").text() must include(messages("changeRegistrationDetails.caption"))

      doc.select("h1").select(".govuk-fieldset__heading").text() must include(messages("faxNumberForCorrespondenceYesNo.heading"))

      doc.select("button.govuk-button").text must include(messages("site.continue"))

    }

    "must render the group member copy in the group member journey" in new Setup {

      private val groupMemberDoc = render(GroupMembersJourney, data = Some(Map("value" -> "")))

      groupMemberDoc.title must include(messages("groupMemberDetailsFaxNumberYesNo.title"))

      groupMemberDoc.select("h1").select(".govuk-fieldset__heading").text() mustEqual messages("groupMemberDetailsFaxNumberYesNo.heading")

      groupMemberDoc.select(".govuk-error-summary").text() must include(messages("groupMemberDetailsFaxNumberYesNo.error.required"))
    }

    "must post the form to the given action" in new Setup {

      render(GroupMembersJourney, Call("POST", "/some-action")).select("form").attr("action") mustEqual "/some-action"
    }

    Seq(CorrespondenceJourney, GroupMembersJourney).foreach { journey =>
      s"must have a message for every key it uses in the journey $journey" in new Setup {

        // A key without a message is rendered as the key itself.
        render(journey, data = Some(Map("value" -> ""))).html().toLowerCase must not include "faxnumberyesno."
      }
    }

  }
}
