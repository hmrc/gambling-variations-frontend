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
import controllers.groupmemberdetails.routes.GroupMemberRemovePremisesAddressController
import forms.licencespremises.RemovePremisesAddressFormProvider
import models.Journey.GroupMembersJourney
import models.licencespremises.Premises
import models.{Address, CheckMode, NormalMode}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{MemberDetailsChosenPremisesAddressPage, MemberDetailsPremisesPage, MemberDetailsRemovePremisesAddressPage}
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.licencespremises.RemovePremisesAddressView

import scala.concurrent.Future

class GroupMemberRemovePremisesAddressControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val form = new RemovePremisesAddressFormProvider()(GroupMembersJourney)

  private val chosenAddress = Address(
    address1 = "1.Dalford court",
    address2 = Some("TeLford"),
    address3 = Some("Shropshire"),
    address4 = None,
    postcode = Some("TF3 2BP"),
    country  = None
  )

  private val otherAddress = Address(
    address1 = "2.Dalford court",
    address2 = Some("TeLford"),
    address3 = Some("Shropshire"),
    address4 = None,
    postcode = Some("TF3 2BP"),
    country  = None
  )

  private val badAddress = chosenAddress.copy(address1 = "Invalid address")

  private val premisesDetails = Premises(Seq(chosenAddress, otherAddress))

  private val existingMemberUserAnswers =
    userAnswersOfExistingGroupMemberDetails
      .set(MemberDetailsPremisesPage(businessPartnerNumber1), premisesDetails)
      .success
      .value
      .set(MemberDetailsChosenPremisesAddressPage(businessPartnerNumber1), chosenAddress)
      .success
      .value

  private val newMemberUserAnswers =
    userAnswersOfNewGroupMemberDetails
      .set(MemberDetailsPremisesPage(newMemberIndex1), premisesDetails)
      .success
      .value
      .set(MemberDetailsChosenPremisesAddressPage(newMemberIndex1), chosenAddress)
      .success
      .value

  private val existingMemberWithoutChosenAddress =
    userAnswersOfExistingGroupMemberDetails
      .set(MemberDetailsPremisesPage(businessPartnerNumber1), premisesDetails)
      .success
      .value

  private val newMemberWithoutChosenAddress =
    userAnswersOfNewGroupMemberDetails
      .set(MemberDetailsPremisesPage(newMemberIndex1), premisesDetails)
      .success
      .value

  private val existingMemberWithBadAddress =
    userAnswersOfExistingGroupMemberDetails
      .set(MemberDetailsPremisesPage(businessPartnerNumber1), premisesDetails)
      .success
      .value
      .set(MemberDetailsChosenPremisesAddressPage(businessPartnerNumber1), badAddress)
      .success
      .value

  lazy val existingMemberRoute =
    GroupMemberRemovePremisesAddressController
      .onPageLoad(businessPartnerNumber1, CheckMode)
      .url

  lazy val newMemberRoute =
    GroupMemberRemovePremisesAddressController
      .onPageLoad(newMemberIndex1.toString, NormalMode)
      .url

  lazy val existingMemberSubmitCall =
    GroupMemberRemovePremisesAddressController
      .onSubmit(businessPartnerNumber1, CheckMode)

  lazy val newMemberSubmitCall =
    GroupMemberRemovePremisesAddressController
      .onSubmit(newMemberIndex1.toString, NormalMode)

  "GroupMemberRemovePremisesAddressController" - {

    "newMembers" - {

      "onPageLoad" - {

        "must return OK and the correct view when a chosen premises address exists" in {

          val application =
            applicationBuilder(userAnswers = Some(newMemberUserAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, newMemberRoute)
            val result = route(application, request).value

            val view =
              application.injector.instanceOf[RemovePremisesAddressView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form,
                GroupMembersJourney,
                NormalMode,
                chosenAddress,
                newMemberSubmitCall
              )(request, messages(application)).toString
          }
        }

        "must redirect to System Error when chosen premises address is missing" in {

          val application =
            applicationBuilder(userAnswers = Some(newMemberWithoutChosenAddress)).build()

          running(application) {
            val request = FakeRequest(GET, newMemberRoute)
            val result = route(application, request).value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe
              controllers.routes.SystemErrorController.onPageLoad().url
          }
        }
      }

      "onSubmit" - {

        "must remove the matching premises address and chosen address when yes is submitted" in {

          val mockSessionRepository = mock[SessionRepository]
          val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[models.UserAnswers])

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(newMemberUserAnswers))
              .overrides(
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(POST, newMemberSubmitCall.url)
                .withFormUrlEncodedBody("value" -> "true")

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER

            verify(mockSessionRepository).set(savedAnswersCaptor.capture())

            val savedAnswers = savedAnswersCaptor.getValue

            savedAnswers.get(MemberDetailsRemovePremisesAddressPage(newMemberIndex1)).value mustBe true
            savedAnswers.get(MemberDetailsPremisesPage(newMemberIndex1)).value mustBe Premises(Seq(otherAddress))
            savedAnswers.get(MemberDetailsChosenPremisesAddressPage(newMemberIndex1)) mustBe None
          }
        }

        "must keep premises unchanged and remove chosen address when no is submitted" in {

          val mockSessionRepository = mock[SessionRepository]
          val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[models.UserAnswers])

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(newMemberUserAnswers))
              .overrides(
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(POST, newMemberSubmitCall.url)
                .withFormUrlEncodedBody("value" -> "false")

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER

            verify(mockSessionRepository).set(savedAnswersCaptor.capture())

            val savedAnswers = savedAnswersCaptor.getValue

            savedAnswers.get(MemberDetailsRemovePremisesAddressPage(newMemberIndex1)).value mustBe false
            savedAnswers.get(MemberDetailsPremisesPage(newMemberIndex1)).value mustBe premisesDetails
            savedAnswers.get(MemberDetailsChosenPremisesAddressPage(newMemberIndex1)) mustBe None
          }
        }
      }
    }

    "existingMembers" - {

      "onPageLoad" - {

        "must return OK and the correct view when a chosen premises address exists" in {

          val application =
            applicationBuilder(userAnswers = Some(existingMemberUserAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, existingMemberRoute)
            val result = route(application, request).value

            val view =
              application.injector.instanceOf[RemovePremisesAddressView]

            status(result) mustBe OK

            contentAsString(result) mustBe
              view(
                form,
                GroupMembersJourney,
                CheckMode,
                chosenAddress,
                existingMemberSubmitCall
              )(request, messages(application)).toString
          }
        }

        "must redirect to System Error when chosen premises address is missing" in {

          val application =
            applicationBuilder(userAnswers = Some(existingMemberWithoutChosenAddress)).build()

          running(application) {
            val request = FakeRequest(GET, existingMemberRoute)
            val result = route(application, request).value

            status(result) mustBe SEE_OTHER

            redirectLocation(result).value mustBe
              controllers.routes.SystemErrorController.onPageLoad().url
          }
        }
      }

      "onSubmit" - {

        "must remove the matching premises address and chosen address when yes is submitted" in {

          val mockSessionRepository = mock[SessionRepository]
          val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[models.UserAnswers])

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
              FakeRequest(POST, existingMemberSubmitCall.url)
                .withFormUrlEncodedBody("value" -> "true")

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe onwardRoute.url

            verify(mockSessionRepository).set(savedAnswersCaptor.capture())

            val savedAnswers = savedAnswersCaptor.getValue

            savedAnswers.get(MemberDetailsRemovePremisesAddressPage(businessPartnerNumber1)).value mustBe true
            savedAnswers.get(MemberDetailsPremisesPage(businessPartnerNumber1)).value mustBe Premises(Seq(otherAddress))
            savedAnswers.get(MemberDetailsChosenPremisesAddressPage(businessPartnerNumber1)) mustBe None
          }
        }

        "must keep premises unchanged and remove chosen address when no is submitted" in {

          val mockSessionRepository = mock[SessionRepository]
          val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[models.UserAnswers])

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
              FakeRequest(POST, existingMemberSubmitCall.url)
                .withFormUrlEncodedBody("value" -> "false")

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe onwardRoute.url

            verify(mockSessionRepository).set(savedAnswersCaptor.capture())

            val savedAnswers = savedAnswersCaptor.getValue

            savedAnswers.get(MemberDetailsRemovePremisesAddressPage(businessPartnerNumber1)).value mustBe false
            savedAnswers.get(MemberDetailsPremisesPage(businessPartnerNumber1)).value mustBe premisesDetails
            savedAnswers.get(MemberDetailsChosenPremisesAddressPage(businessPartnerNumber1)) mustBe None
          }
        }

        "must return Bad Request when invalid data is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          val application =
            applicationBuilder(userAnswers = Some(existingMemberUserAnswers))
              .overrides(
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(POST, existingMemberSubmitCall.url)
                .withFormUrlEncodedBody("value" -> "")

            val boundForm = form.bind(Map("value" -> ""))

            val view =
              application.injector.instanceOf[RemovePremisesAddressView]

            val result = route(application, request).value

            status(result) mustBe BAD_REQUEST

            contentAsString(result) mustBe
              view(
                boundForm,
                GroupMembersJourney,
                CheckMode,
                chosenAddress,
                existingMemberSubmitCall
              )(request, messages(application)).toString

            verify(mockSessionRepository, never()).set(any())
          }
        }

        "must redirect to System Error when chosen address does not match premises details" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(existingMemberWithBadAddress))
              .overrides(
                bind[GroupMemberDetailsNavigator].toInstance(
                  new FakeGroupMemberDetailsNavigator(onwardRoute)
                ),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(POST, existingMemberSubmitCall.url)
                .withFormUrlEncodedBody("value" -> "true")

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
