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
import controllers.groupmemberdetails.routes.GroupMemberDateOfIncorporationController
import forms.groupmemberdetails.GroupMemberDateOfIncorporationFormProvider
import models.{CheckMode, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, FakeNavigator, GroupMemberDetailsNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, verifyNoInteractions, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.MemberDetailsDateOfIncorporationPage
import play.api.i18n.Messages
import play.api.inject.bind
import play.api.mvc.{AnyContentAsEmpty, AnyContentAsFormUrlEncoded, Call}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.groupmemberdetails.GroupMemberDateOfIncorporationView

import java.time.{LocalDate, ZoneOffset}
import scala.concurrent.Future

class GroupMemberDateOfIncorporationControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private implicit val messages: Messages = stubMessages()
  private val newMemberIndex = newMemberIndex1.toString

  private def pageLoadUrl(index: String, mode: Mode): String = GroupMemberDateOfIncorporationController.onPageLoad(index, mode).url

  private val formProvider = new GroupMemberDateOfIncorporationFormProvider()
  private def form = formProvider()

  val validDate: LocalDate = LocalDate.now(ZoneOffset.UTC)
  val mode: Mode = NormalMode
  val index = "0"

  def getRequest: FakeRequest[AnyContentAsEmpty.type] = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))

  def postRequest(): FakeRequest[AnyContentAsFormUrlEncoded] =
    FakeRequest(POST, pageLoadUrl(newMemberIndex, NormalMode))
      .withFormUrlEncodedBody(
        "value.day"   -> validDate.getDayOfMonth.toString,
        "value.month" -> validDate.getMonthValue.toString,
        "value.year"  -> validDate.getYear.toString
      )

  "DateOfIncorporation Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(Some(userAnswersOfNewGroupMemberDetails)).build()

      running(application) {
        val result = route(application, getRequest).value

        val view = application.injector.instanceOf[GroupMemberDateOfIncorporationView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, mode, index)(getRequest, messages(application)).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers = UserAnswers(mgdRegNumber).set(MemberDetailsDateOfIncorporationPage(newMemberIndex1), validDate).success.value
      val application = applicationBuilder(Some(userAnswers)).build()

      running(application) {
        implicit val msgs: Messages = messages(application)
        val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
        val result = route(application, request).value
        val view = application.injector.instanceOf[GroupMemberDateOfIncorporationView]

        status(result) mustBe OK
        contentAsString(result) mustBe view(form.fill(validDate), mode, index)(request, msgs).toString
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(userAnswersOfNewGroupMemberDetails))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val result = route(application, postRequest()).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must return OK for a GET" in {
      val application = applicationBuilder(userAnswers = Some(userAnswersOfExistingGroupMemberDetails)).build()

      running(application) {
        val result = route(application, getRequest).value
        val view = application.injector.instanceOf[GroupMemberDateOfIncorporationView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, mode, index)(getRequest, messages(application)).toString
      }
    }

    "must redirect to company registration number when a valid date is submitted" in {
      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationBuilder(Some(userAnswersOfExistingGroupMemberDetails))
        .overrides(
          bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

      running(application) {
        val result = route(application, postRequest()).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = applicationBuilder(userAnswers = Some(userAnswersOfExistingGroupMemberDetails)).build()

      val request =
        FakeRequest(POST, pageLoadUrl(newMemberIndex, NormalMode))
          .withFormUrlEncodedBody("value.day" -> "31", "value.month" -> "4", "value.year" -> "2007")

      running(application) {
        val boundForm = form.bind(Map("value.day" -> "31", "value.month" -> "4", "value.year" -> "2007"))

        val view = application.injector.instanceOf[GroupMemberDateOfIncorporationView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(boundForm, mode, index)(request, messages(application)).toString
      }
    }

    "must return a Bad Request with the invalid date error when invalid fields are submitted with a missing year" in {

      val application = applicationBuilder(userAnswers = Some(userAnswersOfExistingGroupMemberDetails)).build()

      val invalidData = Map("value.day" -> "$$", "value.month" -> "me", "value.year" -> "")

      val request =
        FakeRequest(POST, pageLoadUrl(newMemberIndex, NormalMode))
          .withFormUrlEncodedBody(invalidData.toSeq*)

      running(application) {
        val boundForm = formProvider()(messages(application)).bind(invalidData)

        val view = application.injector.instanceOf[GroupMemberDateOfIncorporationView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        boundForm.errors.map(_.message).distinct mustEqual Seq("groupMemberDateOfIncorporation.error.invalid")
        contentAsString(result) mustEqual view(boundForm, mode, index)(request, messages(application)).toString
      }
    }

    "must redirect to System Error for a GET when no session exists" in {
      val application = applicationBuilder(None).build()

      running(application) {
        val request = FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))
        val result = route(application, request).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to System Error without saving for a POST when no session exists" in {
      val mockSessionRepository = mock[SessionRepository]
      val application = applicationBuilder(None)
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val request = FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
        verifyNoInteractions(mockSessionRepository)
      }
    }

    Seq(
      ("a new date", None, false, true),
      ("a changed date", Some(LocalDate.of(2007, 3, 27)), false, true),
      ("an unchanged date", Some(validDate), false, false),
      ("an unchanged date with previous changes", Some(validDate), true, true)
    ).foreach { case (description, previousDate, previouslyChanged, expectedChanged) =>
      s"set the submitted and change flags correctly for $description" in {
        val initialAnswers = previousDate
          .fold(userAnswersOfExistingGroupMemberDetails) { date =>
            userAnswersOfExistingGroupMemberDetails.set(MemberDetailsDateOfIncorporationPage(newMemberIndex1), date).success.value
          }
//          TODO When the group member details submitted and change pages are implemented these checks can be too
//          .set(MemberDetailsChangesPage, previouslyChanged)
//          .success
//          .value
//          .set(MemberDetailsSubmittedPage, false)
//          .success
//          .value
        val mockSessionRepository = mock[SessionRepository]
        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
        val application = applicationBuilder(userAnswers = Some(initialAnswers))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

        running(application) {
          val result = route(application, postRequest()).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url
          val savedAnswers = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSessionRepository).set(savedAnswers.capture())
//          TODO When the group member details submitted and change pages are implemented these checks can be too
//          savedAnswers.getValue.get(MemberDetailsSubmittedPage).value mustEqual true
//          savedAnswers.getValue.get(MemberDetailsChangesPage).value mustEqual expectedChanged
        }
      }
    }
  }
}
