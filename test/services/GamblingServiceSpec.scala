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
import controllers.businesscontactdetails.LoadedPartnerDetails
import models.BusinessType.{Corporatebody, Soleproprietor}
import models.licencespremises.{LicencesAndPremisesRadioOptions, Premises}
import models.submissions.*
import models.{Address, ContactNumber, SoleProprietorName, UserAnswers}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatest.BeforeAndAfterEach
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar.mock
import pages.businessaddress.*
import pages.businessname.*
import pages.contactdetails.{BusinessContactDetailsSection, BusinessContactNumberPage, BusinessEmailAddressPage, BusinessFaxNumberPage}
import pages.licencespremises.*
import pages.partnerdetails.{ExistingPartnerDetailsSection, NewPartnerDetailsSection, PartnerDetailsContactNumberPage, PartnerDetailsTradingNamePage}
import play.api.libs.json.{JsArray, JsObject, Json}
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}

import java.time.LocalDate
import scala.concurrent.{ExecutionContext, Future}

class GamblingServiceSpec extends AnyFreeSpec with Matchers with ScalaFutures with BeforeAndAfterEach {

  given ExecutionContext = ExecutionContext.global
  given HeaderCarrier = HeaderCarrier()

  private val mgdRegNum = "XTM00000000737"

  private val mockConnector = mock[GamblingConnector]
  private val service = new GamblingService(mockConnector)

  private val backendResponse = SubmitVariationsResponse(acknowledgementReference = "U9SXXXA7M9RBK8F", submissionTimestamp = "2026-11-27T15:56:02Z")

  // Business name and trading name; the business type sits at the root, others in businessNameSection
  private val originalCompany: JsObject = Json.obj(
    "businessType"        -> 2, // corporate
    "businessNameSection" -> Json.obj("businessName" -> "Original Co Ltd", "tradingName" -> "Original Trading")
  )

  private def loadedBusinessName(data: JsObject = originalCompany): UserAnswers =
    LoadedSectionDetails(mgdRegNum, data, BusinessNameSection)

  // Business address
  private val loadedUkAddress = Address("1 High Street", Some("Newcastle"), None, None, Some("NE1 1AA"), None)

  private val loadedBusinessAddress: UserAnswers =
    LoadedSectionDetails(
      mgdRegNum,
      Json.obj(
        "businessAddressSection" -> Json.obj(
          "mgdRegNum"                            -> mgdRegNum,
          "businessAddressUk"                    -> loadedUkAddress,
          "businessAddressIomOrCiFlag"           -> "false",
          "businessAddressAdditionalInformation" -> "3rd floor"
        )
      ),
      BusinessAddressSection
    )

  // Contact details
  private val originalContactDetails: JsObject = Json.obj(
    "businessContactNumber" -> Json.obj("phoneNumber" -> "01111 1111", "mobilePhoneNumber" -> "02222 2222"),
    "businessFaxNumber"     -> "03333 3333",
    "businessEmailAddress"  -> "test@hmrc.gov.uk"
  )

  private val originalPhoneNumbers = Some(SubmittedContactNumber(Some("01111 1111"), Some("02222 2222")))

  private def loadedContactDetails(section: JsObject = originalContactDetails): UserAnswers =
    LoadedSectionDetails(mgdRegNum, Json.obj("businessContactDetailsSection" -> section), BusinessContactDetailsSection)

  private val loadedPremises = Address("1 Main Street", Some("Newcastle"), None, None, Some("NE1 1AA"), None)

  private val loadedLicences: UserAnswers =
    LoadedSectionDetails(
      mgdRegNum,
      Json.obj(
        "licencesPremisesSection" -> Json.obj(
          "haveGamblingLicenceNo" -> false,
          "clubGaming"            -> true,
          "bingo"                 -> false,
          "premisesDetails"       -> Json.obj("premises" -> Json.arr(loadedPremises))
        )
      ),
      LicencesPremisesSection
    )

  private val loadedLicencesAnswers = SubmittedLicences(
    haveGamblingLicenceNo = Some(false),
    clubGaming            = Some(true),
    bingo                 = Some(false)
  )

  private def submittedRequest(variations: SubmitVariationsRequest): Unit =
    verify(mockConnector)
      .submitVariations(eqTo(mgdRegNum), eqTo(variations))(using any[HeaderCarrier])

  private def nothingSubmitted(): Unit =
    verify(mockConnector, never()).submitVariations(any[String](), any[SubmitVariationsRequest]())(using any[HeaderCarrier]())

  override def beforeEach(): Unit = {
    reset(mockConnector)
    when(mockConnector.submitVariations(any[String](), any[SubmitVariationsRequest]())(using any[HeaderCarrier]()))
      .thenReturn(Future.successful(backendResponse))
  }

