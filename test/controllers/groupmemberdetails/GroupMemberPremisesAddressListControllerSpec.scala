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
import controllers.groupmemberdetails.routes.GroupMemberPremisesAddressListController
import forms.licencespremises.PremisesAddressListFormProvider
import models.licencespremises.Premises
import models.{Address, CheckMode, GroupMembersJourney, Mode, NormalMode, UserAnswers}
import navigation.{FakeGroupMemberDetailsNavigator, GroupMemberDetailsNavigator}
import org.jsoup.Jsoup
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsAddPremisesAddressPage, MemberDetailsPremisesPage}
import play.api.Application
import play.api.data.Form
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.mvc.{Call, Request}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import viewmodels.licencespremises.PremisesAddressListViewModel
import views.html.licencespremises.PremisesAddressListView

import java.time.Instant
import scala.jdk.CollectionConverters.*

class GroupMemberPremisesAddressListControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private val form: Form[Boolean] = new PremisesAddressListFormProvider()(GroupMembersJourney)

  private val newMemberIndex = newMemberIndex1.toString

  // Stored out of order and in mixed case, to show the order of the list
  private val storedPremises = Premises(
    Seq(
      Address("b Street", Some("Town"), None, None, Some("BB1 1BB"), None),
      Address("A Street", None, None, None, Some("AA1 1AA"), None),
      Address("c Street", None, None, None, None, None)
    )
  )

  // The stored premises with their stored positions, ordered by the first address line
  private val orderedPremises = Seq(storedPremises.premises(1) -> 1, storedPremises.premises(0) -> 0, storedPremises.premises(2) -> 2)

  // The member as the loader leaves it, with the section marked loaded and no premises from the backend
  private val loadedMember: UserAnswers =
    UserAnswers(mgdRegNumber).withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), Instant.parse("2026-12-18T10:00:00Z"))

  // The member as the loader leaves it when the backend returns premises for the member
  private val loadedWithPremises: UserAnswers =
    loadedMember.setOriginal(MemberDetailsPremisesPage(businessPartnerNumber1), storedPremises).success.value

  // A new member, whose premises can only have been provided in this session
  private val newMemberWithPremises: UserAnswers =
    UserAnswers(mgdRegNumber).set(MemberDetailsPremisesPage(newMemberIndex1), storedPremises).success.value

  private def pageLoadUrl(index: String, mode: Mode): String = GroupMemberPremisesAddressListController.onPageLoad(index, mode).url
  private def submitUrl(index: String, mode: Mode): String = GroupMemberPremisesAddressListController.onSubmit(index, mode).url

  private def expectedView(application: Application, request: Request[?], form: Form[Boolean], index: String, mode: Mode): String = {
    val view = application.injector.instanceOf[PremisesAddressListView]
    view(
      form,
      GroupMembersJourney,
      PremisesAddressListViewModel.from(orderedPremises, _ => "#", _ => "#")(messages(application)),
      100,
      isSubmitted        = false,
      returnsToCheckPage = mode == CheckMode,
      submitCall         = GroupMemberPremisesAddressListController.onSubmit(index, mode),
      continueCall       = Call("GET", "#")
    )(request, messages(application)).toString
  }

  private def renderedOnLoad(userAnswers: UserAnswers, index: String, mode: Mode, expectedForm: Form[Boolean]): Unit = {
    val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

    running(application) {
      val request = FakeRequest(GET, pageLoadUrl(index, mode))
      val result = route(application, request).value

      status(result) mustBe OK
      contentAsString(result) mustBe expectedView(application, request, expectedForm, index, mode)
    }
  }

  private def redirectedToPageNotFound(userAnswers: UserAnswers, index: String, mode: Mode, method: String): Unit = {
    val sessionRepository = mock[SessionRepository]
    val application = applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(bind[SessionRepository].toInstance(sessionRepository))
      .build()

    running(application) {
      val url = if (method == GET) pageLoadUrl(index, mode) else submitUrl(index, mode)
      val request = FakeRequest(method, url).withFormUrlEncodedBody("addPremisesAddress" -> "true")
      val result = route(application, request).value

      status(result) mustBe SEE_OTHER
      redirectLocation(result).value mustBe controllers.routes.PageNotFoundController.onPageLoad().url
      verify(sessionRepository, never()).set(any())
    }
  }

  private def submitAndCapture(userAnswers: UserAnswers, index: String, mode: Mode, answer: Boolean): UserAnswers = {
    val sessionRepository = savingSessionRepository
    val application = applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(
        bind[GroupMemberDetailsNavigator].toInstance(new FakeGroupMemberDetailsNavigator(onwardRoute)),
        bind[SessionRepository].toInstance(sessionRepository)
      )
      .build()

    running(application) {
      val request = FakeRequest(POST, submitUrl(index, mode)).withFormUrlEncodedBody("addPremisesAddress" -> answer.toString)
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
      val request = FakeRequest(POST, submitUrl(index, mode)).withFormUrlEncodedBody("addPremisesAddress" -> "")
      val result = route(application, request).value

      status(result) mustBe BAD_REQUEST
      contentAsString(result) mustBe expectedView(application, request, form.bind(Map("addPremisesAddress" -> "")), index, mode)
      contentAsString(result) must include("Select yes if you want to add another address")
      verify(sessionRepository, never()).set(any())
    }
  }

  "GroupMemberPremisesAddressListController" - {

    "for an existing member" - {

      "must show the premises ordered by the first address line, ignoring case, on a GET" in {
        renderedOnLoad(loadedWithPremises, businessPartnerNumber1, CheckMode, form)
      }

      "must show the full address of each premises, and Change and Remove links to #, on a GET" in {

        val application = applicationBuilder(userAnswers = Some(loadedWithPremises)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, pageLoadUrl(businessPartnerNumber1, CheckMode))).value
          val rows = Jsoup.parse(contentAsString(result)).select(".govuk-summary-list__row").asScala

          rows.map(_.select(".govuk-summary-list__value").text) mustBe Seq("A Street, AA1 1AA", "b Street, Town, BB1 1BB", "c Street")
          rows.head.select(".govuk-summary-list__actions a").asScala.map(link => (link.text, link.attr("href"))) mustBe
            Seq(("Change A Street, AA1 1AA", "#"), ("Remove A Street, AA1 1AA", "#"))
        }
      }

      "must populate the form on a GET when the question has been answered" in {
        val userAnswers = loadedWithPremises.set(MemberDetailsAddPremisesAddressPage(businessPartnerNumber1), false).success.value
        renderedOnLoad(userAnswers, businessPartnerNumber1, CheckMode, form.fill(false))
      }

      "must save the answer as a flag, record no change and leave the premises as they are" in {

        val saved = submitAndCapture(loadedWithPremises, businessPartnerNumber1, CheckMode, answer = true)

        saved.get(MemberDetailsAddPremisesAddressPage(businessPartnerNumber1)).value mustBe true
        saved.flags.data mustBe Json.obj("groupMemberDetailsSection" -> Json.obj(businessPartnerNumber1 -> Json.obj("addPremisesAddress" -> true)))
        saved.hasChanges(GroupMemberDetailsSection(businessPartnerNumber1)) mustBe false
        saved.get(MemberDetailsPremisesPage(businessPartnerNumber1)).value mustBe storedPremises
      }

      "must return a Bad Request and not save when nothing is selected" in {
        badRequestWithoutSaving(loadedWithPremises, businessPartnerNumber1, CheckMode)
      }

      "must redirect to page not found on a GET when the member has no premises" in {
        redirectedToPageNotFound(loadedMember, businessPartnerNumber1, CheckMode, GET)
      }

      "must redirect to page not found, without saving, on a POST when the member has no premises" in {
        redirectedToPageNotFound(loadedMember, businessPartnerNumber1, CheckMode, POST)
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

    "for a new member" - {

      "must show the premises with a plain No on a GET" in {
        renderedOnLoad(newMemberWithPremises, newMemberIndex, NormalMode, form)
      }

      "must save the answer as a flag for the member only and redirect to the next page" in {

        val saved = submitAndCapture(newMemberWithPremises, newMemberIndex, NormalMode, answer = false)

        saved.get(MemberDetailsAddPremisesAddressPage(newMemberIndex1)).value mustBe false
        saved.flags.data mustBe Json.obj("newGroupMemberDetailsSection" -> Json.arr(Json.obj("addPremisesAddress" -> false)))
      }

      "must return a Bad Request and not save when nothing is selected" in {
        badRequestWithoutSaving(newMemberWithPremises, newMemberIndex, NormalMode)
      }

      "must redirect to page not found on a GET when the member has no premises" in {
        redirectedToPageNotFound(UserAnswers(mgdRegNumber), newMemberIndex, NormalMode, GET)
      }
    }
  }
}
