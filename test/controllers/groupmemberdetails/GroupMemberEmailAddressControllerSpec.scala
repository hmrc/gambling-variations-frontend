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
import controllers.groupmemberdetails.routes.GroupMemberEmailAddressController
import forms.businesscontactdetails.EmailAddressFormProvider
import models.{CheckMode, GroupMembersJourney, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsEmailAddressPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.correspondencedetails.CorrespondenceEmailAddressView

import java.time.Instant

class GroupMemberEmailAddressControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val form: Form[String] = new EmailAddressFormProvider()("groupMemberDetailsEmailAddress")

  private val loadedEmailAddress = "loaded@example.com"
  private val newEmailAddress = "new@example.com"

  private val newMemberIndex = newMemberIndex1.toString

  // The member as the loader leaves it: the email address from the backend is in the original answers.
  // The section is marked loaded first, since that clears what the section held before.
  private val loadedMemberAnswers: UserAnswers =
    UserAnswers(mgdRegNumber)
      .withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), Instant.parse("2026-12-23T10:00:00Z"))
      .setOriginal(MemberDetailsEmailAddressPage(businessPartnerNumber1), loadedEmailAddress)
      .success
      .value

  private def pageLoadUrl(index: String, mode: Mode): String = GroupMemberEmailAddressController.onPageLoad(index, mode).url
  private def submitUrl(index: String, mode: Mode): String = GroupMemberEmailAddressController.onSubmit(index, mode).url

  private def renderedView(application: play.api.Application,
                           request: play.api.mvc.Request[?],
                           form: Form[String],
                           index: String,
                           mode: Mode
                          ): String =
    application.injector
      .instanceOf[CorrespondenceEmailAddressView]
      .apply(form, GroupMembersJourney, mode, GroupMemberEmailAddressController.onSubmit(index, mode))(request, messages(application))
      .toString

  private def submitAndCapture(userAnswers: UserAnswers, index: String, mode: Mode, answer: String): UserAnswers = {
    val sessionRepository = savingSessionRepository
    val application = applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(
        bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
        bind[SessionRepository].toInstance(sessionRepository)
      )
      .build()

    running(application) {
      val request = FakeRequest(POST, submitUrl(index, mode)).withFormUrlEncodedBody("value" -> answer)
      val result = route(application, request).value

      status(result) mustBe SEE_OTHER
      redirectLocation(result).value mustBe onwardRoute.url

      val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
      verify(sessionRepository).set(captor.capture())
      captor.getValue
    }
  }

  private def mustRejectAndNotSave(userAnswers: UserAnswers, index: String, mode: Mode, answer: String, errorKey: String): Unit = {
    val sessionRepository = mock[SessionRepository]
    val application = applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(bind[SessionRepository].toInstance(sessionRepository))
      .build()

    running(application) {
      val request = FakeRequest(POST, submitUrl(index, mode)).withFormUrlEncodedBody("value" -> answer)
      val result = route(application, request).value
      val boundForm = form.bind(Map("value" -> answer))

      status(result) mustBe BAD_REQUEST
      contentAsString(result) mustBe renderedView(application, request, boundForm, index, mode)
      contentAsString(result) must include(messages(application)(errorKey))
      verify(sessionRepository, never()).set(any())
    }
  }

  "GroupMemberEmailAddressController" - {

    "for a new member" - {

      "must return OK and an empty form on a GET when no email address has been given" in {

        val application = applicationBuilder(userAnswers = Some(UserAnswers(mgdRegNumber))).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value

          status(result) mustBe OK
          contentAsString(result) mustBe renderedView(application, request, form, newMemberIndex, NormalMode)
        }
      }

      "must populate the form on a GET when an email address has been given" in {

        val userAnswers = UserAnswers(mgdRegNumber).set(MemberDetailsEmailAddressPage(newMemberIndex1), newEmailAddress).success.value
        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(newMemberIndex, NormalMode))
          val result = route(application, request).value

          status(result) mustBe OK
          contentAsString(result) mustBe renderedView(application, request, form.fill(newEmailAddress), newMemberIndex, NormalMode)
        }
      }

      "must save the email address without its leading and trailing spaces and redirect to the next page" in {

        val saved = submitAndCapture(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, s"  $newEmailAddress  ")

        saved.get(MemberDetailsEmailAddressPage(newMemberIndex1)).value mustBe newEmailAddress
      }

      "must return a Bad Request and not save when the email address is empty" in {
        mustRejectAndNotSave(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, "", "groupMemberDetailsEmailAddress.error.required")
      }

      "must return a Bad Request and not save when the email address has invalid characters" in {
        mustRejectAndNotSave(UserAnswers(mgdRegNumber),
                             newMemberIndex,
                             NormalMode,
                             "name!@example.com",
                             "groupMemberDetailsEmailAddress.error.invalid"
                            )
      }

      "must return a Bad Request and not save when the email address is longer than 70 characters" in {
        val tooLong = "a" * 59 + "@example.com"
        mustRejectAndNotSave(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, tooLong, "groupMemberDetailsEmailAddress.error.length")
      }
    }

    "for an existing member" - {

      "must populate the form with the loaded email address on a GET" in {

        val application = applicationBuilder(userAnswers = Some(loadedMemberAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))
          val result = route(application, request).value

          status(result) mustBe OK
          contentAsString(result) mustBe renderedView(application, request, form.fill(loadedEmailAddress), businessPartnerNumber1, CheckMode)
        }
      }

      "must record a new email address as a change and keep the loaded one in the original answers" in {

        val saved = submitAndCapture(loadedMemberAnswers, businessPartnerNumber1, CheckMode, newEmailAddress)

        saved.get(MemberDetailsEmailAddressPage(businessPartnerNumber1)).value mustBe newEmailAddress
        saved.original.get[String](MemberDetailsEmailAddressPage(businessPartnerNumber1).path).value mustEqual loadedEmailAddress
        saved.changes(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe Json.obj(
          "groupMemberDetailsSection" -> Json.obj(
            businessPartnerNumber1 -> Json.obj(
              "correspondenceSection" -> Json.obj(MemberDetailsEmailAddressPage(businessPartnerNumber1).toString -> newEmailAddress)
            )
          )
        )
      }

      "must record no change when the loaded email address is submitted unchanged" in {

        val saved = submitAndCapture(loadedMemberAnswers, businessPartnerNumber1, CheckMode, loadedEmailAddress)

        saved.get(MemberDetailsEmailAddressPage(businessPartnerNumber1)).value mustBe loadedEmailAddress
        saved.hasChanges(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe false
      }

      "must return a Bad Request and not save when the email address is empty" in {
        mustRejectAndNotSave(loadedMemberAnswers, businessPartnerNumber1, CheckMode, "", "groupMemberDetailsEmailAddress.error.required")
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
