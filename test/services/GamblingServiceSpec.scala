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

package services

import base.LoadedSectionDetails
import connectors.GamblingConnector
import models.submissions.{SubmitVariationsRequest, SubmitVariationsResponse, SubmittedContactDetails, SubmittedContactNumber}
import models.{ContactNumber, UserAnswers}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatest.BeforeAndAfterEach
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar.mock
import pages.contactdetails.{BusinessContactDetailsSection, BusinessContactNumberPage, BusinessEmailAddressPage, BusinessFaxNumberPage}
import play.api.libs.json.{JsObject, Json}
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}

import scala.concurrent.{ExecutionContext, Future}

class GamblingServiceSpec extends AnyFreeSpec with Matchers with ScalaFutures with BeforeAndAfterEach {

  given ExecutionContext = ExecutionContext.global
  given HeaderCarrier = HeaderCarrier()

  private val mgdRegNumber = "XTM00000000737"

  private val mockConnector = mock[GamblingConnector]
  private val service = new GamblingService(mockConnector)

  private val backendResponse = SubmitVariationsResponse(acknowledgementReference = "U9SXXXA7M9RBK8F", submissionTimestamp = "2026-11-27T15:56:02Z")

  private val originalMongo: JsObject = Json.obj(
    "businessContactNumber" -> Json.obj("phoneNumber" -> "01111 1111", "mobilePhoneNumber" -> "02222 2222"),
    "businessFaxNumber"     -> "03333 3333",
    "businessEmailAddress"  -> "test@hmrc.gov.uk"
  )

  private def loaded(section: JsObject = originalMongo): UserAnswers =
    LoadedSectionDetails(mgdRegNumber, Json.obj("businessContactDetailsSection" -> section), BusinessContactDetailsSection)

  private val originalPhoneNumbers = Some(SubmittedContactNumber(Some("01111 1111"), Some("02222 2222")))

  private def submittedRequest(variations: SubmitVariationsRequest): Unit =
    verify(mockConnector)
      .submitVariations(eqTo(mgdRegNumber), eqTo(variations))(using any[HeaderCarrier])

  private def nothingSubmitted(): Unit =
    verify(mockConnector, never()).submitVariations(any[String](), any[SubmitVariationsRequest]())(using any[HeaderCarrier]())

  override def beforeEach(): Unit = {
    reset(mockConnector)
    when(mockConnector.submitVariations(any[String](), any[SubmitVariationsRequest]())(using any[HeaderCarrier]()))
      .thenReturn(Future.successful(backendResponse))
  }

  "submitVariations" - {

    "must submit nothing when the contact details have not changed" in {
      service.submitVariations(mgdRegNumber, loaded()).futureValue mustBe None
      nothingSubmitted()
    }

    "must submit nothing when a field is changed back to the original loaded value" in {

      val answers = loaded()
        .set(BusinessEmailAddressPage, "changed@hmrc.gov.uk")
        .success
        .value
        .set(BusinessEmailAddressPage, "test@hmrc.gov.uk")
        .success
        .value

      service.submitVariations(mgdRegNumber, answers).futureValue mustBe None
      nothingSubmitted()
    }

    "must submit a changed field with the original values of the unchanged fields, and return an acknowledgement" in {

      val answers = loaded().set(BusinessEmailAddressPage, "anothertest@hmrc.gov.uk").success.value

      service.submitVariations(mgdRegNumber, answers).futureValue mustBe Some(backendResponse)
      submittedRequest(
        SubmitVariationsRequest(contactDetails =
          Some(
            SubmittedContactDetails(
              businessContactNumber = originalPhoneNumbers,
              businessFaxNumber     = Some("03333 3333"),
              businessEmailAddress  = Some("anothertest@hmrc.gov.uk")
            )
          )
        )
      )
    }

    "must leave out a removed field" in {
      val answers = loaded().remove(BusinessFaxNumberPage).success.value
      service.submitVariations(mgdRegNumber, answers).futureValue mustBe Some(backendResponse)

      submittedRequest(
        SubmitVariationsRequest(contactDetails =
          Some(
            SubmittedContactDetails(
              businessContactNumber = originalPhoneNumbers,
              businessFaxNumber     = None,
              businessEmailAddress  = Some("test@hmrc.gov.uk")
            )
          )
        )
      )
    }

    "must submit the phone number as entered, leaving out the mobile number the user has cleared" in {
      val answers = loaded().set(BusinessContactNumberPage, ContactNumber(Some("01111 1111"), None)).success.value
      service.submitVariations(mgdRegNumber, answers).futureValue mustBe Some(backendResponse)

      submittedRequest(
        SubmitVariationsRequest(contactDetails =
          Some(
            SubmittedContactDetails(
              businessContactNumber = Some(SubmittedContactNumber(Some("01111 1111"), None)),
              businessFaxNumber     = Some("03333 3333"),
              businessEmailAddress  = Some("test@hmrc.gov.uk")
            )
          )
        )
      )
    }

    "must submit details the user added to a section loaded without them" in {
      val answers = loaded(Json.obj("businessFaxNumber" -> "2"))
        .set(BusinessContactNumberPage, ContactNumber(Some("04444 4444"), Some("05555 5555")))
        .success
        .value

      service.submitVariations(mgdRegNumber, answers).futureValue mustBe Some(backendResponse)

      submittedRequest(
        SubmitVariationsRequest(contactDetails =
          Some(
            SubmittedContactDetails(
              businessContactNumber = Some(SubmittedContactNumber(Some("04444 4444"), Some("05555 5555"))),
              businessFaxNumber     = Some("2"),
              businessEmailAddress  = None
            )
          )
        )
      )
    }

    "must submit nothing when the section cannot be read" in {

      val answers = loaded(Json.obj("businessFaxNumber" -> 2)).set(BusinessEmailAddressPage, "test@hmrc.gov.uk").success.value

      service.submitVariations(mgdRegNumber, answers).futureValue mustBe None
      nothingSubmitted()
    }

    "must fail when the backend call fails" in {
      when(mockConnector.submitVariations(any[String](), any[SubmitVariationsRequest]())(using any[HeaderCarrier]()))
        .thenReturn(Future.failed(UpstreamErrorResponse("At least one section must have changed", 400)))

      val answers = loaded().set(BusinessEmailAddressPage, "changed@hmrc.gov.uk").success.value

      service.submitVariations(mgdRegNumber, answers).failed.futureValue mustBe an[UpstreamErrorResponse]
    }
  }
}
