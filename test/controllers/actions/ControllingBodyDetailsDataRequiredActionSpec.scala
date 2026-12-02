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

import base.{LoadedSectionDetails, SpecBase}
import connectors.GamblingConnector
import models.controllingbody.{BusinessControllingBodyDetails, ControllingBody, RepresentativeMemberIsControllingBody, SoleProprietorControllingBodyDetails}
import models.requests.{DataRequest, OptionalDataRequest}
import models.{Address, ContactDetails, ContactNumber, SoleProprietorName, UserAnswers}
import org.mockito.ArgumentMatchers.*
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import pages.controllingbody.ControllingBodySection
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

class ControllingBodyDetailsDataRequiredActionSpec extends SpecBase with MockitoSugar {

  import ControllingBodyDetailsDataRequiredActionSpec.*

  class Harness(sessionRepository: SessionRepository, gamblingConnector: GamblingConnector)
      extends ControllingBodyDetailsDataRequiredActionImpl(sessionRepository, gamblingConnector, clock) {
    def callRefine[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] = refine(request)
  }

  // Loads the given controlling body into answers that hold nothing yet, and returns the answers that were saved
  private def load(controllingBody: ControllingBody): UserAnswers = {
    val request = FakeRequest()
    val sessionRepository = mock[SessionRepository]
    val gamblingConnector = mock[GamblingConnector]

    when(sessionRepository.set(any())) thenReturn Future(true)
    when(gamblingConnector.getControllingBodyDetails(any())(any())) thenReturn Future(controllingBody)

    val result = new Harness(sessionRepository, gamblingConnector).callRefine(OptionalDataRequest(request, mgdRegNum, None)).futureValue

    val req = result.toOption.value
    req.request mustBe request
    req.userAnswers.id mustBe mgdRegNum
    verify(sessionRepository, times(1)).set(req.userAnswers)
    verify(gamblingConnector, times(1)).getControllingBodyDetails(any())(any())
    req.userAnswers
  }

