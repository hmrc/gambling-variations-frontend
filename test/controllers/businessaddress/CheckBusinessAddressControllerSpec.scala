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

package controllers.businessaddress

import base.SpecBase
import base.UserAnswersExtensionX.withLoadedSection
import models.{Address, UserAnswers}
import pages.businessaddress.{BusinessAddressSection, BusinessAddressUkPage}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import views.html.businessaddress.BusinessAddressView

class CheckBusinessAddressControllerSpec extends SpecBase {

  "CheckBusinessAddress Controller" - {

    "must return OK and the correct view for a GET when address is present" in {

      val addressOnlyUa: UserAnswers = UserAnswers("id")
        .set(BusinessAddressUkPage, Address("abc", Some("abc"), Some("abc"), Some("abc"), Some("abc"), Some("abc")))
        .success
        .value
        .withLoadedSection(BusinessAddressSection)

      val application = applicationBuilder(userAnswers = Some(addressOnlyUa)).build()

      running(application) {
        val request = FakeRequest(GET, controllers.businessaddress.routes.CheckBusinessAddressController.onPageLoad().url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[BusinessAddressView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(ua = addressOnlyUa, showChangeMessage = false)(request, messages(application)).toString
      }
    }

    "must redirect to add address route when address is not present" in {
      val reroute = controllers.businessaddress.routes.BusinessUKAddrScreenerController.onPageLoad().url

      val basicAnswers = UserAnswers("id").withLoadedSection(BusinessAddressSection)

      val application = applicationBuilder(userAnswers = Some(basicAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, controllers.businessaddress.routes.CheckBusinessAddressController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual reroute

      }
    }
  }
}
