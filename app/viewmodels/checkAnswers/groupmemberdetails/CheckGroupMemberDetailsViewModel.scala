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

import models.licencespremises.LicencesAndPremisesRadioOptions.{ByPost, Online}
import models.licencespremises.{LicencesAndPremisesRadioOptions, OtherLicencesAndPermitsGB, OtherLicencesAndPermitsNI}
import models.{Address, BusinessTradeClass, UserAnswers}
import pages.QuestionPage
import pages.groupmemberdetails.*
import play.api.i18n.Messages
import play.twirl.api.HtmlFormat
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.{Content, HtmlContent, Text}
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.{SummaryList, SummaryListRow}
import utils.AddressFormatter
import utils.DateTimeFormats.shortDateDisplay
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

import java.time.LocalDate

/** Check your group member details, for a group member that is being added. Every screener question is shown, with "Not provided" when it was
  * skipped, and an optional detail is hidden once its screener has been answered no. A missing mandatory detail is shown as a link to add it.
  *
  * A list of licences and permits holds the licences that were selected. An empty list is the answer that there are no other licences and permits.
  */
case class CheckGroupMemberDetailsViewModel(
  businessName: Option[String] = None,
  addTradingName: Option[Boolean] = None,
  tradingName: Option[String] = None,
  dateOfJoining: Option[LocalDate] = None,
  isUkIncorporated: Option[Boolean] = None,
  countryOfIncorporation: Option[String] = None,
  foreignCorporateRef: Option[String] = None,
  dateOfIncorporation: Option[LocalDate] = None,
  crn: Option[String] = None,
  addUtr: Option[Boolean] = None,
  utr: Option[String] = None,
  addVrn: Option[Boolean] = None,
  vrn: Option[String] = None,
  address: Option[Address] = None,
  phoneNumber: Option[String] = None,
  mobilePhoneNumber: Option[String] = None,
  addFaxNumber: Option[Boolean] = None,
  faxNumber: Option[String] = None,
  addEmailAddress: Option[Boolean] = None,
  emailAddress: Option[String] = None,
  tradeClass: Option[BusinessTradeClass] = None,
  businessActivity: Option[String] = None,
  addPreviousRegNumbers: Option[Boolean] = None,
  previousRegNumbers: Seq[String] = Seq.empty,
  addAssociatedRegNumbers: Option[Boolean] = None,
  associatedRegNumbers: Seq[String] = Seq.empty,
  addLicenceNumber: Option[Boolean] = None,
  licenceNumber: Option[String] = None,
  isPubTenant: Option[Boolean] = None,
  licencesAndPermitsGB: Option[Seq[OtherLicencesAndPermitsGB]] = None,
  licencesAndPermitsNI: Option[Seq[OtherLicencesAndPermitsNI]] = None,
  hasPremisesNotCovered: Option[Boolean] = None,
  provideAddresses: Option[LicencesAndPremisesRadioOptions] = None,
  premisesCount: Int = 0
) {

  import CheckGroupMemberDetailsViewModel.*

  private val showUkIncorporation: Boolean = isUkIncorporated.contains(true)
  private val showNonUkIncorporation: Boolean = isUkIncorporated.contains(false)

  private val heldLicencesAndPermitsGB: Seq[OtherLicencesAndPermitsGB] =
    licencesAndPermitsGB.getOrElse(Seq.empty).filterNot(_ == OtherLicencesAndPermitsGB.noOtherLicencesAndPermits)

  private val heldLicencesAndPermitsNI: Seq[OtherLicencesAndPermitsNI] =
    licencesAndPermitsNI.getOrElse(Seq.empty).filterNot(_ == OtherLicencesAndPermitsNI.noOtherLicencesAndPermits)

  // The premises not covered question is only asked when the member has some kind of licence or permit
  private val hasLicencesOrPermits: Boolean =
    licenceNumber.isDefined || isPubTenant.contains(true) || heldLicencesAndPermitsGB.nonEmpty || heldLicencesAndPermitsNI.nonEmpty

  // Premises must be provided if there are no licences or permits, or if these do not cover all premises
  private val isPremisesDetailsRequired: Boolean = !hasLicencesOrPermits || hasPremisesNotCovered.contains(true)

  val showSendByPost: Boolean = isPremisesDetailsRequired && provideAddresses.contains(ByPost)

  private val businessNameDetail = MandatoryDetail.text("businessName", businessName)

  private val dateOfJoiningDetail = MandatoryDetail.date("dateOfJoining", dateOfJoining)

  private val isUkIncorporatedDetail = MandatoryDetail("isIncorporated", isUkIncorporated.map(answer => messages => Text(yesNo(answer)(messages))))

  private val countryOfIncorporationDetail =
    Option.when(showNonUkIncorporation)(MandatoryDetail.text("countryOfIncorporation", countryOfIncorporation))

  private val foreignCorporateRefDetail =
    Option.when(showNonUkIncorporation)(MandatoryDetail.text("foreignCorporateRef", foreignCorporateRef))

  private val dateOfIncorporationDetail =
    Option.when(showUkIncorporation)(MandatoryDetail.date("dateOfIncorporation", dateOfIncorporation))

  private val crnDetail = Option.when(showUkIncorporation)(MandatoryDetail.text("companyRegNumber", crn))

  private val addressDetail =
    MandatoryDetail(
      "address",
      address.map(value => _ => HtmlContent(AddressFormatter.format(value).map(HtmlFormat.escape).mkString("<br>")))
    )

  private val contactNumbersDetail =
    MandatoryDetail(
      "contactNumbers",
      Option.when(phoneNumber.isDefined || mobilePhoneNumber.isDefined)(messages => contactNumbersContent(messages))
    )

  private val tradeClassDetail =
    MandatoryDetail("tradeClass", tradeClass.map(value => messages => Text(messages(s"businessTradeClass.$value"))))

  private val businessActivityDetail =
    Option.when(tradeClass.contains(BusinessTradeClass.Other))(MandatoryDetail.text("businessActivity", businessActivity))

  // The specification gives no text for a link to add the licence answers, so a missing answer is shown as not provided
  private val pubTenantDetail =
    MandatoryDetail("pubTenant", isPubTenant.map(answer => messages => Text(yesNo(answer)(messages))), hasAddLink = false)

  private val licencesAndPermitsGBDetail =
    MandatoryDetail(
      "licencesAndPermitsGB",
      licencesAndPermitsGB.map { _ => messages =>
        licencesAndPermitsContent(
          heldLicencesAndPermitsGB.map(value => messages(s"otherLicencesAndPermitsGB.option.$value")),
          messages("otherLicencesAndPermitsGB.option.none")
        )
      },
      hasAddLink = false
    )

  private val licencesAndPermitsNIDetail =
    MandatoryDetail(
      "licencesAndPermitsNI",
      licencesAndPermitsNI.map { _ => messages =>
        licencesAndPermitsContent(
          heldLicencesAndPermitsNI.map(value => messages(s"otherLicencesAndPermitsNI.option.$value")),
          messages("otherLicencesAndPermitsNI.option.none")
        )
      },
      hasAddLink = false
    )

  private val premisesNotCoveredDetail =
    Option.when(hasLicencesOrPermits)(
      MandatoryDetail("premisesNotCovered", hasPremisesNotCovered.map(answer => messages => Text(yesNo(answer)(messages))), hasAddLink = false)
    )

  private val provideAddressesDetail =
    Option.when(isPremisesDetailsRequired)(
      MandatoryDetail(
        "provideAddresses",
        provideAddresses.map(value => messages => Text(messages(s"$prefix.provideAddresses.$value"))),
        hasAddLink = false
      )
    )

  // In the order of the rows, so that the first missing detail is the first one the user sees
  private val mandatoryDetails: Seq[MandatoryDetail] =
    Seq(
      Some(businessNameDetail),
      Some(dateOfJoiningDetail),
      Some(isUkIncorporatedDetail),
      countryOfIncorporationDetail,
      foreignCorporateRefDetail,
      dateOfIncorporationDetail,
      crnDetail,
      Some(addressDetail),
      Some(contactNumbersDetail),
      Some(tradeClassDetail),
      businessActivityDetail,
      Some(pubTenantDetail),
      Some(licencesAndPermitsGBDetail),
      Some(licencesAndPermitsNIDetail),
      premisesNotCoveredDetail,
      provideAddressesDetail
    ).flatten

  val isMissingMandatoryDetails: Boolean = mandatoryDetails.exists(_.isMissing)

  // TODO: Go to the group member details list when all mandatory details are given, otherwise to the first missing detail.
  val continueUrl: String = placeholderUrl

  def businessDetails(implicit messages: Messages): SummaryList =
    SummaryListViewModel(
      rows = Seq(
        Some(businessNameDetail.row),
        Some(screenerRow("addTradingName", addTradingName)),
        optionalRow("tradingName", addTradingName, tradingName),
        Some(dateOfJoiningDetail.row),
        Some(isUkIncorporatedDetail.row),
        countryOfIncorporationDetail.map(_.row),
        foreignCorporateRefDetail.map(_.row),
        dateOfIncorporationDetail.map(_.row),
        crnDetail.map(_.row),
        Some(screenerRow("addUtr", addUtr)),
        optionalRow("utr", addUtr, utr),
        Some(screenerRow("addVat", addVrn)),
        optionalRow("vat", addVrn, vrn)
      ).flatten
    )

  def addressDetails(implicit messages: Messages): SummaryList =
    SummaryListViewModel(rows = Seq(addressDetail.row))

  def contactDetails(implicit messages: Messages): SummaryList =
    SummaryListViewModel(
      rows = Seq(
        Some(contactNumbersDetail.row),
        Some(screenerRow("addFaxNumber", addFaxNumber)),
        optionalRow("faxNumber", addFaxNumber, faxNumber),
        Some(screenerRow("addEmailAddress", addEmailAddress)),
        optionalRow("emailAddress", addEmailAddress, emailAddress)
      ).flatten
    )

  def tradingDetails(implicit messages: Messages): SummaryList =
    SummaryListViewModel(
      rows = Seq(
        Some(tradeClassDetail.row),
        businessActivityDetail.map(_.row),
        Some(screenerRow("addPreviousRegNumbers", addPreviousRegNumbers)),
        registrationNumbersRow("previousRegNumbers", addPreviousRegNumbers, previousRegNumbers),
        Some(screenerRow("addAssociatedRegNumbers", addAssociatedRegNumbers)),
        registrationNumbersRow("associatedRegNumbers", addAssociatedRegNumbers, associatedRegNumbers)
      ).flatten
    )

  def licencesAndPremisesDetails(implicit messages: Messages): SummaryList =
    SummaryListViewModel(
      rows = Seq(
        Some(screenerRow("addLicenceNumber", addLicenceNumber)),
        optionalRow("licenceNumber", addLicenceNumber, licenceNumber),
        Some(pubTenantDetail.row),
        Some(licencesAndPermitsGBDetail.row),
        Some(licencesAndPermitsNIDetail.row),
        premisesNotCoveredDetail.map(_.row),
        provideAddressesDetail.map(_.row),
        Option.when(isPremisesDetailsRequired && provideAddresses.contains(Online))(
          changeableRow("addressesOnline", Text(messages(s"$prefix.addressesOnline.value", premisesCount)))
        )
      ).flatten
    )

  private def contactNumbersContent(messages: Messages): Content = {
    def line(labelKey: String, number: Option[String]): String =
      s"${messages(s"$prefix.contactNumbers.$labelKey")}<br>${HtmlFormat.escape(number.getOrElse(messages("site.notProvided")))}"

    HtmlContent(s"${line("phoneNumber", phoneNumber)}<br><br>${line("mobilePhoneNumber", mobilePhoneNumber)}")
  }
}

