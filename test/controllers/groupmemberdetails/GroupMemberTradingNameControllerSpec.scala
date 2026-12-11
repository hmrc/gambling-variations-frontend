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
import models.{CheckMode, NormalMode, UserAnswers}
import models.groupmemberdetails.MemberDetailsFixtures.{businessPartnerNumber, memberDetails}
import org.jsoup.Jsoup
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, verify, verifyNoInteractions, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{GroupMemberDetailsSection, MemberDetailsBusinessNamePage, MemberDetailsTradingNamePage, TradingNameForGroupMemberPage}
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository

import java.time.Instant
import scala.concurrent.Future

class GroupMemberTradingNameControllerSpec extends SpecBase with MockitoSugar {

  private val page = MemberDetailsTradingNamePage(businessPartnerNumber)
  private val url = s"/manage-gambling-tax/change-registration-details/group-member-details/change-trading-name/$businessPartnerNumber"
  private val otherMemberPage = MemberDetailsTradingNamePage("0100053092")
  private val loadedAnswers = UserAnswers(userAnswersId).withSectionLoaded(GroupMemberDetailsSection(businessPartnerNumber), Instant.now())

  "GroupMemberTradingNameController" - {

    "loads the selected member's trading name from I1.37 when the member is not cached" in {
      val connector = mock[GamblingConnector]
      when(connector.getMemberDetails(eqTo(userAnswersId), eqTo(businessPartnerNumber))(any())).thenReturn(Future.successful(memberDetails))
      val application = applicationBuilder().overrides(bind[GamblingConnector].toInstance(connector)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, url)).value

        status(result) mustBe OK
        Jsoup.parse(contentAsString(result)).getElementById("groupMemberTradingName").`val`() mustBe "Trading name 1"
        verify(connector).getMemberDetails(eqTo(userAnswersId), eqTo(businessPartnerNumber))(any())
      }
    }

    "prefills the edited cached name in CheckMode" in {
      val answers = loadedAnswers.setOriginal(page, "Original name").success.value.set(page, "Edited name").success.value
      val connector = mock[GamblingConnector]
      val application =
        applicationBuilder(userAnswers = Some(answers)).overrides(bind[GamblingConnector].toInstance(connector)).build()

      running(application) {
        val changeCall = routes.GroupMemberTradingNameController.onPageLoad(businessPartnerNumber, CheckMode)
        val result = route(application, FakeRequest(changeCall)).value

        changeCall.url mustBe url
        status(result) mustBe OK
        Jsoup.parse(contentAsString(result)).getElementById("groupMemberTradingName").`val`() mustBe "Edited name"
        verify(connector, never()).getMemberDetails(any(), any())(any())
      }
    }

    "shows an empty field when the selected member has no trading name" in {
      val answers = loadedAnswers.setOriginal(otherMemberPage, "Other member").success.value
      val application = applicationBuilder(userAnswers = Some(answers)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, url)).value

        status(result) mustBe OK
        Jsoup.parse(contentAsString(result)).getElementById("groupMemberTradingName").`val`() mustBe empty
      }
    }

    "saves the normalised trading name for the selected member and returns to change registration details" in {
      val answers = loadedAnswers.setOriginal(otherMemberPage, "Other member").success.value
      val repository = mock[SessionRepository]
      when(repository.set(any())).thenReturn(Future.successful(true))
      val application = applicationBuilder(userAnswers = Some(answers)).overrides(bind[SessionRepository].toInstance(repository)).build()

      running(application) {
        val result = route(application, FakeRequest(POST, url).withFormUrlEncodedBody("groupMemberTradingName" -> "   ABC   1 2 3 Trading   ")).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe controllers.routes.ChangeRegistrationDetailsController.onPageLoad().url
        verify(repository).set(answers.set(page, "ABC 1 2 3 Trading").success.value)
      }
    }

    "stores a new member's trading name by index and returns to change registration details" in {
      val index = 1
      val newMemberPage = MemberDetailsTradingNamePage(index)
      val answers = emptyUserAnswers
        .set(MemberDetailsTradingNamePage(0), "First trading name")
        .flatMap(_.set(MemberDetailsBusinessNamePage(index), "Second business"))
        .flatMap(_.set(TradingNameForGroupMemberPage(index), true))
        .success
        .value
      val connector = mock[GamblingConnector]
      val repository = mock[SessionRepository]
      val saved = ArgumentCaptor.forClass(classOf[UserAnswers])
      when(repository.set(any())).thenReturn(Future.successful(true))
      val application = applicationBuilder(userAnswers = Some(answers))
        .overrides(bind[GamblingConnector].toInstance(connector), bind[SessionRepository].toInstance(repository))
        .build()

      running(application) {
        val call = routes.GroupMemberTradingNameController.onSubmit(index.toString, NormalMode)
        call.url must endWith(s"/group-member-details/trading-name/$index")
        val result = route(application, FakeRequest(call).withFormUrlEncodedBody("groupMemberTradingName" -> "Second trading name")).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe controllers.routes.ChangeRegistrationDetailsController.onPageLoad().url
        verifyNoInteractions(connector)
        verify(repository).set(saved.capture())
        val reloaded = Json.toJson(saved.getValue).as[UserAnswers]
        reloaded.get(newMemberPage) mustBe Some("Second trading name")
        reloaded.get(MemberDetailsTradingNamePage(0)) mustBe Some("First trading name")
        reloaded.flags.data mustBe answers.flags.data
        reloaded.modified.data mustBe Json.obj(
          "newGroupMemberDetailsSection" -> Json.arr(
            Json.obj("tradingName"  -> "First trading name"),
            Json.obj("businessName" -> "Second business", "tradingName" -> "Second trading name")
          )
        )
      }
    }

    "returns validation errors without saving an invalid submission" in {
      val repository = mock[SessionRepository]
      val application =
        applicationBuilder(userAnswers = Some(loadedAnswers)).overrides(bind[SessionRepository].toInstance(repository)).build()

      running(application) {
        val result = route(application, FakeRequest(POST, url).withFormUrlEncodedBody("groupMemberTradingName" -> "ABC#")).value

        status(result) mustBe BAD_REQUEST
        val document = Jsoup.parse(contentAsString(result))
        document.select(".govuk-error-summary a").attr("href") mustBe "#groupMemberTradingName"
        document.getElementById("groupMemberTradingName").`val`() mustBe "ABC#"
        verify(repository, never()).set(any())
      }
    }
  }
}
