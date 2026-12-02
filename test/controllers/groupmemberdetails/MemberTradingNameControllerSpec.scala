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
import connectors.GamblingConnector
import models.UserAnswers
import models.groupmemberdetails.MemberDetailsFixtures.{businessPartnerNumber, memberDetails}
import org.jsoup.Jsoup
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsTradingNamePage}
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import viewmodels.checkAnswers.groupmemberdetails.MemberTradingNameSummary

import java.time.Instant
import scala.concurrent.Future

class MemberTradingNameControllerSpec extends SpecBase with MockitoSugar {

  private val page = MemberDetailsTradingNamePage(businessPartnerNumber)
  private val url = s"/manage-gambling-tax/change-registration-details/group-member-details/$businessPartnerNumber/trading-name"
  private val otherMemberPage = MemberDetailsTradingNamePage("0100053092")
  private val loadedAnswers = UserAnswers(userAnswersId).withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber), Instant.now())

  "MemberTradingNameController" - {

    "loads the selected member's trading name from I1.37 when the member is not cached" in {
      val connector = mock[GamblingConnector]
      when(connector.getMemberDetails(eqTo(userAnswersId), eqTo(businessPartnerNumber))(any())).thenReturn(Future.successful(memberDetails))
      val application = applicationBuilder().overrides(bind[GamblingConnector].toInstance(connector)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, url)).value

        status(result) mustBe OK
        Jsoup.parse(contentAsString(result)).getElementById("value").`val`() mustBe "Trading name 1"
        verify(connector).getMemberDetails(eqTo(userAnswersId), eqTo(businessPartnerNumber))(any())
      }
    }

    "uses the edited cached name when the user follows the trading-name Change link" in {
      val answers = loadedAnswers.setOriginal(page, "Original name").success.value.set(page, "Edited name").success.value
      val connector = mock[GamblingConnector]
      val application =
        applicationBuilder(userAnswers = Some(answers)).overrides(bind[GamblingConnector].toInstance(connector)).build()

      running(application) {
        val changeLink = MemberTradingNameSummary.row(answers, businessPartnerNumber)(messages(application)).value.actions.value.items.head.href
        val result = route(application, FakeRequest(GET, changeLink)).value

        changeLink mustBe url
        status(result) mustBe OK
        Jsoup.parse(contentAsString(result)).getElementById("value").`val`() mustBe "Edited name"
        verify(connector, never()).getMemberDetails(any(), any())(any())
      }
    }

    "shows an empty field when the selected member has no trading name" in {
      val answers = loadedAnswers.setOriginal(otherMemberPage, "Other member").success.value
      val application = applicationBuilder(userAnswers = Some(answers)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, url)).value

        status(result) mustBe OK
        Jsoup.parse(contentAsString(result)).getElementById("value").`val`() mustBe empty
      }
    }

    "saves the normalised trading name for the selected member and redirects to #" in {
      val answers = loadedAnswers.setOriginal(otherMemberPage, "Other member").success.value
      val repository = mock[SessionRepository]
      when(repository.set(any())).thenReturn(Future.successful(true))
      val application = applicationBuilder(userAnswers = Some(answers)).overrides(bind[SessionRepository].toInstance(repository)).build()

      running(application) {
        val result = route(application, FakeRequest(POST, url).withFormUrlEncodedBody("value" -> "   ABC   1 2 3 Trading   ")).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe "#"
        verify(repository).set(answers.set(page, "ABC 1 2 3 Trading").success.value)
      }
    }

    "returns validation errors without saving an invalid submission" in {
      val repository = mock[SessionRepository]
      val application =
        applicationBuilder(userAnswers = Some(loadedAnswers)).overrides(bind[SessionRepository].toInstance(repository)).build()

      running(application) {
        val result = route(application, FakeRequest(POST, url).withFormUrlEncodedBody("value" -> "ABC#")).value

        status(result) mustBe BAD_REQUEST
        val document = Jsoup.parse(contentAsString(result))
        document.select(".govuk-error-summary a").attr("href") mustBe "#value"
        document.getElementById("value").`val`() mustBe "ABC#"
        verify(repository, never()).set(any())
      }
    }
  }
}
