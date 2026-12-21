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
import models.UserAnswers
import org.jsoup.Jsoup
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify}
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsBusinessNamePage, MemberDetailsDateOfLeavingPage}
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository

import java.time.{Clock, Instant, LocalDate, ZoneOffset}

class GroupMemberDateOfLeavingControllerSpec extends SpecBase with GroupMemberDetailsHelper {

  private val clock = Clock.fixed(Instant.parse("2026-10-13T12:00:00Z"), ZoneOffset.UTC)
  private val basePath = "/manage-gambling-tax/change-registration-details/group-member-details"
  private val addUrl = s"$basePath/date-to-remove/$newMemberIndex2"
  private val changeUrl = s"$basePath/change-date-to-remove/$businessPartnerNumber1"
  private val existingMember = UserAnswers(mgdRegNumber)
    .withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber1), clock.instant())
    .setOriginal(MemberDetailsBusinessNamePage(businessPartnerNumber1), businessName1)
    .success
    .value
    .setOriginal(MemberDetailsDateOfLeavingPage(businessPartnerNumber1), LocalDate.of(2026, 9, 4))
    .success
    .value

  private def application(answers: UserAnswers, repository: SessionRepository = savingSessionRepository) =
    applicationBuilder(Some(answers))
      .overrides(bind[Clock].toInstance(clock), bind[SessionRepository].toInstance(repository))
      .build()

  private def submit(url: String, day: String, month: String, year: String) =
    FakeRequest(POST, url).withFormUrlEncodedBody("value.day" -> day, "value.month" -> month, "value.year" -> year)

  "GroupMemberDateOfLeavingController" - {
    "must show an empty date for the selected new member and the first invalid date in the hint" in {
      val app = application(userAnswersOfNewGroupMemberDetails)
      running(app) {
        val result = route(app, FakeRequest(GET, addUrl)).value
        status(result) mustBe OK
        val doc = Jsoup.parse(contentAsString(result))
        doc.select("legend").text() mustBe s"When is $newMemberBusinessName2 no longer a group member?"
        doc.select("#value-hint").text() mustBe "The date must be before 28 10 2026"
        doc.select("form").attr("action") mustBe addUrl
        Seq("day", "month", "year").foreach(part => doc.getElementById(s"value.$part").attr("value") mustBe "")
      }
    }

    "must prefill the existing member's name and date from the loaded answers" in {
      val app = application(existingMember)
      running(app) {
        val result = route(app, FakeRequest(GET, changeUrl)).value
        status(result) mustBe OK
        val doc = Jsoup.parse(contentAsString(result))
        doc.select("legend").text() mustBe s"When is $businessName1 no longer a group member?"
        doc.select("form").attr("action") mustBe changeUrl
        doc.getElementById("value.day").attr("value") mustBe "4"
        doc.getElementById("value.month").attr("value") mustBe "9"
        doc.getElementById("value.year").attr("value") mustBe "2026"
      }
    }

    "must save only the selected new member's date, redirect and prefill it on return" in {
      val repository = savingSessionRepository
      val app = application(userAnswersOfNewGroupMemberDetails, repository)
      val saved = ArgumentCaptor.forClass(classOf[UserAnswers])
      running(app) {
        val result = route(app, submit(addUrl, " 04 ", "S e p", "2 0 2 4")).value
        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe "#"
        verify(repository).set(saved.capture())
      }
      val json = Json.toJson(saved.getValue)
      (json \ "modified" \ "newGroupMemberDetailsSection").get mustBe Json.arr(
        Json.obj("businessName" -> newMemberBusinessName1),
        Json.obj("businessName" -> newMemberBusinessName2, "dateOfLeaving" -> "2024-09-04")
      )
      val reloaded = application(json.as[UserAnswers])
      running(reloaded) {
        val result = route(reloaded, FakeRequest(GET, addUrl)).value
        val doc = Jsoup.parse(contentAsString(result))
        doc.getElementById("value.year").attr("value") mustBe "2024"
      }
    }

    "must record the last valid date against the business partner number and redirect" in {
      val repository = savingSessionRepository
      val app = application(existingMember, repository)
      running(app) {
        val result = route(app, submit(changeUrl, "27", "10", "2026")).value
        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe "#"
        val saved = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(repository).set(saved.capture())
        val json = Json.toJson(saved.getValue)
        (json \ "modified" \ "groupMemberDetailsSection").get mustBe Json.obj(businessPartnerNumber1 -> Json.obj("dateOfLeaving" -> "2026-10-27"))
        saved.getValue.original mustBe existingMember.original
      }
    }

    "must redisplay the selected member and cut-off date without saving an invalid date" in {
      val repository = savingSessionRepository
      val app = application(existingMember, repository)
      running(app) {
        val result = route(app, submit(changeUrl, "28", "10", "2026")).value
        status(result) mustBe BAD_REQUEST
        val doc = Jsoup.parse(contentAsString(result))
        doc.select("legend").text() mustBe s"When is $businessName1 no longer a group member?"
        doc.select("#value-hint").text() mustBe "The date must be before 28 10 2026"
        doc.select(".govuk-error-summary a").text() mustBe "The date must be before 28 October 2026"
        doc.getElementById("value.day").attr("value") mustBe "28"
        verify(repository, never()).set(any())
      }
    }

    "must redirect to page not found on GET and POST without the member's business name" in {
      val repository = savingSessionRepository
      val app = application(emptyUserAnswers, repository)
      running(app) {
        Seq(route(app, FakeRequest(GET, addUrl)).value, route(app, submit(addUrl, "4", "9", "2024")).value).foreach { result =>
          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe controllers.routes.PageNotFoundController.onPageLoad().url
        }
        verify(repository, never()).set(any())
      }
    }
  }
}
