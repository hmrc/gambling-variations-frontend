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

package viewmodels.checkAnswers.groupmemberdetails

import base.SpecBase
import models.licencespremises.LicencesAndPremisesRadioOptions.{ByPost, Online}
import models.licencespremises.{OtherLicencesAndPermitsGB, OtherLicencesAndPermitsNI}
import models.{Address, BusinessTradeClass, UserAnswers}
import org.jsoup.Jsoup
import pages.groupmemberdetails.*
import play.api.Application
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.{Content, Text}
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.{SummaryList, SummaryListRow}

import java.time.LocalDate

class CheckGroupMemberDetailsViewModelSpec extends SpecBase {

  private val application: Application = applicationBuilder().build()
  private implicit val msgs: Messages = messages(application)

  private val address = Address("18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), None)

  // A member incorporated in the UK with every detail given, and licences that cover all of its premises
  private val completeMember = CheckGroupMemberDetailsViewModel(
    businessName            = Some("Group Member Ltd"),
    addTradingName          = Some(true),
    tradingName             = Some("Member Traders"),
    dateOfJoining           = Some(LocalDate.of(2026, 7, 27)),
    isUkIncorporated        = Some(true),
    dateOfIncorporation     = Some(LocalDate.of(2000, 1, 1)),
    crn                     = Some("CR345678"),
    addUtr                  = Some(true),
    utr                     = Some("1234567890"),
    addVrn                  = Some(true),
    vrn                     = Some("123456789"),
    address                 = Some(address),
    phoneNumber             = Some("0191 123 4567"),
    mobilePhoneNumber       = Some("07890 123 456"),
    addFaxNumber            = Some(true),
    faxNumber               = Some("020 7844 4444"),
    addEmailAddress         = Some(true),
    emailAddress            = Some("abc.def@gmail.com"),
    tradeClass              = Some(BusinessTradeClass.Casino),
    addPreviousRegNumbers   = Some(true),
    previousRegNumbers      = Seq("XWM00000000001", "XWM00000000002"),
    addAssociatedRegNumbers = Some(true),
    associatedRegNumbers    = Seq("XWM00000000003"),
    addLicenceNumber        = Some(true),
    licenceNumber           = Some("000-123456-R-123456-001"),
    isPubTenant             = Some(false),
    licencesAndPermitsGB    = Some(Seq(OtherLicencesAndPermitsGB.clubGaming)),
    licencesAndPermitsNI    = Some(Seq.empty),
    hasPremisesNotCovered   = Some(false)
  )

  // A member with nothing given yet
  private val emptyMember = CheckGroupMemberDetailsViewModel()

  private val change: Content = Text(msgs("site.change"))

  private def key(name: String): String = msgs(s"checkGroupMemberDetails.$name")

  private def keys(list: SummaryList): Seq[String] = list.rows.map(_.key.content.asInstanceOf[Text].value)

  private def rowFor(list: SummaryList, name: String): SummaryListRow = list.rows.find(_.key.content == Text(key(name))).value

  private def valueHtml(row: SummaryListRow): String = row.value.content.asHtml.toString

  private def valueText(row: SummaryListRow): String = Jsoup.parse(valueHtml(row)).text()

  private def valueLink(row: SummaryListRow): Option[String] = Option(Jsoup.parse(valueHtml(row)).selectFirst("a")).map(_.attr("href"))

  private def actionTexts(row: SummaryListRow): Seq[Content] = row.actions.toSeq.flatMap(_.items.map(_.content))

  private def hrefs(row: SummaryListRow): Seq[String] = row.actions.toSeq.flatMap(_.items.map(_.href))

  private def hiddenTexts(row: SummaryListRow): Seq[String] = row.actions.toSeq.flatMap(_.items.flatMap(_.visuallyHiddenText))

  private def allRows(viewModel: CheckGroupMemberDetailsViewModel): Seq[SummaryListRow] =
    viewModel.businessDetails.rows ++ viewModel.addressDetails.rows ++ viewModel.contactDetails.rows ++ viewModel.tradingDetails.rows ++
      viewModel.licencesAndPremisesDetails.rows

  "CheckGroupMemberDetailsViewModel" - {

    "for a member with every detail given" - {

      "must not be missing any mandatory details" in {
        completeMember.isMissingMandatoryDetails mustBe false
      }

      "must show the business details rows in order, without the group's representative member" in {
        keys(completeMember.businessDetails) mustEqual Seq(
          key("businessName"),
          key("addTradingName"),
          key("tradingName"),
          key("dateOfJoining"),
          key("isIncorporated"),
          key("dateOfIncorporation"),
          key("companyRegNumber"),
          key("addUtr"),
          key("utr"),
          key("addVat"),
          key("vat")
        )
      }

      "must show the contact details rows in order" in {
        keys(completeMember.contactDetails) mustEqual Seq(
          key("contactNumbers"),
          key("addFaxNumber"),
          key("faxNumber"),
          key("addEmailAddress"),
          key("emailAddress")
        )
      }

      "must show the trading details rows in order" in {
        keys(completeMember.tradingDetails) mustEqual Seq(
          key("tradeClass"),
          key("addPreviousRegNumbers"),
          key("previousRegNumbers"),
          key("addAssociatedRegNumbers"),
          key("associatedRegNumbers")
        )
      }

      "must show the licences and premises rows in order" in {
        keys(completeMember.licencesAndPremisesDetails) mustEqual Seq(
          key("addLicenceNumber"),
          key("licenceNumber"),
          key("pubTenant"),
          key("licencesAndPermitsGB"),
          key("licencesAndPermitsNI"),
          key("premisesNotCovered")
        )
      }

      "must show the answers" in {
        valueText(rowFor(completeMember.businessDetails, "businessName")) mustEqual "Group Member Ltd"
        valueText(rowFor(completeMember.businessDetails, "addTradingName")) mustEqual msgs("site.yes")
        valueText(rowFor(completeMember.businessDetails, "dateOfJoining")) mustEqual "27 Jul 2026"
        valueText(rowFor(completeMember.businessDetails, "dateOfIncorporation")) mustEqual "1 Jan 2000"
        valueText(rowFor(completeMember.addressDetails, "address")) mustEqual "18 Arundel Mews Worthing BN11 5RG"
        valueText(rowFor(completeMember.contactDetails, "contactNumbers")) mustEqual
          s"${key("contactNumbers.phoneNumber")} 0191 123 4567 ${key("contactNumbers.mobilePhoneNumber")} 07890 123 456"
        valueText(rowFor(completeMember.tradingDetails, "tradeClass")) mustEqual msgs("businessTradeClass.casino")
        valueText(rowFor(completeMember.tradingDetails, "previousRegNumbers")) mustEqual "XWM00000000001 XWM00000000002"
        valueText(rowFor(completeMember.licencesAndPremisesDetails, "pubTenant")) mustEqual msgs("site.no")
        valueText(rowFor(completeMember.licencesAndPremisesDetails, "licencesAndPermitsGB")) mustEqual
          msgs("otherLicencesAndPermitsGB.option.clubGaming")
        valueText(rowFor(completeMember.licencesAndPremisesDetails, "licencesAndPermitsNI")) mustEqual
          msgs("otherLicencesAndPermitsNI.option.none")
      }

      "must give every row a Change link to # and no Remove link" in {
        allRows(completeMember).foreach { row =>
          actionTexts(row) mustEqual Seq(change)
          hrefs(row) mustEqual Seq("#")
        }
      }

      "must give each Change link the hidden text of its row" in {
        hiddenTexts(rowFor(completeMember.businessDetails, "tradingName")) mustEqual Seq(key("tradingName.hidden"))
        hiddenTexts(rowFor(completeMember.licencesAndPremisesDetails, "pubTenant")) mustEqual Seq(key("pubTenant.hidden"))
      }

      "must continue to #" in {
        completeMember.continueUrl mustEqual "#"
      }
    }

    "for a member incorporated outside the UK" - {

      val member = completeMember.copy(
        isUkIncorporated       = Some(false),
        countryOfIncorporation = Some("France"),
        foreignCorporateRef    = Some("FR123")
      )

      "must show country of incorporation and foreign corporate reference in place of the UK incorporation details" in {
        keys(member.businessDetails).slice(4, 7) mustEqual Seq(key("isIncorporated"), key("countryOfIncorporation"), key("foreignCorporateRef"))
        keys(member.businessDetails) must not contain key("dateOfIncorporation")
        keys(member.businessDetails) must not contain key("companyRegNumber")
      }

      "must be missing a mandatory detail without its foreign corporate reference" in {
        member.copy(foreignCorporateRef = None).isMissingMandatoryDetails mustBe true
      }
    }

    "when the incorporation question has not been answered" - {

      "must show neither set of incorporation details" in {
        val rowKeys = keys(emptyMember.businessDetails)
        Seq("countryOfIncorporation", "foreignCorporateRef", "dateOfIncorporation", "companyRegNumber").foreach { name =>
          rowKeys must not contain key(name)
        }
      }
    }

    "when mandatory details are missing" - {

      "must be missing mandatory details" in {
        emptyMember.isMissingMandatoryDetails mustBe true
      }

      "must show a link to # to add each detail that has text for one, without a Change link" in {
        Seq(
          emptyMember.businessDetails -> "businessName",
          emptyMember.businessDetails -> "dateOfJoining",
          emptyMember.businessDetails -> "isIncorporated",
          emptyMember.addressDetails  -> "address",
          emptyMember.contactDetails  -> "contactNumbers",
          emptyMember.tradingDetails  -> "tradeClass"
        ).foreach { case (list, name) =>
          val row = rowFor(list, name)
          valueText(row) mustEqual key(s"$name.add")
          valueLink(row).value mustEqual "#"
          row.actions mustBe empty
        }
      }

      "must show a licence answer as not provided, with a Change link" in {
        Seq("pubTenant", "licencesAndPermitsGB", "licencesAndPermitsNI", "provideAddresses").foreach { name =>
          val row = rowFor(emptyMember.licencesAndPremisesDetails, name)
          valueText(row) mustEqual msgs("site.notProvided")
          actionTexts(row) mustEqual Seq(change)
        }
      }

      "must count each mandatory detail" in {
        Seq(
          completeMember.copy(businessName          = None),
          completeMember.copy(dateOfJoining         = None),
          completeMember.copy(isUkIncorporated      = None),
          completeMember.copy(dateOfIncorporation   = None),
          completeMember.copy(crn                   = None),
          completeMember.copy(address               = None),
          completeMember.copy(phoneNumber           = None, mobilePhoneNumber = None),
          completeMember.copy(tradeClass            = None),
          completeMember.copy(tradeClass            = Some(BusinessTradeClass.Other)),
          completeMember.copy(isPubTenant           = None),
          completeMember.copy(licencesAndPermitsGB  = None),
          completeMember.copy(licencesAndPermitsNI  = None),
          completeMember.copy(hasPremisesNotCovered = None),
          completeMember.copy(hasPremisesNotCovered = Some(true))
        ).foreach(_.isMissingMandatoryDetails mustBe true)
      }

      "must not count a missing optional detail" in {
        completeMember
          .copy(addTradingName = None, tradingName = None, utr = None, vrn = None, faxNumber = None, emailAddress = None)
          .isMissingMandatoryDetails mustBe false
      }

      "must not count a missing contact number when the other one is given" in {
        completeMember.copy(phoneNumber = None).isMissingMandatoryDetails mustBe false
      }
    }

    "for screener questions" - {

      val screeners = Seq(
        "addTradingName"          -> ((m: CheckGroupMemberDetailsViewModel) => m.businessDetails),
        "addUtr"                  -> ((m: CheckGroupMemberDetailsViewModel) => m.businessDetails),
        "addVat"                  -> ((m: CheckGroupMemberDetailsViewModel) => m.businessDetails),
        "addFaxNumber"            -> ((m: CheckGroupMemberDetailsViewModel) => m.contactDetails),
        "addEmailAddress"         -> ((m: CheckGroupMemberDetailsViewModel) => m.contactDetails),
        "addPreviousRegNumbers"   -> ((m: CheckGroupMemberDetailsViewModel) => m.tradingDetails),
        "addAssociatedRegNumbers" -> ((m: CheckGroupMemberDetailsViewModel) => m.tradingDetails),
        "addLicenceNumber"        -> ((m: CheckGroupMemberDetailsViewModel) => m.licencesAndPremisesDetails)
      )

      "must show each skipped screener as not provided, with a Change link" in {
        screeners.foreach { case (name, list) =>
          val row = rowFor(list(emptyMember), name)
          valueText(row) mustEqual msgs("site.notProvided")
          actionTexts(row) mustEqual Seq(change)
          hiddenTexts(row) mustEqual Seq(key(s"$name.hidden"))
        }
      }

      "must show the optional details as not provided when their screeners were skipped" in {
        Seq(
          emptyMember.businessDetails            -> "tradingName",
          emptyMember.businessDetails            -> "utr",
          emptyMember.businessDetails            -> "vat",
          emptyMember.contactDetails             -> "faxNumber",
          emptyMember.contactDetails             -> "emailAddress",
          emptyMember.tradingDetails             -> "previousRegNumbers",
          emptyMember.tradingDetails             -> "associatedRegNumbers",
          emptyMember.licencesAndPremisesDetails -> "licenceNumber"
        ).foreach { case (list, name) =>
          valueText(rowFor(list, name)) mustEqual msgs("site.notProvided")
        }
      }

      "must hide the optional details whose screeners were answered no" in {
        val declined = completeMember.copy(
          addTradingName          = Some(false),
          addUtr                  = Some(false),
          addVrn                  = Some(false),
          addFaxNumber            = Some(false),
          addEmailAddress         = Some(false),
          addPreviousRegNumbers   = Some(false),
          addAssociatedRegNumbers = Some(false),
          addLicenceNumber        = Some(false)
        )

        val rowKeys = allRows(declined).map(_.key.content.asInstanceOf[Text].value)
        Seq("tradingName", "utr", "vat", "faxNumber", "emailAddress", "previousRegNumbers", "associatedRegNumbers", "licenceNumber").foreach { name =>
          rowKeys must not contain key(name)
        }
        screeners.foreach { case (name, list) =>
          valueText(rowFor(list(declined), name)) mustEqual msgs("site.no")
        }
      }
    }

    "for the trade class" - {

      "must show the description of business activity when the trade class is Other" in {
        val member = completeMember.copy(tradeClass = Some(BusinessTradeClass.Other), businessActivity = Some("Bingo halls"))

        keys(member.tradingDetails).take(2) mustEqual Seq(key("tradeClass"), key("businessActivity"))
        valueText(rowFor(member.tradingDetails, "businessActivity")) mustEqual "Bingo halls"
        member.isMissingMandatoryDetails mustBe false
      }

      "must show a link to add the description of business activity when it is missing" in {
        val member = completeMember.copy(tradeClass = Some(BusinessTradeClass.Other))

        valueText(rowFor(member.tradingDetails, "businessActivity")) mustEqual key("businessActivity.add")
      }

      "must not show the description of business activity for any other trade class" in {
        keys(completeMember.tradingDetails) must not contain key("businessActivity")
      }
    }

    "for licences and premises" - {

      "must not ask about premises when the licences cover all premises" in {
        val rowKeys = keys(completeMember.licencesAndPremisesDetails)
        rowKeys must not contain key("provideAddresses")
        rowKeys must not contain key("addressesOnline")
        completeMember.showSendByPost mustBe false
      }

      "must not ask about premises not covered when there are no licences or permits" in {
        val member = completeMember.copy(
          licenceNumber         = None,
          isPubTenant           = Some(false),
          licencesAndPermitsGB  = Some(Seq(OtherLicencesAndPermitsGB.noOtherLicencesAndPermits)),
          licencesAndPermitsNI  = Some(Seq(OtherLicencesAndPermitsNI.noOtherLicencesAndPermits)),
          hasPremisesNotCovered = None,
          provideAddresses      = Some(ByPost)
        )

        keys(member.licencesAndPremisesDetails) must not contain key("premisesNotCovered")
        valueText(rowFor(member.licencesAndPremisesDetails, "licencesAndPermitsGB")) mustEqual msgs("otherLicencesAndPermitsGB.option.none")
        member.isMissingMandatoryDetails mustBe false
      }

      "must show the count of premises given online" in {
        val member = completeMember.copy(hasPremisesNotCovered = Some(true), provideAddresses = Some(Online), premisesCount = 20)

        keys(member.licencesAndPremisesDetails).takeRight(2) mustEqual Seq(key("provideAddresses"), key("addressesOnline"))
        valueText(rowFor(member.licencesAndPremisesDetails, "provideAddresses")) mustEqual key("provideAddresses.online")
        valueText(rowFor(member.licencesAndPremisesDetails, "addressesOnline")) mustEqual "20 premises"
        member.showSendByPost mustBe false
        member.isMissingMandatoryDetails mustBe false
      }

      "must show zero premises when none are given online" in {
        val member = completeMember.copy(hasPremisesNotCovered = Some(true), provideAddresses = Some(Online))

        valueText(rowFor(member.licencesAndPremisesDetails, "addressesOnline")) mustEqual "0 premises"
      }

      "must show how to send premises by post" in {
        val member = completeMember.copy(hasPremisesNotCovered = Some(true), provideAddresses = Some(ByPost))

        valueText(rowFor(member.licencesAndPremisesDetails, "provideAddresses")) mustEqual key("provideAddresses.byPost")
        keys(member.licencesAndPremisesDetails) must not contain key("addressesOnline")
        member.showSendByPost mustBe true
      }
    }

    "when built from the answers of a new member" - {

      val index = 0

      "must read the details that can be held for a new member" in {
        val answers = UserAnswers("id")
          .set(MemberDetailsBusinessNamePage(index), "Group Member Ltd")
          .flatMap(_.set(TradingNameForGroupMemberPage(index), true))
          .flatMap(_.set(MemberDetailsTradingNamePage(index), "Member Traders"))
          .flatMap(_.set(MemberDetailsDateOfJoiningPage(index), LocalDate.of(2026, 7, 27)))
          .flatMap(_.set(MemberDetailsIsUkIncorporatedPage(index), false))
          .flatMap(_.set(MemberDetailsCountryOfIncorporationPage(index), "France"))
          .flatMap(_.set(MemberDetailsForeignCorporateRefPage(index), "FR123"))
          .flatMap(_.set(GroupMemberUtrScreenerPage(index), true))
          .flatMap(_.set(MemberDetailsUtrPage(index), "1234567890"))
          .flatMap(_.set(GroupMemberVatScreenerPage(index), true))
          .flatMap(_.set(MemberDetailsVrnPage(index), "123456789"))
          .flatMap(_.set(MemberDetailsLicenceHeldByLandlordPage(index), true))
          .success
          .value

        CheckGroupMemberDetailsViewModel.from(answers, index) mustEqual CheckGroupMemberDetailsViewModel(
          businessName           = Some("Group Member Ltd"),
          addTradingName         = Some(true),
          tradingName            = Some("Member Traders"),
          dateOfJoining          = Some(LocalDate.of(2026, 7, 27)),
          isUkIncorporated       = Some(false),
          countryOfIncorporation = Some("France"),
          foreignCorporateRef    = Some("FR123"),
          addUtr                 = Some(true),
          utr                    = Some("1234567890"),
          addVrn                 = Some(true),
          vrn                    = Some("123456789"),
          isPubTenant            = Some(true)
        )
      }

      "must not read the details of another new member" in {
        val answers = UserAnswers("id")
          .set(MemberDetailsBusinessNamePage(index), "Group Member Ltd")
          .flatMap(_.set(MemberDetailsBusinessNamePage(index + 1), "Other Member Ltd"))
          .success
          .value

        CheckGroupMemberDetailsViewModel.from(answers, index) mustEqual CheckGroupMemberDetailsViewModel(businessName = Some("Group Member Ltd"))
        CheckGroupMemberDetailsViewModel.from(answers, index + 1) mustEqual CheckGroupMemberDetailsViewModel(businessName = Some("Other Member Ltd"))
      }

      "must treat a blank answer as missing" in {
        val answers = UserAnswers("id").set(MemberDetailsBusinessNamePage(index), "  ").success.value

        CheckGroupMemberDetailsViewModel.from(answers, index).businessName mustBe None
      }
    }
  }
}
