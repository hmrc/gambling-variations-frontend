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
import models.licencespremises.LicencesAndPremisesRadioOptions
import models.{Address, ContactNumber, GamblingReturnPeriods, NoReturnPeriodsSet, NonStandardNotSubmittedReturnPeriodsOptions, NonStandardReturnPeriodsOptions, StandardReturnPeriodsOptions, UserAnswers}
import org.scalatest.TryValues
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import pages.businessaddress.*
import pages.businessname.{BusinessNamePage, BusinessNameSection, SoleProprietorPage, TradingNamePage}
import pages.contactdetails.*
import pages.correspondencedetails.*
import pages.licencespremises.{LicenceBingoPage, LicencesPremisesPage, LicencesPremisesSection}
import pages.partnerdetails.{PartnerDetailsAddPartnerCompletedPage, PartnerDetailsTradingNamePage}
import pages.returnperiods.*
import pages.tradingdetails.associatedregnumbers.AssociatedRegistrationNumbersPage
import pages.tradingdetails.previousregnumbers.{PreviousRegistrationNumbersListPage, UnsubmittedPreviousRegNumbersPage}
import pages.tradingdetails.{IsSeasonalBusinessPage, TradingDetailsSection}
import play.api.libs.json.{JsObject, Json}
import services.VariationChanges.ReturnPeriodsChange
import pages.controllingbody.*
import scala.util.Try

class VariationChangesSpec extends AnyFreeSpec with Matchers with TryValues {

  private val mgdRegNumber = "XTM00000000737"

  private val originalContactDetails: JsObject = Json.obj(
    "businessContactNumber" -> Json.obj("phoneNumber" -> "01111 111111", "mobilePhoneNumber" -> "07222 222222"),
    "businessFaxNumber"     -> "03333 333333",
    "businessEmailAddress"  -> "original@hmrc.gov.uk"
  )

  // The contact details as loaded from the backend
  private def loaded(section: JsObject = originalContactDetails): UserAnswers =
    LoadedSectionDetails(mgdRegNumber, Json.obj("businessContactDetailsSection" -> section), BusinessContactDetailsSection)

  private val originalBusinessName: JsObject = Json.obj(
    "businessName" -> "Original Co Ltd",
    "tradingName"  -> "Original Trading"
  )

  // The business name section as loaded from the backend
  private def loadedBusinessName: UserAnswers =
    LoadedSectionDetails(mgdRegNumber, Json.obj("businessNameSection" -> originalBusinessName), BusinessNameSection)

  private val loadedUKAddress =
    Address("1 High Street", Some("Newcastle"), None, None, Some("NE1 1AA"), None)

  private def loadedBusinessAddress: UserAnswers = LoadedSectionDetails(
    mgdRegNumber,
    Json.obj(
      "businessAddressSection" -> Json.obj(
        "mgdRegNum"                            -> mgdRegNumber,
        "businessAddressUk"                    -> loadedUKAddress,
        "businessAddressIomOrCiFlag"           -> "false",
        "businessAddressAdditionalInformation" -> "Third floor"
      )
    ),
    BusinessAddressSection
  )

  private val originalControllingBody: JsObject = Json.obj(
    "isRepMemSameAsCb"      -> false,
    "typeOfControllingBody" -> 5,
    "businessPartnerNumber" -> "0100053066",
    "businessName"          -> "Original Controlling Body",
    "tradingName"           -> "Original Trading Name",
    "utr"                   -> "6202020202",
    "correspondenceSection" -> Json.obj(
      "faxNumber" -> "123456"
    )
  )

  private def loadedControllingBody: UserAnswers =
    LoadedSectionDetails(
      mgdRegNumber,
      Json.obj("controllingBodyDetails" -> originalControllingBody),
      ControllingBodySection
    )

  private def loadedLicences: UserAnswers =
    LoadedSectionDetails(
      mgdRegNumber,
      Json.obj(
        "licencesPremisesSection" -> Json.obj(
          "haveGamblingLicenceNo" -> false,
          "bingo"                 -> false,
          "clubGaming"            -> true
        )
      ),
      LicencesPremisesSection
    )

