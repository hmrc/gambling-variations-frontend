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
import forms.groupmemberdetails.GroupMemberBusinessNameFormProvider
import models.NormalMode
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import views.html.groupmemberdetails.GroupMemberBusinessNameView

class GroupMemberBusinessNameViewSpec extends SpecBase {

  private val index = 0.toString
  private val form = new GroupMemberBusinessNameFormProvider()()

  "GroupMemberBusinessNameView" - {

    "render the page correctly" in {

      val application = applicationBuilder().build()

      running(application) {

        val view = application.injector.instanceOf[GroupMemberBusinessNameView]

        val html = view(
          form,
          NormalMode,
          index
        )(FakeRequest(), messages(application))

        val document: Document = Jsoup.parse(html.toString)

        document.title() must include(
          messages(application)("groupMemberBusinessName.title")
        )

        document.title() must include(
          messages(application)("changeRegistrationDetails.caption")
        )

        document
          .select(".govuk-label--l")
          .text() must include(
          messages(application)("groupMemberBusinessName.heading")
        )

        document.body().text() must include(
          messages(application)("changeRegistrationDetails.caption")
        )

        document.body().text() must include(
          messages(application)("site.continue")
        )

        document.select("#groupMemberBusinessName").size() mustEqual 1

        document
          .select("#groupMemberBusinessName")
          .attr("autocomplete") mustEqual "organization"
      }
    }

    "render an error summary when there are form errors" in {

      val application = applicationBuilder().build()

      running(application) {

        val view = application.injector.instanceOf[GroupMemberBusinessNameView]

        val boundForm = form.bind(Map("groupMemberBusinessName" -> ""))

        val html = view(
          boundForm,
          NormalMode,
          index
        )(FakeRequest(), messages(application))

        val document: Document = Jsoup.parse(html.toString)

        document.select(".govuk-error-summary").size() mustEqual 1

        document.body().text() must include(
          messages(application)("groupMemberBusinessName.error.required")
        )
      }
    }
  }
}
