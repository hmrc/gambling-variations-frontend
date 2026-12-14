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

package viewmodels

import base.SpecBase
import controllers.routes
import models.{BusinessType, ContactNumber, UserAnswers}
import pages.*
import pages.businessaddress.*
import pages.businessname.{BusinessNameChangesPage, BusinessNameSubmittedPage}
import pages.contactdetails.{BusinessContactDetailsSubmittedPage, ContactDetailsChangesPage}
import pages.correspondencedetails.{CorrespondenceDetailsChangesPage, CorrespondenceDetailsSubmittedPage}
import pages.licencespremises.LicencesPremisesDetailsChangesPage
import pages.partnerdetails.{PartnerDetailsAddFaxNumberYesNoPage, PartnerDetailsAddPartnerCompletedPage, PartnerDetailsContactNumberPage, PartnerDetailsSubmittedPage}
import pages.tradingdetails.{TradingDetailsChangesPage, TradingDetailsSubmittedPage}
import play.api.Application
import play.api.i18n.Messages

class ChangeRegistrationDetailsViewModelSpec extends SpecBase {

  private val app: Application = applicationBuilder().build()

  private implicit val msgs: Messages = messages(app)

  private val managementHomeUrl = "http://foo.com/home"

  private val controllingBodyUrl = "http://foo.com/home"

  private def viewModel(userAnswers: UserAnswers,
                        isGroupMember: Boolean,
                        controllingBodyUrl: String = controllingBodyUrl
                       ): ChangeRegistrationDetailsViewModel =
    ChangeRegistrationDetailsViewModel.from(
      userAnswers        = userAnswers,
      mgdRegNumber       = mgdRegNum,
      managementHomeUrl  = managementHomeUrl,
      isGroupMember      = isGroupMember,
      controllingBodyUrl = controllingBodyUrl
    )

  private def answersFor(businessType: BusinessType): UserAnswers =
    emptyUserAnswers.set(BusinessTypePage, businessType).success.value

  private val nonPartnershipAnswers = answersFor(BusinessType.Corporatebody)
  private val partnershipAnswers = answersFor(BusinessType.Partnership)

