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

package views.shared

import base.SpecBase
import forms.shared.RegistrationNumberFormProvider
import models.GroupMembersJourney
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.data.Form
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import views.html.shared.TextInputView

class TextInputViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    val view: TextInputView =
      app.injector.instanceOf[TextInputView]

    val inputKey = "AssociatedRegNumber"

    val hintKey = "AssociatedRegNumber.hint"

    val formProvider = new RegistrationNumberFormProvider()

    val form: Form[String] =
      formProvider()(GroupMembersJourney, inputKey)

    val request: FakeRequest[AnyContentAsEmpty.type] = FakeRequest()

    val messages: Messages =
      app.injector.instanceOf[MessagesApi].preferred(request)

    val call = play.api.mvc.Call("POST", "/test")

    def render(
      f: Form[String] = form,
      hint: Option[String] = None
    ): Document =
      Jsoup.parse(
        view(
          f,
          GroupMembersJourney,
          inputKey,
          call,
          hint
        )(request, messages).body
      )
  }

  "TextInputView" - {

    "must render the page correctly" in new Setup {

      val doc: Document = render()

      doc.select(".govuk-caption-l").text mustEqual
        messages("changeRegistrationDetails.caption")

      doc.select("h1.govuk-label-wrapper").size() mustEqual 1

      doc.select("button.govuk-button").text mustEqual
        messages("site.continue")

      doc.select(".govuk-error-summary").size() mustEqual 0

      doc.select("form").attr("action") mustEqual call.url
    }

    "must render the correct page title and heading" in new Setup {

      val doc: Document = render()

      doc.select("label.govuk-label").text mustEqual
        messages(GroupMembersJourney.messageKey(s"$inputKey.heading"))

      doc.title must include(
        messages(GroupMembersJourney.messageKey(s"$inputKey.title"))
      )
    }

    "must render the input field" in new Setup {

      val doc: Document = render()

      doc.select("#value").size() mustEqual 1

      doc.select("#value").attr("type") mustEqual "text"
    }

    "must not render a hint when no hint is provided" in new Setup {

      val doc: Document = render()

      doc.select(".govuk-hint").size() mustEqual 0
    }

    "must render the hint when a hint is provided" in new Setup {

      val doc: Document = render(hint = Some(hintKey))

      doc.select(".govuk-hint").text mustEqual
        messages(GroupMembersJourney.messageKey(hintKey))
    }

    "must populate the input field when a previous answer exists" in new Setup {

      val doc = render(form.fill("XRM00000000574"))

      doc.select("#value").attr("value") mustEqual "XRM00000000574"
    }

    "must render the error summary and field error when the input is invalid" in new Setup {

      val doc: Document = render(form.bind(Map("value" -> "")))

      val errorMessage =
        messages(GroupMembersJourney.messageKey(s"$inputKey.error.required"))

      doc.title must startWith(messages("error.title.prefix"))

      doc.select(".govuk-error-summary__list a").attr("href") mustEqual "#value"

      doc.select(".govuk-error-summary__list a").text mustEqual errorMessage

      doc.select(".govuk-error-message").text must include(errorMessage)
    }
  }
}
