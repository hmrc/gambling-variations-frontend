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
import controllers.routes
import forms.tradingdetails.RemoveAssociatedRegNumberFormProvider
import models.{NormalMode, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.tradingdetails.associatedregnumbers.{AssociatedRegNumberSubmittedPage, AssociatedRegistrationNumbersPage, ChosenAssociatedRegNumberPage, RemoveAssociatedRegNumberPage}
import pages.tradingdetails.{MgdTradeDetailsSectionPage, TradingDetailsChangesPage}
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.tradingdetails.RemoveAssociatedRegNumberView

import scala.collection.immutable
import scala.concurrent.Future

class RemoveAssociatedRegNumberControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute = Call("GET", "/foo")

  val formProvider = new RemoveAssociatedRegNumberFormProvider()
  val form = formProvider()

  lazy val removeAssociatedRegNumberRoute = controllers.tradingdetails.routes.RemoveAssociatedRegNumberController.onPageLoad().url
  private val assocRegSeq = Seq("XYM00000000", "b", "c")
  private val baseAnswers =
    UserAnswers(userAnswersId)
      .set(MgdTradeDetailsSectionPage, userAnswersId)
      .success
      .value
      .set(AssociatedRegistrationNumbersPage, assocRegSeq)
      .success
      .value
      .set(ChosenAssociatedRegNumberPage, "XYM00000000")
      .success
      .value
      .withTradingDetailsSectionLoaded

  private val answersWithChosenAssociatedRegNumber =
    emptyUserAnswers
      .set(MgdTradeDetailsSectionPage, "MGD999999")
      .success
      .value
      .set(ChosenAssociatedRegNumberPage, "XYM00000000")
      .success
      .value
      .set(AssociatedRegistrationNumbersPage, Seq("XYM00000000", "b", "c"))
      .success
      .value
      .withTradingDetailsSectionLoaded

  private val answersWithChosenButNoAssociatedList =
    emptyUserAnswers
      .set(MgdTradeDetailsSectionPage, "MGD999999")
      .success
      .value
      .set(ChosenAssociatedRegNumberPage, "XYM00000000")
      .success
      .value
      .withTradingDetailsSectionLoaded

  "RemoveAssociatedRegNumber Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(baseAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, removeAssociatedRegNumberRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[RemoveAssociatedRegNumberView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, NormalMode, "XYM00000000")(request, messages(application)).toString

      }
    }

    "must populate the view when RemoveAssociatedRegNumberPage has previously been answered" in {

      val userAnswers =
        answersWithChosenAssociatedRegNumber
          .set(RemoveAssociatedRegNumberPage, true)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {

        val request =
          FakeRequest(GET, removeAssociatedRegNumberRoute)

        val view =
          application.injector.instanceOf[RemoveAssociatedRegNumberView]

        val result =
          route(application, request).value

        status(result) mustEqual OK

        contentAsString(result) mustEqual
          view(form.fill(true), NormalMode, "XYM00000000")(request, messages(application)).toString
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(baseAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, removeAssociatedRegNumberRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must redirect to System Error on GET when ChosenAssociatedRegNumberPage is missing" in {

      val userAnswers =
        emptyUserAnswers
          .set(MgdTradeDetailsSectionPage, "MGD999999")
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {

        val request =
          FakeRequest(GET, removeAssociatedRegNumberRoute)

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to AssociatedRegistrationNumbersList when chosen associated registration number is missing on submit" in {

      val userAnswers =
        emptyUserAnswers
          .set(MgdTradeDetailsSectionPage, "MGD999999")
          .success
          .value
          .withTradingDetailsSectionLoaded

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {

        val request =
          FakeRequest(POST, removeAssociatedRegNumberRoute)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          controllers.tradingdetails.routes.AssociatedRegistrationNumbersListController.onPageLoad().url
      }
    }
    "must remove chosen associated registration number when user selects yes" in {

      val mockSessionRepository =
        mock[SessionRepository]

      val savedAnswersCaptor =
        ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any()))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(answersWithChosenAssociatedRegNumber))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, removeAssociatedRegNumberRoute)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())

        val savedAnswers =
          savedAnswersCaptor.getValue

        savedAnswers.get(RemoveAssociatedRegNumberPage).value mustEqual true
        savedAnswers.get(AssociatedRegistrationNumbersPage).value mustEqual Seq("b", "c")
        savedAnswers.get(AssociatedRegNumberSubmittedPage).value mustEqual true
        savedAnswers.get(ChosenAssociatedRegNumberPage) mustEqual None
        savedAnswers.get(TradingDetailsChangesPage).value mustEqual true
      }
    }
    "must not fail when user selects yes but AssociatedRegistrationNumbersPage is missing" in {

      val mockSessionRepository =
        mock[SessionRepository]

      val savedAnswersCaptor =
        ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any()))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(answersWithChosenButNoAssociatedList))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, removeAssociatedRegNumberRoute)
            .withFormUrlEncodedBody("value" -> "true")

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())

        val savedAnswers =
          savedAnswersCaptor.getValue

        savedAnswers.get(RemoveAssociatedRegNumberPage).value mustEqual true
        savedAnswers.get(AssociatedRegistrationNumbersPage) mustEqual None
        savedAnswers.get(AssociatedRegNumberSubmittedPage).value mustEqual true
        savedAnswers.get(ChosenAssociatedRegNumberPage) mustEqual None
        savedAnswers.get(TradingDetailsChangesPage).value mustEqual true
      }
    }

    "must not remove associated registration number when user selects no" in {

      val mockSessionRepository =
        mock[SessionRepository]

      val savedAnswersCaptor =
        ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any()))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(answersWithChosenAssociatedRegNumber))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, removeAssociatedRegNumberRoute)
            .withFormUrlEncodedBody("value" -> "false")

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())

        val savedAnswers =
          savedAnswersCaptor.getValue

        savedAnswers.get(RemoveAssociatedRegNumberPage).value mustEqual false
        savedAnswers.get(AssociatedRegistrationNumbersPage).value mustEqual Seq("XYM00000000", "b", "c")
        savedAnswers.get(AssociatedRegNumberSubmittedPage).value mustEqual true
        savedAnswers.get(ChosenAssociatedRegNumberPage) mustEqual None
        savedAnswers.get(TradingDetailsChangesPage).value mustEqual false
      }
    }

    "must update data correctly when submitted in" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(baseAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, removeAssociatedRegNumberRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(RemoveAssociatedRegNumberPage).value mustEqual true
      }
    }

    "must flag TradingDetailsChangesPage when data changed in" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(baseAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, removeAssociatedRegNumberRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(RemoveAssociatedRegNumberPage).value mustEqual true
        savedAnswersCaptor.getValue.get(TradingDetailsChangesPage).value mustEqual true
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = applicationBuilder(userAnswers = Some(baseAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, removeAssociatedRegNumberRoute)
            .withFormUrlEncodedBody(("value", ""))

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
      }
    }

    "must redirect to System Error for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, removeAssociatedRegNumberRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to System Error for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, removeAssociatedRegNumberRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
      }
    }
  }
}
