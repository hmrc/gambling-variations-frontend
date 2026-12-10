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
import controllers.groupmemberdetails.routes.GroupMemberUtrController
import forms.groupmemberdetails.GroupMemberUtrFormProvider
import models.{CheckMode, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsUtrPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.groupmemberdetails.GroupMemberUtrView

import java.time.Instant
import scala.concurrent.Future

class GroupMemberUtrControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val form: Form[String] = new GroupMemberUtrFormProvider()()

  private val loadedUtr = "5202020208"
  private val validUtr = "1121766916"

  private val newMemberIndex = newMemberIndex1.toString

  // The member as the loader leaves it: the Unique Taxpayer Reference from the backend is in the original answers.
  // The section is marked loaded first, since that clears what the section held before.
  private val loadedMemberAnswers: UserAnswers =
    UserAnswers(mgdRegNumber)
      .withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), Instant.parse("2026-12-05T10:00:00Z"))
      .setOriginal(MemberDetailsUtrPage(businessPartnerNumber1), loadedUtr)
      .success
      .value

  private def pageLoadUrl(index: String, mode: Mode): String = GroupMemberUtrController.onPageLoad(index, mode).url
  private def submitUrl(index: String, mode: Mode): String = GroupMemberUtrController.onSubmit(index, mode).url

  private def savingSessionRepository(saved: Boolean): SessionRepository = {
    val sessionRepository = mock[SessionRepository]
    when(sessionRepository.set(any())).thenReturn(Future.successful(saved))
    sessionRepository
  }

  "GroupMemberUtrController" - {

    "for a new member" - {

      "must return OK and an empty form on a GET when the question has not been answered" in {

        val application = applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber))).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberUtrView]

          status(result) mustBe OK
          contentAsString(result) mustBe view(form, NormalMode, newMemberIndex)(request, messages(application)).toString
        }
      }

      "must populate the form on a GET when the question has been answered" in {

        val userAnswers = UserAnswers(mgdRegNumber).set(MemberDetailsUtrPage(newMemberIndex1), validUtr).success.value
        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberUtrView]

          status(result) mustBe OK
          contentAsString(result) mustBe view(form.fill(validUtr), NormalMode, newMemberIndex)(request, messages(application)).toString
        }
      }

      "must save the reference without spaces and redirect to the next page when valid data is submitted" in {

        val sessionRepository = savingSessionRepository(saved = true)
        val application = applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber)))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(sessionRepository)
          )
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(newMemberIndex, NormalMode)).withFormUrlEncodedBody("value" -> " 11217 66916 ")
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe onwardRoute.url

          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(sessionRepository).set(captor.capture())
          captor.getValue.get(MemberDetailsUtrPage(newMemberIndex1)).value mustBe validUtr
        }
      }

      "must return a Bad Request and not save when invalid data is submitted" in {

        val sessionRepository = mock[SessionRepository]
        val application = applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber)))
          .overrides(bind[SessionRepository].toInstance(sessionRepository))
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(newMemberIndex, NormalMode)).withFormUrlEncodedBody("value" -> "112176691A")
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberUtrView]
          val boundForm = form.bind(Map("value" -> "112176691A"))

          status(result) mustBe BAD_REQUEST
          contentAsString(result) mustBe view(boundForm, NormalMode, newMemberIndex)(request, messages(application)).toString
          verify(sessionRepository, never()).set(any())
        }
      }

      "must redirect to the system error page when the answers cannot be saved" in {

        val application = applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber)))
          .overrides(bind[SessionRepository].toInstance(savingSessionRepository(saved = false)))
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(newMemberIndex, NormalMode)).withFormUrlEncodedBody("value" -> validUtr)
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
        }
      }
    }

    "for an existing member" - {

      "must show the loaded Unique Taxpayer Reference on a GET" in {

        val application = applicationBuilder(userAnswers = Some(loadedMemberAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberUtrView]

          status(result) mustBe OK
          contentAsString(result) mustBe view(form.fill(loadedUtr), CheckMode, businessPartnerNumber1)(request, messages(application)).toString
        }
      }

      "must record the new reference as a change of the loaded one and redirect to the next page" in {

        val sessionRepository = savingSessionRepository(saved = true)
        val application = applicationBuilder(userAnswers = Some(loadedMemberAnswers))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(sessionRepository)
          )
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(businessPartnerNumber1, CheckMode)).withFormUrlEncodedBody("value" -> validUtr)
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe onwardRoute.url

          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(sessionRepository).set(captor.capture())
          val saved = captor.getValue
          saved.get(MemberDetailsUtrPage(businessPartnerNumber1)).value mustBe validUtr
          saved.hasChanges(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe true
        }
      }

      "must return a Bad Request and not save when invalid data is submitted" in {

        val sessionRepository = mock[SessionRepository]
        val application = applicationBuilder(userAnswers = Some(loadedMemberAnswers))
          .overrides(bind[SessionRepository].toInstance(sessionRepository))
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(businessPartnerNumber1, CheckMode)).withFormUrlEncodedBody("value" -> "")
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberUtrView]
          val boundForm = form.bind(Map("value" -> ""))

          status(result) mustBe BAD_REQUEST
          contentAsString(result) mustBe view(boundForm, CheckMode, businessPartnerNumber1)(request, messages(application)).toString
          verify(sessionRepository, never()).set(any())
        }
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
    }
  }
}
