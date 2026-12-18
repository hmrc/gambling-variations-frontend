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
import controllers.groupmemberdetails.routes.GroupMemberDetailsLicencesPremisesController
import forms.licencespremises.LicencesPremisesFormProvider
import models.licencespremises.LicencesAndPremisesRadioOptions
import models.licencespremises.LicencesAndPremisesRadioOptions.{ByPost, Online}
import models.licencespremises.Premises
import models.{Address, CheckMode, GroupMembersJourney, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsLicencesPremisesPage, MemberDetailsPremisesPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.licencespremises.LicencesPremisesView

import java.time.Instant
import scala.concurrent.Future

class GroupMemberDetailsLicencesPremisesControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val form: Form[LicencesAndPremisesRadioOptions] = new LicencesPremisesFormProvider()(GroupMembersJourney)

  private val newMemberIndex = newMemberIndex1.toString

  // The member as the loader leaves it, with the section marked loaded and no premises from the backend
  private val loadedMember: UserAnswers =
    UserAnswers(mgdRegNumber).withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), Instant.parse("2026-12-09T10:00:00Z"))

  // The member as the loader leaves it when the backend returns premises for the member
  private val loadedWithPremises: UserAnswers =
    loadedMember
      .setOriginal(
        MemberDetailsPremisesPage(businessPartnerNumber1),
        Premises(Seq(Address("1 Street", None, None, None, Some("AA1 1AA"), None)))
      )
      .success
      .value

  private def pageLoadUrl(index: String, mode: Mode): String = GroupMemberDetailsLicencesPremisesController.onPageLoad(index, mode).url
  private def submitUrl(index: String, mode: Mode): String = GroupMemberDetailsLicencesPremisesController.onSubmit(index, mode).url

  private def savingSessionRepository: SessionRepository = {
    val sessionRepository = mock[SessionRepository]
    when(sessionRepository.set(any())).thenReturn(Future.successful(true))
    sessionRepository
  }

  private def renderedOnLoad(userAnswers: UserAnswers, index: String, mode: Mode, expectedForm: Form[LicencesAndPremisesRadioOptions]): Unit = {
    val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

    running(application) {
      val request = FakeRequest(GET, pageLoadUrl(index, mode))
      val result = route(application, request).value
      val view = application.injector.instanceOf[LicencesPremisesView]

      status(result) mustBe OK
      contentAsString(result) mustBe view(expectedForm, GroupMembersJourney, GroupMemberDetailsLicencesPremisesController.onSubmit(index, mode))(
        request,
        messages(application)
      ).toString
    }
  }

  private def submitAndCapture(userAnswers: UserAnswers, index: String, mode: Mode, answer: LicencesAndPremisesRadioOptions): UserAnswers = {
    val sessionRepository = savingSessionRepository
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
      val view = application.injector.instanceOf[LicencesPremisesView]
      val boundForm = form.bind(Map("value" -> ""))

      status(result) mustBe BAD_REQUEST
      contentAsString(result) mustBe view(boundForm, GroupMembersJourney, GroupMemberDetailsLicencesPremisesController.onSubmit(index, mode))(
        request,
        messages(application)
      ).toString
      contentAsString(result) must include("Select how you will provide the group member’s premises addresses")
      verify(sessionRepository, never()).set(any())
    }
  }

  "GroupMemberDetailsLicencesPremisesController" - {

    "for a new member" - {

      "must preselect by post on a GET when the question has not been answered" in {
        renderedOnLoad(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, form.fill(ByPost))
      }

      "must populate the form on a GET when the question has been answered" in {
        val userAnswers = UserAnswers(mgdRegNumber).set(MemberDetailsLicencesPremisesPage(newMemberIndex1), Online).success.value
        renderedOnLoad(userAnswers, newMemberIndex, NormalMode, form.fill(Online))
      }

      "must save the answer as a flag for the member only and redirect to the next page" in {

        val saved = submitAndCapture(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, Online)

        saved.get(MemberDetailsLicencesPremisesPage(newMemberIndex1)).value mustBe Online
        saved.flags.data mustBe Json.obj("newGroupMemberDetailsSection" -> Json.arr(Json.obj("licencesPremises" -> "online")))
        saved.modified.data mustBe Json.obj()
      }

      "must return a Bad Request and not save when nothing is selected" in {
        badRequestWithoutSaving(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode)
      }
    }

    "for an existing member" - {

      "must preselect by post on a GET when the member has no premises" in {
        renderedOnLoad(loadedMember, businessPartnerNumber1, CheckMode, form.fill(ByPost))
      }

      "must preselect online on a GET when the member has premises" in {
        renderedOnLoad(loadedWithPremises, businessPartnerNumber1, CheckMode, form.fill(Online))
      }

      "must show the answer on a GET when the question has been answered" in {
        val userAnswers = loadedWithPremises.set(MemberDetailsLicencesPremisesPage(businessPartnerNumber1), ByPost).success.value
        renderedOnLoad(userAnswers, businessPartnerNumber1, CheckMode, form.fill(ByPost))
      }

      "must save the answer as a flag, record no change and leave the premises as they are" in {

        val saved = submitAndCapture(loadedWithPremises, businessPartnerNumber1, CheckMode, Online)

        saved.get(MemberDetailsLicencesPremisesPage(businessPartnerNumber1)).value mustBe Online
        saved.flags.data mustBe Json.obj("groupMemberDetailsSection" -> Json.obj(businessPartnerNumber1 -> Json.obj("licencesPremises" -> "online")))
        saved.hasChanges(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe false
        saved.get(MemberDetailsPremisesPage(businessPartnerNumber1)).value.premises must have size 1
      }

      "must save by post when the member has no premises" in {

        val saved = submitAndCapture(loadedMember, businessPartnerNumber1, CheckMode, ByPost)

        saved.get(MemberDetailsLicencesPremisesPage(businessPartnerNumber1)).value mustBe ByPost
      }

      "must ask to confirm the removal of the premises, without saving, when by post is chosen and the member has premises" in {

        val sessionRepository = mock[SessionRepository]
        val application = applicationBuilder(userAnswers = Some(loadedWithPremises))
          .overrides(bind[SessionRepository].toInstance(sessionRepository))
          .build()

        running(application) {
          val request = FakeRequest(POST, submitUrl(businessPartnerNumber1, CheckMode)).withFormUrlEncodedBody("value" -> "byPost")
          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe
            routes.GroupMemberDetailsRemovePremisesDetailsYesNoController.onPageLoad(businessPartnerNumber1, CheckMode).url
          verify(sessionRepository, never()).set(any())
        }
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
