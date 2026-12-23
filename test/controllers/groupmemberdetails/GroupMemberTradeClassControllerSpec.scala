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
import models.{BusinessTradeClass, CheckMode, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.verify
import org.scalatestplus.mockito.MockitoSugar
import pages.BusinessNumberOrIndex
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsTradeClassPage}
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.tradingdetails.BusinessTradeClassView

import java.time.Instant

class GroupMemberTradeClassControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  val formProvider = new BusinessTradeClassFormProvider()
  val form = formProvider(GroupMembersJourney)

  private def tradeClassRoute(index: String, mode: Mode): String =
    controllers.groupmemberdetails.routes.GroupMemberTradeClassController.onPageLoad(index, mode).url

  private def tradeClassSubmitCall(index: String, mode: Mode): Call =
    controllers.groupmemberdetails.routes.GroupMemberTradeClassController.onSubmit(index, mode)

  private val newMember: UserAnswers = UserAnswers(mgdRegNumber)

  private val newMemberWithAnswer: UserAnswers =
    newMember.set(MemberDetailsTradeClassPage(newMemberIndex1), BusinessTradeClass.Casino).success.value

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

  // The same screen serves a new member, addressed by its index in NormalMode, and an existing member, addressed by its
  // business partner number in CheckMode
  private def screenBehaviour(index: String, mode: Mode, member: BusinessNumberOrIndex, empty: UserAnswers, withAnswer: UserAnswers): Unit = {

    def pageRoute: String = tradeClassRoute(index, mode)
    def submitCall: Call = tradeClassSubmitCall(index, mode)

    "must return OK and render page for a GET" in {

      val application =
        applicationBuilder(userAnswers = Some(empty)).build()

      running(application) {
        val request = FakeRequest(GET, pageRoute)

        val result = route(application, request).value
        val view = application.injector.instanceOf[BusinessTradeClassView]

        status(result) mustEqual OK

        contentAsString(result) mustEqual
          view(form, mode, submitCall)(request, messages(application)).toString
      }
    }

    "must populate the view correctly on GET when answer exists" in {

      val application =
        applicationBuilder(userAnswers = Some(withAnswer)).build()

      running(application) {
        val request = FakeRequest(GET, pageRoute)

        val result = route(application, request).value
        val view = application.injector.instanceOf[BusinessTradeClassView]

        status(result) mustEqual OK

        contentAsString(result) mustEqual
          view(form.fill(BusinessTradeClass.Casino), mode, submitCall)(
            request,
            messages(application)
          ).toString
      }
    }

    "must save the answer and redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = savingSessionRepository
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      val application =
        applicationBuilder(userAnswers = Some(empty))
          .overrides(
            bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, pageRoute)
            .withFormUrlEncodedBody(
              "value" -> BusinessTradeClass.values.head.toString
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(MemberDetailsTradeClassPage(member)).value.toString mustEqual "adultGamingCentre"
      }
    }

    "must return BAD REQUEST when invalid data is submitted" in {

      val application =
        applicationBuilder(userAnswers = Some(empty)).build()

      running(application) {
        val request =
          FakeRequest(POST, pageRoute)
            .withFormUrlEncodedBody("value" -> "invalid value")

        val result = route(application, request).value
        val view = application.injector.instanceOf[BusinessTradeClassView]

        status(result) mustEqual BAD_REQUEST

        contentAsString(result) mustEqual
          view(form.bind(Map("value" -> "invalid value")), mode, submitCall)(
            request,
            messages(application)
          ).toString
      }
    }
  }

  "GroupMemberTradeClassController Controller" - {

    "for a new member" - {

      behave like screenBehaviour(newMemberIndex1.toString, NormalMode, newMemberIndex1, newMember, newMemberWithAnswer)
    }

    "for an existing member" - {

      behave like screenBehaviour(businessPartnerNumber1, CheckMode, businessPartnerNumber1, loadedMember, loadedWithAnswer)

      "must redirect to System Error page when no user answers on GET" in {

        val application =
          applicationBuilder(userAnswers = None).build()

        running(application) {
          val request = FakeRequest(GET, tradeClassRoute(businessPartnerNumber1, CheckMode))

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
            FakeRequest(POST, tradeClassRoute(businessPartnerNumber1, CheckMode))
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
}
