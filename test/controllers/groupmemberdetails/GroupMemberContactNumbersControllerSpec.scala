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
import controllers.groupmemberdetails.routes.GroupMemberContactNumbersController
import forms.businesscontactdetails.BusinessContactNumberFormProvider
import models.{CheckMode, NormalMode}
import models.Journey.GroupMembersJourney
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.MemberDetailsContactNumberPage
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.correspondencedetails.CorrespondenceContactNumberView

import scala.concurrent.Future

class GroupMemberContactNumbersControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val formProvider = new BusinessContactNumberFormProvider()
  private val form = formProvider("groupMemberDetailsContactNumber")

  private val phoneNumber = "01234567890"
  private val mobileNumber = "07123456789"

  private val phoneOnlyData = Map(
    "phoneNumber"  -> phoneNumber,
    "mobileNumber" -> ""
  )

  private val mobileOnlyData = Map(
    "phoneNumber"  -> "",
    "mobileNumber" -> mobileNumber
  )

  private val bothNumbersData = Map(
    "phoneNumber"  -> phoneNumber,
    "mobileNumber" -> mobileNumber
  )

  private val emptyNumbersData = Map(
    "phoneNumber"  -> "",
    "mobileNumber" -> ""
  )

  private val existingMemberUserAnswers =
    userAnswersOfExistingGroupMemberDetails

  private val newMemberUserAnswers =
    userAnswersOfNewGroupMemberDetails

  lazy val existingMemberRoute: String =
    GroupMemberContactNumbersController
      .onPageLoad(businessPartnerNumber1, CheckMode)
      .url

  lazy val newMemberRoute: String =
    GroupMemberContactNumbersController
      .onPageLoad(newMemberIndex1.toString, NormalMode)
      .url

  "GroupMemberContactNumbersController" - {

    "newMembers" - {

      "onPageLoad" - {

        "must return OK when no contact numbers have previously been saved" in {

          val application =
            applicationBuilder(userAnswers = Some(newMemberUserAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, newMemberRoute)

            val result = route(application, request).value

            val view =
              application.injector.instanceOf[CorrespondenceContactNumberView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form,
                GroupMembersJourney,
                NormalMode,
                GroupMemberContactNumbersController.onSubmit(newMemberIndex1.toString, NormalMode)
              )(request, messages(application)).toString
          }
        }

        "must return OK when contact numbers have previously been saved" in {

          val userAnswers =
            newMemberUserAnswers
              .set(MemberDetailsContactNumberPage(newMemberIndex1), form.bind(bothNumbersData).get)
              .success
              .value

          val application =
            applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, newMemberRoute)

            val result = route(application, request).value

            val view =
              application.injector.instanceOf[CorrespondenceContactNumberView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form.fill(form.bind(bothNumbersData).get),
                GroupMembersJourney,
                NormalMode,
                GroupMemberContactNumbersController.onSubmit(newMemberIndex1.toString, NormalMode)
              )(request, messages(application)).toString
          }
        }
      }

      "onSubmit" - {

        "must save phone number when only phone number is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(newMemberUserAnswers))
              .overrides(
                bind[GroupMemberDetailsNavigator].toInstance(
                  new FakeGroupMemberDetailsNavigator(onwardRoute)
                ),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberContactNumbersController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(phoneOnlyData.toSeq*)

            val result = route(application, request).value

            val expectedAnswers =
              newMemberUserAnswers
                .set(
                  MemberDetailsContactNumberPage(newMemberIndex1),
                  form.bind(phoneOnlyData).get
                )
                .success
                .value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe onwardRoute.url

            verify(mockSessionRepository).set(expectedAnswers)
          }
        }

        "must save mobile number when only mobile number is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(newMemberUserAnswers))
              .overrides(
                bind[GroupMemberDetailsNavigator].toInstance(
                  new FakeGroupMemberDetailsNavigator(onwardRoute)
                ),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberContactNumbersController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(mobileOnlyData.toSeq*)

            val result = route(application, request).value

            val expectedAnswers =
              newMemberUserAnswers
                .set(
                  MemberDetailsContactNumberPage(newMemberIndex1),
                  form.bind(mobileOnlyData).get
                )
                .success
                .value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe onwardRoute.url

            verify(mockSessionRepository).set(expectedAnswers)
          }
        }

        "must save both phone and mobile numbers when both are submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(newMemberUserAnswers))
              .overrides(
                bind[GroupMemberDetailsNavigator].toInstance(
                  new FakeGroupMemberDetailsNavigator(onwardRoute)
                ),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberContactNumbersController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(bothNumbersData.toSeq*)

            val result = route(application, request).value

            val expectedAnswers =
              newMemberUserAnswers
                .set(
                  MemberDetailsContactNumberPage(newMemberIndex1),
                  form.bind(bothNumbersData).get
                )
                .success
                .value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe onwardRoute.url

            verify(mockSessionRepository).set(expectedAnswers)
          }
        }

        "must return Bad Request when both phone and mobile numbers are empty" in {

          val mockSessionRepository = mock[SessionRepository]

          val application =
            applicationBuilder(userAnswers = Some(newMemberUserAnswers))
              .overrides(
                bind[GroupMemberDetailsNavigator].toInstance(
                  new FakeGroupMemberDetailsNavigator(onwardRoute)
                ),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberContactNumbersController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(emptyNumbersData.toSeq*)

            val boundForm =
              form
                .bind(emptyNumbersData)
                .withError(
                  "phoneNumber",
                  "groupMemberDetailsContactNumber.error.phoneNumber.required"
                )

            val view =
              application.injector.instanceOf[CorrespondenceContactNumberView]

            val result = route(application, request).value

            status(result) mustBe BAD_REQUEST

            contentAsString(result) mustBe
              view(
                boundForm,
                GroupMembersJourney,
                NormalMode,
                GroupMemberContactNumbersController.onSubmit(newMemberIndex1.toString, NormalMode)
              )(request, messages(application)).toString

            verify(mockSessionRepository, never()).set(any())
          }
        }
      }
    }

    "existingMembers" - {

      "onPageLoad" - {

        "must return OK when no contact numbers have previously been saved" in {

          val application =
            applicationBuilder(userAnswers = Some(existingMemberUserAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, existingMemberRoute)

            val result = route(application, request).value

            val view =
              application.injector.instanceOf[CorrespondenceContactNumberView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form,
                GroupMembersJourney,
                CheckMode,
                GroupMemberContactNumbersController.onSubmit(businessPartnerNumber1, CheckMode)
              )(request, messages(application)).toString
          }
        }

        "must return OK when contact numbers have previously been saved" in {

          val userAnswers =
            existingMemberUserAnswers
              .set(MemberDetailsContactNumberPage(businessPartnerNumber1), form.bind(bothNumbersData).get)
              .success
              .value

          val application =
            applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, existingMemberRoute)

            val result = route(application, request).value

            val view =
              application.injector.instanceOf[CorrespondenceContactNumberView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form.fill(form.bind(bothNumbersData).get),
                GroupMembersJourney,
                CheckMode,
                GroupMemberContactNumbersController.onSubmit(businessPartnerNumber1, CheckMode)
              )(request, messages(application)).toString
          }
        }
      }

      "onSubmit" - {

        "must save contact numbers and redirect to the next page" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(existingMemberUserAnswers))
              .overrides(
                bind[GroupMemberDetailsNavigator].toInstance(
                  new FakeGroupMemberDetailsNavigator(onwardRoute)
                ),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberContactNumbersController
                  .onSubmit(businessPartnerNumber1, CheckMode)
                  .url
              ).withFormUrlEncodedBody(bothNumbersData.toSeq*)

            val result = route(application, request).value

            val expectedAnswers =
              existingMemberUserAnswers
                .set(
                  MemberDetailsContactNumberPage(businessPartnerNumber1),
                  form.bind(bothNumbersData).get
                )
                .success
                .value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe onwardRoute.url

            verify(mockSessionRepository).set(expectedAnswers)
          }
        }

        "must return Bad Request when both phone and mobile numbers are empty" in {

          val mockSessionRepository = mock[SessionRepository]

          val application =
            applicationBuilder(userAnswers = Some(existingMemberUserAnswers))
              .overrides(
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberContactNumbersController
                  .onSubmit(businessPartnerNumber1, CheckMode)
                  .url
              ).withFormUrlEncodedBody(emptyNumbersData.toSeq*)

            val boundForm =
              form
                .bind(emptyNumbersData)
                .withError(
                  "phoneNumber",
                  "groupMemberDetailsContactNumber.error.phoneNumber.required"
                )

            val view =
              application.injector.instanceOf[CorrespondenceContactNumberView]

            val result = route(application, request).value

            status(result) mustBe BAD_REQUEST

            contentAsString(result) mustBe
              view(
                boundForm,
                GroupMembersJourney,
                CheckMode,
                GroupMemberContactNumbersController.onSubmit(businessPartnerNumber1, CheckMode)
              )(request, messages(application)).toString

            verify(mockSessionRepository, never()).set(any())
          }
        }
      }
    }
  }
}