  "ControllingBodyDetails DataRequiredAction" - {

    "when there is no User Answers in the cache" - {

      "return the request with User Answers holding a business controlling body as original answers" in {
        val userAnswers = load(controllingBodyDetails)

        userAnswers.original.data mustBe Json.obj(
          "controllingBodyDetails" -> (Json.obj(
            "isRepMemSameAsCb"       -> false,
            "typeOfControllingBody"  -> 2,
            "businessPartnerNumber"  -> "0100053091",
            "dateOfJoining"          -> "2013-02-01",
            "dateOfLeaving"          -> "2023-03-01",
            "businessName"           -> "BRUCE HOPKINS LIMITED",
            "tradingName"            -> "Trading name 1",
            "utr"                    -> "5202020208",
            "vrn"                    -> "127207785",
            "isUkIncorporated"       -> false,
            "dateOfIncorporation"    -> "2020-02-15",
            "crn"                    -> "12345678",
            "countryOfIncorporation" -> "Spain",
            "foreignCorporateRef"    -> "foreignCorporateRef"
          ) ++ correspondenceSection)
        )
        userAnswers.original.loaded mustBe Map(ControllingBodySection.key -> now)
        userAnswers.modified.data mustBe Json.obj()
      }

      "return the request with User Answers holding a sole proprietor controlling body as original answers" in {
        val userAnswers = load(soleProprietorDetails)

        userAnswers.original.data mustBe Json.obj(
          "controllingBodyDetails" -> (Json.obj(
            "isRepMemSameAsCb"      -> false,
            "typeOfControllingBody" -> 1,
            "businessPartnerNumber" -> "0100053091",
            "dateOfJoining"         -> "2013-02-01",
            "dateOfLeaving"         -> "2023-03-01",
            "businessName"          -> "BRUCE HOPKINS LIMITED",
            "tradingName"           -> "Trading name 1",
            "utr"                   -> "5202020208",
            "vrn"                   -> "127207785",
            "soleProprietor" -> Json.obj(
              "title"      -> "Mx",
              "firstName"  -> "solePropFirstName",
              "middleName" -> "solePropMiddleName",
              "lastName"   -> "solePropLastName"
            ),
            "dateOfBirth" -> "1998-06-24",
            "nino"        -> "AB123456C"
          ) ++ correspondenceSection)
        )
        userAnswers.original.loaded mustBe Map(ControllingBodySection.key -> now)
      }

      "return the request with User Answers holding only the flag when the representative member is the controlling body" in {
        val userAnswers = load(RepresentativeMemberIsControllingBody)

        userAnswers.original.data mustBe Json.obj("controllingBodyDetails" -> Json.obj("isRepMemSameAsCb" -> true))
        userAnswers.original.loaded mustBe Map(ControllingBodySection.key -> now)
        userAnswers.modified.data mustBe Json.obj()
      }

      "redirect to SystemError" - {

        "when User Answers cannot be saved" in {

          val request = FakeRequest()
          val sessionRepository = mock[SessionRepository]
          val gamblingConnector = mock[GamblingConnector]

          when(sessionRepository.set(any())) thenReturn Future(false)
          when(gamblingConnector.getControllingBodyDetails(any())(any())) thenReturn Future(controllingBodyDetails)

          val action = new Harness(sessionRepository, gamblingConnector)

          val result: Either[Result, DataRequest[AnyContent]] =
            action.callRefine(OptionalDataRequest(request, mgdRegNum, None)).futureValue

          result mustBe Left(Redirect(controllers.routes.SystemErrorController.onPageLoad()))

          verify(sessionRepository, times(1)).set(any())
          verify(gamblingConnector, times(1)).getControllingBodyDetails(any())(any())
        }

        "when getControllingBodyDetails throws an exception" in {

          val request = FakeRequest()
          val sessionRepository = mock[SessionRepository]
          val gamblingConnector = mock[GamblingConnector]

          when(gamblingConnector.getControllingBodyDetails(any())(any())) thenReturn Future.failed(
            UpstreamErrorResponse("Fail", INTERNAL_SERVER_ERROR)
          )

          val action = new Harness(sessionRepository, gamblingConnector)

          val result: Either[Result, DataRequest[AnyContent]] =
            action.callRefine(OptionalDataRequest(request, mgdRegNum, None)).futureValue

          result mustBe Left(Redirect(controllers.routes.SystemErrorController.onPageLoad()))

          verify(sessionRepository, never()).set(any())
          verify(gamblingConnector, times(1)).getControllingBodyDetails(any())(any())
        }
      }
    }

    "when there are User Answers in the cache" - {

      "return the request with a populated User Answers" - {

        "without call to backend" in {

          val request = FakeRequest()
          val sessionRepository = mock[SessionRepository]
          val gamblingConnector = mock[GamblingConnector]

          val data = Json.obj(
            "controllingBodyDetails" -> Json.obj(
              "businessName" -> "BRUCE HOPKINS LIMITED"
            )
          )

          val userAnswers = LoadedSectionDetails(mgdRegNum, data, ControllingBodySection)

          val action = new Harness(sessionRepository, gamblingConnector)

          val result: Either[Result, DataRequest[AnyContent]] =
            action.callRefine(OptionalDataRequest(request, mgdRegNum, Some(userAnswers))).futureValue

          val expected = DataRequest(request, mgdRegNum, userAnswers)

          result.map { req =>
            req.request mustBe expected.request
            req.userAnswers.data mustBe expected.userAnswers.data
            req.userAnswers.id mustBe expected.userAnswers.id
          }

          verify(sessionRepository, never()).set(any())
          verify(gamblingConnector, never()).getControllingBodyDetails(any())(any())
        }

        "with call to backend" in {

          val request = FakeRequest()
          val sessionRepository = mock[SessionRepository]
          val gamblingConnector = mock[GamblingConnector]

          when(sessionRepository.set(any())) thenReturn Future(true)
          when(gamblingConnector.getControllingBodyDetails(any())(any())) thenReturn Future(controllingBodyDetails)

          val existingUserAnswers =
            UserAnswers(mgdRegNum,
                        Json.obj(
                          "businessNameSection" -> Json.obj(
                            "mgdRegNum" -> "ABC12345678901"
                          )
                        )
                       )

          val action = new Harness(sessionRepository, gamblingConnector)

          val result: Either[Result, DataRequest[AnyContent]] =
            action.callRefine(OptionalDataRequest(request, mgdRegNum, Some(existingUserAnswers))).futureValue

          result match {
            case Right(req) =>
              req.request mustBe request
              req.userAnswers.id mustBe mgdRegNum

              req.userAnswers.isLoaded(ControllingBodySection) mustBe true

            case Left(result) =>
              fail(s"Expected Right but got Left($result)")
          }

          verify(sessionRepository, times(1)).set(any())
          verify(gamblingConnector, times(1)).getControllingBodyDetails(any())(any())
        }
      }
    }
  }
}