  private val loadedCorrespondenceAddress = Address("3 Main Street", Some("City centre"), None, None, Some("NE1 1AZ"), None)
  private def loadedCorrespondence: UserAnswers =
    LoadedSectionDetails(
      mgdRegNumber,
      Json.obj(
        "correspondenceDetailsSection" -> Json.obj(
          "correspondenceName"      -> "Wibble Ltd",
          "correspondenceAddressUk" -> loadedCorrespondenceAddress,
          "iomOrCiFlag"             -> false,
          "correspondenceContactNumber" ->
            Json.obj("phoneNumber" -> "02920 111111"),
          "correspondenceFaxNumber" -> "02920 222222"
        )
      ),
      CorrespondenceDetailsSection
    )

  private def loadedPeriods: UserAnswers = UserAnswers(mgdRegNumber)
    .setOriginal(GamblingReturnPeriodsPage,
                 GamblingReturnPeriods(mgdRegNumber, Some(3), None, None, None, None, None, None, None, None, Some(false), Some(false), Some(false))
                )
    .success
    .value

  private val loadedTradingDetails: UserAnswers = LoadedSectionDetails(
    mgdRegNumber,
    Json.obj(
      "mgdTradeDetailsSection" -> Json.obj(
        "mgdRegNum"          -> mgdRegNumber,
        "isBusinessSeasonal" -> true,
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

  "VariationChanges.businessName" - {

    "must be true when the business name changed, as it can be posted on its own" in {
      VariationChanges.businessName(loadedBusinessName.set(BusinessNamePage, "Duff Beer Ltd").success.value) mustBe true
    }

    "must be false when only the trading name changed, since sent on its own" in {
      VariationChanges.businessName(loadedBusinessName.set(TradingNamePage, "Duff Beer Ltd").success.value) mustBe false
    }

    "must be false when the business name is reverted back to the originally loaded value" in {
      val answers = loadedBusinessName
        .set(BusinessNamePage, "New Duff Beer Ltd")
        .success
        .value
        .set(BusinessNamePage, "Original Co Ltd")
        .success
        .value

      VariationChanges.businessName(answers) mustBe false
    }
  }

  "VariationChanges.tradingName" - {

    "must be true when trading name changes" in {
      VariationChanges.tradingName(loadedBusinessName.set(TradingNamePage, "New Trading Name").success.value) mustBe true
    }

    "must be true when the trading name is removed" in {
      VariationChanges.tradingName(loadedBusinessName.remove(TradingNamePage).success.value) mustBe true
    }

    "must be false when only the business name changed" in {
      VariationChanges.tradingName(loadedBusinessName.set(BusinessNamePage, "New Co Ltd").success.value) mustBe false
    }
  }

  "VariationChanges.businessAddress" - {

    "must be true when the address has changed" in {
      val answers = loadedBusinessAddress
        .set(BusinessAddressUkPage,
             loadedUKAddress.copy(
               address1 = "2 Main Street"
             )
            )
        .success
        .value

      VariationChanges.businessAddress(answers) mustBe true
    }

    "must be true when existing additional information has been removed" in {
      VariationChanges.businessAddress(loadedBusinessAddress.remove(BusinessAddressAdditionalInformationPage).success.value) mustBe true
    }

    "must be false when only the UK/non-UK screener views have been answered" in {
      VariationChanges.businessAddress(loadedBusinessAddress.set(BusinessUKAddrScreenerPage, true).success.value) mustBe false
    }

    "must be false when the address is changed back to originally loaded value" in {
      val answers = loadedBusinessAddress
        .set(BusinessAddressUkPage, loadedUKAddress.copy(address1 = "2 Main Street"))
        .success
        .value
        .set(BusinessAddressUkPage, loadedUKAddress)
        .success
        .value

      VariationChanges.businessAddress(answers) mustBe false
    }
  }

  "VariationChanges.contactDetails" - {

    "must be false when nothing in the contact details has changed" in {
      VariationChanges.contactDetails(loaded()) mustBe false
    }

    "must be true when a field changed" in {
      val answers = loaded().set(BusinessEmailAddressPage, "changedEmailAddress@hmrc.gov.uk").success.value

      VariationChanges.contactDetails(answers) mustBe true
    }

    "must be false when a field is changed back to the loaded value" in {
      val answers = loaded()
        .set(BusinessEmailAddressPage, "changedEmailAddress@hmrc.gov.uk")
        .success
        .value
        .set(BusinessEmailAddressPage, "original@hmrc.gov.uk")
        .success
        .value

      VariationChanges.contactDetails(answers) mustBe false
    }

    "must be true when a loaded field is removed" in {
      val answers = loaded().remove(BusinessFaxNumberPage).success.value

      VariationChanges.contactDetails(answers) mustBe true
    }

    "must be true when a field is added to contact details that hasn't been loaded with it" in {
      val answers = loaded(Json.obj("businessContactNumber" -> Json.obj("phoneNumber" -> "01111 111111")))
        .set(BusinessContactNumberPage, ContactNumber(Some("01111 111111"), Some("07777 777777")))
        .success
        .value

      VariationChanges.contactDetails(answers) mustBe true
    }

    "must be true when the phone changed and the user then chose not to remove the fax, whatever the flags say" in {
      // RemoveFaxNumberController sets ContactDetailsChangesPage to its yes/no answer, so a "No" clears the flag
      val answers = loaded()
        .set(BusinessContactNumberPage, ContactNumber(Some("01999 999999"), Some("07222 222222")))
        .success
        .value
        .set(RemoveFaxNumberPage, false)
        .success
        .value
        .set(ContactDetailsChangesPage, false)
        .success
        .value

      VariationChanges.contactDetails(answers) mustBe true
    }
  }

  "VariationChanges.correspondenceDetails" - {
    "must be false when nothing changes" in {
      VariationChanges.correspondenceDetails(loadedCorrespondence) mustBe false
    }

    "must be true when the name changes" in {
      VariationChanges.correspondenceDetails(loadedCorrespondence.set(CorrespondenceNamePage, "Wibble Partners").success.value) mustBe true
    }

    "must be true when the fax number is removed" in {
      VariationChanges.correspondenceDetails(loadedCorrespondence.remove(CorrespondenceFaxNumberPage).success.value) mustBe true
    }

    "must be true when the UK address is replaced by a non-UK one" in {
      val answers = loadedCorrespondence
        .set(CorrespondenceAddressNonUkPage, Address("1 Champs Elysees", Some("8th arrondissement"), Some("Paris"), None, None, Some("France")))
        .success
        .value
        .remove(CorrespondenceAddressUkPage)
        .success
        .value
      VariationChanges.correspondenceDetails(answers) mustBe true
    }

    "must be false when the name is changed back to the one that was loaded" in {
      VariationChanges.correspondenceDetails(loadedCorrespondence.set(CorrespondenceNamePage, "Wibble Ltd").success.value) mustBe false
    }

    "must be false when only the journey flags are answered" in {
      val answers = loadedCorrespondence
        .set(CorrespondenceUKAddrScreenerPage, true)
        .success
        .value
        .set(CorrespondenceDetailsChangesPage, true)
        .success
        .value

      VariationChanges.correspondenceDetails(answers) mustBe false
    }
  }

  "VariationChanges.controllingBody" - {

    "must be false when nothing in the controlling body has changed" in {
      VariationChanges.controllingBody(loadedControllingBody) mustBe false
    }

    "must be true when the controlling body business name changes" in {
      val answers = loadedControllingBody
        .set(ControllingBodyBusinessNamePage, "Updated Controlling Body")
        .success
        .value

      VariationChanges.controllingBody(answers) mustBe true
    }

    "must be true when the controlling body trading name changes" in {
      val answers = loadedControllingBody
        .set(ControllingBodyTradingNamePage, "Updated Trading Name")
        .success
        .value

      VariationChanges.controllingBody(answers) mustBe true
    }

    "must be false when the business name is changed back to its original value" in {
      val answers = loadedControllingBody
        .set(ControllingBodyBusinessNamePage, "Updated Controlling Body")
        .success
        .value
        .set(ControllingBodyBusinessNamePage, "Original Controlling Body")
        .success
        .value

      VariationChanges.controllingBody(answers) mustBe false
    }

    "must be true when an existing controlling body trading name is removed" in {
      val answers = loadedControllingBody
        .remove(ControllingBodyTradingNamePage)
        .success
        .value

      VariationChanges.controllingBody(answers) mustBe true
    }

    "must be false when only frontend flags change" in {
      val answers = loadedControllingBody
        .set(ControllingBodyChangesPage, true)
        .success
        .value
        .set(ControllingBodySubmittedPage, true)
        .success
        .value

      VariationChanges.controllingBody(answers) mustBe false
    }

    "must be true when the representative member becomes the controlling body" in {
      val answers = loadedControllingBody
        .set(ControllingBodyIsRepMemSameAsCbPage, true)
        .success
        .value

      VariationChanges.controllingBody(answers) mustBe true
    }
  }

  "VariationChanges.licencesPremises" - {

    "must be false when nothing changes" in {
      VariationChanges.licencesPremises(loadedLicences) mustBe false
    }

    "must be true when something changes" in {
      VariationChanges.licencesPremises(loadedLicences.set(LicenceBingoPage, true).success.value) mustBe true
    }

    "must be true when a licence is removed" in {
      VariationChanges.licencesPremises(loadedLicences.remove(LicenceBingoPage).success.value) mustBe true
    }

    "must be false when a licence is changed back to the original" in {
      val answers = loadedLicences.set(LicenceBingoPage, true).success.value.set(LicenceBingoPage, false).success.value

      VariationChanges.licencesPremises(answers) mustBe false
    }

    "must be false when only the online/by post flag is changed" in {
      VariationChanges.licencesPremises(loadedLicences.set(LicencesPremisesPage, LicencesAndPremisesRadioOptions.Online).success.value) mustBe false
    }
  }

  "VariationChanges.returnPeriods" - {

    val cases: Seq[(String, UserAnswers => Try[UserAnswers], Option[ReturnPeriodsChange])] = Seq(
      ("switching non-standard to standard",
       _.set(NonStandardReturnPeriodsPage, NonStandardReturnPeriodsOptions.SwitchToStandard),
       Some(ReturnPeriodsChange.CeaseNonStandard)
      ),
      ("not in last period, switching to standard",
       _.set(NonStandardNotLastReturnPeriodsYesNoPage, true),
       Some(ReturnPeriodsChange.CeaseNonStandard)
      ),
      ("not submitted, switching to standard",
       _.set(NonStandardNotSubmittedReturnPeriodsPage, NonStandardNotSubmittedReturnPeriodsOptions.SwitchToStandard),
       Some(ReturnPeriodsChange.CeaseNonStandard)
      ),
      ("changing the standard months",
       _.set(StandardReturnPeriodsPage, StandardReturnPeriodsOptions.ChangeMonthsStandardPeriodCover),
       Some(ReturnPeriodsChange.ChangeStandard)
      ),
      ("no periods set, choosing standard", _.set(ReturnPeriodsChoicePage, NoReturnPeriodsSet.Standard), Some(ReturnPeriodsChange.ChangeStandard)),
      ("switching standard to non-standard",
       _.set(StandardReturnPeriodsPage, StandardReturnPeriodsOptions.SwitchToNonStandard),
       Some(ReturnPeriodsChange.ChangeNonStandard)
      ),
      ("keeping non-standard and changing the dates",
       _.set(NonStandardReturnPeriodsPage, NonStandardReturnPeriodsOptions.KeepNonStandardAndChangeDates),
       Some(ReturnPeriodsChange.ChangeNonStandard)
      ),
      ("not submitted, changing non-standard",
       _.set(NonStandardNotSubmittedReturnPeriodsPage, NonStandardNotSubmittedReturnPeriodsOptions.ChangeNonStandard),
       Some(ReturnPeriodsChange.ChangeNonStandard)
      ),
      ("no periods set, choosing non-standard",
       _.set(ReturnPeriodsChoicePage, NoReturnPeriodsSet.Nonstandard),
       Some(ReturnPeriodsChange.ChangeNonStandard)
      ),
      ("keeping the standard periods", _.set(StandardReturnPeriodsPage, StandardReturnPeriodsOptions.KeepStandardReturnPeriod), None),
      ("keeping non-standard", _.set(NonStandardReturnPeriodsPage, NonStandardReturnPeriodsOptions.KeepNonStandard), None),
      ("in the last period, not switching", _.set(NonStandardNotLastReturnPeriodsYesNoPage, false), None),
      ("not submitted, keeping non-standard",
       _.set(NonStandardNotSubmittedReturnPeriodsPage, NonStandardNotSubmittedReturnPeriodsOptions.KeepNonStandard),
       None
      )
    )

    cases.foreach { case (journey, answer, expected) =>
      s"must be $expected when $journey" in {
        VariationChanges.returnPeriods(answer(loadedPeriods).success.value) mustBe expected
      }
    }

    "must be None when nothing was answered" in {
      VariationChanges.returnPeriods(loadedPeriods) mustBe None
    }

    "must cease non-standard periods when a switch to standard follows changing the dates" in {
      val answers = loadedPeriods
        .set(NonStandardReturnPeriodsPage, NonStandardReturnPeriodsOptions.KeepNonStandardAndChangeDates)
        .success
        .value
        .set(NonStandardNotLastReturnPeriodsYesNoPage, true)
        .success
        .value

      VariationChanges.returnPeriods(answers) mustBe Some(ReturnPeriodsChange.CeaseNonStandard)
    }
  }

  "VariationChanges.mtgTradingDetails" - {

    "must be false when nothing in the trading details has changed" in {
      VariationChanges.tradingDetails(loadedTradingDetails) mustBe false
    }

    "must be true when the unsubmitted previous reg numbers are non empty" in {
      val answers = loadedTradingDetails
        .set(
          UnsubmittedPreviousRegNumbersPage,
          Seq("reg1", "reg2")
        )
        .success
        .value

      VariationChanges.tradingDetails(answers) mustBe true
    }

    "must be true when isSeasonalBusiness in the section changed" in {
      val answers = loadedTradingDetails.set(IsSeasonalBusinessPage, false).success.value

      VariationChanges.tradingDetails(answers) mustBe true
    }

    "must be true when previousRegistrationNumbers in the section changed" in {
      val answers = loadedTradingDetails.set(PreviousRegistrationNumbersListPage, Seq("new1", "new2")).success.value

      VariationChanges.tradingDetails(answers) mustBe true
    }

    "must be true when associatedRegistrationNumbers in the section changed" in {
      val answers = loadedTradingDetails.set(AssociatedRegistrationNumbersPage, Seq("new1", "new2")).success.value

      VariationChanges.tradingDetails(answers) mustBe true
    }

    "must be false when the page is changed back to the loaded value" in {
      val answers = loadedTradingDetails
        .set(IsSeasonalBusinessPage, false)
        .success
        .value
        .set(IsSeasonalBusinessPage, true)
        .success
        .value

      VariationChanges.tradingDetails(answers) mustBe false
    }

    "must be true when a loaded field is removed" in {
      val answers = loadedTradingDetails.remove(IsSeasonalBusinessPage).success.value

      VariationChanges.tradingDetails(answers) mustBe true
    }

    "must be true when a field is added to trading details that hasn't been loaded with it" in {
      val answers = LoadedSectionDetails(
        mgdRegNumber,
        Json.obj(
          "mgdTradeDetailsSection" -> Json.obj(
            "mgdRegNum" -> mgdRegNumber,
            "previousRegNumbersSection" -> Json.obj(
              "previousRegistrationNumbers" -> Seq(".sa.sad.asd.")
            ),
            "associatedRegNumbersSection" -> Json.obj(
              "associatedRegistrationNumbers" -> Seq(".sa.sad.asd.")
            )
          )
        ),
        TradingDetailsSection
      ).set(IsSeasonalBusinessPage, true).success.value

      VariationChanges.tradingDetails(answers) mustBe true
    }
  }

  "VariationChanges.partners" - {
    val answers = UserAnswersExtension.answers()

    "must be false if no existing partners have changed" in {
      VariationChanges.partners(answers) mustBe false
    }

    "must be false if we change to the original" in {
      val changedAnswers = (for {
        a1 <- UserAnswersExtension.answers().set(PartnerDetailsTradingNamePage("0100017841"), "New Trading Name")
        a2 <- a1.set(PartnerDetailsTradingNamePage("0100017841"), "Corporate Trading Name")
      } yield a2).success.value

      VariationChanges.partners(changedAnswers) mustBe false
    }

    "must be true if existing partners have changed" in {
      val changedAnswers = answers.set(PartnerDetailsTradingNamePage("0100017841"), "New Trading Name").success.value
      VariationChanges.partners(changedAnswers) mustBe true
    }

    "must be false if we haven't finished adding a new partner" in {
      val changedAnswers = UserAnswersExtension.answers(newPartners)
      VariationChanges.partners(changedAnswers) mustBe false
    }

    "must be true if we have finished adding a new partner" in {
      val changedAnswers = UserAnswersExtension
        .answers(newPartners)
        .set(PartnerDetailsAddPartnerCompletedPage(0), true)
        .success
        .value

      VariationChanges.partners(changedAnswers) mustBe true
    }

  }

  "VariationChanges.whole" - {

    "must be true when anything in the section changed" in {
      val answers = loadedBusinessName.set(TradingNamePage, "New Trading").success.value

      VariationChanges.whole(answers, BusinessNameSection) mustBe true
    }

    "must be false when a change is in another section" in {
      val answers = loadedBusinessName.set(TradingNamePage, "New Trading").success.value

      VariationChanges.whole(answers, BusinessContactDetailsSection) mustBe false
    }
  }

  "VariationChanges.parts" - {

    "must be true when one of the pages changed" in {
      val answers = loadedBusinessName.set(BusinessNamePage, "New Co Ltd").success.value

      VariationChanges.parts(answers, BusinessNameSection, SoleProprietorPage, BusinessNamePage) mustBe true
    }

    "must be false when only another page in the same section changed" in {
      val answers = loadedBusinessName.set(TradingNamePage, "New Trading").success.value

      VariationChanges.parts(answers, BusinessNameSection, SoleProprietorPage, BusinessNamePage) mustBe false
    }

    "must be true when one of the pages was removed" in {
      val answers = loadedBusinessName.remove(TradingNamePage).success.value

      VariationChanges.parts(answers, BusinessNameSection, TradingNamePage) mustBe true
    }

    "must be true when one of the pages was added to a section loaded without it" in {
      val answers =
        LoadedSectionDetails(mgdRegNumber, Json.obj("businessNameSection" -> Json.obj("businessName" -> "Original Co Ltd")), BusinessNameSection)
          .set(TradingNamePage, "New Trading")
          .success
          .value

      VariationChanges.parts(answers, BusinessNameSection, TradingNamePage) mustBe true
    }

    "must be false when the page is changed back to the loaded value" in {
      val answers = loadedBusinessName
        .set(TradingNamePage, "New Trading")
        .success
        .value
        .set(TradingNamePage, "Original Trading")
        .success
        .value

      VariationChanges.parts(answers, BusinessNameSection, TradingNamePage) mustBe false
    }
  }
}
