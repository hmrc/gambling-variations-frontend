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

package views.components

import base.SpecBase
import forms.mappings.Mappings
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.data.Forms.tuple
import play.api.data.{Form, FormError, Forms}
import play.api.i18n.{Messages, MessagesApi}
import play.api.test.FakeRequest
import views.html.components.MainErrorSummary

import scala.jdk.CollectionConverters.*

class MainErrorSummarySpec extends SpecBase with Mappings {

  trait Setup {
    private val app = applicationBuilder().build()

    val summary: MainErrorSummary = app.injector.instanceOf[MainErrorSummary]

    val messages: Messages = app.injector.instanceOf[MessagesApi].preferred(FakeRequest())

    def formWithErrors(errors: FormError*): Form[?] =
      errors.foldLeft(Form("value" -> Forms.text))(_.withError(_))

    def dateFormWithErrors(errors: FormError*): Form[?] = {
      val dateForm = Form(tuple("value" -> localDate("invalid", "allRequired", "twoRequired", "required")(messages), "other" -> Forms.text))
      errors.foldLeft(dateForm)(_.withError(_))
    }

    def render(form: Form[?], errorLinkOverrides: Map[String, String] = Map.empty): Document =
      Jsoup.parse(summary(form, errorLinkOverrides)(messages).body)

    def links(doc: Document): Seq[(String, String)] =
      doc.select(".govuk-error-summary__list a").asScala.toSeq.map(a => a.attr("href") -> a.text)
  }

  "MainErrorSummary" - {

    "must render nothing when the form has no errors" in new Setup {
      render(formWithErrors()).select(".govuk-error-summary").size() mustEqual 0
    }

    "must link the first error to the input with the key of the error" in new Setup {
      val doc: Document = render(formWithErrors(FormError("value", "first"), FormError("value", "second")))

      links(doc) mustEqual Seq("#value" -> "first")
    }

    "must link to the input given in errorLinkOverrides" in new Setup {
      val doc: Document = render(formWithErrors(FormError("value", "error")), Map("value" -> "value_0"))

      links(doc) mustEqual Seq("#value_0" -> "error")
    }

    "for a date field" - {

      "must link to the first part that has an error, and show only the error of the field" in new Setup {
        val doc: Document = render(
          dateFormWithErrors(
            FormError("value", "date error"),
            FormError("value.year", "year error"),
            FormError("value.month", "month error")
          )
        )

        links(doc) mustEqual Seq("#value.month" -> "date error")
      }

      "must link to the day input when no part has an error" in new Setup {
        val doc: Document = render(dateFormWithErrors(FormError("value", "date error")))

        links(doc) mustEqual Seq("#value.day" -> "date error")
      }

      "must link to the input given in errorLinkOverrides" in new Setup {
        val doc: Document = render(
          dateFormWithErrors(FormError("value", "date error"), FormError("value.month", "month error")),
          Map("value" -> "value.year")
        )

        links(doc) mustEqual Seq("#value.year" -> "date error")
      }

      "must link another field to the input with the key of the error" in new Setup {
        val doc: Document = render(dateFormWithErrors(FormError("other", "other error")))

        links(doc) mustEqual Seq("#other" -> "other error")
      }
    }
  }
}