object ControllingBodyDetailsDataRequiredActionSpec {

  val now: Instant = Instant.parse("2026-12-01T09:00:00Z")
  val clock: Clock = Clock.fixed(now, ZoneOffset.UTC)

  val contactDetails: ContactDetails =
    ContactDetails(
      mgdRegNumber = "XGM00000001761",
      nameLine1    = None,
      nameLine2    = None,
      correspondenceAddress = Some(
        Address(
          address1 = "Address 1",
          address2 = Some("Address 2"),
          address3 = Some("Address 3"),
          address4 = Some("Address 4"),
          postcode = Some("postcode"),
          country  = Some("Spain")
        )
      ),
      additionalInformation = Some("adi"),
      iomOrCiFlag           = Some(false),
      contactNumber = Some(
        ContactNumber(
          phoneNumber       = Some("phoneNumber"),
          mobilePhoneNumber = Some("mobilePhoneNumber")
        )
      ),
      faxNumber = Some("faxNumber"),
      emailAddr = Some("emailAddr")
    )

  // The contact details as the loader writes them, one page for each item
  val correspondenceSection: JsObject = Json.obj(
    "correspondenceSection" -> Json.obj(
      "correspondenceAddress" -> Json.obj(
        "address1" -> "Address 1",
        "address2" -> "Address 2",
        "address3" -> "Address 3",
        "address4" -> "Address 4",
        "postcode" -> "postcode",
        "country"  -> "Spain"
      ),
      "additionalInformation" -> "adi",
      "iomOrCiFlag"           -> false,
      "contactNumber" -> Json.obj(
        "phoneNumber"       -> "phoneNumber",
        "mobilePhoneNumber" -> "mobilePhoneNumber"
      ),
      "faxNumber" -> "faxNumber",
      "emailAddr" -> "emailAddr"
    )
  )

  val controllingBodyDetails: BusinessControllingBodyDetails =
    BusinessControllingBodyDetails(
      businessType           = models.BusinessType.Corporatebody,
      businessPartnerNumber  = Some("0100053091"),
      dateOfJoining          = Some(java.time.LocalDate.parse("2013-02-01")),
      dateOfLeaving          = Some(java.time.LocalDate.parse("2023-03-01")),
      businessName           = Some("BRUCE HOPKINS LIMITED"),
      tradingName            = Some("Trading name 1"),
      isUkIncorporated       = Some(false),
      dateOfIncorporation    = Some(java.time.LocalDate.parse("2020-02-15")),
      crn                    = Some("12345678"),
      countryOfIncorporation = Some("Spain"),
      foreignCorporateRef    = Some("foreignCorporateRef"),
      utr                    = Some("5202020208"),
      vrn                    = Some("127207785"),
      contactDetails         = contactDetails
    )

  val soleProprietorName: SoleProprietorName =
    SoleProprietorName(
      title      = "Mx",
      firstName  = "solePropFirstName",
      middleName = Some("solePropMiddleName"),
      lastName   = "solePropLastName"
    )

  val soleProprietorDetails: SoleProprietorControllingBodyDetails =
    SoleProprietorControllingBodyDetails(
      businessPartnerNumber = Some("0100053091"),
      dateOfJoining         = Some(java.time.LocalDate.parse("2013-02-01")),
      dateOfLeaving         = Some(java.time.LocalDate.parse("2023-03-01")),
      soleProprietorName    = Some(soleProprietorName),
      businessName          = Some("BRUCE HOPKINS LIMITED"),
      tradingName           = Some("Trading name 1"),
      dateOfBirth           = Some(java.time.LocalDate.parse("1998-06-24")),
      nino                  = Some("AB123456C"),
      utr                   = Some("5202020208"),
      vrn                   = Some("127207785"),
      contactDetails        = contactDetails
    )
}
