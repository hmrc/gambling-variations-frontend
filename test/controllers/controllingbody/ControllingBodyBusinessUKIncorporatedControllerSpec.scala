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

package controllers.controllingbody

import base.SpecBase
import forms.controllingbody.ControllingBodyBusinessUKIncorporatedFormProvider
import models.{BusinessType, NormalMode, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.controllingbody.*
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.controllingbody.ControllingBodyBusinessUKIncorporatedView

import java.time.LocalDate
import scala.concurrent.Future

class ControllingBodyBusinessUKIncorporatedControllerSpec extends SpecBase with MockitoSugar {

  private val formProvider = new ControllingBodyBusinessUKIncorporatedFormProvider()
  private val form = formProvider()

  private lazy val controllingBodyBusinessUKIncorporatedRoute =
    routes.ControllingBodyBusinessUKIncorporatedController.onPageLoad().url

  private val userAnswersWithBusinessUKIncorporated: UserAnswers =
    LoadedControllingBody(userAnswersId)
      .setOriginal(ControllingBodyBusinessTypePage, BusinessType.Corporatebody)
      .success
      .value

  private val userAnswersWithoutBusinessType: UserAnswers =
    LoadedControllingBody(userAnswersId)

  "ControllingBodyBusinessUKIncorporated Controller" - {

    "must return OK and the correct view for a GET" in {
      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithBusinessUKIncorporated))
          .build()

      running(application) {
        val request =
          FakeRequest(GET, controllingBodyBusinessUKIncorporatedRoute)

        val result = route(application, request).value

        val view =
          application.injector.instanceOf[ControllingBodyBusinessUKIncorporatedView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form, NormalMode)(
            request,
            messages(application)
          ).toString
      }
    }

    "must redirect to date of incorporation when Yes is submitted for a new corporate body" in {
      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any[UserAnswers]))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithBusinessUKIncorporated))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(
            POST,
            routes.ControllingBodyBusinessUKIncorporatedController
              .onSubmit()
              .url
          ).withFormUrlEncodedBody("value" -> "true")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.DateOfIncorporationController.onPageLoad().url
        verify(mockSessionRepository).set(any[UserAnswers])
      }
    }

    "must redirect to country of incorporation when No is submitted for a new corporate body" in {
      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any[UserAnswers]))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithBusinessUKIncorporated))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(
            POST,
            routes.ControllingBodyBusinessUKIncorporatedController
              .onSubmit()
              .url
          ).withFormUrlEncodedBody("value" -> "false")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.ControllingBodyCountryOfIncorporationController.onPageLoad().url
        verify(mockSessionRepository).set(any[UserAnswers])
      }
    }

    // An existing limited liability partnership that the user has changed to a corporate body
    val changedFromLlp: UserAnswers =
      (for {
        answers <- LoadedControllingBody(userAnswersId).setOriginal(ControllingBodyBusinessPartnerNumberPage, "0123456789")
        answers <- answers.setOriginal(ControllingBodyBusinessTypePage, BusinessType.LimitedLiabilityPartnership)
        answers <- answers.setOriginal(ControllingBodyDateOfIncorporationPage, LocalDate.of(2000, 1, 1))
        answers <- answers.setOriginal(ControllingBodyCrnPage, "OC345678")
        answers <- answers.set(ControllingBodyBusinessTypePage, BusinessType.Corporatebody)
      } yield answers).success.value

    def submitted(answers: UserAnswers, value: String): UserAnswers = {
      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any[UserAnswers])).thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(answers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(Call("GET", "/next"))),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, routes.ControllingBodyBusinessUKIncorporatedController.onSubmit().url)
            .withFormUrlEncodedBody("value" -> value)

        status(route(application, request).value) mustEqual SEE_OTHER
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue
      }
    }

    "must remove the loaded date of incorporation and company registration number on No, so that they do not show again" in {
      val saved = submitted(changedFromLlp, "false")

      saved.get(ControllingBodyDateOfIncorporationPage) mustBe None
      saved.get(ControllingBodyCrnPage) mustBe None
      saved.original.get[String](ControllingBodyCrnPage.path).value mustEqual "OC345678"
      saved.hasChanges(ControllingBodySection) mustBe true
    }

    "must remove the country of incorporation and foreign corporate reference on Yes" in {
      val answers = (for {
        answers <- changedFromLlp.set(ControllingBodyCountryOfIncorporationPage, "France")
        answers <- answers.set(ControllingBodyForeignCorpRefPage, "FR-123")
      } yield answers).success.value

      val saved = submitted(answers, "true")

      saved.get(ControllingBodyCountryOfIncorporationPage) mustBe None
      saved.get(ControllingBodyForeignCorpRefPage) mustBe None
      saved.get(ControllingBodyCrnPage).value mustEqual "OC345678"
    }

    "must return Bad Request when an invalid value is submitted" in {
      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithBusinessUKIncorporated))
          .build()

      running(application) {
        val request =
          FakeRequest(
            POST,
            routes.ControllingBodyBusinessUKIncorporatedController
              .onSubmit()
              .url
          ).withFormUrlEncodedBody("value" -> "invalid")

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
      }
    }

    "must return Bad Request when an empty value is submitted" in {
      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithBusinessUKIncorporated))
          .build()

      running(application) {
        val request =
          FakeRequest(
            POST,
            routes.ControllingBodyBusinessUKIncorporatedController
              .onSubmit()
              .url
          ).withFormUrlEncodedBody("value" -> "")

        val result = route(application, request).value

        val boundForm = form.bind(Map("value" -> ""))

        val view =
          application.injector.instanceOf[ControllingBodyBusinessUKIncorporatedView]

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual
          view(boundForm, NormalMode)(
            request,
            messages(application)
          ).toString
      }
    }

    "must save 1 when true is submitted" in {
      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor =
        ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any[UserAnswers]))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithBusinessUKIncorporated))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(
            POST,
            routes.ControllingBodyBusinessUKIncorporatedController
              .onSubmit()
              .url
          ).withFormUrlEncodedBody("value" -> "true")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())

        val savedAnswers = savedAnswersCaptor.getValue

        savedAnswers.get(ControllingBodyIsUkIncorporatedPage).value mustEqual true
      }
    }

    "must save 0 when false is submitted" in {
      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor =
        ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any[UserAnswers]))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithBusinessUKIncorporated))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(
            POST,
            routes.ControllingBodyBusinessUKIncorporatedController
              .onSubmit()
              .url
          ).withFormUrlEncodedBody("value" -> "false")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())

        val savedAnswers = savedAnswersCaptor.getValue

        savedAnswers.get(ControllingBodyIsUkIncorporatedPage).value mustEqual false
      }
    }

    "must redirect to System Error for a GET when the business type is missing" in {
      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithoutBusinessType))
          .build()

      running(application) {
        val request =
          FakeRequest(GET, controllingBodyBusinessUKIncorporatedRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to System Error for a POST when the business type is missing" in {
      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithoutBusinessType))
          .build()

      running(application) {
        val request =
          FakeRequest(
            POST,
            routes.ControllingBodyBusinessUKIncorporatedController
              .onSubmit()
              .url
          ).withFormUrlEncodedBody("value" -> "true")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to System Error for a GET when no UserAnswers exist" in {
      val application =
        applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(GET, controllingBodyBusinessUKIncorporatedRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to System Error for a POST when no UserAnswers exist" in {
      val application =
        applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(
            POST,
            routes.ControllingBodyBusinessUKIncorporatedController
              .onSubmit()
              .url
          ).withFormUrlEncodedBody("value" -> "true")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.SystemErrorController.onPageLoad().url
      }
    }
  }
}
