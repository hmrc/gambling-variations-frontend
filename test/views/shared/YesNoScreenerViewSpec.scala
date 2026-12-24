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
import forms.shared.YesNoScreenerFormProvider
import models.GroupMembersJourney
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.data.Form
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import views.html.shared.YesNoScreenerView

import scala.jdk.CollectionConverters.*

class YesNoScreenerViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    val view: YesNoScreenerView =
      app.injector.instanceOf[YesNoScreenerView]

    val formProvider = new YesNoScreenerFormProvider()

    val screenerKey = "AssociatedRegNumberScreener"
    val regNumber = "123456"

    val form: Form[Boolean] =
      formProvider(GroupMembersJourney, screenerKey)

    val request: FakeRequest[AnyContentAsEmpty.type] = FakeRequest()

    val messages: Messages =
      app.injector.instanceOf[MessagesApi].preferred(request)

    def render(f: Form[Boolean] = form, headingArgs: Seq[String] = Seq.empty): Document =
      Jsoup.parse(
        view(
          f,
          GroupMembersJourney,
          screenerKey,
          play.api.mvc.Call("POST", "/test"),
          headingArgs
        )(request, messages).body
      )
  }

  "YesNoScreenerView" - {

    "must render the page correctly" in new Setup {

      val doc: Document = render()

      doc.select(".govuk-caption-l").text mustEqual
        messages("changeRegistrationDetails.caption")

      doc.select("h1.govuk-fieldset__heading").size() mustEqual 1

      doc.select("button.govuk-button").text mustEqual
        messages("site.continue")

      doc.select(".govuk-error-summary").size() mustEqual 0
    }

    "must render the Yes and No options with nothing selected" in new Setup {

      val doc: Document = render()

      doc.select(".govuk-radios__item .govuk-label").asScala.map(_.text).toSeq mustEqual
        Seq(messages("site.yes"), messages("site.no"))

      doc.select(".govuk-radios__input").asScala.map(_.attr("value")).toSeq mustEqual
        Seq("true", "false")

      doc.select(".govuk-radios__input[checked]") mustBe empty
    }

    Seq(true, false).foreach { answer =>
      s"must select the previous answer when it is $answer" in new Setup {

        render(form.fill(answer))
          .select(".govuk-radios__input[checked]")
          .asScala
          .map(_.attr("value"))
          .toSeq mustEqual Seq(answer.toString)
      }
    }

    "must render the error summary and field error when nothing is selected" in new Setup {

      val doc: Document = render(form.bind(Map("value" -> "")))

      val errorMessage =
        messages("groupMemberDetailsAssociatedRegNumberScreener.error.required")

      doc.title must startWith(messages("error.title.prefix"))

      doc.select(".govuk-error-summary__list a").attr("href") mustEqual "#value"

      doc.select(".govuk-error-summary__list a").text mustEqual errorMessage

      doc.select(".govuk-error-message").text must include(errorMessage)
    }

    "must render the heading with dynamic content" in new Setup {

      val doc: Document = render(
        headingArgs = Seq(regNumber)
      )

      val expectedHeading =
        messages(
          GroupMembersJourney.messageKey(s"$screenerKey.heading"),
          regNumber
        )

      doc.select("h1.govuk-fieldset__heading").text mustEqual expectedHeading
    }
  }
}
