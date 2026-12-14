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
import controllers.groupmemberdetails.routes.GroupMemberRemoveLicenceNumberController
import forms.groupmemberdetails.GroupMemberRemoveLicenceNumberFormProvider
import models.{CheckMode, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsHaveGamblingLicenceNoPage, MemberDetailsLicenceNumberPage, RemoveMemberDetailsLicenceNumberPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.libs.json.{JsNull, Json}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.groupmemberdetails.GroupMemberRemoveLicenceNumberView

import java.time.Instant
import scala.concurrent.Future

class GroupMemberRemoveLicenceNumberControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val form: Form[Boolean] = new GroupMemberRemoveLicenceNumberFormProvider()()

  private val loadedLicenceNumber = "123-456789-A-123456-789"
  private val newLicenceNumber = "000-123456-R-654321-001"

  private val newMemberIndex = newMemberIndex1.toString

  private val newMemberWithLicenceNumber: UserAnswers =
    UserAnswers(mgdRegNumber)
      .set(MemberDetailsHaveGamblingLicenceNoPage(newMemberIndex1), true)
      .flatMap(_.set(MemberDetailsLicenceNumberPage(newMemberIndex1), newLicenceNumber))
      .success
      .value

  // The member as the loader leaves it: the licence number from the backend is in the original answers.
  // The section is marked loaded first, since that clears what the section held before.
  private val loadedMemberAnswers: UserAnswers =
    UserAnswers(mgdRegNumber)
      .withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), Instant.parse("2026-12-14T10:00:00Z"))
      .setOriginal(MemberDetailsHaveGamblingLicenceNoPage(businessPartnerNumber1), true)
      .flatMap(_.setOriginal(MemberDetailsLicenceNumberPage(businessPartnerNumber1), loadedLicenceNumber))
      .success
      .value

  private val loadedMemberWithoutLicenceNumber: UserAnswers =
    UserAnswers(mgdRegNumber)
      .withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), Instant.parse("2026-12-14T10:00:00Z"))
      .setOriginal(MemberDetailsHaveGamblingLicenceNoPage(businessPartnerNumber1), false)
      .success
      .value

  private def pageLoadUrl(index: String, mode: Mode): String = GroupMemberRemoveLicenceNumberController.onPageLoad(index, mode).url
  private def submitUrl(index: String, mode: Mode): String = GroupMemberRemoveLicenceNumberController.onSubmit(index, mode).url

  private def savingSessionRepository(saved: Boolean): SessionRepository = {
    val sessionRepository = mock[SessionRepository]
    when(sessionRepository.set(any())).thenReturn(Future.successful(saved))
    sessionRepository
  }

  private def submitAndCapture(userAnswers: UserAnswers, index: String, mode: Mode, answer: Boolean): UserAnswers = {
    val sessionRepository = savingSessionRepository(saved = true)
    val application = applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(
        bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
        bind[SessionRepository].toInstance(sessionRepository)
      )
      .build()

    running(application) {
      val request = FakeRequest(POST, submitUrl(index, mode)).withFormUrlEncodedBody("value" -> answer.toString)
      val result = route(application, request).value

      status(result) mustBe SEE_OTHER
      redirectLocation(result).value mustBe onwardRoute.url

      val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
      verify(sessionRepository).set(captor.capture())
      captor.getValue
    }
  }

  "GroupMemberRemoveLicenceNumberController" - {

    "for a new member" - {

      "must return OK and an empty form with the licence number in the question on a GET" in {

        val application = applicationBuilder(userAnswers = Some(newMemberWithLicenceNumber)).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberRemoveLicenceNumberView]

          status(result) mustBe OK
          contentAsString(result) mustBe view(form, NormalMode, newMemberIndex, newLicenceNumber)(request, messages(application)).toString
        }
      }

      "must populate the form on a GET when the question has been answered" in {

        val userAnswers = newMemberWithLicenceNumber.set(RemoveMemberDetailsLicenceNumberPage(newMemberIndex1), false).success.value
        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberRemoveLicenceNumberView]

          status(result) mustBe OK
          contentAsString(result) mustBe view(form.fill(false), NormalMode, newMemberIndex, newLicenceNumber)(request, messages(application)).toString
        }
      }

      "must remove the licence number, record that there is none and redirect to the next page when Yes is submitted" in {

        val saved = submitAndCapture(newMemberWithLicenceNumber, newMemberIndex, NormalMode, answer = true)

        saved.get(MemberDetailsLicenceNumberPage(newMemberIndex1)) mustBe None
        saved.get(MemberDetailsHaveGamblingLicenceNoPage(newMemberIndex1)).value mustBe false
        saved.get(RemoveMemberDetailsLicenceNumberPage(newMemberIndex1)).value mustBe true
      }

      "must keep the licence number and redirect to the next page when No is submitted" in {

        val saved = submitAndCapture(newMemberWithLicenceNumber, newMemberIndex, NormalMode, answer = false)

        saved.get(MemberDetailsLicenceNumberPage(newMemberIndex1)).value mustBe newLicenceNumber
        saved.get(MemberDetailsHaveGamblingLicenceNoPage(newMemberIndex1)).value mustBe true
        saved.modified.data mustBe newMemberWithLicenceNumber.modified.data
      }

      "must return a Bad Request and not save when nothing is selected" in {

        val sessionRepository = mock[SessionRepository]
        val application = applicationBuilder(userAnswers = Some(newMemberWithLicenceNumber))
          .overrides(bind[SessionRepository].toInstance(sessionRepository))
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(newMemberIndex, NormalMode)).withFormUrlEncodedBody("value" -> "")
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberRemoveLicenceNumberView]
          val boundForm = form.bind(Map("value" -> ""))

          status(result) mustBe BAD_REQUEST
          contentAsString(result) mustBe view(boundForm, NormalMode, newMemberIndex, newLicenceNumber)(request, messages(application)).toString
          verify(sessionRepository, never()).set(any())
        }
      }

      "must redirect to the system error page when the answers cannot be saved" in {

        val application = applicationBuilder(userAnswers = Some(newMemberWithLicenceNumber))
          .overrides(bind[SessionRepository].toInstance(savingSessionRepository(saved = false)))
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(newMemberIndex, NormalMode)).withFormUrlEncodedBody("value" -> "true")
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to the page not found screen on a GET when the member has no licence number" in {

        val application = applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber))).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe controllers.routes.PageNotFoundController.onPageLoad().url
        }
      }
    }

    "for an existing member" - {

      "must return OK and an empty form with the loaded licence number in the question on a GET" in {

        val application = applicationBuilder(userAnswers = Some(loadedMemberAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberRemoveLicenceNumberView]

          status(result) mustBe OK
          contentAsString(result) mustBe view(form, CheckMode, businessPartnerNumber1, loadedLicenceNumber)(request, messages(application)).toString
        }
      }

      "must assert the removal when Yes is submitted, so that the loaded licence number does not show again" in {

        val saved = submitAndCapture(loadedMemberAnswers, businessPartnerNumber1, CheckMode, answer = true)

        saved.get(MemberDetailsLicenceNumberPage(businessPartnerNumber1)) mustBe None
        saved.get(MemberDetailsHaveGamblingLicenceNoPage(businessPartnerNumber1)).value mustBe false
        saved.original.get[String](MemberDetailsLicenceNumberPage(businessPartnerNumber1).path).value mustEqual loadedLicenceNumber
        saved.changes(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe Json.obj(
          "groupMemberDetailsSection" -> Json.obj(
            businessPartnerNumber1 -> Json.obj("haveGamblingLicenceNo" -> false, "gamblingLicenceNo" -> JsNull)
          )
        )
      }

      "must keep the loaded licence number and record no change when No is submitted" in {

        val saved = submitAndCapture(loadedMemberAnswers, businessPartnerNumber1, CheckMode, answer = false)

        saved.get(MemberDetailsLicenceNumberPage(businessPartnerNumber1)).value mustBe loadedLicenceNumber
        saved.get(MemberDetailsHaveGamblingLicenceNoPage(businessPartnerNumber1)).value mustBe true
        saved.hasChanges(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe false
      }

      "must return a Bad Request and not save when nothing is selected" in {

        val sessionRepository = mock[SessionRepository]
        val application = applicationBuilder(userAnswers = Some(loadedMemberAnswers))
          .overrides(bind[SessionRepository].toInstance(sessionRepository))
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(businessPartnerNumber1, CheckMode)).withFormUrlEncodedBody("value" -> "")
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberRemoveLicenceNumberView]
          val boundForm = form.bind(Map("value" -> ""))

          status(result) mustBe BAD_REQUEST
          contentAsString(result) mustBe view(boundForm, CheckMode, businessPartnerNumber1, loadedLicenceNumber)(request,
                                                                                                                 messages(application)
                                                                                                                ).toString
          verify(sessionRepository, never()).set(any())
        }
      }

      "must redirect to the page not found screen and not save on a POST when the member has no licence number" in {

        val sessionRepository = mock[SessionRepository]
        val application = applicationBuilder(userAnswers = Some(loadedMemberWithoutLicenceNumber))
          .overrides(bind[SessionRepository].toInstance(sessionRepository))
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(businessPartnerNumber1, CheckMode)).withFormUrlEncodedBody("value" -> "true")
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe controllers.routes.PageNotFoundController.onPageLoad().url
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
