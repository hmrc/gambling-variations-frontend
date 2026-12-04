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
import connectors.GamblingConnector
import models.groupmemberdetails.MemberDetailsFixtures.{businessPartnerNumber, memberDetails, noMember}
import models.requests.{DataRequest, OptionalDataRequest}
import models.{OriginalAnswers, UserAnswers}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{ExistingMemberDetailsSection, MemberDetailsBusinessNamePage}
import play.api.http.Status.INTERNAL_SERVER_ERROR
import play.api.libs.json.{JsObject, Json}
import play.api.mvc.Results.*
import play.api.mvc.{AnyContent, Result}
import play.api.test.FakeRequest
import repositories.SessionRepository
import uk.gov.hmrc.http.UpstreamErrorResponse

import java.time.{Clock, Instant, ZoneOffset}
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class GroupMemberDetailsDataRequiredActionSpec extends SpecBase with MockitoSugar {

  import GroupMemberDetailsDataRequiredActionSpec.*

  class Harness(sessionRepository: SessionRepository, gamblingConnector: GamblingConnector)
      extends GroupMemberDetailsDataRequiredActionImpl(sessionRepository, gamblingConnector, clock) {
    def callRefine[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] = load(businessPartnerNumber, request)
    def callNewMember[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] = loadNewMember(request)
  }

  private val section = ExistingMemberDetailsSection(businessPartnerNumber)

  "GroupMemberDetails DataRequiredAction" - {

    "when there is no User Answers in the cache" - {

      "return the request with User Answers holding the member's details as original answers" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]
        when(sessionRepository.set(any())) thenReturn Future(true)
        when(gamblingConnector.getMemberDetails(any(), any())(any())) thenReturn Future(memberDetails)
        val action = new Harness(sessionRepository, gamblingConnector)

        val result: Either[Result, DataRequest[AnyContent]] =
          action.callRefine(OptionalDataRequest(request, mgdRegNum, None)).futureValue

        result.isRight mustBe true
        result.map { req =>
          req.request mustBe request
          req.userAnswers.id mustBe mgdRegNum
          req.userAnswers.original.data mustBe loadedData
          req.userAnswers.original.loaded mustBe Map(section.key -> now)
          req.userAnswers.modified.data mustBe Json.obj()
          req.userAnswers.hasChanges(section) mustBe false
          req.userAnswers.get(MemberDetailsBusinessNamePage(businessPartnerNumber)) mustBe Some("BRUCE HOPKINS LIMITED")
        }
        verify(sessionRepository, times(1)).set(any())
        verify(gamblingConnector, times(1)).getMemberDetails(eqTo(mgdRegNum), eqTo(businessPartnerNumber))(any())
      }

      "mark the member as loaded when the backend returns nothing about the member" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]
        when(sessionRepository.set(any())) thenReturn Future(true)
        when(gamblingConnector.getMemberDetails(any(), any())(any())) thenReturn Future(noMember)
        val action = new Harness(sessionRepository, gamblingConnector)

        val result: Either[Result, DataRequest[AnyContent]] =
          action.callRefine(OptionalDataRequest(request, mgdRegNum, None)).futureValue

        result.isRight mustBe true
        result.map { req =>
          req.userAnswers.original.data mustBe Json.obj()
          req.userAnswers.isLoaded(section) mustBe true
        }
      }

      "redirect to SystemError" - {

        "when the User Answers cannot be saved" in {

          val request = FakeRequest()
          val sessionRepository = mock[SessionRepository]
          val gamblingConnector = mock[GamblingConnector]
          when(sessionRepository.set(any())) thenReturn Future(false)
          when(gamblingConnector.getMemberDetails(any(), any())(any())) thenReturn Future(memberDetails)
          val action = new Harness(sessionRepository, gamblingConnector)

          val result: Either[Result, DataRequest[AnyContent]] =
            action.callRefine(OptionalDataRequest(request, mgdRegNum, None)).futureValue

          result mustBe Left(Redirect(controllers.routes.SystemErrorController.onPageLoad()))
          verify(sessionRepository, times(1)).set(any())
        }

        "when getMemberDetails fails" in {

          val request = FakeRequest()
          val sessionRepository = mock[SessionRepository]
          val gamblingConnector = mock[GamblingConnector]
          when(gamblingConnector.getMemberDetails(any(), any())(any())) thenReturn Future.failed(UpstreamErrorResponse("Fail", INTERNAL_SERVER_ERROR))
          val action = new Harness(sessionRepository, gamblingConnector)

          val result: Either[Result, DataRequest[AnyContent]] =
            action.callRefine(OptionalDataRequest(request, mgdRegNum, None)).futureValue

          result mustBe Left(Redirect(controllers.routes.SystemErrorController.onPageLoad()))
          verify(sessionRepository, never).set(any())
        }
      }
    }

    "when there are User Answers in the cache" - {

      "return them without a call to the backend when the member is already loaded" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]
        val action = new Harness(sessionRepository, gamblingConnector)

        val loadedAnswers = UserAnswers(mgdRegNum, OriginalAnswers(loadedData, Map(section.key -> now)))

        val result: Either[Result, DataRequest[AnyContent]] =
          action.callRefine(OptionalDataRequest(request, mgdRegNum, Some(loadedAnswers))).futureValue

        result mustBe Right(DataRequest(request, mgdRegNum, loadedAnswers))
        verify(sessionRepository, never).set(any())
        verify(gamblingConnector, never).getMemberDetails(any(), any())(any())
      }

      "load the member, keeping the other members and the other answers, when only other members are loaded" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]
        when(sessionRepository.set(any())) thenReturn Future(true)
        when(gamblingConnector.getMemberDetails(any(), any())(any())) thenReturn Future(memberDetails)
        val action = new Harness(sessionRepository, gamblingConnector)

        val otherSection = ExistingMemberDetailsSection("0200053091")
        val otherData = Json.obj(
          "faxNumber"                 -> "01632 960001",
          "groupMemberDetailsSection" -> Json.obj("0200053091" -> Json.obj("businessName" -> "Other Member Ltd"))
        )
        val existingUserAnswers = UserAnswers(mgdRegNum, OriginalAnswers(otherData, Map(otherSection.key -> now)))

        val result: Either[Result, DataRequest[AnyContent]] =
          action.callRefine(OptionalDataRequest(request, mgdRegNum, Some(existingUserAnswers))).futureValue

        result.isRight mustBe true
        result.map { req =>
          req.userAnswers.original.data mustBe otherData.deepMerge(loadedData)
          req.userAnswers.original.loaded mustBe Map(otherSection.key -> now, section.key -> now)
          req.userAnswers.modified.data mustBe Json.obj()
        }
        verify(sessionRepository, times(1)).set(any())
        verify(gamblingConnector, times(1)).getMemberDetails(eqTo(mgdRegNum), eqTo(businessPartnerNumber))(any())
      }

      "keep a change the user made to the member when another member is loaded" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]
        when(sessionRepository.set(any())) thenReturn Future(true)
        when(gamblingConnector.getMemberDetails(any(), any())(any())) thenReturn Future(noMember)

        val changedAnswers = UserAnswers(mgdRegNum, OriginalAnswers(loadedData, Map(section.key -> now)))
          .set(MemberDetailsBusinessNamePage(businessPartnerNumber), "Renamed Ltd")
          .success
          .value

        val otherMember = new GroupMemberDetailsDataRequiredActionImpl(sessionRepository, gamblingConnector, clock)

        val result: Either[Result, DataRequest[AnyContent]] =
          otherMember.load("0200053091", OptionalDataRequest(request, mgdRegNum, Some(changedAnswers))).futureValue

        result.isRight mustBe true
        result.map { req =>
          req.userAnswers.get(MemberDetailsBusinessNamePage(businessPartnerNumber)) mustBe Some("Renamed Ltd")
          req.userAnswers.hasChanges(section) mustBe true
          req.userAnswers.isLoaded(ExistingMemberDetailsSection("0200053091")) mustBe true
        }
      }

      "redirect to SystemError when existing member details cannot be saved" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]

        when(sessionRepository.set(any())) thenReturn Future(false)
        when(gamblingConnector.getMemberDetails(any(), any())(any())) thenReturn Future(memberDetails)

        val action = new Harness(sessionRepository, gamblingConnector)

        val result: Either[Result, DataRequest[AnyContent]] =
          action
            .callRefine(
              OptionalDataRequest(request, mgdRegNum, None)
            )
            .futureValue

        result mustBe Left(
          Redirect(controllers.routes.SystemErrorController.onPageLoad())
        )

        verify(gamblingConnector, times(1))
          .getMemberDetails(eqTo(mgdRegNum), eqTo(businessPartnerNumber))(any())

        verify(sessionRepository, times(1)).set(any())
      }
    }

    "when adding a new group member" - {

      "initialise and save empty UserAnswers when no UserAnswers exist" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]

        when(sessionRepository.set(any())) thenReturn Future(true)

        val action = new Harness(sessionRepository, gamblingConnector)

        val result: Either[Result, DataRequest[AnyContent]] =
          action
            .callNewMember(
              OptionalDataRequest(request, mgdRegNum, None)
            )
            .futureValue

        result.isRight mustBe true

        result.map { req =>
          req.request mustBe request
          req.userAnswers.id mustBe mgdRegNum
          req.userAnswers.original.data mustBe Json.obj()
          req.userAnswers.modified.data mustBe Json.obj()
        }

        verify(sessionRepository, times(1)).set(any())
        verify(gamblingConnector, never).getMemberDetails(any(), any())(any())
      }

      "reuse existing UserAnswers without making a backend call" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]

        val existingAnswers = UserAnswers(mgdRegNum)
          .set(
            MemberDetailsBusinessNamePage(0),
            "New Member Ltd"
          )
          .success
          .value

        val action = new Harness(sessionRepository, gamblingConnector)

        val result: Either[Result, DataRequest[AnyContent]] =
          action
            .callNewMember(
              OptionalDataRequest(request, mgdRegNum, Some(existingAnswers))
            )
            .futureValue

        result mustBe Right(DataRequest(request, mgdRegNum, existingAnswers))

        result.map { req =>
          req.userAnswers.get(MemberDetailsBusinessNamePage(0)) mustBe
            Some("New Member Ltd")
        }

        verify(sessionRepository, never).set(any())
        verify(gamblingConnector, never).getMemberDetails(any(), any())(any())
      }

      "redirect to SystemError when empty UserAnswers cannot be saved" in {

        val request = FakeRequest()
        val sessionRepository = mock[SessionRepository]
        val gamblingConnector = mock[GamblingConnector]

        when(sessionRepository.set(any())) thenReturn Future(false)

        val action = new Harness(sessionRepository, gamblingConnector)

        val result: Either[Result, DataRequest[AnyContent]] =
          action
            .callNewMember(
              OptionalDataRequest(request, mgdRegNum, None)
            )
            .futureValue

        result mustBe Left(
          Redirect(controllers.routes.SystemErrorController.onPageLoad())
        )

        verify(sessionRepository, times(1)).set(any())
        verify(gamblingConnector, never).getMemberDetails(any(), any())(any())
      }
    }

  }
}

