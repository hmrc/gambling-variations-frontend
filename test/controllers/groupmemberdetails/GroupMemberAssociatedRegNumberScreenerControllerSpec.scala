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
import controllers.groupmemberdetails.routes.GroupMemberAssociatedRegNumberScreenerController
import forms.shared.YesNoScreenerFormProvider
import models.{CheckMode, GroupMembersJourney, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsAssociatedRegNumberYesNoPage, MemberDetailsAssociatedRegistrationNumbersPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.shared.YesNoScreenerView

import java.time.Instant

class GroupMemberAssociatedRegNumberScreenerControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val screenerKey = "AssociatedRegNumberScreener"

  private val form: Form[Boolean] =
    new YesNoScreenerFormProvider()(GroupMembersJourney, screenerKey)

  private val newMemberIndex = newMemberIndex1.toString

  private val newMemberPage =
    MemberDetailsAssociatedRegNumberYesNoPage(newMemberIndex1)

  private val existingMemberPage =
    MemberDetailsAssociatedRegNumberYesNoPage(businessPartnerNumber1)

  private val loadedMemberAnswers: UserAnswers =
    UserAnswers(mgdRegNumber)
      .withSectionLoaded(
        GroupMemberDetailsSection(businessPartnerNumber1),
        Instant.parse("2026-12-17T10:00:00Z")
      )

  private def pageLoadUrl(index: String, mode: Mode): String =
    GroupMemberAssociatedRegNumberScreenerController.onPageLoad(index, mode).url

  private def submitUrl(index: String, mode: Mode): String =
    GroupMemberAssociatedRegNumberScreenerController.onSubmit(index, mode).url

  private def renderedView(
    application: play.api.Application,
    request: play.api.mvc.Request[?],
    form: Form[Boolean],
    index: String,
    mode: Mode
  ): String =
    application.injector
      .instanceOf[YesNoScreenerView]
      .apply(
        form,
        GroupMembersJourney,
        screenerKey,
        GroupMemberAssociatedRegNumberScreenerController.onSubmit(index, mode)
      )(request, messages(application))
      .toString

  private def submitAndCapture(
    userAnswers: UserAnswers,
    index: String,
    mode: Mode,
    answer: Boolean
  ): UserAnswers = {

    val sessionRepository = savingSessionRepository

    val application = applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(
        bind[GroupMemberDetailsNavigator]
          .toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
        bind[SessionRepository].toInstance(sessionRepository)
      )
      .build()

    running(application) {
      val request =
        FakeRequest(POST, submitUrl(index, mode))
          .withFormUrlEncodedBody("value" -> answer.toString)

      val result = route(application, request).value

      status(result) mustBe SEE_OTHER
      redirectLocation(result).value mustBe onwardRoute.url

      val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
      verify(sessionRepository).set(captor.capture())

      captor.getValue
    }
  }

  "GroupMemberAssociatedRegNumberScreenerController" - {

    "for a new member" - {

      "must return OK and an empty form on a GET when the question has not been answered" in {

        val userAnswers = UserAnswers(mgdRegNumber)
        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value

          status(result) mustBe OK

          contentAsString(result) mustBe
            renderedView(application, request, form, newMemberIndex, NormalMode)
        }
      }

      "must populate the form on a GET when the question has been answered" in {

        val userAnswers =
          UserAnswers(mgdRegNumber)
            .set(newMemberPage, true)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value

          status(result) mustBe OK

          contentAsString(result) mustBe
            renderedView(application, request, form.fill(true), newMemberIndex, NormalMode)
        }
      }

      "must save Yes and redirect to the next page" in {

        val saved = submitAndCapture(
          UserAnswers(mgdRegNumber),
          newMemberIndex,
          NormalMode,
          answer = true
        )

        saved.get(newMemberPage).value mustBe true
      }

      "must save No and redirect to the next page" in {

        val saved = submitAndCapture(
          UserAnswers(mgdRegNumber),
          newMemberIndex,
          NormalMode,
          answer = false
        )

        saved.get(newMemberPage).value mustBe false
      }

      "must return a Bad Request and not save when nothing is selected" in {

        val sessionRepository = mock[SessionRepository]

        val application = applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber)))
          .overrides(bind[SessionRepository].toInstance(sessionRepository))
          .build()

        running(application) {
          val request =
            FakeRequest(POST, submitUrl(newMemberIndex, NormalMode))
              .withFormUrlEncodedBody("value" -> "")

          val result = route(application, request).value
          val boundForm = form.bind(Map("value" -> ""))

          status(result) mustBe BAD_REQUEST

          contentAsString(result) mustBe
            renderedView(application, request, boundForm, newMemberIndex, NormalMode)

          contentAsString(result) must include(
            messages(application)("groupMemberDetailsAssociatedRegNumberScreener.error.required")
          )

          verify(sessionRepository, never()).set(any())
        }
      }
      "must remove associated registration numbers when No is submitted" in {

        val associatedRegNumberPage =
          MemberDetailsAssociatedRegistrationNumbersPage(newMemberIndex1)

        val userAnswers =
          UserAnswers(mgdRegNumber)
            .set(associatedRegNumberPage, Seq("12345678", "87654321"))
            .success
            .value

        val saved = submitAndCapture(
          userAnswers,
          newMemberIndex,
          NormalMode,
          answer = false
        )

        saved.get(newMemberPage).value mustBe false
        saved.get(associatedRegNumberPage) mustBe None
      }
    }

    "for an existing member" - {

      "must return OK and an empty form on a GET when the question has not been answered" in {

        val application =
          applicationBuilder(userAnswers = Some(loadedMemberAnswers)).build()

        running(application) {
          val request =
            FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))

          val result = route(application, request).value

          status(result) mustBe OK

          contentAsString(result) mustBe
            renderedView(application, request, form, businessPartnerNumber1, CheckMode)
        }
      }

      "must populate the form on a GET when the question has already been answered" in {

        val userAnswers =
          loadedMemberAnswers
            .set(existingMemberPage, false)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request =
            FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))

          val result = route(application, request).value

          status(result) mustBe OK

          contentAsString(result) mustBe
            renderedView(application, request, form.fill(false), businessPartnerNumber1, CheckMode)
        }
      }

      "must save Yes and redirect to the next page" in {

        val saved = submitAndCapture(
          loadedMemberAnswers,
          businessPartnerNumber1,
          CheckMode,
          answer = true
        )

        saved.get(existingMemberPage).value mustBe true
      }

      "must save No and redirect to the next page" in {

        val saved = submitAndCapture(
          loadedMemberAnswers,
          businessPartnerNumber1,
          CheckMode,
          answer = false
        )

        saved.get(existingMemberPage).value mustBe false
      }

      "must return a Bad Request and not save when nothing is selected" in {

        val sessionRepository = mock[SessionRepository]

        val application = applicationBuilder(userAnswers = Some(loadedMemberAnswers))
          .overrides(bind[SessionRepository].toInstance(sessionRepository))
          .build()

        running(application) {
          val request =
            FakeRequest(POST, submitUrl(businessPartnerNumber1, CheckMode))
              .withFormUrlEncodedBody("value" -> "")

          val result = route(application, request).value
          val boundForm = form.bind(Map("value" -> ""))

          status(result) mustBe BAD_REQUEST

          contentAsString(result) mustBe
            renderedView(application, request, boundForm, businessPartnerNumber1, CheckMode)

          verify(sessionRepository, never()).set(any())
        }
      }

      "must redirect to the system error page on a GET when the member cannot be loaded" in {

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

      "must remove associated registration numbers when No is submitted for an existing member" in {

        val associatedRegNumberPage =
          MemberDetailsAssociatedRegistrationNumbersPage(businessPartnerNumber1)

        val userAnswers =
          loadedMemberAnswers
            .set(associatedRegNumberPage, Seq("12345678", "87654321"))
            .success
            .value

        val saved = submitAndCapture(
          userAnswers,
          businessPartnerNumber1,
          CheckMode,
          answer = false
        )

        saved.get(existingMemberPage).value mustBe false
        saved.get(associatedRegNumberPage) mustBe None
      }
    }
  }
}
