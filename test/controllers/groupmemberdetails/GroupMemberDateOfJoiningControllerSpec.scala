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
import controllers.groupmemberdetails.routes.GroupMemberDateOfJoiningController
import forms.groupmemberdetails.GroupMemberDateOfJoiningFormProvider
import models.{CheckMode, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsDateOfJoiningPage}
import play.api.Application
import play.api.data.Form
import play.api.i18n.Messages
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.groupmemberdetails.GroupMemberDateOfJoiningView

import java.time.{Clock, Instant, LocalDate, ZoneOffset}
import scala.concurrent.Future

class GroupMemberDateOfJoiningControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val today = LocalDate.of(2026, 10, 13)
  private val clock = Clock.fixed(today.atStartOfDay(ZoneOffset.UTC).toInstant, ZoneOffset.UTC)

  // The first invalid date, 15 days after today, in the format of the hint.
  private val hintDate = "28 10 2026"

  private val loadedDate = LocalDate.of(2013, 2, 1)
  private val validDate = LocalDate.of(2024, 9, 4)

  private val newMemberIndex = newMemberIndex1.toString

  // The member as the loader leaves it: the date of joining from the backend is in the original answers.
  // The section is marked loaded first, since that clears what the section held before.
  private val loadedMemberAnswers: UserAnswers =
    UserAnswers(mgdRegNumber)
      .withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), Instant.parse("2026-10-13T10:00:00Z"))
      .setOriginal(MemberDetailsDateOfJoiningPage(businessPartnerNumber1), loadedDate)
      .success
      .value

  private def pageLoadUrl(index: String, mode: Mode): String = GroupMemberDateOfJoiningController.onPageLoad(index, mode).url
  private def submitUrl(index: String, mode: Mode): String = GroupMemberDateOfJoiningController.onSubmit(index, mode).url

  private def builder(userAnswers: Option[UserAnswers]): GuiceApplicationBuilder =
    applicationBuilder(userAnswers = userAnswers).overrides(bind[Clock].toInstance(clock))

  private def form(implicit messages: Messages): Form[LocalDate] = new GroupMemberDateOfJoiningFormProvider(clock)()

  private def dateFields(day: String, month: String, year: String): Seq[(String, String)] =
    Seq("value.day" -> day, "value.month" -> month, "value.year" -> year)

  private def savingSessionRepository(saved: Boolean): SessionRepository = {
    val sessionRepository = mock[SessionRepository]
    when(sessionRepository.set(any())).thenReturn(Future.successful(saved))
    sessionRepository
  }

  private def savingApplication(userAnswers: UserAnswers, sessionRepository: SessionRepository): Application =
    builder(Some(userAnswers))
      .overrides(
        bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
        bind[SessionRepository].toInstance(sessionRepository)
      )
      .build()

  "GroupMemberDateOfJoiningController" - {

    "for a new member" - {

      "must return OK and an empty form on a GET when the question has not been answered" in {

        val application = builder(Some(UserAnswers(mgdRegNumber))).build()

        running(application) {
          implicit val msgs: Messages = messages(application)
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberDateOfJoiningView]

          status(result) mustBe OK
          contentAsString(result) mustBe view(form, NormalMode, newMemberIndex, hintDate)(request, msgs).toString
        }
      }

      "must populate the form on a GET when the question has been answered" in {

        val userAnswers = UserAnswers(mgdRegNumber).set(MemberDetailsDateOfJoiningPage(newMemberIndex1), validDate).success.value
        val application = builder(Some(userAnswers)).build()

        running(application) {
          implicit val msgs: Messages = messages(application)
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberDateOfJoiningView]

          status(result) mustBe OK
          contentAsString(result) mustBe view(form.fill(validDate), NormalMode, newMemberIndex, hintDate)(request, msgs).toString
        }
      }

      "must save a date given with spaces, leading zeros and a month name, and redirect to the next page" in {

        val sessionRepository = savingSessionRepository(saved = true)
        val application = savingApplication(UserAnswers(mgdRegNumber), sessionRepository)

        running(application) {
          val request = FakeRequest(POST, submitUrl(newMemberIndex, NormalMode)).withFormUrlEncodedBody(dateFields(" 04 ", "Sep", "2 0 2 4")*)
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe onwardRoute.url

          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(sessionRepository).set(captor.capture())
          captor.getValue.get(MemberDetailsDateOfJoiningPage(newMemberIndex1)).value mustBe validDate
        }
      }

      "must return a Bad Request and not save when invalid data is submitted" in {

        val sessionRepository = mock[SessionRepository]
        val application = builder(Some(UserAnswers(mgdRegNumber)))
          .overrides(bind[SessionRepository].toInstance(sessionRepository))
          .build()

        running(application) {
          implicit val msgs: Messages = messages(application)
          val fields = dateFields("31", "9", "2024")
          val request = FakeRequest(POST, submitUrl(newMemberIndex, NormalMode)).withFormUrlEncodedBody(fields*)
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberDateOfJoiningView]
          val boundForm = form.bind(fields.toMap)

          status(result) mustBe BAD_REQUEST
          contentAsString(result) mustBe view(boundForm, NormalMode, newMemberIndex, hintDate)(request, msgs).toString
          verify(sessionRepository, never()).set(any())
        }
      }

      "must redirect to the system error page when the answers cannot be saved" in {

        val application = savingApplication(UserAnswers(mgdRegNumber), savingSessionRepository(saved = false))

        running(application) {
          val request = FakeRequest(POST, submitUrl(newMemberIndex, NormalMode)).withFormUrlEncodedBody(dateFields("4", "9", "2024")*)
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
        }
      }
    }

    "for an existing member" - {

      "must show the loaded date of joining on a GET" in {

        val application = builder(Some(loadedMemberAnswers)).build()

        running(application) {
          implicit val msgs: Messages = messages(application)
          val request = FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberDateOfJoiningView]

          status(result) mustBe OK
          contentAsString(result) mustBe view(form.fill(loadedDate), CheckMode, businessPartnerNumber1, hintDate)(request, msgs).toString
        }
      }

      "must record the new date as a change of the loaded one and redirect to the next page" in {

        val sessionRepository = savingSessionRepository(saved = true)
        val application = savingApplication(loadedMemberAnswers, sessionRepository)

        running(application) {
          val request = FakeRequest(POST, submitUrl(businessPartnerNumber1, CheckMode)).withFormUrlEncodedBody(dateFields("4", "9", "2024")*)
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe onwardRoute.url

          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(sessionRepository).set(captor.capture())
          val saved = captor.getValue
          saved.get(MemberDetailsDateOfJoiningPage(businessPartnerNumber1)).value mustBe validDate
          saved.hasChanges(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe true
        }
      }

      "must return a Bad Request and not save when the date is not before the first invalid date" in {

        val sessionRepository = mock[SessionRepository]
        val application = builder(Some(loadedMemberAnswers))
          .overrides(bind[SessionRepository].toInstance(sessionRepository))
          .build()

        running(application) {
          implicit val msgs: Messages = messages(application)
          val fields = dateFields("28", "10", "2026")
          val request = FakeRequest(POST, submitUrl(businessPartnerNumber1, CheckMode)).withFormUrlEncodedBody(fields*)
          val result = route(application, request).value
          val view = application.injector.instanceOf[GroupMemberDateOfJoiningView]
          val boundForm = form.bind(fields.toMap)

          status(result) mustBe BAD_REQUEST
          contentAsString(result) mustBe view(boundForm, CheckMode, businessPartnerNumber1, hintDate)(request, msgs).toString
          contentAsString(result) must include("Date of joining must be before 28 October 2026")
          verify(sessionRepository, never()).set(any())
        }
      }

      "must redirect to the system error page on a GET when the member cannot be loaded" in {

        val application = builder(None).build()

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
