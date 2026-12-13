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
import forms.groupmemberdetails.GroupMemberLicenceNumberFormProvider
import models.{CheckMode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.MemberDetailsLicenceNumberPage
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.groupmemberdetails.GroupMemberLicenceNumberView

import scala.concurrent.Future

class GroupMemberLicenceNumberControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val formProvider = new GroupMemberLicenceNumberFormProvider()
  val form: Form[String] = formProvider()

  lazy val groupMemberLicenceNumberRouteExistingMembers: String =
    GroupMemberLicenceNumberController
      .onPageLoad(businessPartnerNumber1, CheckMode)
      .url

  lazy val groupMemberLicenceNumberRouteNewMembers: String =
    GroupMemberLicenceNumberController
      .onPageLoad(newMemberIndex1.toString, NormalMode)
      .url

  "GroupMemberLicenceNumberController" - {

    "newMembers" - {

      "onPageLoad" - {

        "must return OK and the correct view for a GET when no previous data exists" in {

          val application =
            applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber))).build()

          running(application) {
            val request =
              FakeRequest(GET, groupMemberLicenceNumberRouteNewMembers)

            val result = route(application, request).value

            val view =
              application.injector.instanceOf[GroupMemberLicenceNumberView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form,
                NormalMode,
                newMemberIndex1.toString
              )(request, messages(application)).toString
          }
        }

        "must populate the view correctly on a GET when the question has previously been answered" in {

          val userAnswers =
            userAnswersOfNewGroupMemberDetails
              .set(
                MemberDetailsLicenceNumberPage(newMemberIndex1),
                newMemberLicenceNumber1
              )
              .success
              .value

          val application =
            applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request =
              FakeRequest(GET, groupMemberLicenceNumberRouteNewMembers)

            val result = route(application, request).value

            val view =
              application.injector.instanceOf[GroupMemberLicenceNumberView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form.fill(newMemberLicenceNumber1),
                NormalMode,
                newMemberIndex1.toString
              )(request, messages(application)).toString
          }
        }
      }

      "onSubmit" - {

        "must save the licence number and continue to the next page for the same new member" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(userAnswersOfNewGroupMemberDetails))
              .overrides(
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberLicenceNumberController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(
                "gamblingLicenceNo" -> newMemberLicenceNumber1
              )

            val result = route(application, request).value

            val expectedAnswers =
              userAnswersOfNewGroupMemberDetails
                .set(
                  MemberDetailsLicenceNumberPage(newMemberIndex1),
                  newMemberLicenceNumber1
                )
                .success
                .value

            status(result) mustBe SEE_OTHER

            verify(mockSessionRepository).set(expectedAnswers)
          }
        }

        "must return a Bad Request and errors when invalid data is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          val application =
            applicationBuilder(userAnswers = Some(userAnswersOfNewGroupMemberDetails))
              .overrides(
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberLicenceNumberController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(
                "gamblingLicenceNo" -> ""
              )

            val boundForm =
              form.bind(Map("gamblingLicenceNo" -> ""))

            val view =
              application.injector.instanceOf[GroupMemberLicenceNumberView]

            val result = route(application, request).value

            status(result) mustBe BAD_REQUEST

            contentAsString(result) mustBe
              view(
                boundForm,
                NormalMode,
                newMemberIndex1.toString
              )(request, messages(application)).toString

            verify(mockSessionRepository, never()).set(any())
          }
        }

        "must redirect to System Error Page for a POST if saving new user answers fails" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any()))
            .thenReturn(Future.successful(false))

          val application =
            applicationBuilder(userAnswers = Some(userAnswersOfNewGroupMemberDetails))
              .overrides(
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberLicenceNumberController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(
                "gamblingLicenceNo" -> newMemberLicenceNumber1
              )

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe
              controllers.routes.SystemErrorController.onPageLoad().url

            verify(mockSessionRepository).set(any())
          }
        }
      }
    }

    "existingMembers" - {

      "onPageLoad" - {

        "must populate the view correctly on a GET when the question has previously been answered" in {

          val userAnswers =
            userAnswersOfExistingGroupMemberDetails
              .set(
                MemberDetailsLicenceNumberPage(businessPartnerNumber1),
                licenceNumber2
              )
              .success
              .value

          val application =
            applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request =
              FakeRequest(GET, groupMemberLicenceNumberRouteExistingMembers)

            val result = route(application, request).value

            val view =
              application.injector.instanceOf[GroupMemberLicenceNumberView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form.fill(licenceNumber2),
                CheckMode,
                businessPartnerNumber1
              )(request, messages(application)).toString
          }
        }

        "must redirect to System Error Page for a GET if no existing data is found" in {

          val application =
            applicationBuilder(userAnswers = None).build()

          running(application) {
            val request =
              FakeRequest(GET, groupMemberLicenceNumberRouteExistingMembers)

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe
              controllers.routes.SystemErrorController.onPageLoad().url
          }
        }
      }

      "onSubmit" - {

        "must update UserAnswers and redirect to the next page when valid data is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(userAnswersOfExistingGroupMemberDetails))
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
                GroupMemberLicenceNumberController
                  .onSubmit(businessPartnerNumber1, CheckMode)
                  .url
              ).withFormUrlEncodedBody(
                "gamblingLicenceNo" -> licenceNumber2
              )

            val result = route(application, request).value

            val expectedAnswers =
              userAnswersOfExistingGroupMemberDetails
                .set(
                  MemberDetailsLicenceNumberPage(businessPartnerNumber1),
                  licenceNumber2
                )
                .success
                .value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe onwardRoute.url

            verify(mockSessionRepository).set(expectedAnswers)
          }
        }

        "must return a Bad Request and errors when invalid data is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          val application =
            applicationBuilder(userAnswers = Some(userAnswersOfExistingGroupMemberDetails))
              .overrides(
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberLicenceNumberController
                  .onSubmit(businessPartnerNumber1, CheckMode)
                  .url
              ).withFormUrlEncodedBody(
                "gamblingLicenceNo" -> ""
              )

            val boundForm =
              form.bind(Map("gamblingLicenceNo" -> ""))

            val view =
              application.injector.instanceOf[GroupMemberLicenceNumberView]

            val result = route(application, request).value

            status(result) mustBe BAD_REQUEST

            contentAsString(result) mustBe
              view(
                boundForm,
                CheckMode,
                businessPartnerNumber1
              )(request, messages(application)).toString

            verify(mockSessionRepository, never()).set(any())
          }
        }

        "must redirect to System Error Page for a POST if no existing data is found" in {

          val application =
            applicationBuilder(userAnswers = None).build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberLicenceNumberController
                  .onSubmit(businessPartnerNumber1, CheckMode)
                  .url
              ).withFormUrlEncodedBody(
                "gamblingLicenceNo" -> licenceNumber2
              )

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe
              controllers.routes.SystemErrorController.onPageLoad().url
          }
        }
      }
    }
  }
}
