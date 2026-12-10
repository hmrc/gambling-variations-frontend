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
import forms.groupmemberdetails.GroupMemberBusinessUKIncorporatedFormProvider
import models.{CheckMode, Mode, NormalMode}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.data.Form
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import views.html.groupmemberdetails.GroupMemberBusinessUKIncorporatedView

import scala.jdk.CollectionConverters.*

class GroupMemberBusinessUKIncorporatedViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    val view: GroupMemberBusinessUKIncorporatedView = app.injector.instanceOf[GroupMemberBusinessUKIncorporatedView]

    val form: Form[Boolean] = new GroupMemberBusinessUKIncorporatedFormProvider()()

    val request: FakeRequest[AnyContentAsEmpty.type] = FakeRequest()

    val messages: Messages = app.injector.instanceOf[MessagesApi].preferred(request)

    def render(f: Form[Boolean] = form, mode: Mode = NormalMode, index: String = "0"): Document =
      Jsoup.parse(view(f, mode, index)(request, messages).body)
  }

  "GroupMemberBusinessUKIncorporatedView" - {

    "must render the page correctly" in new Setup {

      val doc: Document = render()

      doc.title mustEqual
        s"${messages("groupMemberBusinessUKIncorporated.title")} - ${messages("changeRegistrationDetails.caption")} - ${messages("service.name")} - GOV.UK"

      doc.select(".govuk-back-link").text mustEqual messages("site.back")

      doc.select(".govuk-caption-l").text mustEqual messages("changeRegistrationDetails.caption")

      doc.select("h1.govuk-fieldset__heading").text mustEqual messages("groupMemberBusinessUKIncorporated.heading")

      doc.select("button.govuk-button").text must include(messages("site.continue"))

      doc.select(".govuk-error-summary").size() mustEqual 0
    }

    "must render the Yes and No options with nothing selected" in new Setup {

      val doc: Document = render()

      doc.select(".govuk-radios__item .govuk-label").asScala.map(_.text).toSeq mustEqual Seq(messages("site.yes"), messages("site.no"))

      doc.select(".govuk-radios__input").asScala.map(_.attr("value")).toSeq mustEqual Seq("true", "false")

      doc.select(".govuk-radios__input[checked]") mustBe empty
    }

    Seq(true, false).foreach { answer =>
      s"must select the previous answer when it is $answer" in new Setup {

        render(form.fill(answer)).select(".govuk-radios__input[checked]").asScala.map(_.attr("value")).toSeq mustEqual Seq(answer.toString)
      }
    }

    "must post to the add journey action for a new member" in new Setup {

      render(mode = NormalMode, index = "0").select("form").attr("action") mustEqual
        controllers.groupmemberdetails.routes.GroupMemberBusinessUKIncorporatedController.onSubmit("0", NormalMode).url
    }

    "must post to the change journey action for an existing member" in new Setup {

      render(mode = CheckMode, index = "0100001762").select("form").attr("action") mustEqual
        controllers.groupmemberdetails.routes.GroupMemberBusinessUKIncorporatedController.onSubmit("0100001762", CheckMode).url
    }

    "must render the error summary and field error when nothing is selected" in new Setup {

      val doc: Document = render(form.bind(Map("value" -> "")))

      doc.title must startWith(messages("error.title.prefix"))

      doc.select(".govuk-error-summary__list a").attr("href") mustEqual "#value"

      doc.select(".govuk-error-summary__list a").text mustEqual messages("groupMemberBusinessUKIncorporated.error.required")

      doc.select(".govuk-error-message").text must include(messages("groupMemberBusinessUKIncorporated.error.required"))
    }
  }
}