object CheckGroupMemberDetailsViewModel {

  private val prefix = "checkGroupMemberDetails"

  // TODO: Link each row to the screen that provides its detail.
  private val placeholderUrl = "#"

  // A detail that must be provided before the group member can be submitted. While it is missing, it is shown as a link to add it, or as
  // not provided where there is no text for such a link.
  private final case class MandatoryDetail(key: String, value: Option[Messages => Content], hasAddLink: Boolean = true) {

    val isMissing: Boolean = value.isEmpty

    def row(implicit messages: Messages): SummaryListRow =
      value match {
        case Some(content) =>
          changeableRow(key, content(messages))
        case None if hasAddLink =>
          SummaryListRowViewModel(key = s"$prefix.$key", value = ValueViewModel(HtmlContent(addLink(messages(s"$prefix.$key.add")))))
        case None =>
          changeableRow(key, Text(messages("site.notProvided")))
      }
  }

  private object MandatoryDetail {

    def text(key: String, value: Option[String]): MandatoryDetail =
      MandatoryDetail(key, value.map(text => _ => Text(text)))

    def date(key: String, value: Option[LocalDate]): MandatoryDetail =
      MandatoryDetail(key, value.map(date => _ => Text(shortDateDisplay(date))))
  }

  // A screener question is always shown, with "Not provided" when it was skipped
  private def screenerRow(key: String, answer: Option[Boolean])(implicit messages: Messages): SummaryListRow =
    changeableRow(key, Text(answer.fold(messages("site.notProvided"))(yesNo)))