  "ChangeRegistrationDetailsViewModel.from" - {

    "must build the sections for a non group member who is not a partnership" in {

      val vm = viewModel(nonPartnershipAnswers, isGroupMember = false)

      vm.sections.map(_.name) mustEqual Seq(
        "Business name",
        "Business address",
        "Business contact details",
        "Correspondence details",
        "Trading details",
        "Licences and premises",
        "Return periods"
      )
    }

    "must build the sections for a non group member who is a partnership" in {

      val vm = viewModel(partnershipAnswers, isGroupMember = false)

      vm.sections.map(_.name) mustEqual Seq(
        "Business name",
        "Business address",
        "Business contact details",
        "Correspondence details",
        "Partner details",
        "Trading details",
        "Licences and premises",
        "Return periods"
      )
    }

    "must build the sections for a group member who is not a partnership" in {

      val vm = viewModel(nonPartnershipAnswers, isGroupMember = true)

      vm.sections.map(_.name) mustEqual Seq(
        "Controlling body details",
        "Group member details",
        "Correspondence details",
        "Trading details",
        "Return periods"
      )
    }

    "must show partner details for a group member who is a partnership" in {

      val vm = viewModel(partnershipAnswers, isGroupMember = true)

      vm.sections.map(_.name) mustEqual Seq(
        "Controlling body details",
        "Group member details",
        "Correspondence details",
        "Partner details",
        "Trading details",
        "Return periods"
      )
    }

    "must omit partner details when the business type is missing" in {

      val vm = viewModel(emptyUserAnswers, isGroupMember = false)

      vm.sections.map(_.name) must not contain "Partner details"
    }

    "must link the sections that are already built" in {

      val vm = viewModel(nonPartnershipAnswers, isGroupMember = false)

      def urlOf(name: String): String = vm.sections.find(_.name == name).value.url

      urlOf("Business name") mustEqual controllers.businessname.routes.CheckBusinessNameController.onPageLoad().url
      urlOf("Business address") mustEqual controllers.businessaddress.routes.CheckBusinessAddressController.onPageLoad().url
      urlOf("Business contact details") mustEqual controllers.businesscontactdetails.routes.CheckBusinessContactDetailsController.onPageLoad().url
      urlOf("Correspondence details") mustEqual controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad().url
      urlOf("Trading details") mustEqual controllers.tradingdetails.routes.CheckTradingDetailsController.onPageLoad().url
      urlOf("Licences and premises") mustEqual controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad().url
    }

    "must send the sections that are not built yet to the page not found screen" in {

      val vm = viewModel(partnershipAnswers, isGroupMember = true)

      vm.sections
        .filter(_.name == "Group member details")
        .map(_.url) mustEqual Seq(
        routes.PageNotFoundController.onPageLoad().url
      )
    }

    "must link partner details to the partner details journey" in {

      val vm = viewModel(partnershipAnswers, isGroupMember = false)

      val partnerDetails =
        vm.sections.find(_.name == "Partner details").value

      partnerDetails.url mustEqual
        controllers.partnerdetails.routes.PartnerDetailsController.onPageLoad(None).url
    }

    "must point the submit link at the declaration page" in {

      val vm = viewModel(nonPartnershipAnswers, isGroupMember = false)

      vm.submitUrl mustEqual routes.DeclareAndSubmitController.onPageLoad().url
    }

    "must carry the registration number and the management home url" in {

      val vm = viewModel(nonPartnershipAnswers, isGroupMember = false)

      vm.mgdRegNumber mustEqual mgdRegNum
      vm.managementHomeUrl mustEqual managementHomeUrl
    }

    "must default every section to no details changed" in {

      val vm = viewModel(partnershipAnswers, isGroupMember = false)

      vm.sections.map(_.status).distinct mustEqual Seq(NoDetailsChanged)
    }

    val changeFlags = Seq(
      (BusinessNameChangesPage, "Business name"),
      (BusinessAddressChangesPage, "Business address"),
      (ContactDetailsChangesPage, "Business contact details"),
      (CorrespondenceDetailsChangesPage, "Correspondence details"),
      (TradingDetailsChangesPage, "Trading details"),
      (LicencesPremisesDetailsChangesPage, "Licences and premises")
    )

    changeFlags.foreach { case (page, sectionName) =>
      s"must mark only $sectionName as ready to submit when its change flag is set" in {

        val userAnswers = nonPartnershipAnswers.set(page, true).success.value

        val vm = viewModel(userAnswers, isGroupMember = false)

        vm.sections.filter(_.status == ChangesReadyToSubmit).map(_.name) mustEqual Seq(sectionName)
      }
    }

    "must mark existing partner details as ready to submit if a value is modified" in {
      val partnerIndex = "0000001"

      val userAnswers = partnershipAnswers
        .set(PartnerDetailsContactNumberPage(partnerIndex),
             ContactNumber(
               phoneNumber       = Some("12345678"),
               mobilePhoneNumber = None
             )
            )
        .success
        .value

      val vm = viewModel(userAnswers, isGroupMember = false)

      vm.sections.filter(_.status == ChangesReadyToSubmit).map(_.name) mustEqual Seq("Partner details")
    }

    "must not mark existing partner details as ready to submit if a flag is modified" in {
      val partnerIndex = "0000001"

      val userAnswers = partnershipAnswers.set(PartnerDetailsAddFaxNumberYesNoPage(partnerIndex), true).success.value

      val vm = viewModel(userAnswers, isGroupMember = false)

      vm.sections.filter(_.status == ChangesReadyToSubmit).map(_.name) mustEqual Seq.empty
    }

    "must mark new partner details as ready to submit if a value is modified and page is complete" in {
      val partnerIndex = 0

      val userAnswers = partnershipAnswers
        .set(PartnerDetailsContactNumberPage(partnerIndex),
             ContactNumber(
               phoneNumber       = Some("12345678"),
               mobilePhoneNumber = None
             )
            )
        .success
        .value
        .set(PartnerDetailsAddPartnerCompletedPage(partnerIndex), true)
        .success
        .value

      val vm = viewModel(userAnswers, isGroupMember = false)

      vm.sections.filter(_.status == ChangesReadyToSubmit).map(_.name) mustEqual Seq("Partner details")
    }

    "must not mark new partner details as ready to submit if a value is modified and page is incomplete" in {
      val partnerIndex = 0

      val userAnswers = partnershipAnswers
        .set(PartnerDetailsContactNumberPage(partnerIndex),
             ContactNumber(
               phoneNumber       = Some("12345678"),
               mobilePhoneNumber = None
             )
            )
        .success
        .value
        .set(PartnerDetailsAddPartnerCompletedPage(partnerIndex), false)
        .success
        .value

      val vm = viewModel(userAnswers, isGroupMember = false)

      vm.sections.filter(_.status == ChangesReadyToSubmit).map(_.name) mustEqual Seq.empty
    }

    "must not mark new partner details as ready to submit if a flag is modified and page is incomplete" in {
      val partnerIndex = 0

      val userAnswers = partnershipAnswers
        .set(PartnerDetailsAddFaxNumberYesNoPage(partnerIndex), true)
        .success
        .value
        .set(PartnerDetailsAddPartnerCompletedPage(partnerIndex), false)
        .success
        .value

      val vm = viewModel(userAnswers, isGroupMember = false)

      vm.sections.filter(_.status == ChangesReadyToSubmit).map(_.name) mustEqual Seq.empty
    }

    "must not mark new partner details as ready to submit if a flag is modified and page is complete" in {
      val partnerIndex = 0

      val userAnswers = partnershipAnswers
        .set(PartnerDetailsAddFaxNumberYesNoPage(partnerIndex), true)
        .success
        .value
        .set(PartnerDetailsAddPartnerCompletedPage(partnerIndex), true)
        .success
        .value

      val vm = viewModel(userAnswers, isGroupMember = false)

      vm.sections.filter(_.status == ChangesReadyToSubmit).map(_.name) mustEqual Seq.empty
    }

    "must ignore the submitted flags when working out the status" in {

      // The submitted flags only record that the user has walked through a section. On their own
      // they are not a change, so the section must still read as no details changed.
      val userAnswers =
        nonPartnershipAnswers
          .set(BusinessNameSubmittedPage, true)
          .success
          .value
          .set(BusinessContactDetailsSubmittedPage, true)
          .success
          .value
          .set(CorrespondenceDetailsSubmittedPage, true)
          .success
          .value
          .set(TradingDetailsSubmittedPage, true)
          .success
          .value

      val vm = viewModel(userAnswers, isGroupMember = false)

      vm.sections.map(_.status).distinct mustEqual Seq(NoDetailsChanged)
      vm.hasChanges mustEqual false
    }
    "must use the supplied controlling body URL for a group member" in {

      val expectedUrl =
        controllers.controllingbody.routes.ControllingBodyChangeScreenerController
          .onPageLoad()
          .url

      val vm = viewModel(
        nonPartnershipAnswers,
        isGroupMember      = true,
        controllingBodyUrl = expectedUrl
      )

      vm.sections.find(_.name == "Controlling body details").value.url mustEqual expectedUrl
    }

    "must link the group member details section to page not found" in {

      val vm = viewModel(nonPartnershipAnswers, isGroupMember = true)

      vm.sections.find(_.name == "Group member details").value.url mustEqual
        routes.PageNotFoundController.onPageLoad().url
    }
  }