  "submitVariations" - {

    "business name" - {

      "must submit the business name with the business type when it changes" in {
        val answers = loadedBusinessName().set(BusinessNamePage, "New Co Ltd").success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(
          SubmitVariationsRequest(businessName = Some(SubmittedBusinessName(Corporatebody, businessName = Some("New Co Ltd"))))
        )
      }

      "must submit the sole proprietor's full name when part of it has changed" in {
        val original = SoleProprietorName("Mr", "Homer", Some("Jay"), "Simpson")
        val changed = original.copy(middleName = None)
        val answers = loadedBusinessName(
          Json.obj("businessType" -> 1,
                   "businessNameSection" ->
                     Json.obj("soleProprietor" -> original)
                  )
        )
          .set(SoleProprietorPage, changed)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(SubmitVariationsRequest(businessName = Some(SubmittedBusinessName(Soleproprietor, soleProprietor = Some(changed)))))
      }
    }

    "trading name" - {

      "must submit only the trading name when it was the only change" in {
        val answers = loadedBusinessName().set(TradingNamePage, "New Trading").success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(SubmitVariationsRequest(tradingName = Some(SubmittedTradingName(Some("New Trading")))))
      }

      "must submit trading name as removed when the user has removed it" in {
        val answers = loadedBusinessName().remove(TradingNamePage).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(SubmitVariationsRequest(tradingName = Some(SubmittedTradingName(None))))
      }

      "must submit the business name and the trading name together when both are changed" in {
        val answers = loadedBusinessName()
          .set(BusinessNamePage, "New Co Ltd")
          .success
          .value
          .set(TradingNamePage, "New Trading Name")
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(
          SubmitVariationsRequest(
            businessName = Some(SubmittedBusinessName(Corporatebody, None, Some("New Co Ltd"))),
            tradingName  = Some(SubmittedTradingName(Some("New Trading Name")))
          )
        )
      }

      "must submit nothing when the trading name is changed back to the loaded one" in {
        val answers = loadedBusinessName()
          .set(TradingNamePage, "New Trading Name")
          .success
          .value
          .set(TradingNamePage, "Original Trading")
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }

      "must not submit anything when the user chooses to keep the same trading name" in {
        val answers = loadedBusinessName().set(RemoveTradeNamePage, false).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }
    }

    "business address" - {

      "must submit the whole section, when the address changed" in {
        val newAddress = loadedUkAddress.copy(address1 = "2 Main Street")
        val answers = loadedBusinessAddress
          .set(BusinessUKAddrScreenerPage, true)
          .success
          .value
          .set(BusinessAddressUkPage, newAddress)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(
          SubmitVariationsRequest(businessAddress = Some(SubmittedBusinessAddress(Some(newAddress), None, Some("false"), Some("3rd floor"))))
        )
      }

      "must submit only the non-UK address when the user switched from a UK address" in {
        val nonUK = Address("Avenue des Champs-Elysees", Some("Paris"), None, None, None, Some("France"))
        val answers = loadedBusinessAddress
          .set(BusinessAddressNonUkPage, nonUK)
          .success
          .value
          .remove(BusinessAddressUkPage)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(
          SubmitVariationsRequest(businessAddress = Some(SubmittedBusinessAddress(None, Some(nonUK), Some("false"), Some("3rd floor"))))
        )
      }

      "must leave out removed additional information" in {
        val answers = loadedBusinessAddress.remove(BusinessAddressAdditionalInformationPage).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(
          SubmitVariationsRequest(businessAddress = Some(SubmittedBusinessAddress(Some(loadedUkAddress), None, Some("false"), None)))
        )
      }

      "must submit nothing when only the UK/non-UK screener pages have been answered" in {
        val answers = loadedBusinessAddress.set(BusinessUKAddrScreenerPage, true).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }
    }

    "contact details" - {

      "must submit nothing when the contact details have not changed" in {
        service.submitVariations(mgdRegNum, loadedContactDetails()).futureValue mustBe None
        nothingSubmitted()
      }

      "must submit a changed field with the original values of the unchanged fields, and return an acknowledgement" in {

        val answers = loadedContactDetails().set(BusinessEmailAddressPage, "anothertest@hmrc.gov.uk").success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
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
        val answers = loadedContactDetails().remove(BusinessFaxNumberPage).success.value
        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)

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

      "must submit nothing when a field is changed back to the original loaded value" in {

        val answers = loadedContactDetails()
          .set(BusinessEmailAddressPage, "changed@hmrc.gov.uk")
          .success
          .value
          .set(BusinessEmailAddressPage, "test@hmrc.gov.uk")
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }

      "must submit the phone number as entered, leaving out the mobile number the user has cleared" in {
        val answers = loadedContactDetails().set(BusinessContactNumberPage, ContactNumber(Some("01111 1111"), None)).success.value
        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)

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
        val answers = loadedContactDetails(Json.obj("businessFaxNumber" -> "2"))
          .set(BusinessContactNumberPage, ContactNumber(Some("04444 4444"), Some("05555 5555")))
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)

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

        val answers = loadedContactDetails(Json.obj("businessFaxNumber" -> 2)).set(BusinessEmailAddressPage, "test@hmrc.gov.uk").success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }
    }

    "licences and premises" - {
      "must submit the licences and the premises when only a licence has changed" in {
        val answers = loadedLicences.set(LicenceBingoPage, true).success.value
        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)

        submittedRequest(
          SubmitVariationsRequest(licencesPremises =
            Some(
              SubmittedLicencesPremises(loadedLicencesAnswers.copy(bingo = Some(true)), Seq(SubmittedPremises(mgdRegNum, loadedPremises)), "online")
            )
          )
        )
      }

      "must submit an added premises with licences" in {
        val added = Address("2 main street", Some("Newcastle"), None, None, Some("NE1 1AA"), None)
        val answers = loadedLicences.set(PremisesPage, Premises(Seq(loadedPremises, added))).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(
          SubmitVariationsRequest(licencesPremises =
            Some(
              SubmittedLicencesPremises(loadedLicencesAnswers,
                                        Seq(SubmittedPremises(mgdRegNum, loadedPremises), SubmittedPremises(mgdRegNum, added)),
                                        "online"
                                       )
            )
          )
        )
      }

      "must submit, by post, with no premises, when they were all removed" in {
        val answers =
          loadedLicences.remove(PremisesPage).success.value.set(LicencesPremisesPage, LicencesAndPremisesRadioOptions.ByPost).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(SubmitVariationsRequest(licencesPremises = Some(SubmittedLicencesPremises(loadedLicencesAnswers, Nil, "byPost"))))
      }

      "must not submit when only the online/by post field is chosen" in {
        val answers = loadedLicences.set(LicencesPremisesPage, LicencesAndPremisesRadioOptions.Online).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }

      "must submit nothing when the section cannot be read" in {
        val answers = LoadedSectionDetails(mgdRegNum, Json.obj("licencesPremisesSection" -> Json.obj("bingo" -> "yes")), LicencesPremisesSection)
          .set(LicenceClubGamingPage, true)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }
    }

    "partner details" - {
      val newPartners = Json.arr(
        Json.obj(
          "partnerDetailsMgdRegNumber"        -> "XGM00000001784",
          "partnerDetailsBusinessType"        -> 4,
          "partnerDetailsBusinessName"        -> "Hello 1",
          "partnerDetailsDateOfJoining"       -> "1111-01-01",
          "partnerDetailsUtr"                 -> "111",
          "partnerDetailsCrn"                 -> "111",
          "partnerDetailsAddPartnerCompleted" -> true,
          "partnerDetailsCorrespondenceDetailsSection" -> Json.obj(
            "contactNumber" -> Json.obj(
              "phoneNumber" -> "111"
            )
          )
        ),
        Json.obj(
          "partnerDetailsMgdRegNumber"        -> "XGM00000001784",
          "partnerDetailsBusinessType"        -> 4,
          "partnerDetailsBusinessName"        -> "Hello 2",
          "partnerDetailsDateOfJoining"       -> "1111-01-01",
          "partnerDetailsUtr"                 -> "222",
          "partnerDetailsCrn"                 -> "222",
          "partnerDetailsAddPartnerCompleted" -> true,
          "partnerDetailsCorrespondenceDetailsSection" -> Json.obj(
            "contactNumber" -> Json.obj(
              "phoneNumber" -> "222"
            )
          )
        )
      )

      def parnterDetails(newPartners: JsArray) = Json.obj(
        "partnersSection" -> Json.obj(
          "0100017841" -> Json.obj(
            "partnerDetailsMgdRegNumber"          -> "XGM00000001784",
            "partnerDetailsTradingName"           -> "Corporate Trading Name",
            "partnerDetailsBusinessType"          -> 2,
            "partnerDetailsBusinessPartnerNumber" -> "0100017841",
            "partnerDetailsDateOfJoining"         -> "2013-02-01",
            "partnerDetailsCorrespondenceDetailsSection" -> Json.obj(
              "mgdRegNumber" -> "XGM00000001784",
              "correspondenceAddress" -> Json.obj(
                "address1" -> "1 address",
                "address2" -> "2 address",
                "postcode" -> "AD34 4FD"
              ),
              "contactNumber" -> Json.obj(
                "phoneNumber"       -> "02071234567",
                "mobilePhoneNumber" -> "07700123456"
              ),
              "faxNumber"             -> "02071234568",
              "emailAddr"             -> "john.doe@example.com",
              "additionalInformation" -> "add",
              "iomOrCiFlag"           -> "N"
            ),
            "partnerDetailsDateOfIncorporation" -> "2012-10-29",
            "partnerDetailsUtr"                 -> "4444444444",
            "partnerDetailsCrn"                 -> "01234556",
            "partnerDetailsIsFutureLeaveDate"   -> false,
            "partnerDetailsIsFutureJoinDate"    -> false,
            "partnerDetailsBusinessName"        -> "Corporate Body Name"
          )
        ),
        "newPartnersSection" -> newPartners
      )

      def answers(newPartners: JsArray = JsArray.empty): UserAnswers = LoadedPartnerDetails
        .apply(
          "id",
          parnterDetails(JsArray.empty),
          ExistingPartnerDetailsSection,
          NewPartnerDetailsSection
        )

      "existing partners" - {
        "must submit nothing when the contact details have not changed" in {
          service.submitVariations(mgdRegNum, answers()).futureValue mustBe None
          nothingSubmitted()
        }

        "must submit a changed field with the original values of the unchanged fields, and return an acknowledgement" in {
          val changedAnswered = answers()
            .set(PartnerDetailsTradingNamePage("0100017841"), "New Trading Name")
            .success
            .value

          service.submitVariations(mgdRegNum, changedAnswered).futureValue mustBe Some(backendResponse)

          val expectedPartners = Some(
            List(
              SubmittedPartner(
                Some("0100017841"),
                Some(Corporatebody),
                None,
                Some("Corporate Body Name"),
                Some("New Trading Name"),
                None,
                None,
                Some("4444444444"),
                None,
                Some("01234556"),
                None,
                Some(LocalDate.of(2012, 10, 29)),
                None,
                None,
                Some(LocalDate.of(2013, 2, 1)),
                None,
                Some(
                  SubmittedPartnerContact(
                    Some(Address("1 address", Some("2 address"), None, None, Some("AD34 4FD"), None)),
                    Some("add"),
                    Some("N"),
                    Some(SubmittedContactNumber(Some("02071234567"), Some("07700123456"))),
                    Some("02071234568"),
                    Some("john.doe@example.com")
                  )
                )
              )
            )
          )
          submittedRequest(SubmitVariationsRequest(partners = expectedPartners))

        }

        "must submit nothing when a field is changed back to the original loaded value" in {
          val changedAnswered = answers()
            .set(PartnerDetailsTradingNamePage("0100017841"), "New Trading Name")
            .success
            .value
            .set(PartnerDetailsTradingNamePage("0100017841"), "Corporate Trading Name")
            .success
            .value

          service.submitVariations(mgdRegNum, changedAnswered).futureValue mustBe None

          nothingSubmitted()

        }

        "must submit the phone number as entered, leaving out the mobile number the user has cleared" in {
          val changedAnswered = answers()
            .set(PartnerDetailsContactNumberPage("0100017841"), ContactNumber(Some("02071234555"), None))
            .success
            .value

          service.submitVariations(mgdRegNum, changedAnswered).futureValue mustBe Some(backendResponse)

          val expectedPartners = Some(
            List(
              SubmittedPartner(
                Some("0100017841"),
                Some(Corporatebody),
                None,
                Some("Corporate Body Name"),
                Some("Corporate Trading Name"),
                None,
                None,
                Some("4444444444"),
                None,
                Some("01234556"),
                None,
                Some(LocalDate.of(2012, 10, 29)),
                None,
                None,
                Some(LocalDate.of(2013, 2, 1)),
                None,
                Some(
                  SubmittedPartnerContact(
                    Some(Address("1 address", Some("2 address"), None, None, Some("AD34 4FD"), None)),
                    Some("add"),
                    Some("N"),
                    Some(SubmittedContactNumber(Some("02071234555"), None)),
                    Some("02071234568"),
                    Some("john.doe@example.com")
                  )
                )
              )
            )
          )
          submittedRequest(SubmitVariationsRequest(partners = expectedPartners))

        }

      }

    }

    "must fail when the backend call fails" in {
      when(mockConnector.submitVariations(any[String](), any[SubmitVariationsRequest]())(using any[HeaderCarrier]()))
        .thenReturn(Future.failed(UpstreamErrorResponse("At least one section must have changed", 400)))

      val answers = loadedContactDetails().set(BusinessEmailAddressPage, "changed@hmrc.gov.uk").success.value

      service.submitVariations(mgdRegNum, answers).failed.futureValue mustBe an[UpstreamErrorResponse]
    }
  }
}
