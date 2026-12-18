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

import base.UserAnswersExtension.newPartners
import base.{LoadedSectionDetails, UserAnswersExtension}
import connectors.GamblingConnector
import models.BusinessType.{Corporatebody, Partnership, Soleproprietor}
import models.licencespremises.{LicencesAndPremisesRadioOptions, Premises}
import models.cancellation.ReasonForCancellation
import models.submissions.*
import models.{Address, BusinessTradeClass, BusinessType, ContactNumber, GamblingReturnPeriods, NoReturnPeriodsSet, NonStandardReturnPeriodsOptions, SoleProprietorName, StandardReturnPeriodsOptions, UserAnswers}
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
import pages.cancellation.{CancelRegistrationDatePage, ChangeGroupRegistrationNumberPage, ReasonForCancellationPage}
import pages.contactdetails.{BusinessContactDetailsSection, BusinessContactNumberPage, BusinessEmailAddressPage, BusinessFaxNumberPage}
import pages.correspondencedetails.*
import pages.GroupMemberPage
import pages.licencespremises.*
import pages.partnerdetails.*
import pages.returnperiods.*
import pages.tradingdetails.previousregnumbers.PreviousRegistrationNumbersListPage
import pages.tradingdetails.{IsSeasonalBusinessPage, TradingDetailsSection}
import play.api.libs.json.{JsObject, Json}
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

  private val loadedCorrespondenceAddress = Address("2 High Street", Some("Hull"), None, None, Some("HU1 2BB"), None)

  private val loadedPremises = Address("1 Main Street", Some("Newcastle"), None, None, Some("NE1 1AA"), None)

  private val loadedCorrespondence: UserAnswers =
    LoadedSectionDetails(
      mgdRegNum,
      Json.obj(
        "correspondenceDetailsSection" -> Json.obj(
          "correspondenceName"      -> "Marge",
          "correspondenceAddressUk" -> loadedCorrespondenceAddress,
          "iomOrCiFlag"             -> false,
          "correspondenceContactNumber" -> Json.obj(
            "phoneNumber" -> "01111 2222"
          ),
          "correspondenceFaxNumber" -> "0444 5555"
        )
      ),
      CorrespondenceDetailsSection
    )

  private val loadedCorrespondenceDetails = SubmittedCorrespondenceDetails(
    correspondenceName          = "Marge",
    correspondenceAddress       = loadedCorrespondenceAddress,
    iomOrCiFlag                 = Some(false),
    correspondenceContactNumber = SubmittedContactNumber(phoneNumber = Some("01111 2222")),
    correspondenceFaxNumber     = Some("0444 5555")
  )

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

  private def registeredPeriods(stagger: Option[Int]): UserAnswers = UserAnswers(mgdRegNum)
    .setOriginal(GamblingReturnPeriodsPage,
                 GamblingReturnPeriods(mgdRegNum, stagger, None, None, None, None, None, None, None, None, Some(false), Some(false), Some(false))
                )
    .success
    .value

  private val loadedPeriods: UserAnswers = registeredPeriods(Some(3))

  private val periodEnd1 = LocalDate.of(2027, 1, 31)
  private val periodEnd2 = LocalDate.of(2027, 4, 30)

  private val loadedTradingDetails: UserAnswers = LoadedSectionDetails(
    mgdRegNum,
    Json.obj(
      "mgdTradeDetailsSection" -> Json.obj(
        "mgdRegNum"          -> mgdRegNum,
        "isBusinessSeasonal" -> true,
        "businessTradeClass" -> 3,
        "otherTradeClass"    -> null,
        "previousRegNumbersSection" -> Json.obj(
          "previousRegistrationNumbers" -> Seq("xdg1")
        ),
        "associatedRegNumbersSection" -> Json.obj(
          "associatedRegistrationNumbers" -> Seq("xdd1")
        )
      )
    ),
    TradingDetailsSection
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

    "correspondence details" - {

      "must submit the whole section when one field changed" in {
        val answers = loadedCorrespondence.set(CorrespondenceEmailPage, "bart@abc.com").success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(
          SubmitVariationsRequest(correspondenceDetails = Some(loadedCorrespondenceDetails.copy(correspondenceEmail = Some("bart@abc.com"))))
        )
      }

      "must leave out a removed fax number" in {
        val answers = loadedCorrespondence.remove(CorrespondenceFaxNumberPage).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(
          SubmitVariationsRequest(correspondenceDetails = Some(loadedCorrespondenceDetails.copy(correspondenceFaxNumber = None)))
        )
      }

      "must submit a non-UK address as the one address" in {
        val italy = Address("Via del Corso", None, None, None, Some("Roma"), Some("Italy"))
        val answers = loadedCorrespondence
          .set(CorrespondenceAddressNonUkPage, italy)
          .success
          .value
          .remove(CorrespondenceAddressUkPage)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(SubmitVariationsRequest(correspondenceDetails = Some(loadedCorrespondenceDetails.copy(correspondenceAddress = italy))))
      }

      "must submit details added where none were registered, with a mobile only" in {
        val address = Address("The KC Stadium", Some("Hull"), None, None, Some("HU1 2AB"), None)
        val answers = LoadedSectionDetails(mgdRegNum, Json.obj(), CorrespondenceDetailsSection)
          .set(CorrespondenceNamePage, "Hull City AFC")
          .success
          .value
          .set(CorrespondenceAddressUkPage, address)
          .success
          .value
          .set(CorrespondenceAddressIsleMOrChannelFlagPage, false)
          .success
          .value
          .set(CorrespondenceContactNumberPage, ContactNumber(None, Some("0555 6666")))
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(
          SubmitVariationsRequest(
            correspondenceDetails = Some(
              SubmittedCorrespondenceDetails(
                correspondenceName          = "Hull City AFC",
                correspondenceAddress       = address,
                iomOrCiFlag                 = Some(false),
                correspondenceContactNumber = SubmittedContactNumber(mobilePhoneNumber = Some("0555 6666"))
              )
            )
          )
        )
      }

      "must submit nothing when all the details were removed" in {
        val answers = loadedCorrespondence
          .remove(CorrespondenceNamePage)
          .success
          .value
          .remove(CorrespondenceAddressUkPage)
          .success
          .value
          .remove(CorrespondenceAddressIsleMOrChannelFlagPage)
          .success
          .value
          .remove(CorrespondenceContactNumberPage)
          .success
          .value
          .remove(CorrespondenceFaxNumberPage)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }

      "must not submit when a telephone number is missing" in {
        val answers = loadedCorrespondence.set(CorrespondenceContactNumberPage, ContactNumber(None, None)).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }

      "must not submit when an address is missing" in {
        val answers = loadedCorrespondence.remove(CorrespondenceAddressUkPage).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }

      "must not submit when the flags are changed and nothing else" in {
        val answers = loadedCorrespondence.set(CorrespondenceDetailsChangesPage, true).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }
    }

    "trading details" - {

      "must submit a changed field with the original values of the unchanged fields, and return an acknowledgement" in {
        val answers = loadedTradingDetails.set(PreviousRegistrationNumbersListPage, Seq("new1")).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(
          SubmitVariationsRequest(tradingDetails =
            Some(SubmittedTradingDetails(true, BusinessTradeClass.Familyentertainmentcentre, None, Seq("new1"), Seq("xdd1")))
          )
        )
      }

      "must leave out a removed field" in {
        val answers = loadedTradingDetails.remove(PreviousRegistrationNumbersListPage).success.value
        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)

        submittedRequest(
          SubmitVariationsRequest(tradingDetails =
            Some(
              SubmittedTradingDetails(
                isBusinessSeasonal            = true,
                businessTradeClass            = BusinessTradeClass.Familyentertainmentcentre,
                otherTradeClass               = None,
                previousRegistrationNumbers   = Nil,
                associatedRegistrationNumbers = Seq("xdd1")
              )
            )
          )
        )
      }

      "must submit nothing when a field is changed back to the original loaded value" in {

        val answers = loadedTradingDetails
          .set(IsSeasonalBusinessPage, false)
          .success
          .value
          .set(IsSeasonalBusinessPage, true)
          .success
          .value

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

    "return periods" - {

      "must submit ceasing non-standard periods on its own, no end dates" in {
        val answers = loadedPeriods
          .set(NonStandardReturnPeriodsPage, NonStandardReturnPeriodsOptions.SwitchToStandard)
          .success
          .value
          .set(NonStandardPeriodDate1Page, periodEnd1)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(SubmitVariationsRequest(returnPeriods = Some(SubmittedReturnPeriods.CeaseNonStandard)))
      }

      "must submit the chosen stagger when the standard months changed" in {
        val answers = loadedPeriods
          .set(StandardReturnPeriodsPage, StandardReturnPeriodsOptions.ChangeMonthsStandardPeriodCover)
          .success
          .value
          .set(ChooseReturnPeriodsPage, 1)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(SubmitVariationsRequest(returnPeriods = Some(SubmittedReturnPeriods.Standard(1))))
      }

      "must submit the registered stagger with the new end dates when keeping non-standard and changing the dates" in {
        val answers = loadedPeriods
          .set(NonStandardReturnPeriodsPage, NonStandardReturnPeriodsOptions.KeepNonStandardAndChangeDates)
          .success
          .value
          .set(NonStandardPeriodDate1Page, periodEnd1)
          .success
          .value
          .set(NonStandardPeriodDate2Page, periodEnd2)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(SubmitVariationsRequest(returnPeriods = Some(SubmittedReturnPeriods.NonStandard(3, Seq(periodEnd1, periodEnd2)))))
      }

      "must submit the chosen stagger, not the registered one, with the end dates when switching to non-standard" in {
        val answers = loadedPeriods
          .set(StandardReturnPeriodsPage, StandardReturnPeriodsOptions.SwitchToNonStandard)
          .success
          .value
          .set(ChooseReturnPeriodsPage, 1)
          .success
          .value
          .set(NonStandardPeriodDate1Page, periodEnd1)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(SubmitVariationsRequest(returnPeriods = Some(SubmittedReturnPeriods.NonStandard(1, Seq(periodEnd1)))))
      }

      "must submit the chosen stagger where no periods were set" in {
        val answers = registeredPeriods(None)
          .set(ReturnPeriodsChoicePage, NoReturnPeriodsSet.Standard)
          .success
          .value
          .set(ChooseReturnPeriodsPage, 2)
          .success
          .value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
        submittedRequest(SubmitVariationsRequest(returnPeriods = Some(SubmittedReturnPeriods.Standard(2))))
      }

      "must not submit when switching to non-standard without an end date" in {
        val answers = loadedPeriods.set(StandardReturnPeriodsPage, StandardReturnPeriodsOptions.SwitchToNonStandard).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }

      "must not submit when there is no stagger, chosen or registered" in {
        val answers = registeredPeriods(None).set(ReturnPeriodsChoicePage, NoReturnPeriodsSet.Standard).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }

      "must submit nothing when keeping the standard periods" in {
        val answers = loadedPeriods.set(StandardReturnPeriodsPage, StandardReturnPeriodsOptions.KeepStandardReturnPeriod).success.value

        service.submitVariations(mgdRegNum, answers).futureValue mustBe None
        nothingSubmitted()
      }

    }

    "partner details" - {

      val contact = SubmittedPartnerContact(
        Some(Address("1 address", Some("2 address"), None, None, Some("AD34 4FD"), None)),
        Some("add"),
        Some("N"),
        Some(SubmittedContactNumber(Some("02071234567"), Some("07700123456"))),
        Some("02071234568"),
        Some("john.doe@example.com")
      )

      val firstPartner = SubmittedPartner(
        partnerDetailsBusinessPartnerNumber        = Some("0100017841"),
        partnerDetailsBusinessType                 = Some(Corporatebody),
        partnerDetailsBusinessName                 = Some("Corporate Body Name"),
        partnerDetailsTradingName                  = Some("Corporate Trading Name"),
        partnerDetailsUtr                          = Some("4444444444"),
        partnerDetailsCrn                          = Some("01234556"),
        partnerDetailsDateOfIncorporation          = Some(LocalDate.of(2012, 10, 29)),
        partnerDetailsDateOfJoining                = Some(LocalDate.of(2013, 2, 1)),
        partnerDetailsCorrespondenceDetailsSection = Some(contact)
      )

      val secondPartner = firstPartner.copy(partnerDetailsBusinessPartnerNumber = Some("0100017842")).withoutBusinessDetails

      // Additional information (UTR, CRN, incorporation date) is left out for a new partnership
      val newlyAddedPartner = firstPartner.copy(
        partnerDetailsBusinessPartnerNumber = None,
        partnerDetailsBusinessType          = Some(Partnership),
        partnerDetailsUtr                   = None,
        partnerDetailsCrn                   = None,
        partnerDetailsDateOfIncorporation   = None
      )

      "existing partners" - {

        "must submit nothing when the contact details have not changed" in {
          service.submitVariations(mgdRegNum, UserAnswersExtension.answers()).futureValue mustBe None
          nothingSubmitted()
        }

        "must submit a changed field with the original values of the unchanged fields, and return an acknowledgement" in {
          val changedAnswers = (for {
            a1 <- UserAnswersExtension.answers().set(PartnerDetailsTradingNamePage("0100017841"), "Stylishly Trading Name")
            a2 <- a1.set(PartnerDetailsContactNumberPage("0100017841"), ContactNumber(Some("02071234555"), None))
          } yield a2).success.value

          service.submitVariations(mgdRegNum, changedAnswers).futureValue mustBe Some(backendResponse)

          val changedFirstPartner = firstPartner.copy(
            partnerDetailsTradingName = Some("Stylishly Trading Name"),
            partnerDetailsCorrespondenceDetailsSection = Some(
              contact.copy(contactNumber = Some(SubmittedContactNumber(Some("02071234555"), None)))
            )
          )

          submittedRequest(
            SubmitVariationsRequest(partners = Some(List(changedFirstPartner, secondPartner)))
          )
        }

        "must submit nothing when a field is changed back to the original loaded value" in {
          val changedAnswers = (for {
            a1 <- UserAnswersExtension.answers().set(PartnerDetailsTradingNamePage("0100017841"), "New Trading Name")
            a2 <- a1.set(PartnerDetailsTradingNamePage("0100017841"), "Corporate Trading Name")
          } yield a2).success.value

          service.submitVariations(mgdRegNum, changedAnswers).futureValue mustBe None
          nothingSubmitted()
        }
      }

      "new partners" - {
        "must leave out removed additional information" in {
          val changedAnswers = UserAnswersExtension
            .answers(newPartners)
            .set(PartnerDetailsAddPartnerCompletedPage(0), true)
            .success
            .value

          service.submitVariations(mgdRegNum, changedAnswers).futureValue mustBe Some(backendResponse)

          val firstPartnerUnchanged = firstPartner.withoutBusinessDetails

          submittedRequest(
            SubmitVariationsRequest(partners = Some(List(firstPartnerUnchanged, secondPartner, newlyAddedPartner)))
          )
        }
      }
    }

    "must not submit a cancellation the user has started" in {
      val answers = loadedContactDetails().set(CancelRegistrationDatePage, LocalDate.of(2026, 12, 25)).success.value

      service.submitVariations(mgdRegNum, answers).futureValue mustBe None
      nothingSubmitted()
    }

    "must fail when the backend call fails" in {
      when(mockConnector.submitVariations(any[String](), any[SubmitVariationsRequest]())(using any[HeaderCarrier]()))
        .thenReturn(Future.failed(UpstreamErrorResponse("At least one section must have changed", 400)))

      val answers = loadedContactDetails().set(BusinessEmailAddressPage, "changed@hmrc.gov.uk").success.value

      service.submitVariations(mgdRegNum, answers).failed.futureValue mustBe an[UpstreamErrorResponse]
    }
  }

  "submitCancellation" - {

    val cancelledOn = LocalDate.of(2026, 12, 25)

    def cancelling(isGroupMember: Boolean): UserAnswers =
      UserAnswers(mgdRegNum)
        .set(GroupMemberPage, isGroupMember)
        .success
        .value
        .set(CancelRegistrationDatePage, cancelledOn)
        .success
        .value

    "must post a group member's cancellation as disbanding the group" in {
      service.submitCancellation(mgdRegNum, cancelling(isGroupMember = true)).futureValue mustBe Some(backendResponse)
      submittedRequest(SubmitVariationsRequest(cancellation = Some(SubmittedCancellation.disband(cancelledOn))))
    }

    "must post a de-registration with a cancellation reason" in {

      val answers = cancelling(isGroupMember = false)
        .set(ReasonForCancellationPage, ReasonForCancellation.AllMachineGamesAreExcluded)
        .success
        .value

      service.submitCancellation(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
      submittedRequest(
        SubmitVariationsRequest(cancellation =
          Some(SubmittedCancellation.deRegister(cancelledOn, ReasonForCancellation.AllMachineGamesAreExcluded, None))
        )
      )
    }

    "must post the group's registration number when the business is joining a group" in {
      val answers = cancelling(isGroupMember = false)
        .set(ReasonForCancellationPage, ReasonForCancellation.BusinessIsPartOfTheGroup)
        .success
        .value
        .set(ChangeGroupRegistrationNumberPage, "XGM00000001761")
        .success
        .value

      service.submitCancellation(mgdRegNum, answers).futureValue mustBe Some(backendResponse)
      submittedRequest(
        SubmitVariationsRequest(cancellation =
          Some(SubmittedCancellation.deRegister(cancelledOn, ReasonForCancellation.BusinessIsPartOfTheGroup, Some("XGM00000001761")))
        )
      )
    }

    "must not post when a non-group member has not given a reason" in {
      service.submitCancellation(mgdRegNum, cancelling(isGroupMember = false)).futureValue mustBe None
      nothingSubmitted()
    }

    "must not post without a cancellation date" in {
      service.submitCancellation(mgdRegNum, UserAnswers(mgdRegNum).set(GroupMemberPage, true).success.value).futureValue mustBe None
      nothingSubmitted()
    }

    "must not post when group membership is unknown" in {
      service
        .submitCancellation(mgdRegNum, UserAnswers(mgdRegNum).set(CancelRegistrationDatePage, cancelledOn).success.value)
        .futureValue mustBe None
      nothingSubmitted()
    }
  }
}
