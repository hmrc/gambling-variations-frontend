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
import forms.DeclarationSubmittedFormProvider
import models.submissions.SubmitVariationsResponse
import models.{BusinessType, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.contactdetails.{BusinessEmailAddressPage, ContactDetailsChangesPage}
import pages.{BusinessTypePage, DeclarationPage, GroupMemberPage}
import play.api.libs.json.Json
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.GamblingService
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import views.html.DeclarationView

import scala.concurrent.Future

class DeclareAndSubmitControllerSpec extends SpecBase with MockitoSugar {

  private val onwardRoute = Call("GET", "/foo")

  private val backendResponse = SubmitVariationsResponse(acknowledgementReference = "X7DWSAC5E4TBJ3A", submissionTimestamp = "2026-11-27T17:23:02Z")

  private val declaringAnswers: UserAnswers = emptyUserAnswers
    .setOriginal(BusinessEmailAddressPage, "loaded@hmrc.gov.uk")
    .success
    .value
    .set(GroupMemberPage, false)
    .success
    .value
    .set(BusinessTypePage, BusinessType.Soleproprietor)
    .success
    .value
    .set(ContactDetailsChangesPage, true)
    .success
    .value

  private def submitWith(result: Future[Option[SubmitVariationsResponse]]): (GamblingService, SessionRepository, play.api.Application) = {

    val mockService = mock[GamblingService]
    val mockSession = mock[SessionRepository]

    when(mockService.submitVariations(any[String](), any[UserAnswers]())(using any[HeaderCarrier]())).thenReturn(result)
    when(mockSession.set(any[UserAnswers]())).thenReturn(Future.successful(true))

    val application = applicationBuilder(userAnswers = Some(declaringAnswers))
      .overrides(
        bind[GamblingService].toInstance(mockService),
        bind[SessionRepository].toInstance(mockSession),
        bind[Navigator].toInstance(FakeNavigator(onwardRoute))
      )
      .build()
    (mockService, mockSession, application)
  }

  "DeclareAndSubmitController" - {

    "must return OK and the correct view for a GET when isGroupMember is true" in {

      val userAnswers = emptyUserAnswers
        .set(GroupMemberPage, true)
        .success
        .value
        .set(BusinessTypePage, BusinessType.Partnership)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()
      val formProvider = new DeclarationSubmittedFormProvider()
      val form = formProvider()

      running(application) {
        val request = FakeRequest(GET, routes.DeclareAndSubmitController.onPageLoad().url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[DeclarationView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, true)(request, messages(application)).toString
      }
    }

    "must return OK and the correct view for a GET when isGroupMember is false" in {
      val userAnswers = emptyUserAnswers
        .set(GroupMemberPage, false)
        .success
        .value
        .set(BusinessTypePage, BusinessType.Soleproprietor)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()
      val formProvider = new DeclarationSubmittedFormProvider()
      val form = formProvider()

      running(application) {
        val request = FakeRequest(GET, routes.DeclareAndSubmitController.onPageLoad().url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[DeclarationView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, false)(request, messages(application)).toString
      }
    }

    "must redirect to the system error page view for a GET when isGroupMember is missing" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, routes.DeclareAndSubmitController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
      }
    }

    "onSubmit" - {
      "must submit the changes, keep the acknowledgement, clear the session's changes and flags, and redirect to next page" in {

        val (mockService, mockSession, application) = submitWith(Future.successful(Some(backendResponse)))

        running(application) {
          val request = FakeRequest(POST, routes.DeclareAndSubmitController.onSubmit().url)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url

          verify(mockService).submitVariations(eqTo("id"), any[UserAnswers]())(using any[HeaderCarrier])

          val savedAnswers = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSession).set(savedAnswers.capture())
          val saved = savedAnswers.getValue

          saved.submitVariationsResponse mustBe Some(backendResponse) // acknowledgement saved to UserAnswers
          saved.modified.data mustBe Json.obj() // cleared session
          saved.flags.data mustBe Json.obj()
          saved.original mustBe declaringAnswers.original // loaded answers are kept
          saved.get(DeclarationPage) mustBe None
        }
      }

      "must redirect to change registration details summary without saving when there are no changes to submit" in {

        val (_, mockSession, application) = submitWith(Future.successful(None))

        running(application) {
          val request = FakeRequest(POST, routes.DeclareAndSubmitController.onSubmit().url)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.ChangeRegistrationDetailsController.onPageLoad().url

          verify(mockSession, never()).set(any[UserAnswers])
        }
      }

      "must redirect to system error page without saving when submission fails" in {

        val (_, mockSession, application) = submitWith(Future.failed(UpstreamErrorResponse("At least one section must have changed", BAD_REQUEST)))

        running(application) {
          val request = FakeRequest(POST, routes.DeclareAndSubmitController.onSubmit().url)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url

          verify(mockSession, never()).set(any[UserAnswers])
        }
      }
    }
  }
}
