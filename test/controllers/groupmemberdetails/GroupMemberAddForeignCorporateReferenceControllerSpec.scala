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
import controllers.groupmemberdetails.routes.GroupMemberAddForeignCorporateReferenceController
import forms.groupmemberdetails.GroupMemberAddForeignCorporateReferenceFormProvider
import models.{CheckMode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.MemberDetailsForeignCorporateRefPage
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.groupmemberdetails.GroupMemberAddForeignCorporateReferenceView

import scala.concurrent.Future

class GroupMemberAddForeignCorporateReferenceControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val formProvider = new GroupMemberAddForeignCorporateReferenceFormProvider()
  val form: Form[String] = formProvider()

  lazy val groupMemberAddForeignCorporateReferenceRouteExistingMembers: String =
    GroupMemberAddForeignCorporateReferenceController
      .onPageLoad(businessPartnerNumber1, CheckMode)
      .url

  lazy val groupMemberAddForeignCorporateReferenceRouteNewMembers: String =
    GroupMemberAddForeignCorporateReferenceController
      .onPageLoad(newMemberIndex1.toString, NormalMode)
      .url

  "GroupMemberAddForeignCorporateReferenceController" - {

    "newMembers" - {

      "onPageLoad" - {

        "must return OK and the correct view for a GET when no previous data exists" in {

          val application =
            applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber))).build()

          running(application) {
            val request =
              FakeRequest(GET, groupMemberAddForeignCorporateReferenceRouteNewMembers)

            val result = route(application, request).value

            val view = application.injector.instanceOf[GroupMemberAddForeignCorporateReferenceView]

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
                MemberDetailsForeignCorporateRefPage(newMemberIndex1),
                newMemberForeignCorporateReference1
              )
              .success
              .value

          val application =
            applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request =
              FakeRequest(GET, groupMemberAddForeignCorporateReferenceRouteNewMembers)

            val result = route(application, request).value

            val view = application.injector.instanceOf[GroupMemberAddForeignCorporateReferenceView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form.fill(newMemberForeignCorporateReference1),
                NormalMode,
                newMemberIndex1.toString
              )(request, messages(application)).toString
          }
        }

      }

      "onSubmit" - {

        "must update UserAnswers and redirect to the next page when valid data is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(userAnswersOfNewGroupMemberDetails))
              .overrides(
                bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberAddForeignCorporateReferenceController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(
                "foreignCorporateRef" -> newMemberForeignCorporateReference1
              )

            val result = route(application, request).value

            val expectedAnswers =
              userAnswersOfNewGroupMemberDetails
                .set(
                  MemberDetailsForeignCorporateRefPage(newMemberIndex1),
                  newMemberForeignCorporateReference1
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
            applicationBuilder(userAnswers = Some(userAnswersOfNewGroupMemberDetails))
              .overrides(
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberAddForeignCorporateReferenceController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(
                "foreignCorporateRef" -> ""
              )

            val boundForm =
              form.bind(Map("foreignCorporateRef" -> ""))

            val view =
              application.injector.instanceOf[GroupMemberAddForeignCorporateReferenceView]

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
            applicationBuilder(userAnswers = None)
              .overrides(
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberAddForeignCorporateReferenceController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(
                "foreignCorporateRef" -> newMemberForeignCorporateReference1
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
                MemberDetailsForeignCorporateRefPage(businessPartnerNumber1),
                foreignCorporateReference2
              )
              .success
              .value

          val application =
            applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request =
              FakeRequest(GET, groupMemberAddForeignCorporateReferenceRouteExistingMembers)

            val result = route(application, request).value

            val view =
              application.injector.instanceOf[GroupMemberAddForeignCorporateReferenceView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form.fill(foreignCorporateReference2),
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
              FakeRequest(GET, groupMemberAddForeignCorporateReferenceRouteExistingMembers)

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
                bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberAddForeignCorporateReferenceController
                  .onSubmit(businessPartnerNumber1, CheckMode)
                  .url
              ).withFormUrlEncodedBody(
                "foreignCorporateRef" -> foreignCorporateReference2
              )

            val result = route(application, request).value

            val expectedAnswers =
              userAnswersOfExistingGroupMemberDetails
                .set(
                  MemberDetailsForeignCorporateRefPage(businessPartnerNumber1),
                  foreignCorporateReference2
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
                GroupMemberAddForeignCorporateReferenceController
                  .onSubmit(businessPartnerNumber1, CheckMode)
                  .url
              ).withFormUrlEncodedBody(
                "foreignCorporateRef" -> ""
              )

            val boundForm =
              form.bind(Map("foreignCorporateRef" -> ""))

            val view =
              application.injector.instanceOf[GroupMemberAddForeignCorporateReferenceView]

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
                GroupMemberAddForeignCorporateReferenceController
                  .onSubmit(businessPartnerNumber1, CheckMode)
                  .url
              ).withFormUrlEncodedBody(
                "foreignCorporateRef" -> foreignCorporateReference2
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
