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

package controllers.groupmemberdetails

import base.SpecBase
import forms.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIFormProvider
import models.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNI
import models.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIWithIndex
import models.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIWithIndex.*
import models.{NormalMode, UserAnswers}
import navigation.GroupMemberDetailsNavigator
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.*
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import utils.PartnerUtils
import viewmodels.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIViewModel
import views.html.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIView

import scala.concurrent.Future

class GroupMemberOtherLicencesAndPermitsNIControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute = Call("GET", "/foo")

  val index = "0"
  val mode = NormalMode

  val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

  lazy val groupMemberOtherLicencesAndPermitsNIRoute: String =
    controllers.groupmemberdetails.routes.GroupMemberOtherLicencesAndPermitsNIController.onPageLoad(index, mode).url

  lazy val groupMemberOtherLicencesAndPermitsNISubmitRoute: String =
    controllers.groupmemberdetails.routes.GroupMemberOtherLicencesAndPermitsNIController.onSubmit(index, mode).url

  val formProvider = new GroupMemberOtherLicencesAndPermitsNIFormProvider()
  val form = formProvider()

  val licencesAndPermits = GroupMemberOtherLicencesAndPermitsNIWithIndex(index, mode)

  val blankAnswers = UserAnswers(userAnswersId, Json.obj())

  private val userAnswers = blankAnswers
    .set(MemberDetailsLicenceAmusementPage(businessNumberOrIndex), true).get
    .set(MemberDetailsLicenceBingoPage(businessNumberOrIndex), false).get
    .set(MemberDetailsLicenceBookmakingPage(businessNumberOrIndex), false).get
    .set(MemberDetailsLicenceServeAlcoholPage(businessNumberOrIndex), true).get
    .set(MemberDetailsLicenceRegCertPage(businessNumberOrIndex), false).get

  "GroupMemberOtherLicencesAndPermitsNI Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, groupMemberOtherLicencesAndPermitsNIRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[GroupMemberOtherLicencesAndPermitsNIView]
        val preparedForm = form.fill(licencesAndPermits.getSelectedLicencesAndPermits(userAnswers))
        val viewModel = GroupMemberOtherLicencesAndPermitsNIViewModel(preparedForm)(messages(application))

        status(result) mustEqual OK

        contentAsString(result) mustBe view(preparedForm, mode, index, viewModel)(request, messages(application)).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, groupMemberOtherLicencesAndPermitsNIRoute)
        val view = application.injector.instanceOf[GroupMemberOtherLicencesAndPermitsNIView]

        val result = route(application, request).value
        val preparedForm = form.fill(licencesAndPermits.getSelectedLicencesAndPermits(userAnswers))
        val checkboxes = GroupMemberOtherLicencesAndPermitsNIViewModel(preparedForm)(messages(application))

        status(result) mustEqual OK

        contentAsString(result) mustEqual view(preparedForm, mode, index, checkboxes)(request, messages(application)).toString
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockNavigator = mock[GroupMemberDetailsNavigator]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
      when(mockNavigator.nextPage(any(), any(), any())) thenReturn onwardRoute

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(mockNavigator),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      val set = licencesAndPermits.getSelectedLicencesAndPermits(userAnswers)

      running(application) {
        val request =
          FakeRequest(POST, groupMemberOtherLicencesAndPermitsNISubmitRoute)
            .withFormUrlEncodedBody(form.fill(set).data.toSeq*)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must save correct user answers data" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockNavigator = mock[GroupMemberDetailsNavigator]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
      when(mockNavigator.nextPage(any(), any(), any())) thenReturn onwardRoute

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(mockNavigator),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      val set = licencesAndPermits.getSelectedLicencesAndPermits(userAnswers)

      running(application) {
        val request =
          FakeRequest(POST, groupMemberOtherLicencesAndPermitsNISubmitRoute)
            .withFormUrlEncodedBody(form.fill(set).data.toSeq*)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())

        savedAnswersCaptor.getValue.get(MemberDetailsLicenceAmusementPage(businessNumberOrIndex)).value mustEqual true
        savedAnswersCaptor.getValue.get(MemberDetailsLicenceBingoPage(businessNumberOrIndex)).value mustEqual false
        savedAnswersCaptor.getValue.get(MemberDetailsLicenceBookmakingPage(businessNumberOrIndex)).value mustEqual false
        savedAnswersCaptor.getValue.get(MemberDetailsLicenceServeAlcoholPage(businessNumberOrIndex)).value mustEqual true
        savedAnswersCaptor.getValue.get(MemberDetailsLicenceRegCertPage(businessNumberOrIndex)).value mustEqual false
        savedAnswersCaptor.getValue.get(MemberDetailsNoOtherLicencesAndPermitsNIPage(businessNumberOrIndex)).value mustEqual false
      }
    }

    "must set all to false if none option submitted" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockNavigator = mock[GroupMemberDetailsNavigator]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
      when(mockNavigator.nextPage(any(), any(), any())) thenReturn onwardRoute

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(mockNavigator),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      val set: Set[GroupMemberOtherLicencesAndPermitsNI] = Set(noOtherLicencesAndPermits)

      running(application) {
        val request =
          FakeRequest(POST, groupMemberOtherLicencesAndPermitsNISubmitRoute)
            .withFormUrlEncodedBody(form.fill(set).data.toSeq*)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())

        savedAnswersCaptor.getValue.get(MemberDetailsLicenceAmusementPage(businessNumberOrIndex)).value mustEqual false
        savedAnswersCaptor.getValue.get(MemberDetailsLicenceBingoPage(businessNumberOrIndex)).value mustEqual false
        savedAnswersCaptor.getValue.get(MemberDetailsLicenceBookmakingPage(businessNumberOrIndex)).value mustEqual false
        savedAnswersCaptor.getValue.get(MemberDetailsLicenceServeAlcoholPage(businessNumberOrIndex)).value mustEqual false
        savedAnswersCaptor.getValue.get(MemberDetailsLicenceRegCertPage(businessNumberOrIndex)).value mustEqual false
        savedAnswersCaptor.getValue.get(MemberDetailsNoOtherLicencesAndPermitsNIPage(businessNumberOrIndex)).value mustEqual true
      }
    }

    "must flag the section as submitted but not changed when the same licences and permits are submitted" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockNavigator = mock[GroupMemberDetailsNavigator]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
      when(mockNavigator.nextPage(any(), any(), any())) thenReturn onwardRoute

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(mockNavigator),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      val set = licencesAndPermits.getSelectedLicencesAndPermits(userAnswers)

      running(application) {
        val request =
          FakeRequest(POST, groupMemberOtherLicencesAndPermitsNISubmitRoute)
            .withFormUrlEncodedBody(form.fill(set).data.toSeq*)

        status(route(application, request).value) mustEqual SEE_OTHER

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())

        savedAnswersCaptor.getValue.get(MemberDetailsSubmittedPage(businessNumberOrIndex)).value mustEqual true
        savedAnswersCaptor.getValue.get(MemberDetailsChangesPage(businessNumberOrIndex)).value mustEqual false
      }
    }

    "must flag the section as changed when different licences and permits are submitted" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockNavigator = mock[GroupMemberDetailsNavigator]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
      when(mockNavigator.nextPage(any(), any(), any())) thenReturn onwardRoute

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(mockNavigator),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      val set: Set[GroupMemberOtherLicencesAndPermitsNI] = Set(noOtherLicencesAndPermits)

      running(application) {
        val request =
          FakeRequest(POST, groupMemberOtherLicencesAndPermitsNISubmitRoute)
            .withFormUrlEncodedBody(form.fill(set).data.toSeq*)

        status(route(application, request).value) mustEqual SEE_OTHER

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())

        savedAnswersCaptor.getValue.get(MemberDetailsSubmittedPage(businessNumberOrIndex)).value mustEqual true
        savedAnswersCaptor.getValue.get(MemberDetailsChangesPage(businessNumberOrIndex)).value mustEqual true
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = applicationBuilder(userAnswers = Some(blankAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, groupMemberOtherLicencesAndPermitsNISubmitRoute)
            .withFormUrlEncodedBody(("x", "invalid value"))

        val boundForm = form.bind(Map("x" -> "invalid value"))

        val view = application.injector.instanceOf[GroupMemberOtherLicencesAndPermitsNIView]

        val result = route(application, request).value
        val checkboxes = GroupMemberOtherLicencesAndPermitsNIViewModel(boundForm)(messages(application))

        status(result) mustEqual BAD_REQUEST

        contentAsString(result) mustEqual view(boundForm, mode, index, checkboxes)(request, messages(application)).toString
      }
    }
  }
}