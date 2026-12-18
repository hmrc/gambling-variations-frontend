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
import controllers.groupmemberdetails.routes.GroupMemberLicenceNumberController
import forms.licencespremises.LicenceNumberFormProvider
import models.Journey.GroupMembersJourney
import models.{CheckMode, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.MemberDetailsLicenceNumberPage
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.licencespremises.LicenceNumberView

import scala.concurrent.Future

class GroupMemberLicenceNumberControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val formProvider = new LicenceNumberFormProvider()
  val form: Form[String] = formProvider(GroupMembersJourney)

  private val newMemberIndex = newMemberIndex1.toString

  private val newMemberUserAnswers: UserAnswers =
    UserAnswers(mgdRegNumber)
      .set(MemberDetailsLicenceNumberPage(newMemberIndex1), newMemberLicenceNumber1)
      .success
      .value

  private val existingMemberUserAnswers: UserAnswers =
    userAnswersOfExistingGroupMemberDetails
      .set(MemberDetailsLicenceNumberPage(businessPartnerNumber1), licenceNumber2)
      .success
      .value

  private def pageLoadUrl(index: String, mode: Mode): String = GroupMemberLicenceNumberController.onPageLoad(index, mode).url

  private def submitUrl(index: String, mode: Mode): String = GroupMemberLicenceNumberController.onSubmit(index, mode).url

  private def savingSessionRepository: SessionRepository = {
    val sessionRepository = mock[SessionRepository]
    when(sessionRepository.set(any())).thenReturn(Future.successful(true))
    sessionRepository
  }

  private def renderedOnLoad(userAnswers: UserAnswers, index: String, mode: Mode, expectedForm: Form[String]): Unit = {
    val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

    running(application) {
      val request = FakeRequest(GET, pageLoadUrl(index, mode))
      val result = route(application, request).value
      val view = application.injector.instanceOf[LicenceNumberView]

      status(result) mustBe OK
      contentAsString(result) mustBe view(expectedForm, GroupMembersJourney, mode, GroupMemberLicenceNumberController.onSubmit(index, mode))(
        request,
        messages(application)
      ).toString
    }
  }

  private def submitAndCapture(userAnswers: UserAnswers, index: String, mode: Mode, licenceNumber: String): UserAnswers = {
    val sessionRepository = savingSessionRepository

    val application = applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(
        bind[GroupMemberDetailsNavigator].toInstance(
          new FakeGroupMemberDetailsNavigator(onwardRoute)
        ),
        bind[SessionRepository].toInstance(sessionRepository)
      )
      .build()

    running(application) {
      val request = FakeRequest(POST, submitUrl(index, mode))
        .withFormUrlEncodedBody("gamblingLicenceNo" -> licenceNumber)

      val result = route(application, request).value

      status(result) mustBe SEE_OTHER
      redirectLocation(result).value mustBe onwardRoute.url

      val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
      verify(sessionRepository).set(captor.capture())

      captor.getValue
    }
  }

  private def badRequestWithoutSaving(userAnswers: UserAnswers, index: String, mode: Mode): Unit = {
    val sessionRepository = mock[SessionRepository]

    val application = applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(
        bind[SessionRepository].toInstance(sessionRepository)
      )
      .build()

    running(application) {
      val request = FakeRequest(POST, submitUrl(index, mode))
        .withFormUrlEncodedBody("gamblingLicenceNo" -> "")

      val result = route(application, request).value
      val view = application.injector.instanceOf[LicenceNumberView]
      val boundForm = form.bind(Map("gamblingLicenceNo" -> ""))

      status(result) mustBe BAD_REQUEST
      contentAsString(result) mustBe view(boundForm, GroupMembersJourney, mode, GroupMemberLicenceNumberController.onSubmit(index, mode))(
        request,
        messages(application)
      ).toString

      verify(sessionRepository, never()).set(any())
    }
  }

  "GroupMemberLicenceNumberController" - {

    "for a new member" - {

      "must display an empty form on a GET when the question has not been answered" in {
        renderedOnLoad(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, form)
      }

      "must populate the form on a GET when the question has previously been answered" in {
        renderedOnLoad(
          newMemberUserAnswers,
          newMemberIndex,
          NormalMode,
          form.fill(newMemberLicenceNumber1)
        )
      }

      "must save the licence number for the member and redirect to the next page" in {

        val saved = submitAndCapture(
          UserAnswers(mgdRegNumber),
          newMemberIndex,
          NormalMode,
          newMemberLicenceNumber1
        )

        saved.get(MemberDetailsLicenceNumberPage(newMemberIndex1)).value mustBe newMemberLicenceNumber1
        saved.flags.data mustBe UserAnswers(mgdRegNumber).flags.data
      }

      "must return a Bad Request and not save when the licence number is invalid" in {
        badRequestWithoutSaving(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode)
      }
    }

    "for an existing member" - {

      "must populate the form on a GET when the question has previously been answered" in {
        renderedOnLoad(
          existingMemberUserAnswers,
          businessPartnerNumber1,
          CheckMode,
          form.fill(licenceNumber2)
        )
      }

      "must update the licence number and redirect to the next page" in {

        val saved = submitAndCapture(
          userAnswersOfExistingGroupMemberDetails,
          businessPartnerNumber1,
          CheckMode,
          licenceNumber2
        )

        saved.get(MemberDetailsLicenceNumberPage(businessPartnerNumber1)).value mustBe licenceNumber2
      }

      "must return a Bad Request and not save when the licence number is invalid" in {
        badRequestWithoutSaving(
          userAnswersOfExistingGroupMemberDetails,
          businessPartnerNumber1,
          CheckMode
        )
      }

      "must redirect to the system error page on a GET when the member cannot be loaded" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to the system error page on a POST when the member cannot be loaded" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(businessPartnerNumber1, CheckMode))
            .withFormUrlEncodedBody("gamblingLicenceNo" -> licenceNumber2)

          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
        }
      }
    }
  }
}
