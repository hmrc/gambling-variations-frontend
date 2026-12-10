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
import controllers.actions.{MgdTradeDetailsDataRequiredAction, MgdTradeDetailsDataRequiredActionImpl}
import controllers.routes
import forms.tradingdetails.OtherTradeClassFormProvider
import models.{NormalMode, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.tradingdetails.{IsSeasonalBusinessPage, MgdTradeDetailsSectionPage, OtherTradeClassPage, TradingDetailsChangesPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.tradingdetails.OtherTradeClassView

import scala.concurrent.Future

class OtherTradeClassControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute = Call("GET", "/foo")

  val formProvider = new OtherTradeClassFormProvider()
  val form: Form[String] = formProvider()

  val noAnswers: UserAnswers = UserAnswers(userAnswersId)
    .set(MgdTradeDetailsSectionPage, userAnswersId)
    .success
    .value
    .withTradingDetailsSectionLoaded

  lazy val otherTradeClassRoute: String =
    controllers.tradingdetails.routes.OtherTradeClassController.onPageLoad().url

  "OtherTradeClass Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(noAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, otherTradeClassRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[OtherTradeClassView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form, NormalMode)(request, messages(application)).toString
      }
    }

    "must populate the view on a GET when the question has previously been answered" in {

      val userAnswers = UserAnswers(userAnswersId)
        .set(MgdTradeDetailsSectionPage, userAnswersId)
        .success
        .value
        .set(OtherTradeClassPage, "valid trade class")
        .success
        .value
        .withTradingDetailsSectionLoaded

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, otherTradeClassRoute)

        val view = application.injector.instanceOf[OtherTradeClassView]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form.fill("valid trade class"), NormalMode)(request, messages(application)).toString
      }
    }

    "must redirect to the next page when valid data is submitted and isSeasonal" in {

      val ua = UserAnswers(userAnswersId)
        .set(MgdTradeDetailsSectionPage, userAnswersId)
        .success
        .value
        .set(OtherTradeClassPage, "valid trade class")
        .success
        .value
        .set(IsSeasonalBusinessPage, true)
        .success
        .value
        .withTradingDetailsSectionLoaded

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(ua))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, otherTradeClassRoute)
            .withFormUrlEncodedBody(("otherTradeClass", "valid trade class"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must redirect to the Seasonal Business page when seasonal data not provided" in {
      val seasonalBusinessRoute = controllers.tradingdetails.routes.SeasonalBusinessController.onPageLoad().url

      val ua = UserAnswers(userAnswersId)
        .set(MgdTradeDetailsSectionPage, userAnswersId)
        .success
        .value
        .set(OtherTradeClassPage, "valid trade class")
        .success
        .value
        .withTradingDetailsSectionLoaded

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(ua))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, otherTradeClassRoute)
            .withFormUrlEncodedBody(("otherTradeClass", "valid trade class"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual seasonalBusinessRoute
      }
    }

    "must update data correctly when submitted in" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(noAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, otherTradeClassRoute)
            .withFormUrlEncodedBody(("otherTradeClass", "valid trade class"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(OtherTradeClassPage).value mustEqual "valid trade class"
      }
    }

    "must flag TradingDetailsChangesPage when data changed in" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(noAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, otherTradeClassRoute)
            .withFormUrlEncodedBody(("otherTradeClass", "valid trade class"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(OtherTradeClassPage).value mustEqual "valid trade class"
        savedAnswersCaptor.getValue.get(TradingDetailsChangesPage).value mustEqual true
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = applicationBuilder(userAnswers = Some(noAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, otherTradeClassRoute)
            .withFormUrlEncodedBody(("otherTradeClass", ""))

        val boundForm = form.bind(Map("otherTradeClass" -> ""))

        val view = application.injector.instanceOf[OtherTradeClassView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual
          view(boundForm, NormalMode)(request, messages(application)).toString
      }
    }

    "must redirect to SystemError for a GET if no session exists" in {

      val application =
        applicationBuilder(userAnswers = None)
          .overrides(
            bind[MgdTradeDetailsDataRequiredAction]
              .to[MgdTradeDetailsDataRequiredActionImpl]
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, otherTradeClassRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to SystemError for a POST if no session exists" in {

      val application =
        applicationBuilder(userAnswers = None)
          .overrides(
            bind[MgdTradeDetailsDataRequiredAction]
              .to[MgdTradeDetailsDataRequiredActionImpl]
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, otherTradeClassRoute)
            .withFormUrlEncodedBody(("otherTradeClass", "valid trade class"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.SystemErrorController.onPageLoad().url
      }
    }
  }
}