  // An optional detail is hidden once its screener has been answered no, otherwise it is shown with "Not provided" in place of missing data
  private def optionalRow(key: String, screenerAnswer: Option[Boolean], value: Option[String])(implicit
    messages: Messages
  ): Option[SummaryListRow] =
    Option.unless(screenerAnswer.contains(false)) {
      changeableRow(key, Text(value.getOrElse(messages("site.notProvided"))))
    }

  private def registrationNumbersRow(key: String, screenerAnswer: Option[Boolean], numbers: Seq[String])(implicit
    messages: Messages
  ): Option[SummaryListRow] =
    Option.unless(screenerAnswer.contains(false)) {
      val content =
        if (numbers.isEmpty) Text(messages("site.notProvided"))
        else HtmlContent(numbers.map(HtmlFormat.escape(_).toString).mkString("<br>"))
      changeableRow(key, content)
    }

  private def licencesAndPermitsContent(selectedOptions: Seq[String], noneSelected: String): Content =
    if (selectedOptions.isEmpty) {
      Text(noneSelected)
    } else {
      val items = selectedOptions.sorted.map(option => s"<li>${HtmlFormat.escape(option)}</li>").mkString
      HtmlContent(s"""<ul class="govuk-list govuk-list--bullet">$items</ul>""")
    }

