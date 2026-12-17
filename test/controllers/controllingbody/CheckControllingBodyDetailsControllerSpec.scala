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
import connectors.GamblingConnector
import models.BusinessType.Corporatebody
import models.{Address, ContactNumber, UserAnswers}
import models.controllingbody.ControllingBody
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.controllingbody.*
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import viewmodels.checkAnswers.controllingbody.CheckControllingBodyDetailsViewModel
import views.html.controllingbody.CheckControllingBodyDetailsView

import java.time.LocalDate
import scala.concurrent.Future

class CheckControllingBodyDetailsControllerSpec extends SpecBase with MockitoSugar {

  private lazy val checkControllingBodyDetailsRoute = routes.CheckControllingBodyDetailsController.onPageLoad().url

  private val userAnswers: UserAnswers =
    (for {
      answers <- LoadedControllingBody(userAnswersId).setOriginal(ControllingBodyBusinessTypePage, Corporatebody)
      answers <- answers.setOriginal(ControllingBodyBusinessNamePage, "BRUCE HOPKINS LIMITED")
    } yield answers).success.value

  private val controllingBodyDetails: ControllingBody =
    Json
      .obj("mgdRegNumber" -> mgdRegNum, "isRepMemSameAsCb" -> "0", "businessName" -> "BRUCE HOPKINS LIMITED", "typeOfControllingBody" -> 2)
      .as[ControllingBody]

  "CheckControllingBodyDetails Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, checkControllingBodyDetailsRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[CheckControllingBodyDetailsView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(CheckControllingBodyDetailsViewModel.from(userAnswers))(request, messages(application)).toString
      }
    }

    "must record that the page has been shown the first time it is shown" in {
      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val result = route(application, FakeRequest(GET, checkControllingBodyDetailsRoute)).value

        status(result) mustEqual OK

        val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(mockSessionRepository).set(captor.capture())
        captor.getValue.get(ControllingBodyCheckDetailsShownPage).value mustBe true
      }
    }

    "must not save the answers again once the page has been shown" in {
      val mockSessionRepository = mock[SessionRepository]
      val shown = userAnswers.set(ControllingBodyCheckDetailsShownPage, true).success.value

      val application =
        applicationBuilder(userAnswers = Some(shown))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val result = route(application, FakeRequest(GET, checkControllingBodyDetailsRoute)).value

        status(result) mustEqual OK
        verify(mockSessionRepository, never()).set(any())
      }
    }

    "must load the controlling body details from the backend when they are not in the session yet" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockGamblingConnector = mock[GamblingConnector]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
      when(mockGamblingConnector.getControllingBodyDetails(any())(any())) thenReturn Future.successful(controllingBodyDetails)

      val application =
        applicationBuilder(userAnswers = None)
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[GamblingConnector].toInstance(mockGamblingConnector)
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, checkControllingBodyDetailsRoute)

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) must include("BRUCE HOPKINS LIMITED")
      }
    }

    "must redirect to the system error page when the controlling body details cannot be loaded" in {

      val mockGamblingConnector = mock[GamblingConnector]

      when(mockGamblingConnector.getControllingBodyDetails(any())(any())) thenReturn Future.failed(new RuntimeException("backend unavailable"))

      val application =
        applicationBuilder(userAnswers = None)
          .overrides(bind[GamblingConnector].toInstance(mockGamblingConnector))
          .build()

      running(application) {
        val request = FakeRequest(GET, checkControllingBodyDetailsRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
      }
    }

    "onSubmit, when a new controlling body is added in place of the representative member" - {

      val representativeMember = LoadedControllingBody(userAnswersId).setOriginal(ControllingBodyIsRepMemSameAsCbPage, true).success.value

      // A corporate body incorporated in the UK with every mandatory detail
      val newControllingBody: UserAnswers =
        (for {
          answers <- representativeMember.set(ControllingBodyBusinessTypePage, Corporatebody)
          answers <- answers.set(ControllingBodyBusinessNamePage, "New Controlling Body Ltd")
          answers <- answers.set(ControllingBodyIsUkIncorporatedPage, true)
          answers <- answers.set(ControllingBodyDateOfIncorporationPage, LocalDate.of(2020, 2, 15))
          answers <- answers.set(ControllingBodyCrnPage, "12345678")
          answers <- answers.set(ControllingBodyUtrPage, "1121766916")
          answers <- answers.set(ControllingBodyAddressPage, Address("1 Street", None, None, None, Some("AA1 1AA"), None))
          answers <- answers.set(ControllingBodyContactDetailsPage, ContactNumber(Some("0191 202 2500"), None))
        } yield answers).success.value

      "must record that the representative member is no longer the controlling body when the details are complete" in {
        val mockSessionRepository = mock[SessionRepository]
        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

        val application =
          applicationBuilder(userAnswers = Some(newControllingBody))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val result = route(application, FakeRequest(POST, routes.CheckControllingBodyDetailsController.onSubmit().url)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.ChangeRegistrationDetailsController.onPageLoad().url

          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSessionRepository).set(captor.capture())
          captor.getValue.get(ControllingBodyIsRepMemSameAsCbPage).value mustBe false
          captor.getValue.get(ControllingBodyContinuePage).value mustBe true
        }
      }

      "must leave the representative member as the controlling body while a mandatory detail is missing" in {
        val mockSessionRepository = mock[SessionRepository]
        val incomplete = newControllingBody.remove(ControllingBodyCrnPage).success.value

        val application =
          applicationBuilder(userAnswers = Some(incomplete))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val result = route(application, FakeRequest(POST, routes.CheckControllingBodyDetailsController.onSubmit().url)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.ControllingBodyCompanyRegistrationNumberController.onPageLoad().url
          verify(mockSessionRepository, never()).set(any())
        }
      }
    }
  }
}
