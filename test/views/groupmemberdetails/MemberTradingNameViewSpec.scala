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
import controllers.groupmemberdetails.routes
import forms.groupmemberdetails.MemberTradingNameFormProvider
import models.groupmemberdetails.MemberDetailsFixtures.businessPartnerNumber
import org.jsoup.Jsoup
import play.api.test.FakeRequest
import play.api.test.Helpers.running
import views.html.groupmemberdetails.MemberTradingNameView

class MemberTradingNameViewSpec extends SpecBase {

  private val form = new MemberTradingNameFormProvider()()

  "MemberTradingNameView" - {

    "renders the title, caption, Back link and trading name form" in {
      val application = applicationBuilder().build()

      running(application) {
        val view = application.injector.instanceOf[MemberTradingNameView]
        val document = Jsoup.parse(view(form, businessPartnerNumber)(FakeRequest(), messages(application)).toString)

        document.title() must startWith("What is the group member’s trading name? - Change registration details")
        document.select("h1").text() mustBe "What is the group member’s trading name?"
        document.select(".govuk-caption-l").text() mustBe "Change registration details"
        document.select("a.govuk-back-link").text() mustBe "Back"
        document.select("label[for=value]").text() mustBe "What is the group member’s trading name?"
        document.select("input#value").attr("type") mustBe "text"
        document.select("form[method=POST]").attr("action") mustBe routes.MemberTradingNameController.onSubmit(businessPartnerNumber).url
        document.select("button[type=submit]").text() mustBe "Continue"
      }
    }

    "renders the required, invalid character and length messages in the summary and by the field" in {
      val application = applicationBuilder().build()

      running(application) {
        val view = application.injector.instanceOf[MemberTradingNameView]
        val cases = Seq(
          ""          -> "Enter the group member's trading name",
          "ABC#"      -> "The group member's trading name must only include letters a to z, numbers 0 to 9, apostrophes, hyphens, slashes or spaces",
          ("A" * 101) -> "The group member's trading name must be 100 characters or less"
        )

        cases.foreach { case (value, message) =>
          val document = Jsoup.parse(view(form.bind(Map("value" -> value)), businessPartnerNumber)(FakeRequest(), messages(application)).toString)
          document.select(".govuk-error-summary a[href='#value']").text() mustBe message
          document.select("#value-error").text() must include(message)
        }
      }
    }
  }
}
