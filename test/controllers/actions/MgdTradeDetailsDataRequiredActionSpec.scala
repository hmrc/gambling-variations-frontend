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

package controllers.actions

import base.SpecBase
import base.UserAnswersExtension.withTradingDetailsSectionLoaded
import connectors.GamblingConnector
import models.requests.{DataRequest, OptionalDataRequest}
import models.{BusinessTradeClass, MgdTradeDetails, UserAnswers}
import org.mockito.ArgumentMatchers.*
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import pages.businessname.BusinessNamePage
import pages.tradingdetails.associatedregnumbers.AssociatedRegistrationNumbersPage
import pages.tradingdetails.previousregnumbers.PreviousRegistrationNumbersListPage
import pages.tradingdetails.{BusinessTradeClassPage, IsSeasonalBusinessPage, MgdTradeDetailsSectionPage, OtherTradeClassPage}
import play.api.http.Status.INTERNAL_SERVER_ERROR
import play.api.mvc.Result
import play.api.mvc.Results.*
import play.api.test.FakeRequest
import repositories.SessionRepository
import uk.gov.hmrc.http.UpstreamErrorResponse

import java.time.{Clock, LocalDate, ZoneOffset}
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class MgdTradeDetailsDataRequiredActionSpec extends SpecBase with MockitoSugar {

  import MgdTradeDetailsDataRequiredActionSpec.*

  private val today: LocalDate =
    LocalDate.of(2026, 9, 5)

  private val clock: Clock =
    Clock.fixed(
      today
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant,
      ZoneOffset.UTC
    )

  class Harness(sessionRepository: SessionRepository, gamblingConnector: GamblingConnector, clock: Clock)
      extends MgdTradeDetailsDataRequiredActionImpl(sessionRepository, gamblingConnector, clock) {
    def callRefine[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] =
      refine(request)
  }

  "MgdTradeDetails DataRequiredAction" - {

    "when there is no User Answers in the cache" - {

      "return the request with a populated User Answers with data from the certificate" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]

        when(sessionRepository.set(any())) thenReturn Future(true)
        when(gamblingConnector.getMgdTradeDetails(any())(any())) thenReturn Future(mgdTradeDetails)

        val action = new Harness(sessionRepository, gamblingConnector, clock)

        val userAnswers = UserAnswers(mgdRegNum)
          .set(MgdTradeDetailsSectionPage, "XRM00000000574")
          .success
          .value
          .set(PreviousRegistrationNumbersListPage, Seq("XWM00000001774", "XDM00000001309"))
          .success
          .value
          .set(AssociatedRegistrationNumbersPage, Seq("XXM00000000723", "XQM00000001196"))
          .success
          .value
          .set(IsSeasonalBusinessPage, true)
          .success
          .value
          .set(BusinessTradeClassPage, BusinessTradeClass.Casino)
          .success
          .value
          .set(OtherTradeClassPage, "Description")
          .success
          .value
          .withTradingDetailsSectionLoaded

        val result =
          action.callRefine(OptionalDataRequest(request, mgdRegNum, None)).futureValue

        val expected = DataRequest(request, mgdRegNum, userAnswers)

        result.map { req =>
          req.request mustBe expected.request
          req.userAnswers.data mustBe expected.userAnswers.data
          req.userAnswers.id mustBe expected.userAnswers.id
        }

        verify(sessionRepository, times(1)).set(any())
        verify(gamblingConnector, times(1)).getMgdTradeDetails(any())(any())
      }

      "redirect to SystemError when User Answers cannot be saved" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]

        when(sessionRepository.set(any())) thenReturn Future(false)
        when(gamblingConnector.getMgdTradeDetails(any())(any())) thenReturn Future(mgdTradeDetails)

        val action = new Harness(sessionRepository, gamblingConnector, clock)

        val result =
          action.callRefine(OptionalDataRequest(request, mgdRegNum, None)).futureValue

        result mustBe Left(Redirect(controllers.routes.SystemErrorController.onPageLoad()))

        verify(sessionRepository, times(1)).set(any())
        verify(gamblingConnector, times(1)).getMgdTradeDetails(any())(any())
      }

      "redirect to SystemError when getMgdTradeDetails throws an exception" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]

        when(sessionRepository.set(any())) thenReturn Future(false)
        when(gamblingConnector.getMgdTradeDetails(any())(any())) thenReturn Future.failed(
          UpstreamErrorResponse("Fail", INTERNAL_SERVER_ERROR)
        )

        val action = new Harness(sessionRepository, gamblingConnector, clock)

        val result =
          action.callRefine(OptionalDataRequest(request, mgdRegNum, None)).futureValue

        result mustBe Left(Redirect(controllers.routes.SystemErrorController.onPageLoad()))
      }
    }

    "when there are User Answers in the cache" - {

      "return the request with populated User Answers" - {

        "without call to backend" in {

          val request = FakeRequest()
          val sessionRepository = mock[SessionRepository]
          val gamblingConnector = mock[GamblingConnector]

          val action = new Harness(sessionRepository, gamblingConnector, clock)

          val userAnswers = UserAnswers(mgdRegNum)
            .set(MgdTradeDetailsSectionPage, "XRM00000000574")
            .success
            .value
            .withTradingDetailsSectionLoaded

          val result =
            action
              .callRefine(
                OptionalDataRequest(request, mgdRegNum, Some(userAnswers))
              )
              .futureValue

          val expected = DataRequest(request, mgdRegNum, userAnswers)

          result.map { req =>
            req.request mustBe expected.request
            req.userAnswers.data mustBe expected.userAnswers.data
            req.userAnswers.id mustBe expected.userAnswers.id
          }

          verify(sessionRepository, never).set(any())
          verify(gamblingConnector, never).getMgdTradeDetails(any())(any())
        }

        "with call to backend" in {

          val request = FakeRequest()
          val sessionRepository = mock[SessionRepository]
          val gamblingConnector = mock[GamblingConnector]

          when(sessionRepository.set(any())) thenReturn Future(true)
          when(gamblingConnector.getMgdTradeDetails(any())(any())) thenReturn Future(mgdTradeDetails)

          val action = new Harness(sessionRepository, gamblingConnector, clock)

          val updatedUserAnswers = UserAnswers(mgdRegNum)
            .set(BusinessNamePage, "ABC12345678901")
            .success
            .value
            .set(MgdTradeDetailsSectionPage, "XRM00000000574")
            .success
            .value
            .set(PreviousRegistrationNumbersListPage, Seq("XWM00000001774", "XDM00000001309"))
            .success
            .value
            .set(AssociatedRegistrationNumbersPage, Seq("XXM00000000723", "XQM00000001196"))
            .success
            .value
            .set(IsSeasonalBusinessPage, true)
            .success
            .value
            .set(BusinessTradeClassPage, BusinessTradeClass.Casino)
            .success
            .value
            .set(OtherTradeClassPage, "Description")
            .success
            .value
            .withTradingDetailsSectionLoaded

          val existingUserAnswers = UserAnswers(
            mgdRegNum
          )
            .set(BusinessNamePage, "ABC12345678901")
            .success
            .value

          val result =
            action
              .callRefine(
                OptionalDataRequest(request, mgdRegNum, Some(existingUserAnswers))
              )
              .futureValue

          val expected =
            DataRequest(request, mgdRegNum, updatedUserAnswers)

          result.map { req =>
            req.request mustBe expected.request
            req.userAnswers.data mustBe expected.userAnswers.data
            req.userAnswers.id mustBe expected.userAnswers.id
          }

          verify(sessionRepository, times(1)).set(any())
          verify(gamblingConnector, times(1)).getMgdTradeDetails(any())(any())
        }
      }
    }
  }
}

object MgdTradeDetailsDataRequiredActionSpec {

  val mgdTradeDetails: MgdTradeDetails = MgdTradeDetails(
    mgdRegNumber                     = "XRM00000000574",
    isBusinessSeasonal               = Some(true),
    businessTradeClass               = Some(BusinessTradeClass.Casino),
    businessActivityDesc             = Some("Description"),
    previousMgdRegistrationNumbers   = Some(Seq("XWM00000001774", "XDM00000001309", "")),
    associatedMgdRegistrationNumbers = Some(Seq("XXM00000000723", "XQM00000001196", "")),
    systemDate                       = Some(LocalDate.of(2026, 5, 31))
  )
}
