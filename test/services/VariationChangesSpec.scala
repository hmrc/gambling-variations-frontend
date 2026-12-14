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
import models.{Address, ContactNumber, UserAnswers}
import org.scalatest.TryValues
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import pages.businessaddress.*
import pages.businessname.{BusinessNamePage, BusinessNameSection, SoleProprietorPage, TradingNamePage}
import pages.contactdetails.*
import pages.tradingdetails.associatedregnumbers.AssociatedRegistrationNumbersPage
import pages.tradingdetails.{IsSeasonalBusinessPage, TradingDetailsSection}
import pages.tradingdetails.previousregnumbers.{PreviousRegistrationNumbersListPage, UnsubmittedPreviousRegNumbersPage}
import play.api.libs.json.{JsObject, Json}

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
            "mgdRegNum"          -> mgdRegNumber,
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
}
