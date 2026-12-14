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

package controllers.tradingdetails

import base.SpecBase
import base.UserAnswersExtension.withTradingDetailsSectionLoaded
import controllers.routes.*
import controllers.tradingdetails.routes.*
import forms.tradingdetails.PreviousRegistrationNumbersFormProvider
import models.{NormalMode, RegistrationNumbers, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import pages.tradingdetails.MgdTradeDetailsSectionPage
import pages.tradingdetails.previousregnumbers.{PreviousRegNumbersUpdatedPage, PreviousRegistrationNumbersListPage, UnsubmittedPreviousRegNumbersPage}
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.tradingdetails.PreviousRegistrationNumbersView

import scala.concurrent.Future

class PreviousRegistrationNumbersListControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute = Call("GET", "#")

  val formProvider = new PreviousRegistrationNumbersFormProvider
  val form = formProvider()

  private val baseUserAnswers =
    UserAnswers(userAnswersId)
      .set(MgdTradeDetailsSectionPage, mgdRegNum)
      .success
      .value
      .set(PreviousRegistrationNumbersListPage, Seq("XHM00000199", "ZIU00001218"))
      .success
      .value
      .set(UnsubmittedPreviousRegNumbersPage, Seq("GTT28881666"))
      .success
      .value
      .set(PreviousRegNumbersUpdatedPage, true)
      .success
      .value
      .withTradingDetailsSectionLoaded

  private val alreadySubmittedInUa =
    UserAnswers(userAnswersId)
      .set(MgdTradeDetailsSectionPage, mgdRegNum)
      .success
      .value
      .set(PreviousRegistrationNumbersListPage, Seq("XHM00000199", "ZIU00001218", "HMN290182098"))
      .success
      .value
      .set(PreviousRegNumbersUpdatedPage, true)
      .success
      .value
      .withTradingDetailsSectionLoaded

  private val lessThanMaxUserAnswers =
    UserAnswers(userAnswersId)
      .set(MgdTradeDetailsSectionPage, mgdRegNum)
      .success
      .value
      .set(PreviousRegistrationNumbersListPage, Seq("XHM00000199"))
      .success
      .value
      .set(PreviousRegNumbersUpdatedPage, true)
      .success
      .value
      .withTradingDetailsSectionLoaded

  lazy val previousRegistrationNumbersRoute = PreviousRegistrationNumbersListController.onPageLoad().url
  lazy val previousRegNumbersRedirectRoute = PreviousRegistrationNumbersListController.onRedirect("XYM00001000033").url
  lazy val previousRegNumbersChangeRedirectRoute = PreviousRegistrationNumbersListController.onChangeRedirect("XQM00005724366s").url
  lazy val changePreviousRegistrationNumberRoute = PreviousRegistrationNumberController.onPageLoad().url
  lazy val removePrevRegNumberRoute = RemovePreviousRegNumberController.onPageLoad().url

  "PreviousRegistrationNumbers Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(baseUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, previousRegistrationNumbersRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[PreviousRegistrationNumbersView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form, NormalMode, RegistrationNumbers(Some(Seq("XHM00000199", "ZIU00001218")), Some(Seq("GTT28881666"))), true)(request,
                                                                                                                               messages(application)
                                                                                                                              ).toString
      }
    }

    "must redirect to  SystemError if 3 submitted numbers are found" in {

      val application = applicationBuilder(userAnswers = Some(alreadySubmittedInUa)).build()

      running(application) {
        val request = FakeRequest(GET, previousRegistrationNumbersRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(lessThanMaxUserAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, previousRegistrationNumbersRoute)
            .withFormUrlEncodedBody(("addPreviousRegistrationNumber", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val twoAnswers =
        UserAnswers(userAnswersId)
          .set(MgdTradeDetailsSectionPage, mgdRegNum)
          .success
          .value
          .set(PreviousRegistrationNumbersListPage, Seq("abc", "123"))
          .success
          .value
          .withTradingDetailsSectionLoaded

      val application = applicationBuilder(userAnswers = Some(twoAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, previousRegistrationNumbersRoute)
            .withFormUrlEncodedBody(("value", ""))

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
      }
    }

    "must redirect to change previous registration number on change redirect" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(baseUserAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, previousRegNumbersChangeRedirectRoute)

        val result = route(application, request).value

        redirectLocation(result).value mustEqual changePreviousRegistrationNumberRoute
      }
    }

    "must redirect to remove previous registration number on submission" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(baseUserAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(GET, previousRegNumbersRedirectRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        redirectLocation(result).value mustEqual removePrevRegNumberRoute
      }
    }

    "must redirect to SystemError for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, previousRegistrationNumbersRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to SystemError for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, previousRegistrationNumbersRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual SystemErrorController.onPageLoad().url
      }
    }
  }
}
