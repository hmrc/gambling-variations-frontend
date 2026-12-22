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
import forms.shared.YesNoScreenerFormProvider
import models.{CheckMode, GroupMembersJourney, Mode, NormalMode}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.data.Form
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import views.html.shared.YesNoScreenerView

class GroupMemberAssociatedRegNumberScreenerViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    val view: YesNoScreenerView =
      app.injector.instanceOf[YesNoScreenerView]

    val formProvider = new YesNoScreenerFormProvider()

    val screenerKey: String = "AssociatedRegNumberScreener"

    val form: Form[Boolean] =
      formProvider(GroupMembersJourney, screenerKey)

    val request: FakeRequest[AnyContentAsEmpty.type] = FakeRequest()

    val messages: Messages =
      app.injector.instanceOf[MessagesApi].preferred(request)

    def render(
                f: Form[Boolean] = form,
                mode: Mode = NormalMode,
                index: String = "0"
              ): Document =
      Jsoup.parse(
        view(
          f,
          GroupMembersJourney,
          screenerKey,
          mode,
          controllers.groupmemberdetails.routes.GroupMemberAssociatedRegNumberScreenerController
            .onSubmit(index, mode)
        )(request, messages).body
      )
  }

  "GroupMemberAssociatedRegNumberScreenerView" - {

    "must render the page correctly" in new Setup {

      val doc: Document = render()

      doc.title mustEqual
        s"${messages("groupMemberDetailsAssociatedRegNumberScreener.title")} - ${messages("changeRegistrationDetails.caption")} - ${messages("service.name")} - GOV.UK"

      doc.select(".govuk-back-link").text mustEqual messages("site.back")

      doc.select(".govuk-caption-l").text mustEqual
        messages("changeRegistrationDetails.caption")

      doc.select("h1.govuk-fieldset__heading").text mustEqual
        messages("groupMemberDetailsAssociatedRegNumberScreener.heading")

      doc.select("button.govuk-button").text must include(
        messages("site.continue")
      )

      doc.select(".govuk-error-summary").size() mustEqual 0
    }

    "must post to the add journey action for a new member" in new Setup {

      render(mode = NormalMode, index = "0")
        .select("form")
        .attr("action") mustEqual
        controllers.groupmemberdetails.routes.GroupMemberAssociatedRegNumberScreenerController
          .onSubmit("0", NormalMode).url
    }

    "must post to the change journey action for an existing member" in new Setup {

      render(mode = CheckMode, index = "0100001762")
        .select("form")
        .attr("action") mustEqual
        controllers.groupmemberdetails.routes.GroupMemberAssociatedRegNumberScreenerController
          .onSubmit("0100001762", CheckMode).url
    }
  }
}