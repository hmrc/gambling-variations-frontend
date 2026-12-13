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
import forms.groupmemberdetails.GroupMemberLicenceNumberFormProvider
import models.NormalMode
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import views.html.groupmemberdetails.GroupMemberLicenceNumberView

class GroupMemberLicenceNumberViewSpec extends SpecBase {

  private val index = 0.toString
  private val form = new GroupMemberLicenceNumberFormProvider()()

  "GroupMemberLicenceNumberView" - {

    "render the page correctly" in {

      val application = applicationBuilder().build()

      running(application) {

        val view =
          application.injector.instanceOf[GroupMemberLicenceNumberView]

        val html = view(
          form,
          NormalMode,
          index
        )(FakeRequest(), messages(application))

        val document: Document = Jsoup.parse(html.toString)

        document.title() must include(
          messages(application)("groupMemberLicenceNumber.title")
        )

        document.title() must include(
          messages(application)("changeRegistrationDetails.caption")
        )

        document
          .select(".govuk-label--l")
          .text() must include(
          messages(application)("groupMemberLicenceNumber.heading")
        )

        document.body().text() must include(
          messages(application)("changeRegistrationDetails.caption")
        )

        document.body().text() must include(
          messages(application)("groupMemberLicenceNumber.hint")
        )

        document.body().text() must include(
          messages(application)("site.continue")
        )

        document.select("#gamblingLicenceNo").size() mustEqual 1
      }
    }

    "render an error summary when there are form errors" in {

      val application = applicationBuilder().build()

      running(application) {

        val view =
          application.injector.instanceOf[GroupMemberLicenceNumberView]

        val boundForm =
          form.bind(Map("gamblingLicenceNo" -> ""))

        val html = view(
          boundForm,
          NormalMode,
          index
        )(FakeRequest(), messages(application))

        val document: Document = Jsoup.parse(html.toString)

        document.select(".govuk-error-summary").size() mustEqual 1

        document.body().text() must include(
          messages(application)("groupMemberLicenceNumber.error.required")
        )
      }
    }
  }
}