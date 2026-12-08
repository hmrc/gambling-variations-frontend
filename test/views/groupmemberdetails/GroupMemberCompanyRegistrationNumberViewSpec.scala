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
import forms.groupmemberdetails.GroupMemberCompanyRegistrationNumberFormProvider
import models.{CheckMode, Mode, NormalMode}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.data.Form
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import views.html.groupmemberdetails.GroupMemberCompanyRegistrationNumberView

class GroupMemberCompanyRegistrationNumberViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    val view: GroupMemberCompanyRegistrationNumberView = app.injector.instanceOf[GroupMemberCompanyRegistrationNumberView]

    val form: Form[String] = new GroupMemberCompanyRegistrationNumberFormProvider()()

    val request: FakeRequest[AnyContentAsEmpty.type] = FakeRequest()

    val messages: Messages = app.injector.instanceOf[MessagesApi].preferred(request)

    def render(f: Form[String], mode: Mode = NormalMode, index: String = "0"): Document =
      Jsoup.parse(view(f, mode, index)(request, messages).body)
  }

  private val fieldName = "value"

  "GroupMemberCompanyRegistrationNumberView" - {

    "must render the page correctly" in new Setup {

      val doc: Document = render(form)

      doc.title mustEqual
        s"${messages("groupMemberCrn.title")} - ${messages("changeRegistrationDetails.caption")} - ${messages("service.name")} - GOV.UK"

      doc.select(".govuk-caption-l").text mustEqual messages("changeRegistrationDetails.caption")

      doc.select("h1.govuk-heading-l").text mustBe messages("groupMemberCrn.heading")

      doc.select(s"label[for=$fieldName].govuk-label--m").text mustBe messages("groupMemberCrn.label")

      doc.select(".govuk-hint").text mustBe messages("groupMemberCrn.hint")

      doc.select("button.govuk-button").text must include(messages("site.continue"))

      doc.select(".govuk-error-summary").size() mustEqual 0
    }

    "must link to the Companies House register in a new tab, within a sentence that ends with a full stop" in new Setup {

      val link = render(form).select("p.govuk-body a.govuk-link[href=https://find-and-update.company-information.service.gov.uk/]")

      link.size() mustEqual 1
      link.text mustBe messages("groupMemberCrn.link")
      link.attr("target") mustEqual "_blank"
      link.attr("rel")            must include("noopener")
      link.parents().first().text must startWith(messages("groupMemberCrn.p1"))
      link.parents().first().text must endWith(").")
    }

    "must render a 10-character-wide input with the name the form provider binds" in new Setup {

      val input = render(form).select(s"input[name=$fieldName]")

      input.size() mustEqual 1
      input.hasClass("govuk-input--width-10") mustBe true
      input.attr("aria-describedby") must include(s"$fieldName-hint")
    }

    "must post to the add journey action for a new member" in new Setup {

      render(form, NormalMode, "0").select("form").attr("action") mustEqual
        controllers.groupmemberdetails.routes.GroupMemberCompanyRegistrationNumberController.onSubmit("0", NormalMode).url
    }

    "must post to the change journey action for an existing member" in new Setup {

      render(form, CheckMode, "0100001762").select("form").attr("action") mustEqual
        controllers.groupmemberdetails.routes.GroupMemberCompanyRegistrationNumberController.onSubmit("0100001762", CheckMode).url
    }

    "must pre-populate the input from the form" in new Setup {

      render(form.fill("AC123456")).select(s"input[name=$fieldName]").attr("value") mustEqual "AC123456"
    }

    "must render the error summary and field error when the value is missing" in new Setup {

      val doc: Document = render(form.bind(Map(fieldName -> "")))

      doc.title                               must startWith(messages("error.title.prefix"))
      doc.select(".govuk-error-summary").text must include(messages("groupMemberCrn.error.required"))
      doc.select(".govuk-error-message").text must include(messages("groupMemberCrn.error.required"))
      doc.select(s".govuk-error-summary a[href=#$fieldName]").size() mustEqual 1
    }

    "must render the invalid characters error" in new Setup {

      render(form.bind(Map(fieldName -> "C@345678"))).select(".govuk-error-message").text must include(
        messages("groupMemberCrn.error.invalid.characters")
      )
    }

    "must render the format error" in new Setup {

      render(form.bind(Map(fieldName -> "ZZ345678"))).select(".govuk-error-message").text must include(
        messages("groupMemberCrn.error.invalid.format")
      )
    }
  }
}
