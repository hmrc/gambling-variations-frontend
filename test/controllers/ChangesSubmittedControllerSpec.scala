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

package controllers

import base.SpecBase
import config.FrontendAppConfig
import models.submissions.SubmitVariationsResponse
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import views.html.ChangesSubmittedView

class ChangesSubmittedControllerSpec extends SpecBase {

  private val backendResponse = SubmitVariationsResponse(acknowledgementReference = "ABCD1234EFGH5678", submissionTimestamp = "2026-12-02-14:16:31Z")

  "ChangesSubmitted Controller" - {

    "must return OK and render the view with the reference number in groups of four" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers.submitted(backendResponse))).build()

      running(application) {
        val request = FakeRequest(GET, routes.ChangesSubmittedController.onPageLoad().url)
        val result = route(application, request).value

        val view = application.injector.instanceOf[ChangesSubmittedView]
        val appConfig = application.injector.instanceOf[FrontendAppConfig]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(appConfig.gamblingManagementHomeUrl, "ABCD 1234 EFGH 5678")(request, messages(application)).toString
      }
    }

    "must redirect to the system error page when there is no submission response from the backend" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, routes.ChangesSubmittedController.onPageLoad().url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
      }
    }
  }
}
