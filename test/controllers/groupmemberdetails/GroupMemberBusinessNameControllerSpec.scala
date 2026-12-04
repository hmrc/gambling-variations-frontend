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
import controllers.groupmemberdetails.routes.GroupMemberBusinessNameController
import forms.groupmemberdetails.GroupMemberBusinessNameFormProvider
import models.{CheckMode, NormalMode, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.MemberDetailsBusinessNamePage
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.groupmemberdetails.GroupMemberBusinessNameView

import scala.concurrent.Future

class GroupMemberBusinessNameControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val formProvider = new GroupMemberBusinessNameFormProvider()
  val form: Form[String] = formProvider()

  lazy val groupMemberBusinessNameRouteExistingMembers: String =
    GroupMemberBusinessNameController
      .onPageLoad(businessPartnerNumber1, CheckMode)
      .url

  lazy val groupMemberBusinessNameRouteNewMembers: String =
    GroupMemberBusinessNameController
      .onPageLoad(newMemberIndex1.toString, NormalMode)
      .url

  "GroupMemberBusinessNameController" - {

    "newMembers" - {

      "onPageLoad" - {

        "must return OK and the correct view for a GET when no previous data exists" in {

          val application =
            applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber))).build()

          running(application) {
            val request =
              FakeRequest(GET, groupMemberBusinessNameRouteNewMembers)

            val result = route(application, request).value

            val view = application.injector.instanceOf[GroupMemberBusinessNameView]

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
                MemberDetailsBusinessNamePage(newMemberIndex1),
                newMemberBusinessName1
              )
              .success
              .value

          val application =
            applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request =
              FakeRequest(GET, groupMemberBusinessNameRouteNewMembers)

            val result = route(application, request).value

            val view = application.injector.instanceOf[GroupMemberBusinessNameView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form.fill(newMemberBusinessName1),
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
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(
                POST,
                GroupMemberBusinessNameController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(
                "groupMemberBusinessName" -> newMemberBusinessName1
              )

            val result = route(application, request).value

            val expectedAnswers =
              userAnswersOfNewGroupMemberDetails
                .set(
                  MemberDetailsBusinessNamePage(newMemberIndex1),
                  newMemberBusinessName1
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
                GroupMemberBusinessNameController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(
                "groupMemberBusinessName" -> ""
              )

            val boundForm =
              form.bind(Map("groupMemberBusinessName" -> ""))

            val view =
              application.injector.instanceOf[GroupMemberBusinessNameView]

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
                GroupMemberBusinessNameController
                  .onSubmit(newMemberIndex1.toString, NormalMode)
                  .url
              ).withFormUrlEncodedBody(
                "groupMemberBusinessName" -> newMemberBusinessName1
              )

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe
              controllers.routes.SystemErrorController.onPageLoad().url

            verify(mockSessionRepository).set(any())
          }
        }
      } }

    "existingMembers" - {

        "onPageLoad" - {

          "must populate the view correctly on a GET when the question has previously been answered" in {

            val userAnswers =
              userAnswersOfExistingGroupMemberDetails
                .set(
                  MemberDetailsBusinessNamePage(businessPartnerNumber1),
                  businessName2
                )
                .success
                .value

            val application =
              applicationBuilder(userAnswers = Some(userAnswers)).build()

            running(application) {
              val request =
                FakeRequest(GET, groupMemberBusinessNameRouteExistingMembers)

              val result = route(application, request).value

              val view =
                application.injector.instanceOf[GroupMemberBusinessNameView]

              status(result) mustBe OK

              contentAsString(result) mustBe
                view(
                  form.fill(businessName2),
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
                FakeRequest(GET, groupMemberBusinessNameRouteExistingMembers)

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
                  bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                  bind[SessionRepository].toInstance(mockSessionRepository)
                )
                .build()

            running(application) {
              val request =
                FakeRequest(
                  POST,
                  GroupMemberBusinessNameController
                    .onSubmit(businessPartnerNumber1, CheckMode)
                    .url
                ).withFormUrlEncodedBody(
                  "groupMemberBusinessName" -> businessName2
                )

              val result = route(application, request).value

              val expectedAnswers =
                userAnswersOfExistingGroupMemberDetails
                  .set(
                    MemberDetailsBusinessNamePage(businessPartnerNumber1),
                    businessName2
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
                  GroupMemberBusinessNameController
                    .onSubmit(businessPartnerNumber1, CheckMode)
                    .url
                ).withFormUrlEncodedBody(
                  "groupMemberBusinessName" -> ""
                )

              val boundForm =
                form.bind(Map("groupMemberBusinessName" -> ""))

              val view =
                application.injector.instanceOf[GroupMemberBusinessNameView]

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
                  GroupMemberBusinessNameController
                    .onSubmit(businessPartnerNumber1, CheckMode)
                    .url
                ).withFormUrlEncodedBody(
                  "groupMemberBusinessName" -> businessName2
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
