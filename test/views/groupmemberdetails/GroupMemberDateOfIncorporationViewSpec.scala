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

package views.groupmemberdetails

import base.SpecBase
import forms.groupmemberdetails.GroupMemberDateOfIncorporationFormProvider
import models.{CheckMode, Mode, NormalMode}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.data.Form
import play.api.i18n.Messages
import play.api.test.FakeRequest
import play.api.test.Helpers.running
import views.html.groupmemberdetails.GroupMemberDateOfIncorporationView

import java.time.LocalDate

class GroupMemberDateOfIncorporationViewSpec extends SpecBase {
  "GroupMemberDateOfIncorporationView" - {

    val mode = NormalMode
    val index = "0"

    "render the caption, heading, hint and date fields from the design" in {
      val application = applicationBuilder().build()
      running(application) {
        val view = application.injector.instanceOf[GroupMemberDateOfIncorporationView]
        val form = new GroupMemberDateOfIncorporationFormProvider()()(messages(application))
        val document = Jsoup.parse(view(form, mode, index)(FakeRequest(), messages(application)).toString)

        document.select(".govuk-caption-l").text() mustEqual "Change registration details"
        document.select("h1").text() mustEqual "When was the group member’s date of incorporation?"
        document.title() must include("When was the group member’s date of incorporation?")
        document.title() must include("Change registration details")
        document.select("#value-hint").text() mustEqual "For example, 27 3 2007"
        document.select(".govuk-date-input label").eachText().toArray.toSeq mustEqual Seq("Day", "Month", "Year")
        Seq("day", "month", "year").foreach { part =>
          val input = document.getElementById(s"value.$part")
          input.attr("name") mustEqual s"value.$part"
          input.attr("value") mustEqual ""
        }
        document.select("form").attr("action") mustEqual
          controllers.groupmemberdetails.routes.GroupMemberDateOfIncorporationController.onSubmit("0", NormalMode).url
        document.select(".govuk-button").text() mustEqual "Continue"

        val errors = form.bind(Map("value.day" -> "", "value.month" -> "", "value.year" -> ""))
        val errorDocument = Jsoup.parse(view(errors, mode, index)(FakeRequest(), messages(application)).toString)
        errorDocument.select(".govuk-error-summary").size() mustEqual 1
        errorDocument.select(".govuk-error-summary a").attr("href") mustEqual "#value.day"
        errorDocument.select("#value-hint").text() mustEqual "For example, 27 3 2007"
      }
    }

    "render the exact validation messages in the summary and beside the date input" in {
      val application = applicationBuilder().build()
      running(application) {
        val view = application.injector.instanceOf[GroupMemberDateOfIncorporationView]
        val form = new GroupMemberDateOfIncorporationFormProvider()()(messages(application))
        val cases = Seq(
          ("", "", "", "Enter a date of incorporation for the group member"),
          ("", "3", "2007", "Date of incorporation must include a day"),
          ("27", "", "2007", "Date of incorporation must include a month"),
          ("27", "3", "", "Date of incorporation must include a year"),
          ("", "", "2007", "Date of incorporation must include a day and a month"),
          ("27", "", "", "Date of incorporation must include a month and a year"),
          ("", "3", "", "Date of incorporation must include a day and a year"),
          ("31", "4", "2007", "Date of incorporation must be a real date"),
          ("27", "3", "20077", "Date of incorporation must be a real date"),
          ("001", "3", "2007", "Date of incorporation must be a real date"),
          ("27", "003", "2007", "Date of incorporation must be a real date")
        )
        cases.foreach { case (day, month, year, expected) =>
          val boundForm = form.bind(Map("value.day" -> day, "value.month" -> month, "value.year" -> year))
          val document = Jsoup.parse(view(boundForm, mode, index)(FakeRequest(), messages(application)).toString)
          withClue(s"Date $day/$month/$year: ") {
            document.select(".govuk-error-summary a").text() mustEqual expected
            document.select(".govuk-error-message").text() mustEqual s"Error: $expected"
            document.select("#value-hint").text() mustEqual "For example, 27 3 2007"
          }
        }
      }
    }

    "report invalid fields before missing fields and highlight only the invalid fields" in {
      val application = applicationBuilder().build()
      running(application) {
        val view = application.injector.instanceOf[GroupMemberDateOfIncorporationView]
        val form = new GroupMemberDateOfIncorporationFormProvider()()(messages(application))
        val cases = Seq(
          ("$$", "me", "", Seq("day", "month")),
          ("32", "3", "", Seq("day")),
          ("27", "13", "", Seq("month")),
          ("27", "13", "2007", Seq("month"))
        )
        cases.foreach { case (day, month, year, invalidFields) =>
          val boundForm = form.bind(Map("value.day" -> day, "value.month" -> month, "value.year" -> year))
          val document = Jsoup.parse(view(boundForm, mode, index)(FakeRequest(), messages(application)).toString)
          val highlightedFields =
            Seq("day", "month", "year").filter(part => document.getElementById(s"value.$part").hasClass("govuk-input--error"))
          withClue(s"Date $day/$month/$year: ") {
            document.select(".govuk-error-summary a").size() mustEqual 1
            document.select(".govuk-error-summary a").text() mustEqual "Date of incorporation must be a real date"
            document.select(".govuk-error-summary a").attr("href") mustEqual s"#value.${invalidFields.head}"
            document.select(".govuk-error-message").text() mustEqual "Error: Date of incorporation must be a real date"
            highlightedFields mustEqual invalidFields
          }
        }
      }
    }
  }

