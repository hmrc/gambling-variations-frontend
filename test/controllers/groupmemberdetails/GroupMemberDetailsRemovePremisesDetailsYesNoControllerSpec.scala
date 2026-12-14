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
import controllers.groupmemberdetails.routes.GroupMemberDetailsRemovePremisesDetailsYesNoController
import forms.licencespremises.RemovePremisesDetailsYesNoFormProvider
import models.licencespremises.LicencesAndPremisesRadioOptions.{ByPost, Online}
import models.licencespremises.Premises
import models.{Address, CheckMode, GroupMembersJourney, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsLicencesPremisesPage, MemberDetailsPremisesPage, MemberDetailsRemovePremisesDetailsYesNoPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.libs.json.{JsNull, Json}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.licencespremises.RemovePremisesDetailsYesNoView

import java.time.Instant
import scala.concurrent.Future

class GroupMemberDetailsRemovePremisesDetailsYesNoControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val form: Form[Boolean] = new RemovePremisesDetailsYesNoFormProvider()(GroupMembersJourney)

  private val newMemberIndex = newMemberIndex1.toString

  private val premises = Premises(Seq(Address("1 Street", None, None, None, Some("AA1 1AA"), None)))

  // The member as the loader leaves it when the backend returns premises for the member
  private val loadedWithPremises: UserAnswers =
    UserAnswers(mgdRegNumber)
      .withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), Instant.parse("2026-12-09T10:00:00Z"))
      .setOriginal(MemberDetailsPremisesPage(businessPartnerNumber1), premises)
      .success
      .value

  private def pageLoadUrl(index: String, mode: Mode): String = GroupMemberDetailsRemovePremisesDetailsYesNoController.onPageLoad(index, mode).url
  private def submitUrl(index: String, mode: Mode): String = GroupMemberDetailsRemovePremisesDetailsYesNoController.onSubmit(index, mode).url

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
      val view = application.injector.instanceOf[RemovePremisesDetailsYesNoView]

      status(result) mustBe OK
      contentAsString(result) mustBe view(expectedForm,
                                          GroupMembersJourney,
                                          GroupMemberDetailsRemovePremisesDetailsYesNoController.onSubmit(index, mode)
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
      val view = application.injector.instanceOf[RemovePremisesDetailsYesNoView]
      val boundForm = form.bind(Map("value" -> ""))

      status(result) mustBe BAD_REQUEST
      contentAsString(result) mustBe view(boundForm,
                                          GroupMembersJourney,
                                          GroupMemberDetailsRemovePremisesDetailsYesNoController.onSubmit(index, mode)
                                         )(
        request,
        messages(application)
      ).toString
      contentAsString(result) must include("Select yes if you want to make this change")
      verify(sessionRepository, never()).set(any())
    }
  }

  "GroupMemberDetailsRemovePremisesDetailsYesNoController" - {

    "for a new member" - {

      "must return OK with nothing selected on a GET when the question has not been answered" in {
        renderedOnLoad(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, form)
      }

      "must populate the form on a GET when the question has been answered" in {
        val userAnswers = UserAnswers(mgdRegNumber).set(MemberDetailsRemovePremisesDetailsYesNoPage(newMemberIndex1), true).success.value
        renderedOnLoad(userAnswers, newMemberIndex, NormalMode, form.fill(true))
      }

      "must switch the method to by post and save the answer as flags only when the user selects yes" in {

        val saved = submitAndCapture(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, answer = true)

        saved.get(MemberDetailsRemovePremisesDetailsYesNoPage(newMemberIndex1)).value mustBe true
        saved.get(MemberDetailsLicencesPremisesPage(newMemberIndex1)).value mustBe ByPost
        saved.flags.data mustBe Json.obj(
          "newGroupMemberDetailsSection" -> Json.arr(Json.obj("licencesPremises" -> "byPost", "removePremisesDetailsYesNo" -> true))
        )
        saved.modified.data mustBe Json.obj()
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

      "must return OK with nothing selected on a GET when the question has not been answered" in {
        renderedOnLoad(loadedWithPremises, businessPartnerNumber1, CheckMode, form)
      }

      "must populate the form on a GET when the question has been answered" in {
        val userAnswers = loadedWithPremises.set(MemberDetailsRemovePremisesDetailsYesNoPage(businessPartnerNumber1), false).success.value
        renderedOnLoad(userAnswers, businessPartnerNumber1, CheckMode, form.fill(false))
      }

      "must remove the premises and switch the method to by post when the user selects yes" in {

        val saved = submitAndCapture(loadedWithPremises, businessPartnerNumber1, CheckMode, answer = true)

        saved.get(MemberDetailsRemovePremisesDetailsYesNoPage(businessPartnerNumber1)).value mustBe true
        saved.get(MemberDetailsLicencesPremisesPage(businessPartnerNumber1)).value mustBe ByPost
        saved.get(MemberDetailsPremisesPage(businessPartnerNumber1)) mustBe None
      }

      "must assert the removal, so that the premises loaded from the backend do not show again" in {

        val saved = submitAndCapture(loadedWithPremises, businessPartnerNumber1, CheckMode, answer = true)

        saved.original.get[Premises](MemberDetailsPremisesPage(businessPartnerNumber1).path).value mustBe premises
        saved.changes(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe Json.obj(
          "groupMemberDetailsSection" -> Json.obj(businessPartnerNumber1 -> Json.obj("premisesDetails" -> JsNull))
        )
        saved.hasChanges(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe true
      }

      "must keep the premises, switch the method to online and record no change when the user selects no" in {

        val saved = submitAndCapture(loadedWithPremises, businessPartnerNumber1, CheckMode, answer = false)

        saved.get(MemberDetailsRemovePremisesDetailsYesNoPage(businessPartnerNumber1)).value mustBe false
        saved.get(MemberDetailsLicencesPremisesPage(businessPartnerNumber1)).value mustBe Online
        saved.get(MemberDetailsPremisesPage(businessPartnerNumber1)).value mustBe premises
        saved.hasChanges(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe false
      }

      "must return a Bad Request and not save when nothing is selected" in {
        badRequestWithoutSaving(loadedWithPremises, businessPartnerNumber1, CheckMode)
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
