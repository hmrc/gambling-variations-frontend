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
import models.Address
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.scalatest.matchers.must.Matchers.*
import play.api.i18n.Messages
import play.api.test.FakeRequest
import play.twirl.api.HtmlFormat
import views.html.CheckAddressFormatView

class CheckAddressFormatViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    val view: CheckAddressFormatView = app.injector.instanceOf[CheckAddressFormatView]

    implicit val request: play.api.mvc.Request[?] = FakeRequest()

    implicit val messages: Messages =
      app.injector.instanceOf[play.api.i18n.MessagesApi].preferred(request)

  }

  "CheckAddressFormatView" - {

    "must render page correctly when navigated to from premises address" in new Setup {
      private val address = Address("line 1", Some("line 2"), Some("line 3"), Some("town"), Some("SE0 0AA"), Some("country"))
      private val url = controllers.licencespremises.routes.PremisesAddressLookupController.initialise(Some(0)).url
      private def html = view("id", address, url)(request, messages)

      val doc: Document = Jsoup.parse(html.body)

      doc.title must include(messages("checkAddressFormat.title"))

      doc.select("h1").select(".govuk-heading-l").text() must include(messages("checkAddressFormat.heading"))
      doc.select("p").select(".govuk-body").text()       must include(messages("checkAddressFormat.body"))
      doc.select("p").select(".govuk-body").text()       must include(messages("checkAddressFormat.link.prelude"))
      doc.select("p").select(".govuk-body").text()       must include(messages("line 1"))
      doc.select("p").select(".govuk-body").text()       must include(messages("line 2"))
      doc.select("p").select(".govuk-body").text()       must include(messages("line 3"))
      doc.select("p").select(".govuk-body").text()       must include(messages("town"))
      doc.select("p").select(".govuk-body").text()       must include(messages("SE0 0AA"))

      doc.select(".govuk-button").text must include(messages("checkAddressFormat.submit"))

    }
  }
}