  "ChangeRegistrationDetailsViewModel" - {

    "must not offer the submit button when nothing has changed" in {

      val vm = viewModel(nonPartnershipAnswers, isGroupMember = false)

      vm.hasChanges mustEqual false
      vm.showSubmit mustEqual false
      vm.showNoChangesMessage mustEqual true
    }

    "must offer the submit button when at least one section has changes" in {

      val userAnswers = nonPartnershipAnswers.set(TradingDetailsChangesPage, true).success.value

      val vm = viewModel(userAnswers, isGroupMember = false)

      vm.hasChanges mustEqual true
      vm.showSubmit mustEqual true
      vm.showNoChangesMessage mustEqual false
    }

    "must not offer the submit button when the only outstanding section needs completing" in {

      val vm =
        ChangeRegistrationDetailsViewModel(
          mgdRegNumber      = mgdRegNum,
          managementHomeUrl = managementHomeUrl,
          submitUrl         = routes.DeclareAndSubmitController.onPageLoad().url,
          sections = Seq(
            RegistrationSectionRow("Controlling body details", "/controlling-body", NeedsCompleting),
            RegistrationSectionRow("Trading details", "/trading-details", NoDetailsChanged)
          )
        )

      vm.hasChanges mustEqual false
      vm.showSubmit mustEqual false
    }
  }
}
