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

package viewmodels.checkAnswers.controllingbody

import base.SpecBase
import controllers.controllingbody.{LoadedControllingBody, routes}
import models.BusinessType.{Corporatebody, LimitedLiabilityPartnership, Partnership, Soleproprietor, Unincorporatedbody}
import models.{Address, ContactNumber, SoleProprietorName}
import org.jsoup.Jsoup
import pages.ControllingBodyVATScreenerPage
import pages.controllingbody.*
import play.api.Application
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.{Content, Text}
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.{SummaryList, SummaryListRow}

import java.time.LocalDate

class CheckControllingBodyDetailsViewModelSpec extends SpecBase {

  // The application is built before any reverse route is used, so that the routes carry the context path
  private val application: Application = applicationBuilder().build()
  private implicit val msgs: Messages = messages(application)

  private val address = Address("18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), Some("United Kingdom"))

  // A corporate body with every detail provided, as in the add journey prototype
  private val corporateBody = CheckControllingBodyDetailsViewModel(
    businessType        = Some(Corporatebody),
    businessName        = Some("Corporate Body CB Inc"),
    addTradingName      = Some(true),
    tradingName         = Some("Controlling Traders"),
    isUkIncorporated    = Some(true),
    dateOfIncorporation = Some(LocalDate.of(2000, 1, 1)),
    crn                 = Some("CR345678"),
    utr                 = Some("1234567890"),
    addVrn              = Some(true),
    vrn                 = Some("123456789"),
    address             = Some(address),
    phoneNumber         = Some("0191 202 2500"),
    mobilePhoneNumber   = Some("07890 123 456"),
    addFaxNumber        = Some(true),
    faxNumber           = Some("020 7844 4444"),
    addEmailAddress     = Some(true),
    emailAddress        = Some("abc.def@gmail.com")
  )

  // A sole proprietor who declined the optional details, as in the add journey prototype
  private val soleProprietor = corporateBody.copy(
    businessType        = Some(Soleproprietor),
    businessName        = None,
    soleProprietorName  = Some(SoleProprietorName("Mr", "Allan", None, "Warren")),
    dateOfBirth         = Some(LocalDate.of(1980, 4, 1)),
    addTradingName      = Some(false),
    tradingName         = None,
    addNino             = Some(true),
    nino                = Some("QQ 12 34 66 C"),
    isUkIncorporated    = None,
    dateOfIncorporation = None,
    crn                 = None,
    addVrn              = Some(false),
    vrn                 = None
  )

  private val change: Content = Text(msgs("site.change"))
  private val remove: Content = Text(msgs("site.remove"))

  private val removableRows: Seq[String] = Seq("tradingName", "vat", "faxNumber", "emailAddress")

  private def key(name: String): String = msgs(s"checkControllingBodyDetails.$name")

  private def keys(list: SummaryList): Seq[String] = list.rows.map(_.key.content.asInstanceOf[Text].value)

  private def rowFor(list: SummaryList, name: String): SummaryListRow = list.rows.find(_.key.content == Text(key(name))).value

  private def valueHtml(row: SummaryListRow): String = row.value.content.asHtml.toString

  private def valueText(row: SummaryListRow): String = Jsoup.parse(valueHtml(row)).text()

  private def valueLink(row: SummaryListRow): Option[String] = Option(Jsoup.parse(valueHtml(row)).selectFirst("a")).map(_.attr("href"))

  private def hrefs(row: SummaryListRow): Seq[String] = row.actions.toSeq.flatMap(_.items.map(_.href))

  private def actionTexts(row: SummaryListRow): Seq[Content] = row.actions.toSeq.flatMap(_.items.map(_.content))

  private def hiddenTexts(row: SummaryListRow): Seq[String] = row.actions.toSeq.flatMap(_.items.flatMap(_.visuallyHiddenText))

  private def allRows(viewModel: CheckControllingBodyDetailsViewModel): Seq[SummaryListRow] =
    viewModel.businessDetails.rows ++ viewModel.addressDetails.rows ++ viewModel.contactDetails.rows

  "CheckControllingBodyDetailsViewModel" - {

    "for a corporate body with every detail" - {

      "must show the business details rows in order" in {
        keys(corporateBody.businessDetails) mustEqual Seq(
          key("typeOfBusiness"),
          key("corporateBodyName"),
          key("addTradingName"),
          key("tradingName"),
          key("isIncorporated"),
          key("dateOfInc"),
          key("companyRegNumber"),
          key("utr"),
          key("addVat"),
          key("vat")
        )
      }

      "must show the address and contact details rows in order" in {
        keys(corporateBody.addressDetails) mustEqual Seq(key("address"))
        keys(corporateBody.contactDetails) mustEqual Seq(
          key("contactNumbers"),
          key("addFaxNumber"),
          key("faxNumber"),
          key("addEmailAddress"),
          key("emailAddress")
        )
      }

      "must show the values" in {
        val business = corporateBody.businessDetails

        valueText(rowFor(business, "typeOfBusiness")) mustEqual msgs("businessType.corporatebody")
        valueText(rowFor(business, "corporateBodyName")) mustEqual "Corporate Body CB Inc"
        valueText(rowFor(business, "addTradingName")) mustEqual msgs("site.yes")
        valueText(rowFor(business, "tradingName")) mustEqual "Controlling Traders"
        valueText(rowFor(business, "isIncorporated")) mustEqual msgs("site.yes")
        valueText(rowFor(business, "dateOfInc")) mustEqual "1 Jan 2000"
        valueText(rowFor(business, "companyRegNumber")) mustEqual "CR345678"
        valueText(rowFor(business, "utr")) mustEqual "1234567890"
        valueText(rowFor(business, "addVat")) mustEqual msgs("site.yes")
        valueText(rowFor(business, "vat")) mustEqual "123456789"

        val addressList = corporateBody.addressDetails

        valueHtml(rowFor(addressList, "address")) mustEqual "18 Arundel Mews<br>Worthing<br>BN11 5RG<br>United Kingdom"

        val contact = corporateBody.contactDetails

        valueHtml(rowFor(contact, "contactNumbers")) mustEqual
          s"${key("contactNumbers.phoneNumber")}<br>0191 202 2500<br><br>${key("contactNumbers.mobilePhoneNumber")}<br>07890 123 456"
        valueText(rowFor(contact, "addFaxNumber")) mustEqual msgs("site.yes")
        valueText(rowFor(contact, "faxNumber")) mustEqual "020 7844 4444"
        valueText(rowFor(contact, "addEmailAddress")) mustEqual msgs("site.yes")
        valueText(rowFor(contact, "emailAddress")) mustEqual "abc.def@gmail.com"
      }

      "must link change to the screens that are built, and to # for the screens that are not built yet" in {
        val business = corporateBody.businessDetails

        hrefs(rowFor(business, "typeOfBusiness")) mustEqual Seq(routes.ControllingBodyBusinessTypeController.onPageLoad().url)
        hrefs(rowFor(business, "corporateBodyName")) mustEqual Seq(routes.ChangeControllingBodyNameController.onPageLoad(Corporatebody).url)
        hrefs(rowFor(business, "addTradingName")) mustEqual Seq(routes.ControllingBodyAddTradingNameYesNoController.onPageLoad().url)
        hrefs(rowFor(business, "tradingName")) mustEqual Seq(routes.ControllingBodyTradingNameController.onPageLoad().url)
        hrefs(rowFor(business, "isIncorporated")) mustEqual Seq(routes.ControllingBodyBusinessUKIncorporatedController.onPageLoad().url)
        hrefs(rowFor(business, "dateOfInc")) mustEqual Seq(routes.DateOfIncorporationController.onPageLoad().url)
        hrefs(rowFor(business, "companyRegNumber")) mustEqual Seq(routes.ControllingBodyCompanyRegistrationNumberController.onPageLoad().url)
        hrefs(rowFor(business, "addVat")) mustEqual Seq(routes.ControllingBodyVATScreenerController.onPageLoad().url)
        hrefs(rowFor(business, "vat")) mustEqual Seq(routes.ControllingBodyVatRegistrationNumberController.onPageLoad().url)
        hrefs(rowFor(corporateBody.contactDetails, "addFaxNumber")) mustEqual Seq(routes.ControllingBodyAddFaxNumberYesNoController.onPageLoad().url)
        hrefs(rowFor(corporateBody.contactDetails, "faxNumber")) mustEqual Seq(routes.ControllingBodyFaxNumberController.onPageLoad().url)
        hrefs(rowFor(corporateBody.contactDetails, "addEmailAddress")) mustEqual
          Seq(routes.ControllingBodyAddEmailAddressYesNoController.onPageLoad().url)
        hrefs(rowFor(corporateBody.contactDetails, "emailAddress")) mustEqual Seq(routes.ControllingBodyEmailAddressController.onPageLoad().url)

        hrefs(rowFor(business, "utr")) mustEqual Seq(routes.ControllingBodyUTRController.onPageLoad().url)
        hrefs(rowFor(corporateBody.addressDetails, "address")) mustEqual Seq("#")
        hrefs(rowFor(corporateBody.contactDetails, "contactNumbers")) mustEqual Seq(routes.ControllingBodyContactDetailsController.onPageLoad().url)
      }

      "must give every action the visually hidden text of its row" in {
        allRows(corporateBody).foreach { row =>
          val hidden = hiddenTexts(row)
          hidden          must not be empty
          hidden.distinct must have size 1
          // A missing message would show as the key itself
          hidden.head must not startWith "checkControllingBodyDetails."
        }
        hiddenTexts(rowFor(corporateBody.businessDetails, "typeOfBusiness")) mustEqual Seq(key("typeOfBusiness.hidden"))
        hiddenTexts(rowFor(corporateBody.businessDetails, "isIncorporated")) mustEqual Seq(key("isIncorporated.hidden"))
        hiddenTexts(rowFor(corporateBody.copy(hasContinued = true).contactDetails, "emailAddress")) mustEqual
          Seq(key("emailAddress.hidden"), key("emailAddress.hidden"))
      }

      "must not end any visually hidden text with a question mark" in {
        (allRows(corporateBody) ++ allRows(soleProprietor)).flatMap(hiddenTexts).foreach { hidden =>
          hidden must not endWith "?"
        }
        hiddenTexts(rowFor(corporateBody.businessDetails, "addTradingName")) mustEqual Seq("add trading name")
        hiddenTexts(rowFor(soleProprietor.businessDetails, "addNino")) mustEqual Seq("add National Insurance number")
        hiddenTexts(rowFor(corporateBody.businessDetails, "isIncorporated")) mustEqual Seq("is this business incorporated in the UK")
      }

      "must only offer to remove the trading name, VAT number, fax number and email address in the change flow" in {
        val removable = removableRows.map(key)

        allRows(corporateBody.copy(hasContinued = true)).foreach { row =>
          if (removable.contains(row.key.content.asInstanceOf[Text].value)) {
            actionTexts(row) mustEqual Seq(change, remove)
          } else {
            actionTexts(row) must not contain remove
          }
        }
      }

      "must let every detail be changed" in {
        allRows(corporateBody).foreach { row =>
          actionTexts(row) must contain(change)
        }
      }

      "must not be missing mandatory details and must continue to change registration details" in {
        corporateBody.isMissingMandatoryDetails mustBe false
        corporateBody.continueUrl mustEqual controllers.routes.ChangeRegistrationDetailsController.onPageLoad().url
      }
    }

    "for a sole proprietor" - {

      "must show the sole proprietor rows and omit the incorporation rows" in {
        val business = soleProprietor.businessDetails

        keys(business) mustEqual Seq(
          key("typeOfBusiness"),
          key("soleProprietorName"),
          key("soleProprietorDOB"),
          key("addTradingName"),
          key("addNino"),
          key("nino"),
          key("utr"),
          key("addVat")
        )
        valueText(rowFor(business, "soleProprietorName")) mustEqual "Mr Allan Warren"
        valueText(rowFor(business, "soleProprietorDOB")) mustEqual "1 Apr 1980"
        valueText(rowFor(business, "addTradingName")) mustEqual msgs("site.no")
        valueText(rowFor(business, "addNino")) mustEqual msgs("site.yes")
        valueText(rowFor(business, "nino")) mustEqual "QQ 12 34 66 C"
        hrefs(rowFor(business, "soleProprietorName")) mustEqual Seq(routes.ChangeControllingBodyNameController.onPageLoad(Soleproprietor).url)
        hrefs(rowFor(business, "soleProprietorDOB")) mustEqual Seq(routes.ControllingBodySoleProprietorDobController.onPageLoad().url)
        hrefs(rowFor(business, "addNino")) mustEqual Seq(routes.ControllingBodyAddNINumberYesNoController.onPageLoad().url)
        hrefs(rowFor(business, "nino")) mustEqual Seq(routes.ControllingBodyNINumberController.onPageLoad().url)
        keys(soleProprietor.addressDetails) mustEqual Seq(key("address"))
        soleProprietor.isMissingMandatoryDetails mustBe false
      }
    }

    "for the other types of business" - {

      "must name the row after the type of business and link it to the matching name screen" in {
        val cases = Seq(
          Unincorporatedbody          -> "unincorporatedBodyName",
          Partnership                 -> "partnershipName",
          LimitedLiabilityPartnership -> "limitedLiabilityPartnershipName"
        )

        cases.foreach { case (businessType, name) =>
          val row = rowFor(corporateBody.copy(businessType = Some(businessType)).businessDetails, name)

          valueText(row) mustEqual "Corporate Body CB Inc"
          hrefs(row) mustEqual Seq(routes.ChangeControllingBodyNameController.onPageLoad(businessType).url)
        }
      }

      "must show the incorporation details for a limited liability partnership without asking if it is incorporated in the UK" in {
        val business = corporateBody.copy(businessType = Some(LimitedLiabilityPartnership), isUkIncorporated = None).businessDetails

        keys(business) must contain allOf (key("dateOfInc"), key("companyRegNumber"))
        keys(business) must contain noneOf (key("isIncorporated"), key("countryOfIncorporation"), key("foreignCorporateRef"))
      }

      "must show the incorporation details for a limited liability partnership even when the loaded details say it is not UK incorporated" in {
        val viewModel = corporateBody.copy(businessType = Some(LimitedLiabilityPartnership), isUkIncorporated = Some(false))

        keys(viewModel.businessDetails) must contain allOf (key("dateOfInc"), key("companyRegNumber"))
        keys(viewModel.businessDetails) must contain noneOf (key("isIncorporated"), key("countryOfIncorporation"), key("foreignCorporateRef"))
        valueText(rowFor(viewModel.businessDetails, "dateOfInc")) mustEqual "1 Jan 2000"
        valueText(rowFor(viewModel.businessDetails, "companyRegNumber")) mustEqual "CR345678"
        viewModel.isMissingMandatoryDetails mustBe false
      }

      "must show neither the incorporation details nor the National Insurance rows for an unincorporated body" in {
        val business = corporateBody.copy(businessType = Some(Unincorporatedbody), addNino = Some(true), nino = Some("QQ123456C")).businessDetails

        keys(business) mustEqual Seq(
          key("typeOfBusiness"),
          key("unincorporatedBodyName"),
          key("addTradingName"),
          key("tradingName"),
          key("utr"),
          key("addVat"),
          key("vat")
        )
      }

      "must not show the Unique Taxpayer Reference for a partnership" in {
        val partnership = corporateBody.copy(businessType = Some(Partnership), utr = None)

        keys(partnership.businessDetails) must not contain key("utr")
        partnership.isMissingMandatoryDetails mustBe false
      }
    }

    "for a corporate body incorporated outside the UK" - {

      "must show the country of incorporation and foreign corporate reference instead of the UK incorporation details" in {
        val viewModel = corporateBody.copy(
          isUkIncorporated       = Some(false),
          countryOfIncorporation = Some("Spain"),
          foreignCorporateRef    = Some("ES123"),
          dateOfIncorporation    = None,
          crn                    = None
        )
        val business = viewModel.businessDetails

        keys(business) must contain inOrder (key("isIncorporated"), key("countryOfIncorporation"), key("foreignCorporateRef"), key("utr"))
        keys(business) must contain noneOf (key("dateOfInc"), key("companyRegNumber"))
        valueText(rowFor(business, "isIncorporated")) mustEqual msgs("site.no")
        valueText(rowFor(business, "countryOfIncorporation")) mustEqual "Spain"
        valueText(rowFor(business, "foreignCorporateRef")) mustEqual "ES123"
        hrefs(rowFor(business, "countryOfIncorporation")) mustEqual Seq(routes.ControllingBodyCountryOfIncorporationController.onPageLoad().url)
        hrefs(rowFor(business, "foreignCorporateRef")) mustEqual Seq(routes.ControllingBodyForeignCorpRefController.onPageLoad().url)
        viewModel.isMissingMandatoryDetails mustBe false
      }

      "must show neither set of incorporation details until the question is answered" in {
        val viewModel = corporateBody.copy(isUkIncorporated = None)

        keys(viewModel.businessDetails) must contain noneOf (
          key("countryOfIncorporation"),
          key("foreignCorporateRef"),
          key("dateOfInc"),
          key("companyRegNumber")
        )
        valueText(rowFor(viewModel.businessDetails, "isIncorporated")) mustEqual key("isIncorporated.add")
        viewModel.isMissingMandatoryDetails mustBe true
        viewModel.continueUrl mustEqual routes.ControllingBodyBusinessUKIncorporatedController.onPageLoad().url
      }
    }

    "screener questions" - {

      "must be hidden until answered, while the details are shown with not provided in place of missing data" in {
        val viewModel = corporateBody.copy(
          addTradingName  = None,
          addVrn          = None,
          vrn             = None,
          addFaxNumber    = None,
          addEmailAddress = None,
          emailAddress    = None
        )

        keys(viewModel.businessDetails) must contain allOf (key("tradingName"), key("vat"))
        keys(viewModel.businessDetails) must contain noneOf (key("addTradingName"), key("addVat"))
        keys(viewModel.contactDetails) mustEqual Seq(key("contactNumbers"), key("faxNumber"), key("emailAddress"))
        valueText(rowFor(viewModel.businessDetails, "tradingName")) mustEqual "Controlling Traders"
        valueText(rowFor(viewModel.businessDetails, "vat")) mustEqual msgs("site.notProvided")
        valueText(rowFor(viewModel.contactDetails, "emailAddress")) mustEqual msgs("site.notProvided")
        hrefs(rowFor(viewModel.businessDetails, "vat")) mustEqual Seq(routes.ControllingBodyVatRegistrationNumberController.onPageLoad().url)
      }

      "must show the National Insurance number as not provided for a sole proprietor who has not answered its screener" in {
        val business = soleProprietor.copy(addNino = None, nino = None).businessDetails

        keys(business) must contain(key("nino"))
        keys(business) must not contain key("addNino")
        valueText(rowFor(business, "nino")) mustEqual msgs("site.notProvided")
      }

      "must hide the detail when answered no" in {
        val viewModel = corporateBody.copy(
          addTradingName  = Some(false),
          addVrn          = Some(false),
          addFaxNumber    = Some(false),
          addEmailAddress = Some(false)
        )

        keys(viewModel.businessDetails) must contain allOf (key("addTradingName"), key("addVat"))
        keys(viewModel.businessDetails) must contain noneOf (key("tradingName"), key("vat"))
        keys(viewModel.contactDetails) mustEqual Seq(key("contactNumbers"), key("addFaxNumber"), key("addEmailAddress"))
        valueText(rowFor(viewModel.businessDetails, "addTradingName")) mustEqual msgs("site.no")
      }

      "must show the detail as not provided when answered yes without data" in {
        val viewModel = corporateBody.copy(tradingName = None, vrn = None, faxNumber = None, emailAddress = None)

        valueText(rowFor(viewModel.businessDetails, "tradingName")) mustEqual msgs("site.notProvided")
        valueText(rowFor(viewModel.businessDetails, "vat")) mustEqual msgs("site.notProvided")
        valueText(rowFor(viewModel.contactDetails, "faxNumber")) mustEqual msgs("site.notProvided")
        valueText(rowFor(viewModel.contactDetails, "emailAddress")) mustEqual msgs("site.notProvided")
        viewModel.isMissingMandatoryDetails mustBe false
      }

      "must not offer to remove a removable detail that has not been provided" in {
        val viewModel = corporateBody.copy(tradingName = None, vrn = None, faxNumber = None, emailAddress = None)

        Seq(
          viewModel.businessDetails -> "tradingName",
          viewModel.businessDetails -> "vat",
          viewModel.contactDetails  -> "faxNumber",
          viewModel.contactDetails  -> "emailAddress"
        ).foreach { case (list, name) =>
          actionTexts(rowFor(list, name)) mustEqual Seq(change)
        }
      }
    }

    "missing mandatory details" - {

      "must show an add link in place of the value and the change link" in {
        val viewModel = corporateBody.copy(businessName = None, utr = None, address = None, phoneNumber = None, mobilePhoneNumber = None)

        val nameRow = rowFor(viewModel.businessDetails, "corporateBodyName")
        valueText(nameRow) mustEqual key("corporateBodyName.add")
        valueLink(nameRow) mustEqual Some(routes.ChangeControllingBodyNameController.onPageLoad(Corporatebody).url)
        nameRow.actions mustBe None

        valueText(rowFor(viewModel.businessDetails, "utr")) mustEqual key("utr.add")
        valueText(rowFor(viewModel.addressDetails, "address")) mustEqual key("address.add")
        valueText(rowFor(viewModel.contactDetails, "contactNumbers")) mustEqual key("contactNumbers.add")
        viewModel.isMissingMandatoryDetails mustBe true
      }

      "must continue to the first missing detail" in {
        corporateBody.copy(businessName = None, utr = None).continueUrl mustEqual
          routes.ChangeControllingBodyNameController.onPageLoad(Corporatebody).url
        corporateBody.copy(utr = None, address = None).continueUrl mustEqual routes.ControllingBodyUTRController.onPageLoad().url
      }

      "must require the Unique Taxpayer Reference, the address and a contact number" in {
        corporateBody.copy(utr = None).isMissingMandatoryDetails mustBe true
        corporateBody.copy(address = None).isMissingMandatoryDetails mustBe true
        corporateBody.copy(phoneNumber = None, mobilePhoneNumber = None).isMissingMandatoryDetails mustBe true
      }

      "must count the UTR, the address and the contact numbers as mandatory details, but not as mandatory details of the business other than the UTR" in {
        val viewModel = corporateBody.copy(utr = None, address = None, phoneNumber = None, mobilePhoneNumber = None)

        viewModel.isMissingMandatoryDetails mustBe true
        viewModel.isMissingMandatoryBusinessDetailsOtherThanUtr mustBe false
        corporateBody.copy(crn = None).isMissingMandatoryBusinessDetailsOtherThanUtr mustBe true
      }

      "must only ask for the type of business while it is not known" in {
        val viewModel = corporateBody.copy(businessType = None)

        keys(viewModel.businessDetails) mustEqual Seq(
          key("typeOfBusiness"),
          key("addTradingName"),
          key("tradingName"),
          key("utr"),
          key("addVat"),
          key("vat")
        )
        valueText(rowFor(viewModel.businessDetails, "typeOfBusiness")) mustEqual key("typeOfBusiness.add")
        valueLink(rowFor(viewModel.businessDetails, "typeOfBusiness")) mustEqual Some(routes.ControllingBodyBusinessTypeController.onPageLoad().url)
        viewModel.isMissingMandatoryDetails mustBe true
        viewModel.continueUrl mustEqual routes.ControllingBodyBusinessTypeController.onPageLoad().url
      }

      "must include the sole proprietor's date of birth and the incorporation details" in {
        val withoutDateOfBirth = soleProprietor.copy(dateOfBirth = None)

        valueText(rowFor(withoutDateOfBirth.businessDetails, "soleProprietorDOB")) mustEqual key("soleProprietorDOB.add")
        withoutDateOfBirth.isMissingMandatoryDetails mustBe true
        corporateBody.copy(crn = None).isMissingMandatoryDetails mustBe true
        corporateBody.copy(dateOfIncorporation = None).isMissingMandatoryDetails mustBe true
        corporateBody.copy(isUkIncorporated = Some(false), countryOfIncorporation = Some("Spain")).isMissingMandatoryDetails mustBe true
        corporateBody.copy(isUkIncorporated = Some(false), foreignCorporateRef = Some("ES123")).isMissingMandatoryDetails mustBe true
        corporateBody.copy(businessType = Some(LimitedLiabilityPartnership), crn = None).isMissingMandatoryDetails mustBe true
        corporateBody
          .copy(businessType = Some(LimitedLiabilityPartnership), isUkIncorporated = Some(false), dateOfIncorporation = None)
          .isMissingMandatoryDetails mustBe true
      }

      "must accept a single contact number and show the other as not provided" in {
        val viewModel = corporateBody.copy(mobilePhoneNumber = None)

        viewModel.isMissingMandatoryDetails mustBe false
        valueHtml(rowFor(viewModel.contactDetails, "contactNumbers")) mustEqual
          s"${key("contactNumbers.phoneNumber")}<br>0191 202 2500<br><br>${key("contactNumbers.mobilePhoneNumber")}<br>${msgs("site.notProvided")}"
      }

      "must escape the details" in {
        val viewModel = corporateBody.copy(
          businessName = Some("<b>Bold</b> & Co"),
          address      = Some(address.copy(address1 = "<i>1</i> Street")),
          phoneNumber  = Some("<1>")
        )

        valueText(rowFor(viewModel.businessDetails, "corporateBodyName")) mustEqual "<b>Bold</b> & Co"
        valueHtml(rowFor(viewModel.addressDetails, "address"))        must startWith("&lt;i&gt;1&lt;/i&gt; Street<br>")
        valueHtml(rowFor(viewModel.contactDetails, "contactNumbers")) must include("&lt;1&gt;")
      }
    }

    "when there is a business partner number" - {

      val withBpn =
        corporateBody.copy(
          hasBusinessPartnerNumber = true,
          lockedPages              = Set(ControllingBodyIsUkIncorporatedPage, ControllingBodyDateOfIncorporationPage, ControllingBodyCrnPage)
        )

      "must show the incorporation details of a corporate body without any actions" in {
        Seq("isIncorporated", "dateOfInc", "companyRegNumber").foreach { name =>
          rowFor(withBpn.businessDetails, name).actions mustBe None
        }
      }

      "must still show the values of the locked details" in {
        valueText(rowFor(withBpn.businessDetails, "isIncorporated")) mustEqual msgs("site.yes")
        valueText(rowFor(withBpn.businessDetails, "dateOfInc")) mustEqual "1 Jan 2000"
        valueText(rowFor(withBpn.businessDetails, "companyRegNumber")) mustEqual "CR345678"
      }

      "must show the date of birth and National Insurance number of a sole proprietor without any actions" in {
        val locked =
          soleProprietor.copy(hasBusinessPartnerNumber = true, lockedPages = Set(ControllingBodyDateOfBirthPage, ControllingBodyNinoPage))

        Seq("soleProprietorDOB", "nino").foreach { name =>
          rowFor(locked.businessDetails, name).actions mustBe None
        }
      }

      "must show the VAT number of a partnership without any actions" in {
        val locked =
          corporateBody.copy(businessType = Some(Partnership), hasBusinessPartnerNumber = true, lockedPages = Set(ControllingBodyVrnPage))

        rowFor(locked.businessDetails, "vat").actions mustBe None
      }

      "must still let a business that is not a partnership change and remove its VAT number" in {
        actionTexts(rowFor(withBpn.businessDetails, "vat")) mustEqual Seq(change, remove)
      }

      "must let a detail that is not locked be changed" in {
        val addedInSession = soleProprietor.copy(hasBusinessPartnerNumber = true,
                                                 lockedPages              = Set(ControllingBodyDateOfBirthPage),
                                                 addTradingName           = Some(true),
                                                 tradingName              = Some("Test Trading Name")
                                                )

        rowFor(addedInSession.businessDetails, "soleProprietorDOB").actions mustBe None
        actionTexts(rowFor(addedInSession.businessDetails, "tradingName")) mustEqual Seq(change, remove)
      }

      "must still let the other details be changed, and the removable ones be removed" in {
        Seq("corporateBodyName", "utr").foreach { name =>
          actionTexts(rowFor(withBpn.businessDetails, name)) mustEqual Seq(change)
        }
        actionTexts(rowFor(withBpn.businessDetails, "tradingName")) mustEqual Seq(change, remove)
        actionTexts(rowFor(withBpn.contactDetails, "faxNumber")) mustEqual Seq(change, remove)
        actionTexts(rowFor(withBpn.contactDetails, "emailAddress")) mustEqual Seq(change, remove)
      }

      "must still let the overseas incorporation details be changed" in {
        val overseas = withBpn.copy(
          isUkIncorporated       = Some(false),
          countryOfIncorporation = Some("Spain"),
          foreignCorporateRef    = Some("ES123")
        )

        rowFor(overseas.businessDetails, "isIncorporated").actions mustBe None
        actionTexts(rowFor(overseas.businessDetails, "countryOfIncorporation")) mustEqual Seq(change)
        actionTexts(rowFor(overseas.businessDetails, "foreignCorporateRef")) mustEqual Seq(change)
      }

      "must still link a locked detail that has not been provided to the screen that provides it" in {
        val row = rowFor(withBpn.copy(crn = None).businessDetails, "companyRegNumber")

        valueText(row) mustEqual key("companyRegNumber.add")
        valueLink(row) mustEqual Some(routes.ControllingBodyCompanyRegistrationNumberController.onPageLoad().url)
        row.actions mustBe None
      }

      "must let a NINO added in the current session be changed when a business partner number is present" in {
        val answers = (for {
          answers <- LoadedControllingBody(userAnswersId)
                       .setOriginal(ControllingBodyBusinessPartnerNumberPage, "0123456789")
          answers <- answers.setOriginal(ControllingBodyBusinessTypePage, Soleproprietor)
          answers <- answers.setOriginal(ControllingBodyDateOfBirthPage, LocalDate.of(1980, 4, 1))
          answers <- answers.set(ControllingBodyAddNINumberYesNoPage, true)
          answers <- answers.set(ControllingBodyNinoPage, "QQ123456C")
        } yield answers).success.value

        val viewModel = CheckControllingBodyDetailsViewModel.from(answers)

        viewModel.lockedPages must not contain ControllingBodyNinoPage
        actionTexts(rowFor(viewModel.businessDetails, "nino")) mustEqual Seq(change, remove)
      }
    }

    "when there is no business partner number" - {

      "must let the six identifying details be changed" in {
        Seq("isIncorporated", "dateOfInc", "companyRegNumber").foreach { name =>
          actionTexts(rowFor(corporateBody.businessDetails, name)) mustEqual Seq(change)
        }
        Seq("soleProprietorDOB", "nino").foreach { name =>
          actionTexts(rowFor(soleProprietor.businessDetails, name)) mustEqual Seq(change)
        }
      }

      "must let a partnership change and remove its VAT number in the change flow" in {
        val partnership = corporateBody.copy(businessType = Some(Partnership), hasContinued = true)

        actionTexts(rowFor(partnership.businessDetails, "vat")) mustEqual Seq(change, remove)
      }

      "must let an existing NINO be changed" in {
        val answers = (for {
          answers <- LoadedControllingBody(userAnswersId)
                       .setOriginal(ControllingBodyBusinessTypePage, Soleproprietor)
          answers <- answers.setOriginal(ControllingBodyNinoPage, "QQ123456C")
        } yield answers).success.value

        val viewModel = CheckControllingBodyDetailsViewModel.from(answers)

        viewModel.hasBusinessPartnerNumber mustBe false
        viewModel.lockedPages must not contain ControllingBodyNinoPage
        actionTexts(rowFor(viewModel.businessDetails, "nino")) mustEqual Seq(change)
      }
    }

    "the type of business" - {

      "must be shown before the user has continued" in {
        keys(corporateBody.businessDetails) must contain(key("typeOfBusiness"))
      }

      "must not be shown once the user has continued" in {
        keys(corporateBody.copy(hasContinued = true).businessDetails) mustEqual Seq(
          key("corporateBodyName"),
          key("tradingName"),
          key("isIncorporated"),
          key("dateOfInc"),
          key("companyRegNumber"),
          key("utr"),
          key("vat")
        )
      }

      "must not be shown for an existing controlling body" in {
        val viewModel = corporateBody.copy(hasBusinessPartnerNumber = true)

        keys(viewModel.businessDetails) must not contain key("typeOfBusiness")
        keys(viewModel.businessDetails).head mustEqual key("corporateBodyName")
      }

      "must still count towards the missing mandatory details once hidden" in {
        val viewModel = corporateBody.copy(businessType = None, hasContinued = true)

        keys(viewModel.businessDetails) must not contain key("typeOfBusiness")
        viewModel.isMissingMandatoryDetails mustBe true
        viewModel.continueUrl mustEqual routes.ControllingBodyBusinessTypeController.onPageLoad().url
      }
    }

    "the add and change flows" - {

      val screenerRows = Seq("addTradingName", "addNino", "addVat", "addFaxNumber", "addEmailAddress").map(key)

      // A sole proprietor with every optional detail, so that each of the five removable details has data
      val withEveryOptionalDetail = soleProprietor.copy(
        addTradingName = Some(true),
        tradingName    = Some("Controlling Traders"),
        addVrn         = Some(true),
        vrn            = Some("123456789")
      )

      "must not offer to remove any detail in the add flow" in {
        (allRows(withEveryOptionalDetail) ++ allRows(corporateBody)).foreach { row =>
          actionTexts(row) must not contain remove
        }
      }

      "must show the screener questions in the add flow" in {
        (keys(withEveryOptionalDetail.businessDetails) ++ keys(withEveryOptionalDetail.contactDetails)) must contain allElementsOf screenerRows
      }

      "must offer to remove the trading name, National Insurance number, VAT number, fax number and email address in the change flow" in {
        Seq(withEveryOptionalDetail.copy(hasContinued = true), withEveryOptionalDetail.copy(hasBusinessPartnerNumber = true)).foreach { viewModel =>
          Seq("tradingName", "nino", "vat").foreach { name =>
            actionTexts(rowFor(viewModel.businessDetails, name)) mustEqual Seq(change, remove)
          }
          Seq("faxNumber", "emailAddress").foreach { name =>
            actionTexts(rowFor(viewModel.contactDetails, name)) mustEqual Seq(change, remove)
          }
          hrefs(rowFor(viewModel.businessDetails, "nino")).last mustEqual routes.RemoveControllingBodyNINumberController.onPageLoad().url
        }
      }

      "must not show the screener questions in the change flow" in {
        Seq(withEveryOptionalDetail.copy(hasContinued = true), withEveryOptionalDetail.copy(hasBusinessPartnerNumber = true)).foreach { viewModel =>
          (keys(viewModel.businessDetails) ++ keys(viewModel.contactDetails)) must contain noElementsOf screenerRows
        }
      }

      "must show an optional detail in the change flow as not provided, even when its screener was answered no" in {
        val declined = soleProprietor.copy(
          addNino         = Some(false),
          nino            = None,
          addFaxNumber    = Some(false),
          faxNumber       = None,
          addEmailAddress = Some(false),
          emailAddress    = None,
          hasContinued    = true
        )

        Seq(
          declined.businessDetails -> "tradingName",
          declined.businessDetails -> "nino",
          declined.businessDetails -> "vat",
          declined.contactDetails  -> "faxNumber",
          declined.contactDetails  -> "emailAddress"
        ).foreach { case (list, name) =>
          valueText(rowFor(list, name)) mustEqual msgs("site.notProvided")
          actionTexts(rowFor(list, name)) mustEqual Seq(change)
        }
      }
    }

    "from user answers" - {

      "must read the controlling body details as stored by the data required action and the screens" in {
        val answers = (for {
          answers <- emptyUserAnswers.set(ControllingBodyBusinessTypePage, Corporatebody)
          answers <- answers.set(ControllingBodyBusinessNamePage, "Corporate Body CB Inc")
          answers <- answers.set(ControllingBodySoleProprietorPage, SoleProprietorName("Mr", "Allan", None, "Warren"))
          answers <- answers.set(ControllingBodyDateOfBirthPage, LocalDate.of(1980, 4, 1))
          answers <- answers.set(ControllingBodyAddTradingNameYesNoPage, true)
          answers <- answers.set(ControllingBodyTradingNamePage, "Controlling Traders")
          answers <- answers.set(ControllingBodyAddNINumberYesNoPage, true)
          answers <- answers.set(ControllingBodyNinoPage, "QQ123456C")
          answers <- answers.set(ControllingBodyIsUkIncorporatedPage, false)
          answers <- answers.set(ControllingBodyCountryOfIncorporationPage, "Spain")
          answers <- answers.set(ControllingBodyForeignCorpRefPage, "ES123")
          answers <- answers.set(ControllingBodyDateOfIncorporationPage, LocalDate.of(2000, 1, 1))
          answers <- answers.set(ControllingBodyCrnPage, "CR345678")
          answers <- answers.set(ControllingBodyUtrPage, "1234567890")
          answers <- answers.set(ControllingBodyVATScreenerPage, true)
          answers <- answers.set(ControllingBodyVrnPage, "123456789")
          answers <- answers.set(ControllingBodyAddressPage, address)
          answers <- answers.set(ControllingBodyContactDetailsPage, ContactNumber(Some("0191 202 2500"), Some("07890 123 456")))
          answers <- answers.set(ControllingBodyAddFaxNumberYesNoPage, false)
          answers <- answers.set(ControllingBodyFaxNumberPage, "020 7844 4444")
          answers <- answers.set(ControllingBodyEmailPage, "abc.def@gmail.com")
          answers <- answers.set(ControllingBodyAddEmailAddressYesNoPage, true)
        } yield answers).success.value

        CheckControllingBodyDetailsViewModel.from(answers) mustEqual corporateBody.copy(
          soleProprietorName     = Some(SoleProprietorName("Mr", "Allan", None, "Warren")),
          dateOfBirth            = Some(LocalDate.of(1980, 4, 1)),
          addNino                = Some(true),
          nino                   = Some("QQ 12 34 56 C"),
          isUkIncorporated       = Some(false),
          countryOfIncorporation = Some("Spain"),
          foreignCorporateRef    = Some("ES123"),
          addFaxNumber           = Some(false)
        )
      }

      "must read the UK incorporated flag and treat blank values as missing" in {
        val answers = (for {
          answers <- emptyUserAnswers.set(ControllingBodyIsUkIncorporatedPage, true)
          answers <- answers.set(ControllingBodyUtrPage, " ")
          answers <- answers.set(ControllingBodyTradingNamePage, "")
          answers <- answers.set(ControllingBodyAddressPage, address.copy(address1 = " "))
          answers <- answers.set(ControllingBodyContactDetailsPage, ContactNumber(Some(" "), None))
        } yield answers).success.value

        val viewModel = CheckControllingBodyDetailsViewModel.from(answers)

        viewModel.isUkIncorporated mustBe Some(true)
        viewModel.utr mustBe None
        viewModel.tradingName mustBe None
        viewModel.address mustBe None
        viewModel.phoneNumber mustBe None
      }

      "must show the National Insurance number in the standard format" in {
        def ninoFrom(stored: String): Option[String] =
          CheckControllingBodyDetailsViewModel.from(emptyUserAnswers.set(ControllingBodyNinoPage, stored).success.value).nino

        ninoFrom("QQ123456C") mustBe Some("QQ 12 34 56 C")
        ninoFrom("qq 12 34 56 c") mustBe Some("QQ 12 34 56 C")
        ninoFrom("QQ123456 ") mustBe Some("QQ 12 34 56")
        ninoFrom("NOT A NINO") mustBe Some("NOT A NINO")
      }

      "must lock the details of an existing controlling body that the backend returned, but not those added in this session" in {
        val answers = (for {
          answers <- LoadedControllingBody(userAnswersId).setOriginal(ControllingBodyBusinessPartnerNumberPage, "0123456789")
          answers <- answers.setOriginal(ControllingBodyBusinessTypePage, Soleproprietor)
          answers <- answers.setOriginal(ControllingBodyDateOfBirthPage, LocalDate.of(1980, 4, 1))
          answers <- answers.setOriginal(ControllingBodyNinoPage, "QQ123456C")
          answers <- answers.set(ControllingBodyAddTradingNameYesNoPage, true)
          answers <- answers.set(ControllingBodyTradingNamePage, "Test Trading Name")
        } yield answers).success.value

        val viewModel = CheckControllingBodyDetailsViewModel.from(answers)

        viewModel.lockedPages mustEqual Set(ControllingBodyDateOfBirthPage, ControllingBodyNinoPage)
        rowFor(viewModel.businessDetails, "soleProprietorDOB").actions mustBe None
        rowFor(viewModel.businessDetails, "nino").actions mustBe None
        actionTexts(rowFor(viewModel.businessDetails, "tradingName")) mustEqual Seq(change, remove)
      }

      "must treat a business partner number as present when it holds a value" in {
        val answers = emptyUserAnswers.set(ControllingBodyBusinessPartnerNumberPage, "0123456789").success.value

        CheckControllingBodyDetailsViewModel.from(answers).hasBusinessPartnerNumber mustBe true
      }

      "must treat a blank or missing business partner number as absent" in {
        val blank = emptyUserAnswers.set(ControllingBodyBusinessPartnerNumberPage, "   ").success.value

        CheckControllingBodyDetailsViewModel.from(blank).hasBusinessPartnerNumber mustBe false
        CheckControllingBodyDetailsViewModel.from(emptyUserAnswers).hasBusinessPartnerNumber mustBe false
      }

      "must read whether the user has continued" in {
        val continued = emptyUserAnswers.set(ControllingBodyChangeFlowPage, true).success.value
        val notYet = emptyUserAnswers.set(ControllingBodyChangeFlowPage, false).success.value

        CheckControllingBodyDetailsViewModel.from(continued).hasContinued mustBe true
        CheckControllingBodyDetailsViewModel.from(notYet).hasContinued mustBe false
        CheckControllingBodyDetailsViewModel.from(emptyUserAnswers).hasContinued mustBe false
      }

      "must have no details when there are no answers" in {
        val viewModel = CheckControllingBodyDetailsViewModel.from(emptyUserAnswers)

        viewModel mustEqual CheckControllingBodyDetailsViewModel()
        viewModel.isMissingMandatoryDetails mustBe true
        viewModel.continueUrl mustEqual routes.ControllingBodyBusinessTypeController.onPageLoad().url
      }

      "must lock the Nino of an existing sole proprietor when a business partner number is present" in {
        val locked = soleProprietor.copy(hasBusinessPartnerNumber = true, lockedPages = Set(ControllingBodyNinoPage))

        val ninoRow = rowFor(locked.businessDetails, "nino")

        valueText(ninoRow) mustEqual "QQ 12 34 66 C"
        ninoRow.actions mustBe None
      }
    }
  }
}