object GroupMemberDetailsDataRequiredActionSpec {

  val now: Instant = Instant.parse("2026-11-25T09:00:00Z")
  val clock: Clock = Clock.fixed(now, ZoneOffset.UTC)

  // Every item of the example payload that holds a value, apart from the registration number, which is the id of the
  // answers, the business partner number, which is the key of the member, and the system dates
  val loadedData: JsObject = Json.obj(
    "groupMemberDetailsSection" -> Json.obj(
      "0100053091" -> Json.obj(
        "businessName"           -> "BRUCE HOPKINS LIMITED",
        "tradingName"            -> "Trading name 1",
        "dateOfIncorporation"    -> "2020-02-15",
        "countryOfIncorporation" -> "Spain",
        "utr"                    -> "5202020208",
        "vrn"                    -> "127207785",
        "isUkIncorporated"       -> false,
        "isRepMemSameAsCb"       -> false,
        "dateOfJoining"          -> "2013-02-01",
        "dateOfLeaving"          -> "2023-03-01",
        "isRepMemberOfGroup"     -> true,
        "correspondenceSection" -> Json.obj(
          "correspondenceAddress" -> Json.obj("address1" -> "Address 1", "address2" -> "Address 2", "address3" -> "Address 3"),
          "iomOrCiFlag"           -> false
        ),
        "businessTradeClass" -> 1,
        "mgdTradeDetailsSection" -> Json.obj(
          "previousRegNumbersSection"   -> Json.obj("previousRegistrationNumbers" -> Json.arr("XAM00000000327", "XNM00000000457", "XHM00000000177")),
          "associatedRegNumbersSection" -> Json.obj("associatedRegistrationNumbers" -> Json.arr("XYM00000000287"))
        ),
        "haveGamblingLicenceNo" -> true,
        "gamblingLicenceNo"     -> "123-456789-A-123456-789",
        "heldByLandlord"        -> true,
        "localAuthority"        -> true,
        "familyEntertainment"   -> false,
        "clubGaming"            -> false,
        "clubLicence"           -> true,
        "prizeGaming"           -> false,
        "onPremises"            -> true,
        "clubPremises"          -> false,
        "regCert"               -> false,
        "bookmaking"            -> false,
        "bingo"                 -> false,
        "amusement"             -> false,
        "serveAlcohol"          -> false,
        "premisesNotCovered"    -> false,
        "premisesDetails" -> Json.obj(
          "premises" -> Json.arr(
            Json.obj(
              "mgdRegNumber" -> "XCM00000001236",
              "address1"     -> "1.Dalford court",
              "address2"     -> "TeLford",
              "address3"     -> "Shropshire",
              "postcode"     -> "TF3 2BP"
            ),
            Json.obj(
              "mgdRegNumber" -> "XCM00000001236",
              "address1"     -> "2.Dalford court",
              "address2"     -> "TeLford",
              "address3"     -> "Shropshire",
              "postcode"     -> "TF3 2BP"
            )
          )
        )
      )
    )
  )
}
