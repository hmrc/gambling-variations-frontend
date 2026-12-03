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

package views

import base.SpecBase
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.i18n.Messages
import play.api.test.FakeRequest
import views.html.ChangesSubmittedView

class ChangesSubmittedViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    val view = app.injector.instanceOf[ChangesSubmittedView]
    val request: play.api.mvc.Request[?] = FakeRequest()
    val homeUrl = "http://localhost:10400/manage-gambling-tax/manage-your-machine-games-duty/"
    val ackRef = "ABCD 1234 EFGH 5678"
    val messages: Messages = app.injector.instanceOf[play.api.i18n.MessagesApi].preferred(request)
    val doc: Document = Jsoup.parse(view(homeUrl, ackRef)(request, messages).body)
  }

  "ChangesSubmittedView" - {

    "must have the page title with the caption" in new Setup {
      doc.title must include(messages("changesSubmitted.panel.title"))
      doc.title must include(messages("changeRegistrationDetails.caption"))
    }

    "must show the panel with the acknowledgement reference" in new Setup {
      doc.select(".govuk-panel__title").text mustBe messages("changesSubmitted.panel.title")
      doc.select(".govuk-panel__body").text mustBe messages("changesSubmitted.panel.p1") + " " + ackRef
    }

    "must show what happens next" in new Setup {
      doc.select(".govuk-heading-m").text mustBe messages("changesSubmitted.heading")
      doc.select(".govuk-body").get(0).text mustBe messages("changesSubmitted.p1")
      doc.select(".govuk-body").get(1).text mustBe messages("changesSubmitted.p2")
    }

    "must link back to manage your Machine Games Duty" in new Setup {
      val link = doc.select(".changes-registration-page-link a")
      link.text mustBe messages("changeRegistrationDetails.change-registration.link")
      link.attr("href") mustBe homeUrl
    }

    "must not show a back link or an error summary" in new Setup {
      doc.select(".govuk-back-link").size mustBe 0
      doc.select(".govuk-error-summary").size mustBe 0
    }
  }
}
