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

package controllers.correspondencedetails

import base.{LoadedSectionDetails, SpecBase}
import controllers.routes
import forms.businesscontactdetails.BusinessContactNumberFormProvider
import models.Journey.CorrespondenceJourney
import models.{ContactNumber, NormalMode, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.verify
import org.scalatestplus.mockito.MockitoSugar
import pages.correspondencedetails.{CorrespondenceContactNumberPage, CorrespondenceDetailsChangesPage, CorrespondenceDetailsSection}
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.correspondencedetails.CorrespondenceContactNumberView

class CorrespondenceContactNumberControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute = Call("GET", "/foo")

  val formProvider = new BusinessContactNumberFormProvider()
  val form = formProvider("correspondenceContactNumber")

  val data = Json.obj(
    "correspondenceDetailsSection" -> Json.obj(
      CorrespondenceContactNumberPage.toString -> Json.obj(
        "phoneNumber"       -> "01632 960 001",
        "mobilePhoneNumber" -> "07700900000"
      )
    )
  )

  val noAnswers = LoadedSectionDetails(userAnswersId, Json.obj(), CorrespondenceDetailsSection)

  lazy val correspondenceContactNumberRoute =
    controllers.correspondencedetails.routes.CorrespondenceContactNumberController.onPageLoad().url

  lazy val correspondenceContactNumberSubmitRoute =
    controllers.correspondencedetails.routes.CorrespondenceContactNumberController.onSubmit()

  val userAnswers = LoadedSectionDetails(userAnswersId, data, CorrespondenceDetailsSection)

  "CorrespondenceContact Controller" - {

    "must return OK and the correct view for a GET" in {

      val application =
        applicationBuilder(userAnswers = Some(noAnswers)).build()

      running(application) {

        val request = FakeRequest(GET, correspondenceContactNumberRoute)

        val view = application.injector.instanceOf[CorrespondenceContactNumberView]

        val result = route(application, request).value

        status(result) mustEqual OK

        contentAsString(result) mustEqual
          view(form, CorrespondenceJourney, NormalMode, correspondenceContactNumberSubmitRoute)(request, messages(application)).toString
      }
    }

    "must populate the view correctly on a GET when previously answered" in {

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {

        val request = FakeRequest(GET, correspondenceContactNumberRoute)

        val view = application.injector.instanceOf[CorrespondenceContactNumberView]

        val result = route(application, request).value

        status(result) mustEqual OK

        contentAsString(result) mustEqual
          view(
            form.fill(
              ContactNumber(
                Some("01632 960 001"),
                Some("07700900000")
              )
            ),
            CorrespondenceJourney,
            NormalMode,
            correspondenceContactNumberSubmitRoute
          )(request, messages(application)).toString
      }
    }

    "must redirect to next page when valid data is submitted" in {

      val mockSessionRepository = savingSessionRepository

      val application =
        applicationBuilder(Some(noAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, correspondenceContactNumberRoute)
            .withFormUrlEncodedBody(
              ("phoneNumber", "01632 960 001"),
              ("mobileNumber", "07700900000")
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must update data correctly when submitted in" in {

      val mockSessionRepository = savingSessionRepository
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, correspondenceContactNumberRoute)
            .withFormUrlEncodedBody(
              ("phoneNumber", "01632 960 001"),
              ("mobileNumber", "07111 111 111")
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(CorrespondenceContactNumberPage).value mustEqual ContactNumber(
          Some("01632 960 001"),
          Some("07111 111 111")
        )
      }
    }

    "must flag CorrespondenceDetailsChangesPage when data changed in" in {

      val mockSessionRepository = savingSessionRepository
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, correspondenceContactNumberRoute)
            .withFormUrlEncodedBody(
              ("phoneNumber", "01632 960 001"),
              ("mobileNumber", "07111 111 111")
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(CorrespondenceContactNumberPage).value mustEqual ContactNumber(
          Some("01632 960 001"),
          Some("07111 111 111")
        )
        savedAnswersCaptor.getValue.get(CorrespondenceDetailsChangesPage).value mustEqual true
      }
    }

    "must return Bad Request and errors when invalid data is submitted" in {

      val application =
        applicationBuilder(userAnswers = Some(noAnswers)).build()

      running(application) {

        val request =
          FakeRequest(POST, correspondenceContactNumberRoute)
            .withFormUrlEncodedBody(
              ("phoneNumber", "invalid"),
              ("mobileNumber", "invalid")
            )

        val boundForm =
          form.bind(
            Map(
              "phoneNumber"  -> "invalid",
              "mobileNumber" -> "invalid"
            )
          )

        val view = application.injector.instanceOf[CorrespondenceContactNumberView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST

        contentAsString(result) mustEqual
          view(boundForm, CorrespondenceJourney, NormalMode, correspondenceContactNumberSubmitRoute)(request, messages(application)).toString
      }
    }

    "must redirect to Journey Recovery for a GET if no data" in {

      val application =
        applicationBuilder(userAnswers = None).build()

      running(application) {

        val request = FakeRequest(GET, correspondenceContactNumberRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no data" in {

      val application =
        applicationBuilder(userAnswers = None).build()

      running(application) {

        val request =
          FakeRequest(POST, correspondenceContactNumberRoute)
            .withFormUrlEncodedBody(
              ("phoneNumber", "01632 960 001"),
              ("mobileNumber", "07700900000")
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.SystemErrorController.onPageLoad().url
      }
    }
  }
}
