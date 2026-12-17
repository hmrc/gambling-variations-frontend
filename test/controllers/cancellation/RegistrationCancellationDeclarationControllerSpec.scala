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

package controllers.cancellation

import base.SpecBase
import models.submissions.SubmitVariationsResponse
import models.{BusinessType, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.cancellation.RegistrationCancellationDeclarationPage
import pages.{BusinessTypePage, GroupMemberPage}
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.GamblingService
import uk.gov.hmrc.http.HeaderCarrier
import views.html.cancellation.RegistrationCancellationDeclarationView

import scala.concurrent.Future
import java.time.LocalDate

class RegistrationCancellationDeclarationControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute: Call = Call("GET", "/foo")

  override val emptyUserAnswers: UserAnswers =
    super.emptyUserAnswers
      .set(BusinessTypePage, BusinessType.Partnership)
      .success
      .value
      .set(GroupMemberPage, false)
      .success
      .value

  private val response = SubmitVariationsResponse("ACK-123", "2026-12-17T13:59:57.688")

  private def submitWith(
    result: Future[Option[SubmitVariationsResponse]],
    answers: UserAnswers = emptyUserAnswers,
    navigator: Navigator = new FakeNavigator(onwardRoute)
  ) = {
    val mockService = mock[GamblingService]
    val mockSession = mock[SessionRepository]

    when(mockService.submitCancellation(any[String](), any[UserAnswers]())(using any[HeaderCarrier]())).thenReturn(result)
    when(mockSession.set(any[UserAnswers]())).thenReturn(Future.successful(true))

    val application = applicationBuilder(userAnswers = Some(answers))
      .overrides(
        bind[GamblingService].toInstance(mockService),
        bind[SessionRepository].toInstance(mockSession),
        bind[Navigator].toInstance(navigator)
      )
      .build()

    (mockSession, application)
  }

  lazy val registrationCancellationDeclarationRoute: String =
    controllers.cancellation.routes.RegistrationCancellationDeclarationController.onPageLoad().url

  "RegistrationCancellationDeclaration Controller" - {

    "given is not a group, it must return OK and the correct view for a GET" in {
      val isGroup: Boolean = false
      val ua = emptyUserAnswers.set(GroupMemberPage, isGroup).success.value
      val application = applicationBuilder(userAnswers = Some(ua)).build()

      running(application) {
        val request = FakeRequest(GET, registrationCancellationDeclarationRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[RegistrationCancellationDeclarationView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(isGroup)(request, messages(application)).toString
      }
    }

    "given is a group, it must return OK and render the correct view for a GET" in {
      val isGroup: Boolean = true
      val ua = emptyUserAnswers.set(GroupMemberPage, isGroup).success.value
      val application = applicationBuilder(userAnswers = Some(ua)).build()

      running(application) {
        val request = FakeRequest(GET, registrationCancellationDeclarationRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[RegistrationCancellationDeclarationView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(isGroup)(request, messages(application)).toString
      }
    }

    "must keep only the declaration date and the response, then redirect to the next page when submitted" in {

      val (mockSession, application) = submitWith(Future.successful(Some(response)))

      running(application) {
        val result = route(application, FakeRequest(POST, registrationCancellationDeclarationRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url

        val saved = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(mockSession).set(saved.capture())
        saved.getValue.submitVariationsResponse mustBe Some(response)
        saved.getValue.get(RegistrationCancellationDeclarationPage) mustBe Some(LocalDate.of(2026, 12, 17))
        saved.getValue.data mustBe Json.obj("cancellationDeclarationSubmitted" -> "2026-12-17")
      }
    }

    "must redirect to SystemError, nothing saved, when the submission timestamp has an offset" in {
      val (mockSession, application) = submitWith(Future.successful(Some(response.copy(submissionTimestamp = "2026-12-17T13:59:57.688Z"))))

      running(application) {
        val result = route(application, FakeRequest(POST, registrationCancellationDeclarationRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
        verify(mockSession, never()).set(any[UserAnswers]())
      }
    }

    "must redirect to SystemError, nothing saved, when the submission timestamp is unreadable" in {
      val (mockSession, application) = submitWith(Future.successful(Some(response.copy(submissionTimestamp = "not-a-date"))))

      running(application) {
        val result = route(application, FakeRequest(POST, registrationCancellationDeclarationRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
        verify(mockSession, never()).set(any[UserAnswers]())
      }
    }

    "must redirect to the confirmation page with the real navigator" in {
      val (_, application) = submitWith(Future.successful(Some(response)), navigator = new Navigator())

      running(application) {
        val result = route(application, FakeRequest(POST, registrationCancellationDeclarationRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.RegistrationCancellationConfirmationController.onPageLoad().url
      }
    }

    "must redirect to check your answers, nothing saved, when cancellation answers are incomplete" in {
      val (mockSession, application) = submitWith(Future.successful(None))

      running(application) {
        val result = route(application, FakeRequest(POST, registrationCancellationDeclarationRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.CheckRegistrationCancellationDetailsController.onPageLoad().url
        // failed/incomplete shouldn't save anything.
        verify(mockSession, never()).set(any[UserAnswers]())
      }
    }

    "must redirect a group member to the group check your answers, nothing saved, when the answers are incomplete" in {
      val (mockSession, application) = submitWith(Future.successful(None), emptyUserAnswers.set(GroupMemberPage, true).success.value)

      running(application) {
        val result = route(application, FakeRequest(POST, registrationCancellationDeclarationRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.CheckRegistrationCancellationDetailsController.onPageLoadGroup().url
        verify(mockSession, never()).set(any[UserAnswers]())
      }
    }

    "must redirect to SystemError, nothing saved, when the backend call fails" in {
      val (mockSession, application) = submitWith(Future.failed(new RuntimeException("boom!")))

      running(application) {
        val result = route(application, FakeRequest(POST, registrationCancellationDeclarationRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
        verify(mockSession, never()).set(any[UserAnswers]())
      }
    }

    "must redirect to SystemError for a GET if no existing data is found" in {

      val application =
        applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(
            GET,
            registrationCancellationDeclarationRoute
          )

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          controllers.routes.SystemErrorController
            .onPageLoad()
            .url
      }
    }

    "must redirect to SystemError for a POST if no existing data is found" in {

      val application =
        applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(
            POST,
            registrationCancellationDeclarationRoute
          )

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          controllers.routes.SystemErrorController
            .onPageLoad()
            .url
      }
    }
  }
}
