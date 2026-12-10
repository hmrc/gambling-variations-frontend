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
import controllers.groupmemberdetails.routes.GroupMemberDetailsLandlordLicenceYesNoController
import forms.licencespremises.LicenceDetailsLandlordLicenceYesNoFormProvider
import models.{CheckMode, GroupMembersJourney, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsLicenceHeldByLandlordPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.licencespremises.LicenceDetailsLandlordLicenceYesNoView

import java.time.Instant
import scala.concurrent.Future

class GroupMemberDetailsLandlordLicenceYesNoControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val form: Form[Boolean] = new LicenceDetailsLandlordLicenceYesNoFormProvider()(GroupMembersJourney)

  private val newMemberIndex = newMemberIndex1.toString

  // The member as the loader leaves it, with the section marked loaded and nothing from the backend for this screen
  private val loadedMember: UserAnswers =
    UserAnswers(mgdRegNumber).withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), Instant.parse("2026-12-09T10:00:00Z"))

  // The member as the loader leaves it when the backend says that the member is a pub tenant
  private val loadedPubTenant: UserAnswers =
    loadedMember.setOriginal(MemberDetailsLicenceHeldByLandlordPage(businessPartnerNumber1), true).success.value

  private def pageLoadUrl(index: String, mode: Mode): String = GroupMemberDetailsLandlordLicenceYesNoController.onPageLoad(index, mode).url
  private def submitUrl(index: String, mode: Mode): String = GroupMemberDetailsLandlordLicenceYesNoController.onSubmit(index, mode).url

  private def savingSessionRepository(saved: Boolean): SessionRepository = {
    val sessionRepository = mock[SessionRepository]
    when(sessionRepository.set(any())).thenReturn(Future.successful(saved))
    sessionRepository
  }

  private def renderedOnLoad(userAnswers: UserAnswers, index: String, mode: Mode, expectedForm: Form[Boolean]): Unit = {
    val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

    running(application) {
      val request = FakeRequest(GET, pageLoadUrl(index, mode))
      val result = route(application, request).value
      val view = application.injector.instanceOf[LicenceDetailsLandlordLicenceYesNoView]

      status(result) mustBe OK
      contentAsString(result) mustBe view(expectedForm,
                                          GroupMembersJourney,
                                          mode,
                                          GroupMemberDetailsLandlordLicenceYesNoController.onSubmit(index, mode)
                                         )(
        request,
        messages(application)
      ).toString
    }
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

  private def badRequestWithoutSaving(userAnswers: UserAnswers, index: String, mode: Mode): Unit = {
    val sessionRepository = mock[SessionRepository]
    val application = applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(bind[SessionRepository].toInstance(sessionRepository))
      .build()

    running(application) {
      val request = FakeRequest(POST, submitUrl(index, mode)).withFormUrlEncodedBody("value" -> "")
      val result = route(application, request).value
      val view = application.injector.instanceOf[LicenceDetailsLandlordLicenceYesNoView]
      val boundForm = form.bind(Map("value" -> ""))

      status(result) mustBe BAD_REQUEST
      contentAsString(result) mustBe view(boundForm,
                                          GroupMembersJourney,
                                          mode,
                                          GroupMemberDetailsLandlordLicenceYesNoController.onSubmit(index, mode)
                                         )(
        request,
        messages(application)
      ).toString
      verify(sessionRepository, never()).set(any())
    }
  }

  "GroupMemberDetailsLandlordLicenceYesNoController" - {

    "for a new member" - {

      "must preselect No on a GET when the question has not been answered" in {
        renderedOnLoad(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, form.fill(false))
      }

      "must populate the form on a GET when the question has been answered" in {
        val userAnswers = UserAnswers(mgdRegNumber).set(MemberDetailsLicenceHeldByLandlordPage(newMemberIndex1), true).success.value
        renderedOnLoad(userAnswers, newMemberIndex, NormalMode, form.fill(true))
      }

      "must save the answer for the member only and redirect to the next page" in {

        val saved = submitAndCapture(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, answer = true)

        saved.get(MemberDetailsLicenceHeldByLandlordPage(newMemberIndex1)).value mustBe true
        saved.modified.data mustBe Json.obj("newGroupMemberDetailsSection" -> Json.arr(Json.obj("heldByLandlord" -> true)))
        saved.flags.data mustBe Json.obj()
      }

      "must return a Bad Request and not save when nothing is selected" in {
        badRequestWithoutSaving(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode)
      }

      "must redirect to the system error page when the answers cannot be saved" in {

        val application = applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber)))
          .overrides(bind[SessionRepository].toInstance(savingSessionRepository(saved = false)))
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(newMemberIndex, NormalMode)).withFormUrlEncodedBody("value" -> "true")
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
        }
      }
    }

    "for an existing member" - {

      "must preselect No on a GET when the backend returned no answer" in {
        renderedOnLoad(loadedMember, businessPartnerNumber1, CheckMode, form.fill(false))
      }

      "must show the loaded answer on a GET" in {
        renderedOnLoad(loadedPubTenant, businessPartnerNumber1, CheckMode, form.fill(true))
      }

      "must record no change when the loaded answer is submitted" in {

        val saved = submitAndCapture(loadedPubTenant, businessPartnerNumber1, CheckMode, answer = true)

        saved.get(MemberDetailsLicenceHeldByLandlordPage(businessPartnerNumber1)).value mustBe true
        saved.hasChanges(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe false
        saved.flags.data mustBe Json.obj()
      }

      "must record the change when another answer is submitted" in {

        val saved = submitAndCapture(loadedPubTenant, businessPartnerNumber1, CheckMode, answer = false)

        saved.get(MemberDetailsLicenceHeldByLandlordPage(businessPartnerNumber1)).value mustBe false
        saved.changes(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe Json.obj(
          "groupMemberDetailsSection" -> Json.obj(businessPartnerNumber1 -> Json.obj("heldByLandlord" -> false))
        )
      }

      "must return a Bad Request and not save when nothing is selected" in {
        badRequestWithoutSaving(loadedMember, businessPartnerNumber1, CheckMode)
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