  private def render(form: Messages => Form[LocalDate], mode: Mode, index: String): Document = {
    val application = applicationBuilder().build()
    running(application) {
      implicit val msgs: Messages = messages(application)
      val view = application.injector.instanceOf[GroupMemberDateOfIncorporationView]
      Jsoup.parse(view(form(msgs), mode, index)(FakeRequest(), msgs).toString)
    }
  }

  private def emptyForm(msgs: Messages): Form[LocalDate] = new GroupMemberDateOfIncorporationFormProvider()()(msgs)

  private def boundForm(day: String, month: String, year: String)(msgs: Messages): Form[LocalDate] =
    emptyForm(msgs).bind(Map("value.day" -> day, "value.month" -> month, "value.year" -> year))

  "GroupMemberDateOfIncorporationView" - {

    "must show the question as the page heading, with the caption" in {
      val document = render(emptyForm, NormalMode, "0")

      document.title() must startWith("When was the group member’s date of incorporation? - Change registration details - ")
      document.select("h1").text() mustBe "When was the group member’s date of incorporation?"
      document.select(".govuk-caption-l").text() mustBe "Change registration details"
    }

    "must show a date in the hint" in {
      render(emptyForm, NormalMode, "0").getElementById("value-hint").text() mustBe "For example, 27 3 2007"
    }

    "must show day, month and year fields and a Continue button" in {
      val document = render(emptyForm, NormalMode, "0")

      Seq("value.day", "value.month", "value.year").foreach(id => Option(document.getElementById(id)) mustBe defined)
      document.select("button.govuk-button").text() mustBe "Continue"
      document.select(".govuk-error-summary").size() mustBe 0
    }

    "must post to the add journey's URL in NormalMode" in {
      val document = render(emptyForm, NormalMode, "0")

      document.select("form").attr("action") mustBe
        controllers.groupmemberdetails.routes.GroupMemberDateOfIncorporationController.onSubmit("0", NormalMode).url
      document.select("form").attr("autocomplete") mustBe "off"
    }

    "must post to the change journey's URL in CheckMode" in {
      render(emptyForm, CheckMode, "0100001762").select("form").attr("action") mustBe
        controllers.groupmemberdetails.routes.GroupMemberDateOfIncorporationController.onSubmit("0100001762", CheckMode).url
    }

    "must show the error for a date that does not exist" in {
      render(boundForm("31", "9", "2024"), NormalMode, "0").select(".govuk-error-summary a").text() mustBe
        "Date of incorporation must be a real date"
    }
  }

}