  private def changeableRow(key: String, content: Content)(implicit messages: Messages): SummaryListRow =
    SummaryListRowViewModel(
      key     = s"$prefix.$key",
      value   = ValueViewModel(content),
      actions = Seq(ActionItemViewModel("site.change", placeholderUrl).withVisuallyHiddenText(messages(s"$prefix.$key.hidden")))
    )

  private def addLink(text: String): String =
    s"""<a href="${HtmlFormat.escape(placeholderUrl)}" class="govuk-link">${HtmlFormat.escape(text)}</a>"""

  private def yesNo(answer: Boolean)(implicit messages: Messages): String =
    if (answer) messages("site.yes") else messages("site.no")

  def from(answers: UserAnswers, index: Int): CheckGroupMemberDetailsViewModel = {

    def text(page: QuestionPage[String]): Option[String] =
      answers.get(page).map(_.trim).filter(_.nonEmpty)

    // TODO: Read the remaining details when their pages can hold the answers of a member that is being added: date of incorporation,
    // address, contact numbers, fax number, email address, trade class, description of business activity, previous and associated
    // registration numbers, the licence number, other licences and permits, premises not covered and how premises addresses are provided.
    // The screener questions for fax number, email address, registration numbers and licence number have no pages yet either.
    CheckGroupMemberDetailsViewModel(
      businessName           = text(MemberDetailsBusinessNamePage(index)),
      addTradingName         = answers.get(TradingNameForGroupMemberPage(index)),
      tradingName            = text(MemberDetailsTradingNamePage(index)),
      dateOfJoining          = answers.get(MemberDetailsDateOfJoiningPage(index)),
      isUkIncorporated       = answers.get(MemberDetailsIsUkIncorporatedPage(index)),
      countryOfIncorporation = text(MemberDetailsCountryOfIncorporationPage(index)),
      foreignCorporateRef    = text(MemberDetailsForeignCorporateRefPage(index)),
      crn                    = text(MemberDetailsCrnPage(index)),
      addUtr                 = answers.get(GroupMemberUtrScreenerPage(index)),
      utr                    = text(MemberDetailsUtrPage(index)),
      addVrn                 = answers.get(GroupMemberVatScreenerPage(index)),
      vrn                    = text(MemberDetailsVrnPage(index)),
      isPubTenant            = answers.get(MemberDetailsLicenceHeldByLandlordPage(index))
    )
  }
}
