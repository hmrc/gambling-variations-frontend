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
import controllers.groupmemberdetails.routes.GroupMemberAssociatedRegNumberController
import forms.shared.RegistrationNumberFormProvider
import models.Journey.GroupMembersJourney
import models.{CheckMode, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{MemberDetailsAssociatedRegistrationNumbersPage, MemberDetailsChosenAssociateRegNumberPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.shared.TextInputView

class GroupMemberAssociatedRegNumberControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val inputKey = "AssociatedRegNumber"
  private val fieldName = "value"

  private val validRegistrationNumber = "XRM00000000574"

  private val formProvider = new RegistrationNumberFormProvider()

  private val form: Form[String] =
    formProvider()(GroupMembersJourney, inputKey)

  private val newMemberIndex = newMemberIndex1.toString

  private val newMemberPage =
    MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1)

  private val existingMemberPage =
    MemberDetailsAssociatedRegistrationNumbersPage(businessPartnerNumber1)

  private val newMemberUserAnswers: UserAnswers =
    UserAnswers(mgdRegNumber)
      .set(newMemberPage, Seq(validRegistrationNumber))
      .success
      .value

  private val existingMemberUserAnswers: UserAnswers =
    userAnswersOfExistingGroupMemberDetails
      .set(existingMemberPage, Seq(validRegistrationNumber))
      .success
      .value

  private val newMemberEditingUserAnswers: UserAnswers =
    newMemberUserAnswers
      .set(
        MemberDetailsChosenAssociateRegNumberPage(newMemberIndex1),
        validRegistrationNumber
      )
      .success
      .value

  private val existingMemberEditingUserAnswers: UserAnswers =
    existingMemberUserAnswers
      .set(
        MemberDetailsChosenAssociateRegNumberPage(businessPartnerNumber1),
        validRegistrationNumber
      )
      .success
      .value

  private def pageLoadUrl(index: String, mode: Mode): String =
    GroupMemberAssociatedRegNumberController.onPageLoad(index, mode).url

  private def submitUrl(index: String, mode: Mode): String =
    GroupMemberAssociatedRegNumberController.onSubmit(index, mode).url

  private def renderedOnLoad(
    userAnswers: UserAnswers,
    index: String,
    mode: Mode,
    expectedForm: Form[String]
  ): Unit = {

    val application =
      applicationBuilder(userAnswers = Some(userAnswers)).build()

    running(application) {
      val request = FakeRequest(GET, pageLoadUrl(index, mode))
      val result = route(application, request).value
      val view = application.injector.instanceOf[TextInputView]

      status(result) mustBe OK

      contentAsString(result) mustBe view(
        expectedForm,
        GroupMembersJourney,
        inputKey,
        GroupMemberAssociatedRegNumberController.onSubmit(index, mode),
        hint  = Some(s"$inputKey.hint"),
        width = viewmodels.InputWidth.Fixed20
      )(
        request,
        messages(application)
      ).toString
    }
  }

  private def submitAndCapture(
    userAnswers: UserAnswers,
    index: String,
    mode: Mode,
    registrationNumber: String
  ): UserAnswers = {

    val sessionRepository = savingSessionRepository

    val application =
      applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(
          bind[GroupMemberDetailsNavigator].toInstance(
            new FakeGroupMemberDetailsNavigator(onwardRoute)
          ),
          bind[SessionRepository].toInstance(sessionRepository)
        )
        .build()

    running(application) {
      val request =
        FakeRequest(POST, submitUrl(index, mode))
          .withFormUrlEncodedBody(fieldName -> registrationNumber)

      val result = route(application, request).value

      status(result) mustBe SEE_OTHER
      redirectLocation(result).value mustBe onwardRoute.url

      val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
      verify(sessionRepository).set(captor.capture())

      captor.getValue
    }
  }

  private def badRequestWithoutSaving(
    userAnswers: UserAnswers,
    index: String,
    mode: Mode
  ): Unit = {

    val sessionRepository = mock[SessionRepository]

    val application =
      applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(
          bind[SessionRepository].toInstance(sessionRepository)
        )
        .build()

    running(application) {
      val request =
        FakeRequest(POST, submitUrl(index, mode))
          .withFormUrlEncodedBody(fieldName -> "")

      val result = route(application, request).value

      val view = application.injector.instanceOf[TextInputView]
      val boundForm = form.bind(Map(fieldName -> ""))

      status(result) mustBe BAD_REQUEST

      contentAsString(result) mustBe view(
        boundForm,
        GroupMembersJourney,
        inputKey,
        GroupMemberAssociatedRegNumberController.onSubmit(index, mode),
        hint  = Some(s"$inputKey.hint"),
        width = viewmodels.InputWidth.Fixed20
      )(
        request,
        messages(application)
      ).toString

      verify(sessionRepository, never()).set(any())
    }
  }

  "GroupMemberAssociatedRegNumberController" - {

    "for a new member" - {

      "must display an empty form on a GET when no registration numbers exist" in {
        renderedOnLoad(
          UserAnswers(mgdRegNumber),
          newMemberIndex,
          NormalMode,
          form
        )
      }

      "must populate the form on a GET when editing an existing registration number" in {
        renderedOnLoad(
          newMemberEditingUserAnswers,
          newMemberIndex,
          NormalMode,
          form.fill(validRegistrationNumber)
        )
      }

      "must save a registration number and redirect to the next page" in {
        val saved = submitAndCapture(
          UserAnswers(mgdRegNumber),
          newMemberIndex,
          NormalMode,
          validRegistrationNumber
        )

        saved.get(newMemberPage).value mustBe Seq(validRegistrationNumber)

        saved.get(
          MemberDetailsChosenAssociateRegNumberPage(newMemberIndex1)
        ) mustBe None
      }

      "must update an existing registration number when editing" in {
        val saved = submitAndCapture(
          newMemberEditingUserAnswers,
          newMemberIndex,
          NormalMode,
          validRegistrationNumber
        )

        saved.get(newMemberPage).value mustBe Seq(validRegistrationNumber)

        saved.get(
          MemberDetailsChosenAssociateRegNumberPage(newMemberIndex1)
        ) mustBe None
      }

      "must return a Bad Request and not save when the registration number is invalid" in {
        badRequestWithoutSaving(
          UserAnswers(mgdRegNumber),
          newMemberIndex,
          NormalMode
        )
      }

      "must not allow a duplicate registration number when adding" in {
        val sessionRepository = mock[SessionRepository]

        val application =
          applicationBuilder(userAnswers = Some(newMemberUserAnswers))
            .overrides(
              bind[SessionRepository].toInstance(sessionRepository)
            )
            .build()

        running(application) {
          val request =
            FakeRequest(POST, submitUrl(newMemberIndex, NormalMode))
              .withFormUrlEncodedBody(fieldName -> validRegistrationNumber)

          val result = route(application, request).value

          status(result) mustBe BAD_REQUEST

          contentAsString(result) must include(
            messages(application)(
              GroupMembersJourney.messageKey(s"$inputKey.error.duplicate")
            )
          )

          verify(sessionRepository, never()).set(any())
        }
      }
    }

    "for an existing member" - {

      "must populate the form when editing an existing registration number" in {
        renderedOnLoad(
          existingMemberEditingUserAnswers,
          businessPartnerNumber1,
          CheckMode,
          form.fill(validRegistrationNumber)
        )
      }

      "must save a registration number and redirect to the next page" in {
        val saved = submitAndCapture(
          userAnswersOfExistingGroupMemberDetails,
          businessPartnerNumber1,
          CheckMode,
          validRegistrationNumber
        )

        saved.get(existingMemberPage).value mustBe Seq(validRegistrationNumber)
      }

      "must update an existing registration number when editing" in {
        val saved = submitAndCapture(
          existingMemberEditingUserAnswers,
          businessPartnerNumber1,
          CheckMode,
          validRegistrationNumber
        )

        saved.get(existingMemberPage).value mustBe Seq(validRegistrationNumber)

        saved.get(
          MemberDetailsChosenAssociateRegNumberPage(businessPartnerNumber1)
        ) mustBe None
      }

      "must return a Bad Request and not save when the registration number is invalid" in {
        badRequestWithoutSaving(
          userAnswersOfExistingGroupMemberDetails,
          businessPartnerNumber1,
          CheckMode
        )
      }

      "must redirect to the system error page when the member cannot be loaded on a GET" in {
        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request =
            FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))

          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe
            controllers.routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to the system error page when the member cannot be loaded on a POST" in {
        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request =
            FakeRequest(POST, submitUrl(businessPartnerNumber1, CheckMode))
              .withFormUrlEncodedBody(fieldName -> validRegistrationNumber)

          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe
            controllers.routes.SystemErrorController.onPageLoad().url
        }
      }
    }
  }
}
