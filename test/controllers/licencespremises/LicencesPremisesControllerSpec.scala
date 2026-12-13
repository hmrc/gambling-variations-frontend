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

package controllers.licencespremises

import base.SpecBase
import forms.licencespremises.LicencesPremisesFormProvider
import models.{Address, LicensePremisesJourney, UserAnswers}
import models.licencespremises.{LicencesAndPremisesRadioOptions, Premises}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.licencespremises.{LicencesPremisesDetailsChangesPage, LicencesPremisesDetailsSubmittedPage, LicencesPremisesPage, PremisesPage}
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.licencespremises.LicencesPremisesView

import scala.concurrent.Future

class LicencesPremisesControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute = Call("GET", "/foo")

  lazy val licencesPremisesRoute = routes.LicencesPremisesController.onPageLoad().url

  val formProvider = new LicencesPremisesFormProvider()
  val form = formProvider(LicensePremisesJourney)

  private val emptyLicencesPremisesAnswers =
    LoadedLicencesPremises(userAnswersId, Json.obj())

  private val premises = Seq(Address("1 Street", None, None, None, Some("AA1 1AA"), None))

  "LicencesAndPremisesRadioOptions Controller" - {

    "must return OK and preselect by post for a GET when the question has not been answered and there are no premises" in {

      val application = applicationBuilder(userAnswers = Some(emptyLicencesPremisesAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, licencesPremisesRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[LicencesPremisesView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form.fill(LicencesAndPremisesRadioOptions.ByPost),
                                               LicensePremisesJourney,
                                               routes.LicencesPremisesController.onSubmit()
                                              )(request, messages(application)).toString
      }
    }

    "must preselect online for a GET when the question has not been answered and there are premises" in {

      val userAnswers = emptyLicencesPremisesAnswers
        .set(PremisesPage, Premises(premises))
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, licencesPremisesRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[LicencesPremisesView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form.fill(LicencesAndPremisesRadioOptions.Online),
                                               LicensePremisesJourney,
                                               routes.LicencesPremisesController.onSubmit()
                                              )(request, messages(application)).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers = emptyLicencesPremisesAnswers
        .set(LicencesPremisesPage, LicencesAndPremisesRadioOptions.values.head)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, licencesPremisesRoute)

        val view = application.injector.instanceOf[LicencesPremisesView]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form.fill(LicencesAndPremisesRadioOptions.values.head),
                                               LicensePremisesJourney,
                                               routes.LicencesPremisesController.onSubmit()
                                              )(request, messages(application)).toString
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(emptyLicencesPremisesAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, licencesPremisesRoute)
            .withFormUrlEncodedBody(("value", LicencesAndPremisesRadioOptions.values.head.toString))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must save the selected option" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(emptyLicencesPremisesAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, licencesPremisesRoute)
            .withFormUrlEncodedBody(("value", LicencesAndPremisesRadioOptions.ByPost.toString))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(LicencesPremisesPage).value mustEqual LicencesAndPremisesRadioOptions.ByPost
      }
    }

    "must redirect to the remove premises warning without saving when by post is selected and there are premises" in {

      val mockSessionRepository = mock[SessionRepository]

      val userAnswers = emptyLicencesPremisesAnswers
        .set(PremisesPage, Premises(premises))
        .success
        .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, licencesPremisesRoute)
            .withFormUrlEncodedBody(("value", LicencesAndPremisesRadioOptions.ByPost.toString))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.RemovePremisesDetailsYesNoController.onPageLoad().url
        verify(mockSessionRepository, never()).set(any())
      }
    }

    "must save online and continue to the next page when there are premises" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val userAnswers = emptyLicencesPremisesAnswers
        .set(PremisesPage, Premises(premises))
        .success
        .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, licencesPremisesRoute)
            .withFormUrlEncodedBody(("value", LicencesAndPremisesRadioOptions.Online.toString))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(LicencesPremisesPage).value mustEqual LicencesAndPremisesRadioOptions.Online
      }
    }

    "must flag the section as submitted but not changed when the method is saved" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(emptyLicencesPremisesAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, licencesPremisesRoute)
            .withFormUrlEncodedBody(("value", LicencesAndPremisesRadioOptions.Online.toString))

        status(route(application, request).value) mustEqual SEE_OTHER

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(LicencesPremisesDetailsSubmittedPage).value mustEqual true
        savedAnswersCaptor.getValue.get(LicencesPremisesDetailsChangesPage).value mustEqual false
      }
    }

    "must return a Bad Request with the required error when no option is selected" in {

      val application = applicationBuilder(userAnswers = Some(emptyLicencesPremisesAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, licencesPremisesRoute)

        val boundForm = form.bind(Map.empty[String, String])

        val view = application.injector.instanceOf[LicencesPremisesView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(boundForm, LicensePremisesJourney, routes.LicencesPremisesController.onSubmit())(request,
                                                                                                                                messages(application)
                                                                                                                               ).toString
        contentAsString(result) must include("Select how you will provide premises addresses")
      }
    }

    "must redirect to SystemError for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, licencesPremisesRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
      }
    }

    "redirect to SystemError for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, licencesPremisesRoute)
            .withFormUrlEncodedBody(("value", LicencesAndPremisesRadioOptions.values.head.toString))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
      }
    }
  }
}
