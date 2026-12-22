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
import controllers.routes
import forms.tradingdetails.BusinessTradeClassFormProvider
import models.Journey.GroupMembersJourney
import models.{BusinessTradeClass, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.verify
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsTradeClassPage}
import pages.tradingdetails.TradingDetailsChangesPage
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.tradingdetails.BusinessTradeClassView

import java.time.Instant

class GroupMemberTradeClassControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  val mode = NormalMode

  val formProvider = new BusinessTradeClassFormProvider()
  val form = formProvider(GroupMembersJourney)

  override val businessPartnerNumber1 = "0"

  lazy val businessTradeClassRoute: String =
    controllers.groupmemberdetails.routes.GroupMemberTradeClassController.onPageLoad(businessPartnerNumber1, mode).url
  lazy val businessTradeClassSubmitCall: Call =
    controllers.groupmemberdetails.routes.GroupMemberTradeClassController.onSubmit(businessPartnerNumber1, mode)
  lazy val businessTradeClassSubmitRoute: String =
    businessTradeClassSubmitCall.url

  private val loadedMember: UserAnswers =
    UserAnswers(mgdRegNumber).withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), Instant.parse("2026-12-09T10:00:00Z"))

  private val loadedWithAnswer: UserAnswers =
    loadedMember
      .setOriginal(
        MemberDetailsTradeClassPage(businessPartnerNumber1),
        BusinessTradeClass.Casino
      )
      .success
      .value

  "GroupMemberTradeClassController Controller" - {

    "must return OK and render page for a GET" in {

      val application =
        applicationBuilder(userAnswers = Some(loadedMember)).build()

      running(application) {
        val request = FakeRequest(GET, businessTradeClassRoute)

        val result = route(application, request).value
        val view = application.injector.instanceOf[BusinessTradeClassView]

        status(result) mustEqual OK

        contentAsString(result) mustEqual
          view(form, NormalMode, businessTradeClassSubmitCall)(request, messages(application)).toString
      }
    }

    "must populate the view correctly on GET when answer exists" in {

      val application =
        applicationBuilder(userAnswers = Some(loadedWithAnswer)).build()

      running(application) {
        val request = FakeRequest(GET, businessTradeClassRoute)

        val result = route(application, request).value
        val view = application.injector.instanceOf[BusinessTradeClassView]

        status(result) mustEqual OK

        contentAsString(result) mustEqual
          view(form.fill(BusinessTradeClass.Casino), NormalMode, businessTradeClassSubmitCall)(
            request,
            messages(application)
          ).toString
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = savingSessionRepository

      val application =
        applicationBuilder(userAnswers = Some(loadedMember))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, businessTradeClassRoute)
            .withFormUrlEncodedBody(
              "value" -> BusinessTradeClass.values.head.toString
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must update data correctly when submitted in" in {

      val mockSessionRepository = savingSessionRepository
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      val application =
        applicationBuilder(userAnswers = Some(loadedMember))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, businessTradeClassRoute)
            .withFormUrlEncodedBody(
              "value" -> BusinessTradeClass.values.head.toString
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(MemberDetailsTradeClassPage(businessPartnerNumber1)).value.toString mustEqual "adultGamingCentre"
      }
    }

    "must flag TradingDetailsChangesPage when data changed in" in {

      val mockSessionRepository = savingSessionRepository
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      val application =
        applicationBuilder(userAnswers = Some(loadedMember))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, businessTradeClassRoute)
            .withFormUrlEncodedBody(
              "value" -> BusinessTradeClass.values.head.toString
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(MemberDetailsTradeClassPage(businessPartnerNumber1)).value.toString mustEqual "adultGamingCentre"
        savedAnswersCaptor.getValue.get(TradingDetailsChangesPage).value mustEqual true
      }
    }

    "must return BAD REQUEST when invalid data is submitted" in {

      val application =
        applicationBuilder(userAnswers = Some(loadedMember)).build()

      running(application) {
        val request =
          FakeRequest(POST, businessTradeClassRoute)
            .withFormUrlEncodedBody("value" -> "invalid value")

        val result = route(application, request).value
        val view = application.injector.instanceOf[BusinessTradeClassView]

        status(result) mustEqual BAD_REQUEST

        contentAsString(result) mustEqual
          view(form.bind(Map("value" -> "invalid value")), NormalMode, businessTradeClassSubmitCall)(
            request,
            messages(application)
          ).toString
      }
    }

    "must redirect to System Error page when no user answers on GET" in {

      val application =
        applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, businessTradeClassRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to System Error page when no user answers on POST" in {

      val application =
        applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, businessTradeClassRoute)
            .withFormUrlEncodedBody(
              "value" -> BusinessTradeClass.values.head.toString
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
      }
    }
  }
}
