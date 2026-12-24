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
import forms.groupmemberdetails.GroupMemberDateOfLeavingFormProvider
import models.NormalMode
import org.jsoup.Jsoup
import play.api.i18n.Messages
import play.api.test.FakeRequest
import play.api.test.Helpers.running
import views.html.groupmemberdetails.GroupMemberDateOfLeavingView

import java.time.LocalDate

class GroupMemberDateOfLeavingViewSpec extends SpecBase {

  private val limit = LocalDate.of(2026, 10, 28)
  private val provider = new GroupMemberDateOfLeavingFormProvider()

  "GroupMemberDateOfLeavingView" - {
    "must show the page title, registration advice, date inputs and navigation" in {
      val app = applicationBuilder().build()
      running(app) {
        implicit val msgs: Messages = messages(app)
        val view = app.injector.instanceOf[GroupMemberDateOfLeavingView]
        val doc = Jsoup.parse(view(provider(limit), NormalMode, "0", "Crown Leisure Gaming Ltd", "28 10 2026")(FakeRequest(), msgs).toString)
        val heading = "Tell us when to remove this group member"
        doc.title() must startWith(s"$heading - Change registration details - ")
        doc.select(".govuk-caption-l").text() mustBe "Change registration details"
        doc.select("h1").text() mustBe heading
        doc
          .select("form p.govuk-body")
          .text() mustBe "If this group member is still liable to pay Machine Games Duty, they must register as an individual."
        doc.select("legend").text() mustBe "When is Crown Leisure Gaming Ltd no longer a group member?"
        Seq("Day", "Month", "Year").foreach { part =>
          val id = s"value.${part.toLowerCase}"
          doc.select(s"label[for='$id']").text() mustBe part
          doc.getElementById(id).attr("name") mustBe id
        }
        doc.select("a.govuk-back-link[data-module='hmrc-back-link'][href='#']").text() mustBe "Back"
        doc.select("button[type=submit]").text() mustBe "Continue"
      }
    }

    "must show the date errors in the summary and by the fields" in {
      val app = applicationBuilder().build()
      running(app) {
        implicit val msgs: Messages = messages(app)
        val view = app.injector.instanceOf[GroupMemberDateOfLeavingView]
        val cases = Seq(
          ("", "", "", "Enter the date to remove this group member"),
          ("", "9", "2024", "The date must include a day"),
          ("4", "", "2024", "The date must include a month"),
          ("4", "9", "", "The date must include a year"),
          ("", "", "2024", "The date must include a day and a month"),
          ("4", "", "", "The date must include a month and a year"),
          ("", "9", "", "The date must include a day and a year"),
          ("31", "9", "2024", "The date must be a real date"),
          ("28", "10", "2026", "The date must be before 28 October 2026")
        )
        cases.foreach { case (day, month, year, error) =>
          val form = provider(limit).bind(Map("value.day" -> day, "value.month" -> month, "value.year" -> year))
          val doc = Jsoup.parse(view(form, NormalMode, "0", "Crown Leisure Gaming Ltd", "28 10 2026")(FakeRequest(), msgs).toString)
          doc.select(".govuk-error-summary a[href='#value.day']").text() mustBe error
          doc.select("#value-error").text() must include(error)
        }
      }
    }
  }
}
