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
import org.mockito.Mockito.{verify, verifyNoInteractions, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.*
import play.api.inject.bind
import play.api.libs.json.{JsNull, JsObject, Json}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository

import java.time.Instant
import scala.concurrent.Future

class TradingNameForGroupMemberControllerSpec extends SpecBase with MockitoSugar {

  private val controller = routes.TradingNameForGroupMemberController
  private val basePath = "/manage-gambling-tax/change-registration-details/group-member-details"
  private val otherBusinessPartnerNumber = "0200053091"
  private val section = GroupMemberDetailsSection(businessPartnerNumber)
  private val otherSection = GroupMemberDetailsSection(otherBusinessPartnerNumber)
  private val tradingNamePage = MemberDetailsTradingNamePage(businessPartnerNumber)
  private val otherTradingNamePage = MemberDetailsTradingNamePage(otherBusinessPartnerNumber)
  private val tradingName = "Existing trading name"
  private val otherTradingName = "Other member’s trading name"
  private val loadedAnswers = emptyUserAnswers
    .withSectionLoaded(section, Instant.EPOCH)
    .withSectionLoaded(otherSection, Instant.EPOCH)
    .setOriginal(tradingNamePage, tradingName)
    .success
    .value
    .setOriginal(otherTradingNamePage, otherTradingName)
    .success
    .value

  "TradingNameForGroupMemberController" - {

    Seq(
      (false,
       "trading-name-yes-no",
       TradingNameForGroupMemberPage(businessPartnerNumber),
       false,
       "Select yes if you want to add a trading name for the group member"
      ),
      (true,
       "remove-trading-name",
       RemoveTradingNameForGroupMemberPage(businessPartnerNumber),
       true,
       "Select yes if you want to remove this group member’s trading name"
      )
    ).foreach { case (remove, path, page, removalAnswer, requiredMessage) =>
      s"at $path" - {
        def getCall = controller.onPageLoad(businessPartnerNumber, CheckMode, remove)
        def postCall = controller.onSubmit(businessPartnerNumber, CheckMode, remove)

        "must load the selected member and render the question with no selection on a fresh session" in {
          val connector = mock[GamblingConnector]
          when(connector.getMemberDetails(eqTo(userAnswersId), eqTo(businessPartnerNumber))(any())).thenReturn(Future.successful(memberDetails))
          val application = applicationBuilder().overrides(bind[GamblingConnector].toInstance(connector)).build()

          running(application) {
            val result = route(application, FakeRequest(getCall)).value

            status(result) mustEqual OK
            getCall.url mustEqual s"$basePath/change-$path/$businessPartnerNumber"
            postCall.url mustEqual getCall.url

            val document = Jsoup.parse(contentAsString(result))
            document.select("form[method=POST]").attr("action") mustEqual postCall.url
            document.select(".govuk-radios__input[checked]") mustBe empty
          }
        }

        "must preselect the saved answer only for the member who answered the question" in {
          val userAnswers = loadedAnswers.set(page, false).success.value
          val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val result = route(application, FakeRequest(getCall)).value

            status(result) mustEqual OK
            val document = Jsoup.parse(contentAsString(result))
            document.select(".govuk-radios__input[checked]").attr("value") mustEqual "false"

            val otherResult = route(application, FakeRequest(controller.onPageLoad(otherBusinessPartnerNumber, CheckMode, remove))).value
            status(otherResult) mustEqual OK
            Jsoup.parse(contentAsString(otherResult)).select(".govuk-radios__input[checked]") mustBe empty
          }
        }

        Seq(true, false).foreach { answer =>
          s"must save $answer for the selected existing member and redirect" in {
            val repository = mock[SessionRepository]
            val savedAnswers = ArgumentCaptor.forClass(classOf[UserAnswers])
            when(repository.set(any())).thenReturn(Future.successful(true))

            val application = applicationBuilder(userAnswers = Some(loadedAnswers))
              .overrides(bind[SessionRepository].toInstance(repository))
              .build()

            running(application) {
              val request = FakeRequest(postCall).withFormUrlEncodedBody("value" -> answer.toString)
              val result = route(application, request).value

              status(result) mustEqual SEE_OTHER
              val nextPage =
                if (!remove && answer) routes.GroupMemberTradingNameController.onPageLoad(businessPartnerNumber, CheckMode)
                else controllers.routes.ChangeRegistrationDetailsController.onPageLoad()
              redirectLocation(result).value mustEqual nextPage.url
              verify(repository).set(savedAnswers.capture())

              val saved = Json.toJsObject(savedAnswers.getValue)
              page.path.asSingleJson((saved \ "flags").as[JsObject]).validate[Boolean].get mustBe answer

              val reloaded = saved.as[UserAnswers]
              reloaded.get(page) mustBe Some(answer)
              reloaded.original mustEqual loadedAnswers.original
              reloaded.get(otherTradingNamePage) mustBe Some(otherTradingName)
              reloaded.hasChanges(otherSection) mustBe false

              if (answer == removalAnswer) {
                reloaded.get(tradingNamePage) mustBe None
                reloaded.changes(section) mustEqual Json.obj(
                  "groupMemberDetailsSection" -> Json.obj(businessPartnerNumber -> Json.obj("tradingName" -> JsNull))
                )
              } else {
                reloaded.get(tradingNamePage) mustBe Some(tradingName)
                reloaded.hasChanges(section) mustBe false
              }
            }
          }
        }

        "must save a new member by index without changing VAT answers or calling the backend" in {
          val index = 1
          val otherIndex = 0
          val newMemberPage = if (remove) RemoveTradingNameForGroupMemberPage(index) else TradingNameForGroupMemberPage(index)
          val otherMemberPage = if (remove) RemoveTradingNameForGroupMemberPage(otherIndex) else TradingNameForGroupMemberPage(otherIndex)
          val newTradingNamePage = MemberDetailsTradingNamePage(index)
          val otherNewTradingNamePage = MemberDetailsTradingNamePage(otherIndex)
          val userAnswers = emptyUserAnswers
            .set(GroupMemberVatScreenerPage(otherIndex), true)
            .flatMap(_.set(otherNewTradingNamePage, otherTradingName))
            .flatMap(_.set(newTradingNamePage, tradingName))
            .success
            .value
          val connector = mock[GamblingConnector]
          val repository = mock[SessionRepository]
          val savedAnswers = ArgumentCaptor.forClass(classOf[UserAnswers])
          when(repository.set(any())).thenReturn(Future.successful(true))
          val application = applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(bind[GamblingConnector].toInstance(connector), bind[SessionRepository].toInstance(repository))
            .build()

          running(application) {
            val newMemberGet = controller.onPageLoad(index.toString, NormalMode, remove)
            val newMemberPost = controller.onSubmit(index.toString, NormalMode, remove)
            val pageResult = route(application, FakeRequest(newMemberGet)).value

            status(pageResult) mustEqual OK
            newMemberGet.url mustEqual s"$basePath/$path/$index"
            newMemberPost.url mustEqual newMemberGet.url
            Jsoup.parse(contentAsString(pageResult)).select("form[method=POST]").attr("action") mustEqual newMemberPost.url

            val request = FakeRequest(newMemberPost).withFormUrlEncodedBody("value" -> removalAnswer.toString)
            val result = route(application, request).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.routes.ChangeRegistrationDetailsController.onPageLoad().url
            verifyNoInteractions(connector)
            verify(repository).set(savedAnswers.capture())

            val reloaded = Json.toJson(savedAnswers.getValue).as[UserAnswers]
            reloaded.get(newMemberPage) mustBe Some(removalAnswer)
            reloaded.get(otherMemberPage) mustBe None
            reloaded.get(newTradingNamePage) mustBe None
            reloaded.get(otherNewTradingNamePage) mustBe Some(otherTradingName)
            reloaded.get(GroupMemberVatScreenerPage(otherIndex)) mustBe Some(true)
            reloaded.flags.data mustBe Json.obj(
              "newGroupMemberDetailsSection" -> Json.arr(Json.obj("vrnScreener" -> true), Json.obj(newMemberPage.toString -> removalAnswer))
            )
          }
        }

        Seq(NormalMode -> "0", CheckMode -> businessPartnerNumber).foreach { case (mode, index) =>
          s"must redirect to System Error when saving the answer returns false in $mode" in {
            val repository = mock[SessionRepository]
            when(repository.set(any())).thenReturn(Future.successful(false))
            val application = applicationBuilder(userAnswers = Some(loadedAnswers))
              .overrides(bind[SessionRepository].toInstance(repository))
              .build()

            running(application) {
              val request = FakeRequest(controller.onSubmit(index, mode, remove)).withFormUrlEncodedBody("value" -> "true")
              val result = route(application, request).value

              status(result) mustEqual SEE_OTHER
              redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
              verify(repository).set(any())
            }
          }
        }

        "must render the required error for an empty submission" in {
          val repository = mock[SessionRepository]
          val application = applicationBuilder(userAnswers = Some(loadedAnswers))
            .overrides(bind[SessionRepository].toInstance(repository))
            .build()

          running(application) {
            val result = route(application, FakeRequest(postCall).withFormUrlEncodedBody()).value

            status(result) mustEqual BAD_REQUEST
            val document = Jsoup.parse(contentAsString(result))
            document.select(".govuk-error-summary__list a").text() mustEqual requiredMessage
            document.select(".govuk-error-message").text() must include(requiredMessage)
            document.select("form[method=POST]").attr("action") mustEqual postCall.url
            verifyNoInteractions(repository)
          }
        }
      }
    }
  }
}
