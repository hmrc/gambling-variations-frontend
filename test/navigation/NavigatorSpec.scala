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

package navigation

import base.SpecBase
import controllers.partnerdetails.PartnerDetailsHelper
import controllers.partnerdetails.routes.*
import controllers.routes
import models.*
import models.BusinessType.{Corporatebody, Soleproprietor}
import models.CorrespondenceChangeAddrOption.*
import models.cancellation.ReasonForCancellation
import models.controllingbody.ControllingBodyChangeOption.*
import pages.*
import pages.businessaddress.*
import pages.businessname.*
import pages.cancellation.*
import pages.contactdetails.*
import pages.controllingbody.*
import pages.correspondencedetails.*
import pages.licencespremises.*
import pages.partnerdetails.*
import pages.returnperiods.*
import pages.tradingdetails.*
import pages.tradingdetails.associatedregnumbers.*
import pages.tradingdetails.previousregnumbers.*
import play.api.libs.json.{JsObject, Json}
import play.api.mvc.Call
import utils.PartnerUtils

import java.time.LocalDate

class NavigatorSpec extends SpecBase {

  private val navigator = new Navigator
  private val emptyAnswers = UserAnswers("id")

  "Navigator" - {

    "in Normal mode" - {

      "should route an unknown page to NotFound" in {
        case object UnknownPage extends Page

        navigator.nextPage(UnknownPage, NormalMode, emptyAnswers) mustBe
          routes.PageNotFoundController.onPageLoad()
      }

      "should route DeclarationPage to the confirmation page" in {
        navigator.nextPage(DeclarationPage, NormalMode, emptyAnswers) mustBe
          controllers.routes.ChangesSubmittedController.onPageLoad()
      }

      "should route TradingNamePage to CheckBusinessName" in {
        navigator.nextPage(TradingNamePage, NormalMode, emptyAnswers) mustBe
          controllers.businessname.routes.CheckBusinessNameController.onPageLoad()
      }

      "should route BusinessNamePage to CheckBusinessName" in {
        navigator.nextPage(BusinessNamePage, NormalMode, emptyAnswers) mustBe
          controllers.businessname.routes.CheckBusinessNameController.onPageLoad()
      }

      "should route RemoveTradeNamePage to CheckBusinessName" in {
        navigator.nextPage(RemoveTradeNamePage, NormalMode, emptyAnswers) mustBe
          controllers.businessname.routes.CheckBusinessNameController.onPageLoad()
      }

      "should route SoleProprietorPage to ChangeBusinessName" in {
        navigator.nextPage(SoleProprietorPage, NormalMode, emptyAnswers) mustBe
          controllers.businessname.routes.ChangeBusinessNameController.onPageLoad(BusinessType.Soleproprietor)
      }

      "should route BusinessContactNumberPage to CheckContactDetails" in {
        navigator.nextPage(BusinessContactNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.businesscontactdetails.routes.CheckBusinessContactDetailsController.onPageLoad()
      }

      "should route BusinessEmailAddressPage to CheckContactDetails" in {
        navigator.nextPage(BusinessEmailAddressPage, NormalMode, emptyAnswers) mustBe
          controllers.businesscontactdetails.routes.CheckBusinessContactDetailsController.onPageLoad()
      }

      "should route BusinessFaxNumberPage to CheckContactDetails" in {
        navigator.nextPage(BusinessFaxNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.businesscontactdetails.routes.CheckBusinessContactDetailsController.onPageLoad()
      }

      "should route RemoveEmailAddressPage to CheckContactDetails" in {
        navigator.nextPage(RemoveEmailAddressPage, NormalMode, emptyAnswers) mustBe
          controllers.businesscontactdetails.routes.CheckBusinessContactDetailsController.onPageLoad()
      }

      "should route RemoveFaxNumberPage to CheckContactDetails" in {
        navigator.nextPage(RemoveFaxNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.businesscontactdetails.routes.CheckBusinessContactDetailsController.onPageLoad()
      }

      "should route BusinessTradeClassPage to CheckTradingDetails" in {
        navigator.nextPage(BusinessTradeClassPage, NormalMode, emptyAnswers) mustBe
          controllers.tradingdetails.routes.CheckTradingDetailsController.onPageLoad()
      }

      "should route OtherTradeClassPage to CheckTradingDetails" in {
        navigator.nextPage(OtherTradeClassPage, NormalMode, emptyAnswers) mustBe
          controllers.tradingdetails.routes.CheckTradingDetailsController.onPageLoad()
      }

      "should route IsSeasonalBusinessPage to CheckTradingDetails" in {
        navigator.nextPage(IsSeasonalBusinessPage, NormalMode, emptyAnswers) mustBe
          controllers.tradingdetails.routes.CheckTradingDetailsController.onPageLoad()
      }

      "should route AddAssociatedRegistrationNumberPage to AssociatedRegNumber when answer is true" in {
        val answers =
          emptyAnswers
            .set(AddAssociatedRegistrationNumberPage, true)
            .success
            .value

        navigator.nextPage(AddAssociatedRegistrationNumberPage, NormalMode, answers) mustBe
          controllers.tradingdetails.routes.AssociatedRegNumberController.onPageLoad()
      }

      "should route AddAssociatedRegistrationNumberPage to CheckTradingDetails when answer is false" in {
        val answers =
          emptyAnswers
            .set(AddAssociatedRegistrationNumberPage, false)
            .success
            .value

        navigator.nextPage(AddAssociatedRegistrationNumberPage, NormalMode, answers) mustBe
          controllers.tradingdetails.routes.CheckTradingDetailsController.onPageLoad()
      }

      "should route AddAssociatedRegistrationNumberPage to SystemError when unanswered" in {
        navigator.nextPage(AddAssociatedRegistrationNumberPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route AssociatedRegNumberPage to AssociatedRegistrationNumbersList" in {
        navigator.nextPage(AssociatedRegNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.tradingdetails.routes.AssociatedRegistrationNumbersListController.onPageLoad()
      }

      "should route AssociatedRegistrationNumbersPage to AssociatedRegistrationNumbersList" in {
        navigator.nextPage(AssociatedRegistrationNumbersPage, NormalMode, emptyAnswers) mustBe
          controllers.tradingdetails.routes.AssociatedRegistrationNumbersListController.onPageLoad()
      }

      "should route RemoveAssociatedRegNumberPage to AssociatedRegistrationNumbersList when registration numbers exist" in {
        val answers =
          emptyAnswers
            .set(AssociatedRegistrationNumbersPage, Seq("ABC123"))
            .success
            .value

        navigator.nextPage(RemoveAssociatedRegNumberPage, NormalMode, answers) mustBe
          controllers.tradingdetails.routes.AssociatedRegistrationNumbersListController.onPageLoad()
      }

      "should route RemoveAssociatedRegNumberPage to CheckTradingDetails when registration numbers are empty" in {
        val answers =
          emptyAnswers
            .set(AssociatedRegistrationNumbersPage, Seq.empty[String])
            .success
            .value

        navigator.nextPage(RemoveAssociatedRegNumberPage, NormalMode, answers) mustBe
          controllers.tradingdetails.routes.CheckTradingDetailsController.onPageLoad()
      }

      "should route RemoveAssociatedRegNumberPage to CheckTradingDetails when registration numbers are missing" in {
        navigator.nextPage(RemoveAssociatedRegNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.tradingdetails.routes.CheckTradingDetailsController.onPageLoad()
      }

      "should route PreviousRegNumberPage to PreviousRegistrationNumber" in {
        navigator.nextPage(PreviousRegNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.tradingdetails.routes.PreviousRegistrationNumberController.onPageLoad()
      }

      "should route AddPreviousRegistrationNumberPage to PreviousRegistrationNumber when answer is true" in {
        val answers =
          emptyAnswers
            .set(AddPreviousRegistrationNumberPage, true)
            .success
            .value

        navigator.nextPage(AddPreviousRegistrationNumberPage, NormalMode, answers) mustBe
          controllers.tradingdetails.routes.PreviousRegistrationNumberController.onPageLoad()
      }

      "should route AddPreviousRegistrationNumberPage to CheckTradingDetails when answer is false" in {
        val answers =
          emptyAnswers
            .set(AddPreviousRegistrationNumberPage, false)
            .success
            .value

        navigator.nextPage(AddPreviousRegistrationNumberPage, NormalMode, answers) mustBe
          controllers.tradingdetails.routes.CheckTradingDetailsController.onPageLoad()
      }

      "should route AddPreviousRegistrationNumberPage to SystemError when unanswered" in {
        navigator.nextPage(AddPreviousRegistrationNumberPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route RemovePreviousRegNumberPage to PreviousRegistrationNumbersList" in {
        navigator.nextPage(RemovePreviousRegNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.tradingdetails.routes.PreviousRegistrationNumbersListController.onPageLoad()
      }

      "should route LicencesNumberPage to CheckLicencesAndPremisesController" in {
        navigator.nextPage(LicenceNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
      }

      "should route RemoveLicencesNumberPage to CheckLicencesAndPremisesController" in {
        navigator.nextPage(RemoveLicenceNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
      }

      "should route a licence change to PremisesNotCoveredYesNoController when the premises not covered question is in scope and unanswered" in {
        val inScope = emptyAnswers.set(LicenceHeldByLandlordPage, "1").success.value

        Seq(LicenceNumberPage, LicenceHeldByLandlordPage, OtherLicencesAndPermitsGBPage, OtherLicencesAndPermitsNIPage).foreach { page =>
          navigator.nextPage(page, NormalMode, inScope) mustBe
            controllers.licencespremises.routes.PremisesNotCoveredYesNoController.onPageLoad()
        }
      }

      "should route a licence change to CheckLicencesAndPremisesController when the premises not covered question has been answered" in {
        val answered = emptyAnswers
          .set(LicenceHeldByLandlordPage, "1")
          .success
          .value
          .set(LicencePremisesNotCoveredPage, "0")
          .success
          .value

        navigator.nextPage(LicenceHeldByLandlordPage, NormalMode, answered) mustBe
          controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
      }

      "should route a licence change to CheckLicencesAndPremisesController when the premises not covered question is out of scope" in {
        val outOfScope = emptyAnswers.set(LicenceHeldByLandlordPage, "0").success.value

        navigator.nextPage(LicenceHeldByLandlordPage, NormalMode, outOfScope) mustBe
          controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
      }

      "should route LicenceHeldByLandlordPage to CheckLicencesAndPremisesController" in {
        navigator.nextPage(LicenceHeldByLandlordPage, NormalMode, emptyAnswers) mustBe
          controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
      }

      "should route OtherLicencesAndPermitsGBPage to CheckLicencesAndPremisesController" in {
        navigator.nextPage(OtherLicencesAndPermitsGBPage, NormalMode, emptyAnswers) mustBe
          controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
      }

      "should route OtherLicencesAndPermitsNIPage to CheckLicencesAndPremisesController" in {
        navigator.nextPage(OtherLicencesAndPermitsNIPage, NormalMode, emptyAnswers) mustBe
          controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
      }

      "should route LicencePremisesNotCoveredPage to CheckLicencesAndPremisesController" in {
        navigator.nextPage(LicencePremisesNotCoveredPage, NormalMode, emptyAnswers) mustBe
          controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
      }

      "should route LicencesPremisesPage to CheckLicencesAndPremisesController" in {
        navigator.nextPage(LicencesPremisesPage, NormalMode, emptyAnswers) mustBe
          controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
      }

      "should route RemovePremisesDetailsYesNoPage to CheckLicencesAndPremisesController" in {
        navigator.nextPage(RemovePremisesDetailsYesNoPage, NormalMode, emptyAnswers) mustBe
          controllers.licencespremises.routes.CheckLicencesAndPremisesController.onPageLoad()
      }

      "return period navigation" - {

        "should route NonStandardReturnPeriodsPage to ChooseReturnPeriods when SwitchToStandard is selected" in {
          val answers =
            emptyAnswers
              .set(
                NonStandardReturnPeriodsPage,
                NonStandardReturnPeriodsOptions.SwitchToStandard
              )
              .success
              .value

          navigator.nextPage(NonStandardReturnPeriodsPage, NormalMode, answers) mustBe
            controllers.routes.ChangeRegistrationDetailsController
              .onPageLoad()
        }

        "should route NonStandardReturnPeriodsPage to the first non-standard period date when KeepNonStandardAndChangeDates is selected" in {
          val answers =
            emptyAnswers
              .set(
                NonStandardReturnPeriodsPage,
                NonStandardReturnPeriodsOptions.KeepNonStandardAndChangeDates
              )
              .success
              .value

          navigator.nextPage(NonStandardReturnPeriodsPage, NormalMode, answers) mustBe
            controllers.returnperiods.routes.EnterNonStandardPeriodDateController
              .onPageLoad(1, NormalMode)
        }

        "should route NonStandardReturnPeriodsPage to ChangeRegistrationDetails when KeepNonStandard is selected" in {
          val answers =
            emptyAnswers
              .set(
                NonStandardReturnPeriodsPage,
                NonStandardReturnPeriodsOptions.KeepNonStandard
              )
              .success
              .value

          navigator.nextPage(NonStandardReturnPeriodsPage, NormalMode, answers) mustBe
            routes.ChangeRegistrationDetailsController.onPageLoad()
        }

        "should route NonStandardReturnPeriodsPage to SystemError when unanswered" in {
          navigator.nextPage(
            NonStandardReturnPeriodsPage,
            NormalMode,
            emptyAnswers
          ) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        "should route ChooseReturnPeriodsPage to the first non-standard period date page" in {
          navigator.nextPage(ChooseReturnPeriodsPage, NormalMode, emptyAnswers) mustBe
            controllers.returnperiods.routes.EnterNonStandardPeriodDateController
              .onPageLoad(1, NormalMode)
        }

        "should route NonStandardPeriodDate1Page to the second non-standard period date page" in {
          navigator.nextPage(NonStandardPeriodDate1Page, NormalMode, emptyAnswers) mustBe
            controllers.returnperiods.routes.EnterNonStandardPeriodDateController
              .onPageLoad(2, NormalMode)
        }

        "should route NonStandardPeriodDate2Page to the third non-standard period date page" in {
          navigator.nextPage(NonStandardPeriodDate2Page, NormalMode, emptyAnswers) mustBe
            controllers.returnperiods.routes.EnterNonStandardPeriodDateController
              .onPageLoad(3, NormalMode)
        }

        "should route NonStandardPeriodDate3Page to the fourth non-standard period date page" in {
          navigator.nextPage(NonStandardPeriodDate3Page, NormalMode, emptyAnswers) mustBe
            controllers.returnperiods.routes.EnterNonStandardPeriodDateController
              .onPageLoad(4, NormalMode)
        }

        "should route NonStandardPeriodDate4Page to the fifth non-standard period date page" in {
          navigator.nextPage(NonStandardPeriodDate4Page, NormalMode, emptyAnswers) mustBe
            controllers.returnperiods.routes.EnterNonStandardPeriodDateController
              .onPageLoad(5, NormalMode)
        }

        "should route NonStandardPeriodDate5Page to the sixth non-standard period date page" in {
          navigator.nextPage(NonStandardPeriodDate5Page, NormalMode, emptyAnswers) mustBe
            controllers.returnperiods.routes.EnterNonStandardPeriodDateController
              .onPageLoad(6, NormalMode)
        }

        "should route NonStandardPeriodDate6Page to the seventh non-standard period date page" in {
          navigator.nextPage(NonStandardPeriodDate6Page, NormalMode, emptyAnswers) mustBe
            controllers.returnperiods.routes.EnterNonStandardPeriodDateController
              .onPageLoad(7, NormalMode)
        }

        "should route NonStandardPeriodDate7Page to the eighth non-standard period date page" in {
          navigator.nextPage(NonStandardPeriodDate7Page, NormalMode, emptyAnswers) mustBe
            controllers.returnperiods.routes.EnterNonStandardPeriodDateController
              .onPageLoad(8, NormalMode)
        }

        "should route NonStandardPeriodDate8Page to CheckReturnPeriods" in {
          navigator.nextPage(NonStandardPeriodDate8Page, NormalMode, emptyAnswers) mustBe
            controllers.returnperiods.routes.CheckReturnPeriodsController
              .onPageLoad()
        }

        "cancellation navigation" - {
          "should route CancelRegistrationDatePage to ReasonForCancellation if is part of a group" in {
            val answers =
              emptyAnswers.set(GroupMemberPage, false).success.value

            navigator.nextPage(CancelRegistrationDatePage, NormalMode, answers) mustBe
              controllers.cancellation.routes.ReasonForCancellationController
                .onPageLoad()
          }
          "should route CancelRegistrationDatePage to CheckRegistrationCancellationDetailsController if is part of a group" in {
            val answers =
              emptyAnswers.set(GroupMemberPage, true).success.value

            navigator.nextPage(CancelRegistrationDatePage, NormalMode, answers) mustBe
              controllers.cancellation.routes.CheckRegistrationCancellationDetailsController
                .onPageLoadGroup()
          }

          "should route ReasonForCancellationPage to group registration number when the business is part of a group" in {
            val answers =
              emptyAnswers
                .set(
                  ReasonForCancellationPage,
                  ReasonForCancellation.BusinessIsPartOfTheGroup
                )
                .success
                .value

            navigator.nextPage(ReasonForCancellationPage, NormalMode, answers) mustBe
              controllers.cancellation.routes.ChangeGroupRegistrationNumberController
                .onPageLoad()
          }

          "should route ReasonForCancellationPage to cancellation check answers for any other reason" in {
            val answers =
              emptyAnswers
                .set(
                  ReasonForCancellationPage,
                  ReasonForCancellation.NoLongerNeedToBeRegistered
                )
                .success
                .value

            navigator.nextPage(ReasonForCancellationPage, NormalMode, answers) mustBe
              controllers.cancellation.routes.CheckRegistrationCancellationDetailsController
                .onPageLoad()
          }

          "should route ReasonForCancellationPage to SystemError when unanswered" in {
            navigator.nextPage(ReasonForCancellationPage, NormalMode, emptyAnswers) mustBe
              routes.SystemErrorController.onPageLoad()
          }

          "should route ChangeGroupRegistrationNumberPage to cancellation check answers" in {
            navigator.nextPage(
              ChangeGroupRegistrationNumberPage,
              NormalMode,
              emptyAnswers
            ) mustBe
              controllers.cancellation.routes.CheckRegistrationCancellationDetailsController
                .onPageLoad()
          }

          "should route CancelRegistrationDatePage to group cancellation check answers in NormalMode" in {
            val answers = emptyAnswers.set(GroupMemberPage, true).success.value

            navigator.nextPage(CancelRegistrationDatePage, NormalMode, answers) mustBe
              controllers.cancellation.routes.CheckRegistrationCancellationDetailsController.onPageLoadGroup()
          }

          "should route RegistrationCancellationDeclarationPage to non-group confirmation when not a group member" in {
            val userAnswers = emptyAnswers.set(GroupMemberPage, false).success.value
            navigator.nextPage(RegistrationCancellationDeclarationPage, NormalMode, userAnswers) mustBe
              controllers.cancellation.routes.RegistrationCancellationConfirmationController.onPageLoad()
          }

          "should route RegistrationCancellationDeclarationPage to group confirmation when a group member" in {
            val userAnswers = emptyAnswers.set(GroupMemberPage, true).success.value
            navigator.nextPage(RegistrationCancellationDeclarationPage, NormalMode, userAnswers) mustBe
              controllers.cancellation.routes.RegistrationCancellationConfirmationController.onPageLoadGroup()
          }
        }
      }

    }

    "in Check mode" - {

      Seq(
        ControllingBodyIsUkIncorporatedPage,
        ControllingBodyCountryOfIncorporationPage,
        ControllingBodyDateOfIncorporationPage,
        ControllingBodyCrnPage,
        ControllingBodyForeignCorpRefPage
      )
        .foreach { page =>
          s"should preserve existing navigation for $page pending the CB-CYA tickets" in {
            val answers = emptyAnswers
              .set(ControllingBodyBusinessTypePage, Corporatebody)
              .success
              .value
              .set(ControllingBodyIsUkIncorporatedPage, "1")
              .success
              .value

            navigator.nextPage(page, CheckMode, answers) mustBe routes.ChangeRegistrationDetailsController.onPageLoad()
          }
        }

      "should route DeclarationPage to the change registration details summary in CheckMode" in {
        navigator.nextPage(DeclarationPage, CheckMode, emptyAnswers) mustBe
          routes.ChangeRegistrationDetailsController.onPageLoad()
      }

      "should preserve check mode navigation for a controlling body business name" in {
        navigator.nextPage(ControllingBodyBusinessNamePage, CheckMode, emptyAnswers) mustBe
          routes.ChangeRegistrationDetailsController.onPageLoad()
      }

      "should route ChooseReturnPeriodsPage back to CheckReturnPeriodsController for standard return periods" in {
        val answers = emptyAnswers.set(HasExistingNstpValuesPage, false).success.value

        navigator.nextPage(ChooseReturnPeriodsPage, CheckMode, answers) mustBe
          controllers.returnperiods.routes.CheckReturnPeriodsController.onPageLoad()
      }

      "should route ChooseReturnPeriodsPage to CheckReturnPeriods" in {
        navigator.nextPage(ChooseReturnPeriodsPage, CheckMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.CheckReturnPeriodsController
            .onPageLoad()
      }

      Seq(
        NonStandardPeriodDate1Page,
        NonStandardPeriodDate2Page,
        NonStandardPeriodDate3Page,
        NonStandardPeriodDate4Page,
        NonStandardPeriodDate5Page,
        NonStandardPeriodDate6Page,
        NonStandardPeriodDate7Page,
        NonStandardPeriodDate8Page
      ).zipWithIndex.foreach { case (page, index) =>
        s"should route NonStandardPeriodDate${index + 1}Page to CheckReturnPeriods" in {
          navigator.nextPage(page, CheckMode, emptyAnswers) mustBe
            controllers.returnperiods.routes.CheckReturnPeriodsController
              .onPageLoad()
        }
      }

      "should route any other page to ChangeRegistrationDetails" in {
        navigator.nextPage(BusinessNamePage, CheckMode, emptyAnswers) mustBe
          routes.ChangeRegistrationDetailsController.onPageLoad()
      }

      "should route a non-partner page to ChangeRegistrationDetails" in {
        navigator.nextPage(BusinessNamePage, CheckMode, emptyAnswers) mustBe
          routes.ChangeRegistrationDetailsController.onPageLoad()
      }

    }

    "normal mode correspondence details navigation" - {

      "should route AddCorrespondingDetailsYesNoPage to CorrespondenceName when answer is true" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(AddCorrespondingDetailsYesNoPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceNameController.onPageLoad()
      }

      "should route AddCorrespondingDetailsYesNoPage to ChangeRegistrationDetails when answer is false" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, false)
            .success
            .value

        navigator.nextPage(AddCorrespondingDetailsYesNoPage, NormalMode, answers) mustBe
          routes.ChangeRegistrationDetailsController.onPageLoad()
      }

      "should route AddCorrespondingDetailsYesNoPage to SystemError when unanswered" in {
        navigator.nextPage(AddCorrespondingDetailsYesNoPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route CorrespondenceNamePage to CheckCorrespondenceDetails outside the add correspondence journey" in {
        navigator.nextPage(CorrespondenceNamePage, NormalMode, emptyAnswers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route CorrespondenceNamePage to CorrespondenceAdditionalNameYesNo when adding correspondence details" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceNamePage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceAdditionalNameYesNoController.onPageLoad()
      }

      "should route CorrespondenceAdditionalNameYesNoPage to CorrespondenceAdditionalName when answer is true" in {
        val answers =
          emptyAnswers
            .set(CorrespondenceAdditionalNameYesNoPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceAdditionalNameYesNoPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceAdditionalNameController.onPageLoad()
      }

      "should route CorrespondenceAdditionalNameYesNoPage to CheckCorrespondenceDetails when answer is false outside the add correspondence journey" in {
        val answers =
          emptyAnswers
            .set(CorrespondenceAdditionalNameYesNoPage, false)
            .success
            .value

        navigator.nextPage(CorrespondenceAdditionalNameYesNoPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route CorrespondenceAdditionalNameYesNoPage to CorrespondenceUKAddrScreener when answer is false and adding correspondence details" in {
        val answers =
          emptyAnswers
            .set(CorrespondenceAdditionalNameYesNoPage, false)
            .success
            .value
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceAdditionalNameYesNoPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceUKAddrScreenerController.onPageLoad()
      }

      "should route CorrespondenceAdditionalNameYesNoPage to SystemError when unanswered" in {
        navigator.nextPage(CorrespondenceAdditionalNameYesNoPage, NormalMode, emptyAnswers) mustBe
          controllers.routes.SystemErrorController.onPageLoad()
      }

      "should route CorrespondenceAdditionalNamePage to CheckCorrespondenceDetails outside the add correspondence journey" in {
        navigator.nextPage(CorrespondenceAdditionalNamePage, NormalMode, emptyAnswers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route CorrespondenceAdditionalNamePage to CorrespondenceUKAddrScreener when adding correspondence details" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceAdditionalNamePage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceUKAddrScreenerController.onPageLoad()
      }

      "should route CorrespondenceUKAddrScreenerPage to Address Lookup when answer is true" in {
        val answers =
          emptyAnswers
            .set(CorrespondenceUKAddrScreenerPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceUKAddrScreenerPage, NormalMode, answers) mustBe
          routes.AddressLookupController.initialise()
      }

      "should route CorrespondenceUKAddrScreenerPage to CorrespondenceNonUKAddress when answer is false" in {
        val answers =
          emptyAnswers
            .set(CorrespondenceUKAddrScreenerPage, false)
            .success
            .value

        navigator.nextPage(CorrespondenceUKAddrScreenerPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceNonUKAddressController.onPageLoad()
      }

      "should route CorrespondenceUKAddrScreenerPage to SystemError when unanswered" in {
        navigator.nextPage(CorrespondenceUKAddrScreenerPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route BusinessUKAddrScreenerPage to BusinessUKAddress when answer is true" in {
        val answers =
          emptyAnswers
            .set(BusinessUKAddrScreenerPage, true)
            .success
            .value

        navigator.nextPage(BusinessUKAddrScreenerPage, NormalMode, answers) mustBe
          controllers.businessaddress.routes.BusinessUKAddressController.onPageLoad()
      }

      "should route BusinessUKAddrScreenerPage to BusinessNonUKAddress when answer is false" in {
        val answers =
          emptyAnswers
            .set(BusinessUKAddrScreenerPage, false)
            .success
            .value

        navigator.nextPage(BusinessUKAddrScreenerPage, NormalMode, answers) mustBe
          controllers.businessaddress.routes.BusinessNonUKAddressController.onPageLoad()
      }

      "should route BusinessAddressAdditionalInformationPage to CheckBusinessAddress when answered" in {
        val answers =
          emptyAnswers
            .set(BusinessAddressAdditionalInformationPage, "INFORMATION")
            .success
            .value

        navigator.nextPage(BusinessAddressAdditionalInformationPage, NormalMode, answers) mustBe
          controllers.businessaddress.routes.CheckBusinessAddressController.onPageLoad()
      }

      "should route BusinessUKAddrScreenerPage to SystemError when unanswered" in {
        navigator.nextPage(BusinessUKAddrScreenerPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route BusinessAddressUkPage to BusinessAddrInfoScreener if in Add flow" in {
        val ua = UserAnswers("id").set(BusinessAddressAddFlowPage, true).success.value

        navigator.nextPage(BusinessAddressUkPage, NormalMode, ua) mustBe
          controllers.businessaddress.routes.BusinessAddrInfoScreenerController.onPageLoad()
      }

      "should route BusinessAddressNonUkPage to BusinessAddrInfoScreener if in Add flow" in {
        val ua = UserAnswers("id").set(BusinessAddressAddFlowPage, true).success.value

        navigator.nextPage(BusinessAddressNonUkPage, NormalMode, ua) mustBe
          controllers.businessaddress.routes.BusinessAddrInfoScreenerController.onPageLoad()
      }

      "should route BusinessAddressUk or NonUk to BusinessAddressPage if in normal flow" in {

        navigator.nextPage(BusinessAddressNonUkPage, NormalMode, emptyAnswers) mustBe
          controllers.businessaddress.routes.CheckBusinessAddressController.onPageLoad()
      }

      "should route CorrespondenceAddressUkPage to CorrespondenceAddrInfoScreener when adding correspondence details" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceAddressUkPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceAddrInfoScreenerController.onPageLoad()
      }

      "should route CorrespondenceAddressUkPage to CheckCorrespondenceDetails outside the add correspondence journey" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, false)
            .success
            .value

        navigator.nextPage(CorrespondenceAddressUkPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route CorrespondenceAddressNonUkPage to CorrespondenceAddrInfoScreener when adding correspondence details" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceAddressNonUkPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceAddrInfoScreenerController.onPageLoad()
      }

      "should route CorrespondenceAddressNonUkPage to CheckCorrespondenceDetails outside the add correspondence journey" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, false)
            .success
            .value

        navigator.nextPage(CorrespondenceAddressNonUkPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route CorrespondenceChangeAddrScreenerPage to CorrespondenceNonUKAddress when changing from a UK address to a non-UK address" in {
        val answers =
          emptyAnswers
            .set(
              CorrespondenceAddressUkPage,
              Address(
                address1 = "line1",
                address2 = Some("line2"),
                address3 = None,
                address4 = None,
                postcode = Some("AA1 1AA"),
                country  = Some("GB")
              )
            )
            .success
            .value
            .set(CorrespondenceChangeAddrScreenerPage, ChangeToNonUkAddress)
            .success
            .value

        navigator.nextPage(CorrespondenceChangeAddrScreenerPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceNonUKAddressController.onPageLoad()
      }

      "should route CorrespondenceChangeAddrScreenerPage to Address Lookup when changing to a different UK address" in {
        val answers =
          emptyAnswers
            .set(
              CorrespondenceAddressUkPage,
              Address(
                address1 = "line1",
                address2 = Some("line2"),
                address3 = None,
                address4 = None,
                postcode = Some("AA1 1AA"),
                country  = Some("GB")
              )
            )
            .success
            .value
            .set(CorrespondenceChangeAddrScreenerPage, DifferentUkAddress)
            .success
            .value

        navigator.nextPage(CorrespondenceChangeAddrScreenerPage, NormalMode, answers) mustBe
          routes.AddressLookupController.initialise()
      }

      "should route CorrespondenceChangeAddrScreenerPage to CorrespondenceUKAddress when editing a UK address" in {
        val answers =
          emptyAnswers
            .set(
              CorrespondenceAddressUkPage,
              Address(
                address1 = "line1",
                address2 = Some("line2"),
                address3 = None,
                address4 = None,
                postcode = Some("AA1 1AA"),
                country  = Some("GB")
              )
            )
            .success
            .value
            .set(CorrespondenceChangeAddrScreenerPage, EditCurrentAddress)
            .success
            .value

        navigator.nextPage(CorrespondenceChangeAddrScreenerPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceUKAddressController.onPageLoad()
      }

      "should route CorrespondenceChangeAddrScreenerPage to Address Lookup when changing from a non-UK address" in {
        val answers =
          emptyAnswers
            .set(CorrespondenceChangeAddrScreenerPage, ChangeToUkAddress)
            .success
            .value

        navigator.nextPage(CorrespondenceChangeAddrScreenerPage, NormalMode, answers) mustBe
          routes.AddressLookupController.initialise()
      }

      "should route CorrespondenceChangeAddrScreenerPage to CorrespondenceNonUKAddress when editing a non-UK address" in {
        val answers =
          emptyAnswers
            .set(CorrespondenceChangeAddrScreenerPage, EditCurrentAddress)
            .success
            .value

        navigator.nextPage(CorrespondenceChangeAddrScreenerPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceNonUKAddressController.onPageLoad()
      }

      "should route CorrespondenceChangeAddrScreenerPage to SystemError when unanswered" in {
        navigator.nextPage(CorrespondenceChangeAddrScreenerPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route BusinessChangeAddrScreenerPage to BusinessUkAddress when changing to a different UK address" in {
        val answers =
          emptyAnswers
            .set(BusinessChangeAddrScreenerPage, BusinessChangeAddrOption.DifferentUkAddress)
            .success
            .value

        navigator.nextPage(BusinessChangeAddrScreenerPage, NormalMode, answers) mustBe
          controllers.businessaddress.routes.BusinessUKAddressController.onPageLoad()
      }

      "should route BusinessChangeAddrScreenerPage to BusinessNonUkAddress when changing to a non-UK address" in {
        val answers =
          emptyAnswers
            .set(BusinessChangeAddrScreenerPage, BusinessChangeAddrOption.ChangeToNonUkAddress)
            .success
            .value

        navigator.nextPage(BusinessChangeAddrScreenerPage, NormalMode, answers) mustBe
          controllers.businessaddress.routes.BusinessNonUKAddressController.onPageLoad()
      }

      "should route BusinessChangeAddrScreenerPage to BusinessUkAddress when changing to a UK address" in {
        val answers =
          emptyAnswers
            .set(BusinessChangeAddrScreenerPage, BusinessChangeAddrOption.ChangeToUkAddress)
            .success
            .value

        navigator.nextPage(BusinessChangeAddrScreenerPage, NormalMode, answers) mustBe
          controllers.businessaddress.routes.BusinessUKAddressController.onPageLoad()
      }

      "should route BusinessChangeAddrScreenerPage to BusinessAddressUK when editing the current UK address" in {
        val answers =
          emptyAnswers
            .set(BusinessChangeAddrScreenerPage, BusinessChangeAddrOption.EditCurrentAddress)
            .success
            .value
            .set(BusinessAddressUkPage, Address("1", Some("2"), Some("3"), Some("4"), Some("postcode"), Some("country")))
            .success
            .value

        navigator.nextPage(BusinessChangeAddrScreenerPage, NormalMode, answers) mustBe
          controllers.businessaddress.routes.BusinessUKAddressController.onPageLoad()
      }

      "should route BusinessChangeAddrScreenerPage to BusinessAddressNonUK when editing the current nonUK address" in {
        val answers =
          emptyAnswers
            .set(BusinessChangeAddrScreenerPage, BusinessChangeAddrOption.EditCurrentAddress)
            .success
            .value
            .set(BusinessAddressNonUkPage, Address("1", Some("2"), Some("3"), Some("4"), Some("postcode"), Some("country")))
            .success
            .value

        navigator.nextPage(BusinessChangeAddrScreenerPage, NormalMode, answers) mustBe
          controllers.businessaddress.routes.BusinessNonUKAddressController.onPageLoad()
      }

      "should route BusinessChangeAddrScreenerPage to SystemError when unanswered" in {
        navigator.nextPage(BusinessChangeAddrScreenerPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route AddCorrespondenceAddressAdditionalInformationPage to CorrespondenceAdditionalInfo when answer is true" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondenceAddressAdditionalInformationPage, true)
            .success
            .value

        navigator.nextPage(AddCorrespondenceAddressAdditionalInformationPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceAdditionalInfoController.onPageLoad()
      }

      "should route AddCorrespondenceAddressAdditionalInformationPage to CorrespondenceContactNumber when answer is false and adding correspondence details" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondenceAddressAdditionalInformationPage, false)
            .success
            .value
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(AddCorrespondenceAddressAdditionalInformationPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceContactNumberController.onPageLoad()
      }

      "should route AddCorrespondenceAddressAdditionalInformationPage to CheckCorrespondenceDetails when answer is false outside the add correspondence journey" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondenceAddressAdditionalInformationPage, false)
            .success
            .value
            .set(AddCorrespondingDetailsYesNoPage, false)
            .success
            .value

        navigator.nextPage(AddCorrespondenceAddressAdditionalInformationPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route AddCorrespondenceAddressAdditionalInformationPage to SystemError when unanswered" in {
        navigator.nextPage(AddCorrespondenceAddressAdditionalInformationPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route CorrespondenceAdditionalInformationPage to CheckCorrespondenceDetails outside the add correspondence journey" in {
        navigator.nextPage(CorrespondenceAdditionalInformationPage,
                           NormalMode,
                           emptyAnswers
                          ) mustBe controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route CorrespondenceAdditionalInformationPage to CorrespondenceContactNumber when adding correspondence details" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceAdditionalInformationPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceContactNumberController.onPageLoad()
      }

      "should route CorrespondenceContactNumberPage to CheckCorrespondenceDetails outside the add correspondence journey" in {
        navigator.nextPage(CorrespondenceContactNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route CorrespondenceContactNumberPage to FaxNumberForCorrespondenceYesNo when adding correspondence details" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceContactNumberPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.FaxNumberForCorrespondenceYesNoController.onPageLoad()
      }

      "should route AddCorrespondenceFaxNumberPage to CorrespondenceFaxNumber when answer is true" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondenceFaxNumberPage, true)
            .success
            .value

        navigator.nextPage(AddCorrespondenceFaxNumberPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceFaxNumberController.onPageLoad()
      }

      "should route AddCorrespondenceFaxNumberPage to CheckCorrespondenceDetails when answer is false" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondenceFaxNumberPage, false)
            .success
            .value

        navigator.nextPage(AddCorrespondenceFaxNumberPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route AddCorrespondenceFaxNumberPage to SystemError when unanswered" in {
        navigator.nextPage(AddCorrespondenceFaxNumberPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route CorrespondenceFaxNumberPage to CheckCorrespondenceDetails outside the add correspondence journey" in {
        navigator.nextPage(CorrespondenceFaxNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route CorrespondenceFaxNumberPage to AddEmailAddressForCorrespondenceYesNo when adding correspondence details" in {
        val answers =
          emptyAnswers
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceFaxNumberPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.AddEmailAddressForCorrespondenceYesNoController.onPageLoad()
      }

      "should route RemoveCorrespondenceFaxNumberPage to CheckCorrespondenceDetails" in {
        navigator.nextPage(RemoveCorrespondenceFaxNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route AddEmailAddressForCorrespondenceYesNoPage to CorrespondenceEmailAddress when answer is true" in {
        val answers =
          emptyAnswers
            .set(AddEmailAddressForCorrespondenceYesNoPage, true)
            .success
            .value

        navigator.nextPage(AddEmailAddressForCorrespondenceYesNoPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CorrespondenceEmailAddressController.onPageLoad()
      }

      "should route AddEmailAddressForCorrespondenceYesNoPage to CheckCorrespondenceDetails when answer is false and adding correspondence details" in {
        val answers =
          emptyAnswers
            .set(AddEmailAddressForCorrespondenceYesNoPage, false)
            .success
            .value
            .set(AddCorrespondingDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(AddEmailAddressForCorrespondenceYesNoPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route AddEmailAddressForCorrespondenceYesNoPage to CheckCorrespondenceDetails when answer is false outside the add correspondence journey" in {
        val answers =
          emptyAnswers
            .set(AddEmailAddressForCorrespondenceYesNoPage, false)
            .success
            .value
            .set(AddCorrespondingDetailsYesNoPage, false)
            .success
            .value

        navigator.nextPage(AddEmailAddressForCorrespondenceYesNoPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route AddEmailAddressForCorrespondenceYesNoPage to SystemError when unanswered" in {
        navigator.nextPage(AddEmailAddressForCorrespondenceYesNoPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route CorrespondenceEmailPage to CheckCorrespondenceDetails" in {
        navigator.nextPage(CorrespondenceEmailPage, NormalMode, emptyAnswers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route RemoveCorrespondenceEmailAddressPage to CheckCorrespondenceDetails" in {
        navigator.nextPage(RemoveCorrespondenceEmailAddressPage, NormalMode, emptyAnswers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route RemoveCorrespondenceDetailsYesNoPage to ChangeRegistrationDetails when answer is true" in {
        val answers =
          emptyAnswers
            .set(RemoveCorrespondenceDetailsYesNoPage, true)
            .success
            .value

        navigator.nextPage(RemoveCorrespondenceDetailsYesNoPage, NormalMode, answers) mustBe
          routes.ChangeRegistrationDetailsController.onPageLoad()
      }

      "should route RemoveCorrespondenceDetailsYesNoPage to CheckCorrespondenceDetails when answer is false" in {
        val answers =
          emptyAnswers
            .set(RemoveCorrespondenceDetailsYesNoPage, false)
            .success
            .value

        navigator.nextPage(RemoveCorrespondenceDetailsYesNoPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route CorrespondenceUKAddrScreenerPage to CheckCorrespondenceDetails when the answer remains UK" in {
        val answers =
          emptyAnswers
            .set(
              CorrespondenceAddressUkPage,
              Address(
                address1 = "line1",
                address2 = Some("line2"),
                address3 = None,
                address4 = None,
                postcode = Some("AA1 1AA"),
                country  = Some("GB")
              )
            )
            .success
            .value
            .set(CorrespondenceUKAddrScreenerPage, true)
            .success
            .value

        navigator.nextPage(CorrespondenceUKAddrScreenerPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route CorrespondenceUKAddrScreenerPage to CheckCorrespondenceDetails when the answer remains non-UK" in {
        val answers =
          emptyAnswers
            .set(
              CorrespondenceAddressNonUkPage,
              Address(
                address1 = "line1",
                address2 = Some("line2"),
                address3 = None,
                address4 = None,
                postcode = None,
                country  = Some("France")
              )
            )
            .success
            .value
            .set(CorrespondenceUKAddrScreenerPage, false)
            .success
            .value

        navigator.nextPage(CorrespondenceUKAddrScreenerPage, NormalMode, answers) mustBe
          controllers.correspondencedetails.routes.CheckCorrespondenceDetailsController.onPageLoad()
      }

      "should route RemoveCorrespondenceDetailsYesNoPage to SystemError when unanswered" in {
        navigator.nextPage(RemoveCorrespondenceDetailsYesNoPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

    }

    "normal mode controlling body details navigation" - {

      "should return to check controlling body details when a business partner number exists" in {
        val answers = emptyAnswers.set(ControllingBodyBusinessPartnerNumberPage, "1234567890").success.value

        navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.CheckControllingBodyDetailsController.onPageLoad()
      }

      "should return to check controlling body details when an existing controlling body is changed to a partnership" in {
        val answers =
          UserAnswers(
            "id",
            Json.obj(
              "controllingBodyDetails" -> Json.obj(
                "mgdRegNumber"          -> "XGM00000001761",
                "businessPartnerNumber" -> "1234567890",
                "typeOfControllingBody" -> BusinessType.Partnership.code,
                "businessName"          -> "New Partnership"
              )
            )
          )

        navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.CheckControllingBodyDetailsController.onPageLoad()
      }

      Seq(None, Some(""), Some("   ")).foreach { businessPartnerNumber =>
        Seq(None, Some(EditDetails), Some(ProvideNew)).foreach { changeAnswer =>
          s"should continue setup to the trading name screener with business partner number $businessPartnerNumber and change answer $changeAnswer" in {
            val answers = emptyAnswers
              .set(ControllingBodyBusinessNamePage, "Unincorporated business Name")
              .success
              .value
              .setIfDefined(ControllingBodyBusinessPartnerNumberPage, businessPartnerNumber)
              .success
              .value
              .setIfDefined(ControllingBodyChangeScreenerPage, changeAnswer)
              .success
              .value

            navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, answers) mustBe
              controllers.controllingbody.routes.ControllingBodyAddTradingNameYesNoController.onPageLoad()
          }
        }
      }

      "should route ControllingBodyChangeScreenerPage to CheckControllingBodyDetails when the answer is EditDetails" in {
        val answers =
          emptyAnswers
            .set(ControllingBodyChangeScreenerPage, EditDetails)
            .success
            .value

        navigator.nextPage(ControllingBodyChangeScreenerPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.CheckControllingBodyDetailsController.onPageLoad()
      }

      "should route ControllingBodyChangeScreenerPage to ControllingBodyNotProvidedYesNo when the answer is ProvideNew" in {
        val answers =
          emptyAnswers
            .set(ControllingBodyChangeScreenerPage, ProvideNew)
            .success
            .value

        navigator.nextPage(ControllingBodyChangeScreenerPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ControllingBodyNotProvidedYesNoController.onPageLoad()
      }

      "should route ControllingBodyChangeScreenerPage to ChangeRegistrationDetails when the answer is KeepSame" in {
        val answers =
          emptyAnswers
            .set(ControllingBodyChangeScreenerPage, KeepSame)
            .success
            .value

        navigator.nextPage(ControllingBodyChangeScreenerPage, NormalMode, answers) mustBe
          routes.ChangeRegistrationDetailsController.onPageLoad()
      }

      "should route ControllingBodyChangeScreenerPage to SystemError when there is no answer" in {
        navigator.nextPage(ControllingBodyChangeScreenerPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route ControllingBodySoleProprietorPage to CB-DOB" in {
        navigator.nextPage(ControllingBodySoleProprietorPage, NormalMode, emptyAnswers) mustBe
          controllers.controllingbody.routes.ControllingBodySoleProprietorDobController.onPageLoad()
      }

      "should route ControllingBodyDateOfBirthPage to CB-TN-SC" in {
        navigator.nextPage(ControllingBodyDateOfBirthPage, NormalMode, emptyAnswers) mustBe
          controllers.controllingbody.routes.ControllingBodyAddTradingNameYesNoController.onPageLoad()
      }

      "should route ControllingBodyEmailPage to CheckControllingBodyDetails" in {
        navigator.nextPage(ControllingBodyEmailPage, NormalMode, emptyAnswers) mustBe
          controllers.controllingbody.routes.CheckControllingBodyDetailsController.onPageLoad()
      }

      "add-flow controlling body incorporation" - {
        // Use the numeric business-type format stored by the controllers.
        given play.api.libs.json.Format[BusinessType] = BusinessType.format

        Seq(None, Some(BusinessType.Soleproprietor), Some(BusinessType.Partnership), Some(BusinessType.Unincorporatedbody))
          .foreach { businessType =>
            s"should reject onward date-of-incorporation navigation when the business type is $businessType" in {
              val answers = emptyAnswers.setIfDefined(ControllingBodyBusinessTypePage, businessType).success.value

              navigator.nextPage(ControllingBodyDateOfIncorporationPage, NormalMode, answers) mustBe
                routes.SystemErrorController.onPageLoad()
            }
          }

        Seq(
          None,
          Some(BusinessType.Soleproprietor),
          Some(BusinessType.Partnership),
          Some(BusinessType.Unincorporatedbody),
          Some(BusinessType.LimitedLiabilityPartnership)
        )
          .foreach { businessType =>
            s"should reject navigation from the corporate-body UK incorporation question when the business type is $businessType" in {
              val answers = emptyAnswers
                .setIfDefined(ControllingBodyBusinessTypePage, businessType)
                .success
                .value
                .set(ControllingBodyIsUkIncorporatedPage, "1")
                .success
                .value

              navigator.nextPage(ControllingBodyIsUkIncorporatedPage, NormalMode, answers) mustBe
                routes.SystemErrorController.onPageLoad()
            }
          }

        Seq(
          "1" -> controllers.controllingbody.routes.DateOfIncorporationController.onPageLoad(),
          "0" -> controllers.controllingbody.routes.ControllingBodyCountryOfIncorporationController.onPageLoad()
        ).foreach { case (answer, destination) =>
          s"should route a corporate body's UK incorporation answer $answer to ${destination.url}" in {
            val answers = emptyAnswers
              .set(ControllingBodyBusinessTypePage, Corporatebody)
              .success
              .value
              .set(ControllingBodyIsUkIncorporatedPage, answer)
              .success
              .value

            navigator.nextPage(ControllingBodyIsUkIncorporatedPage, NormalMode, answers) mustBe destination
          }
        }

        "should route to SystemError when the UK incorporation answer is missing" in {
          val answers = emptyAnswers.set(ControllingBodyBusinessTypePage, Corporatebody).success.value

          navigator.nextPage(ControllingBodyIsUkIncorporatedPage, NormalMode, answers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        "should route to SystemError when the UK incorporation answer is invalid" in {
          val answers = emptyAnswers
            .set(ControllingBodyBusinessTypePage, Corporatebody)
            .success
            .value
            .set(ControllingBodyIsUkIncorporatedPage, "invalid")
            .success
            .value

          navigator.nextPage(ControllingBodyIsUkIncorporatedPage, NormalMode, answers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        "should route a corporate body's country of incorporation to foreign corporate reference" in {
          val answers = emptyAnswers
            .set(ControllingBodyBusinessTypePage, Corporatebody)
            .success
            .value
            .set(ControllingBodyIsUkIncorporatedPage, "0")
            .success
            .value
            .set(ControllingBodyCountryOfIncorporationPage, "France")
            .success
            .value

          navigator.nextPage(ControllingBodyCountryOfIncorporationPage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyForeignCorpRefController.onPageLoad()
        }

        Seq(Corporatebody, BusinessType.LimitedLiabilityPartnership).foreach { businessType =>
          s"should route $businessType from date of incorporation to company registration number" in {
            val answers = emptyAnswers
              .set(ControllingBodyBusinessTypePage, businessType)
              .success
              .value
              .set(ControllingBodyDateOfIncorporationPage, java.time.LocalDate.of(2007, 3, 27))
              .success
              .value

            navigator.nextPage(ControllingBodyDateOfIncorporationPage, NormalMode, answers) mustBe
              controllers.controllingbody.routes.ControllingBodyCompanyRegistrationNumberController.onPageLoad()
          }

          s"should route $businessType from company registration number to UTR" in {
            val answers = emptyAnswers
              .set(ControllingBodyBusinessTypePage, businessType)
              .success
              .value
              .set(ControllingBodyCrnPage, "12345678")
              .success
              .value

            navigator.nextPage(ControllingBodyCrnPage, NormalMode, answers) mustBe
              controllers.controllingbody.routes.ControllingBodyUTRController.onPageLoad()
          }
        }

        "should route a corporate body from foreign corporate reference to UTR" in {
          val answers = emptyAnswers
            .set(ControllingBodyBusinessTypePage, Corporatebody)
            .success
            .value
            .set(ControllingBodyIsUkIncorporatedPage, "0")
            .success
            .value
            .set(ControllingBodyForeignCorpRefPage, "FOREIGN123")
            .success
            .value

          navigator.nextPage(ControllingBodyForeignCorpRefPage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyUTRController.onPageLoad()
        }

        Seq(
          (ControllingBodyIsUkIncorporatedPage, "1", controllers.controllingbody.routes.DateOfIncorporationController.onPageLoad()),
          (ControllingBodyIsUkIncorporatedPage, "0", controllers.controllingbody.routes.ControllingBodyCountryOfIncorporationController.onPageLoad()),
          (ControllingBodyCountryOfIncorporationPage, "0", controllers.controllingbody.routes.ControllingBodyForeignCorpRefController.onPageLoad()),
          (ControllingBodyDateOfIncorporationPage,
           "1",
           controllers.controllingbody.routes.ControllingBodyCompanyRegistrationNumberController.onPageLoad()
          ),
          (ControllingBodyCrnPage, "1", controllers.controllingbody.routes.ControllingBodyUTRController.onPageLoad()),
          (ControllingBodyForeignCorpRefPage, "0", controllers.controllingbody.routes.ControllingBodyUTRController.onPageLoad())
        ).foreach { case (page, incorporatedInUk, destination) =>
          s"should continue the add flow from $page with UK incorporation $incorporatedInUk even when a partner number exists" in {
            val answers = emptyAnswers
              .set(ControllingBodyBusinessTypePage, Corporatebody)
              .success
              .value
              .set(ControllingBodyIsUkIncorporatedPage, incorporatedInUk)
              .success
              .value
              .set(ControllingBodyBusinessPartnerNumberPage, "1234567890")
              .success
              .value

            navigator.nextPage(page, NormalMode, answers) mustBe destination
          }
        }
      }

      "should route RemoveControllingBodyFaxNumberPage to Index until CB-CYA is built" in {
        navigator.nextPage(RemoveControllingBodyFaxNumberPage, NormalMode, emptyAnswers) mustBe
          routes.PageNotFoundController.onPageLoad()
      }

      "should route ControllingBodyVATScreenerPage to CB-VAT when the answer is Yes" in {
        val answers = emptyAnswers.set(ControllingBodyVATScreenerPage, true).success.value

        navigator.nextPage(ControllingBodyVATScreenerPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ControllingBodyVatRegistrationNumberController.onPageLoad()
      }

      "should route ControllingBodyVATScreenerPage to Index when the answer is No" in {
        val answers = emptyAnswers.set(ControllingBodyVATScreenerPage, false).success.value

        navigator.nextPage(ControllingBodyVATScreenerPage, NormalMode, answers) mustBe
          routes.PageNotFoundController.onPageLoad()
      }

      "should route ControllingBodyVATScreenerPage to SystemError when there is no answer" in {
        navigator.nextPage(ControllingBodyVATScreenerPage, NormalMode, emptyAnswers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route ControllingBodyVrnPage to Index until CB-ADLK-S and CB-CYA are built" in {
        navigator.nextPage(ControllingBodyVrnPage, NormalMode, emptyAnswers) mustBe
          routes.PageNotFoundController.onPageLoad()
      }

      "should route ChooseReturnPeriodsPage to CheckReturnPeriodsController for standard return periods" in {
        val answers = emptyAnswers.set(HasExistingNstpValuesPage, false).success.value

        navigator.nextPage(ChooseReturnPeriodsPage, NormalMode, answers) mustBe
          controllers.returnperiods.routes.CheckReturnPeriodsController.onPageLoad()
      }

      "should route ChooseReturnPeriodsPage to the first non-standard end date for non-standard return periods" in {
        val answers = emptyAnswers.set(HasExistingNstpValuesPage, true).success.value

        navigator.nextPage(ChooseReturnPeriodsPage, NormalMode, answers) mustBe
          controllers.returnperiods.routes.EnterNonStandardPeriodDateController.onPageLoad(1, NormalMode)
      }

      "should route ChooseReturnPeriodsPage to the first non-standard end date when the return periods type is not known" in {
        navigator.nextPage(ChooseReturnPeriodsPage, NormalMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.EnterNonStandardPeriodDateController.onPageLoad(1, NormalMode)
      }

      "should route ControllingBodyBusinessTypePage to Change Proprietor Name" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"          -> "XGM00000001761",
                          "typeOfControllingBody" -> 1
                        )
                      )
                     )
        navigator.nextPage(ControllingBodyBusinessTypePage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ChangeControllingBodyNameController.onPageLoad(BusinessType.Soleproprietor)
      }

      "should route ControllingBodyBusinessTypePage to Change Corporate Body Name" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"          -> "XGM00000001761",
                          "typeOfControllingBody" -> 2
                        )
                      )
                     )
        navigator.nextPage(ControllingBodyBusinessTypePage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ChangeControllingBodyNameController.onPageLoad(BusinessType.Corporatebody)
      }

      "should route ControllingBodyBusinessTypePage to Change Unincorporated Body Name" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"          -> "XGM00000001761",
                          "typeOfControllingBody" -> 3
                        )
                      )
                     )
        navigator.nextPage(ControllingBodyBusinessTypePage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ChangeControllingBodyNameController.onPageLoad(BusinessType.Unincorporatedbody)
      }

      "should route ControllingBodyBusinessTypePage to Change Partnership Name" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"          -> "XGM00000001761",
                          "typeOfControllingBody" -> 4
                        )
                      )
                     )
        navigator.nextPage(ControllingBodyBusinessTypePage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ChangeControllingBodyNameController.onPageLoad(BusinessType.Partnership)
      }

      "should route ControllingBodyBusinessTypePage to Change Limited Liability Partnership" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"          -> "XGM00000001761",
                          "typeOfControllingBody" -> 5
                        )
                      )
                     )
        navigator.nextPage(ControllingBodyBusinessTypePage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ChangeControllingBodyNameController.onPageLoad(BusinessType.LimitedLiabilityPartnership)
      }

      "should route ControllingBodySameAsRepYesNoPage to ChangeRegistrationDetails Controller" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"                  -> "XGM00000001761",
                          "controllingBodySameAsRepYesNo" -> false
                        )
                      )
                     )
        navigator.nextPage(ControllingBodySameAsRepYesNoPage, NormalMode, answers) mustBe
          controllers.routes.ChangeRegistrationDetailsController.onPageLoad()
      }

      "should route ControllingBodySameAsRepYesNoPage to ControllingBodyBusinessType Controller" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"                  -> "XGM00000001761",
                          "controllingBodySameAsRepYesNo" -> true
                        )
                      )
                     )
        navigator.nextPage(ControllingBodySameAsRepYesNoPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ControllingBodyBusinessTypeController.onPageLoad()
      }
      "should route ControllingBodyNotProvidedYesNoPage to ChangeRegistrationDetails Controller" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"                    -> "XGM00000001761",
                          "controllingBodyNotProvidedYesNo" -> true
                        )
                      )
                     )
        navigator.nextPage(ControllingBodyNotProvidedYesNoPage, NormalMode, answers) mustBe
          controllers.routes.ChangeRegistrationDetailsController.onPageLoad()
      }

      "should route ControllingBodyNotProvidedYesNoPage to ControllingBodyBusinessType Controller" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"                    -> "XGM00000001761",
                          "controllingBodyNotProvidedYesNo" -> false
                        )
                      )
                     )
        navigator.nextPage(ControllingBodyNotProvidedYesNoPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ControllingBodyBusinessTypeController.onPageLoad()
      }

      "ControllingBodyAddTradingNameYesNoPage Navigation" - {

        "should route to ControllingBodyTradingNameController when Yes is selected" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"   -> "XGM00000001761",
                            "addTradingName" -> true
                          )
                        )
                       )

          navigator.nextPage(ControllingBodyAddTradingNameYesNoPage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyTradingNameController.onPageLoad()
        }

        "should route to ControllingBodyBusinessUKIncorporatedController when Corporate body and No is selected" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"          -> "XGM00000001761",
                            "addTradingName"        -> false,
                            "typeOfControllingBody" -> 2
                          )
                        )
                       )

          navigator.nextPage(ControllingBodyAddTradingNameYesNoPage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyBusinessUKIncorporatedController.onPageLoad()
        }

        "should route to ControllingBodyVATScreenerController when Partnership and No is selected" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"          -> "XGM00000001761",
                            "addTradingName"        -> false,
                            "typeOfControllingBody" -> 4
                          )
                        )
                       )

          navigator.nextPage(ControllingBodyAddTradingNameYesNoPage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyVATScreenerController.onPageLoad()
        }

        "should route to DateOfIncorporationController when Limited Liability Partnership and No is selected" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"          -> "XGM00000001761",
                            "addTradingName"        -> false,
                            "typeOfControllingBody" -> 5
                          )
                        )
                       )

          navigator.nextPage(ControllingBodyAddTradingNameYesNoPage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.DateOfIncorporationController.onPageLoad()
        }

        "should route to ControllingBodyUTRController when Unincorporated body and No is selected" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"          -> "XGM00000001761",
                            "addTradingName"        -> false,
                            "typeOfControllingBody" -> 3
                          )
                        )
                       )

          navigator.nextPage(ControllingBodyAddTradingNameYesNoPage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyUTRController.onPageLoad()
        }

        "should route to ControllingBodyAddNINumberYesNoController when Soleproprietor and No is selected" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"          -> "XGM00000001761",
                            "addTradingName"        -> false,
                            "typeOfControllingBody" -> 1
                          )
                        )
                       )

          navigator.nextPage(ControllingBodyAddTradingNameYesNoPage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyAddNINumberYesNoController.onPageLoad()
        }

        "should route to SystemErrorController when controlling body type is invalid or none" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"   -> "XGM00000001761",
                            "addTradingName" -> false
                          )
                        )
                       )

          navigator.nextPage(ControllingBodyAddTradingNameYesNoPage, NormalMode, answers) mustBe
            routes.SystemErrorController.onPageLoad()
        }
      }

      "ControllingBodyTradingNamePage" - {

        "should route to ControllingBodyAddNINumberYesNoController when controlling body type is Proprietor" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"          -> "XGM00000001761",
                            "typeOfControllingBody" -> 1
                          )
                        )
                       )
          navigator.nextPage(ControllingBodyTradingNamePage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyAddNINumberYesNoController.onPageLoad()
        }

        "should route to ControllingBodyBusinessUKIncorporatedController when controlling body type is Corporate Body" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"          -> "XGM00000001761",
                            "typeOfControllingBody" -> 2
                          )
                        )
                       )
          navigator.nextPage(ControllingBodyTradingNamePage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyBusinessUKIncorporatedController.onPageLoad()
        }

        "should route to ControllingBodyUTRController when controlling body type is Unincorporated" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"          -> "XGM00000001761",
                            "typeOfControllingBody" -> 3
                          )
                        )
                       )
          navigator.nextPage(ControllingBodyTradingNamePage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyUTRController.onPageLoad()
        }

        "should route to ControllingBodyVATScreenerController when controlling body type is Partnership" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"          -> "XGM00000001761",
                            "typeOfControllingBody" -> 4
                          )
                        )
                       )
          navigator.nextPage(ControllingBodyTradingNamePage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.ControllingBodyVATScreenerController.onPageLoad()
        }

        "should route to DateOfIncorporationController when controlling body type is Limited Liability Partnership" in {
          val answers =
            UserAnswers("id",
                        Json.obj(
                          "controllingBodyDetails" -> Json.obj(
                            "mgdRegNumber"          -> "XGM00000001761",
                            "typeOfControllingBody" -> 5
                          )
                        )
                       )
          navigator.nextPage(ControllingBodyTradingNamePage, NormalMode, answers) mustBe
            controllers.controllingbody.routes.DateOfIncorporationController.onPageLoad()
        }
      }

      "should route ControllingBodyAddFaxNumberYesNoPage to ControllingBodyFaxNumberController when answer is true" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber" -> "XGM00000001761",
                          "addFaxNumber" -> true
                        )
                      )
                     )

        navigator.nextPage(ControllingBodyAddFaxNumberYesNoPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ControllingBodyFaxNumberController.onPageLoad()
      }

      "should route ControllingBodyAddFaxNumberYesNoPage to ControllingBodyAddEmailAddressYesNoController when answer is false" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber" -> "XGM00000001761",
                          "addFaxNumber" -> false
                        )
                      )
                     )

        navigator.nextPage(ControllingBodyAddFaxNumberYesNoPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ControllingBodyAddEmailAddressYesNoController.onPageLoad()
      }

      "should route ControllingBodyAddFaxNumberYesNoPage to SystemErrorController when answer is missing" in {
        val answers = UserAnswers("id", Json.obj())

        navigator.nextPage(ControllingBodyAddFaxNumberYesNoPage, NormalMode, answers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route ControllingBodyAddEmailAddressYesNoPage to ControllingBodyEmailAddressController when answer is true" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"    -> "XGM00000001761",
                          "addEmailAddress" -> true
                        )
                      )
                     )

        navigator.nextPage(ControllingBodyAddEmailAddressYesNoPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ControllingBodyEmailAddressController.onPageLoad()
      }

      "should route ControllingBodyAddEmailAddressYesNoPage to CheckControllingBodyDetailsController when answer is false" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber"    -> "XGM00000001761",
                          "addEmailAddress" -> false
                        )
                      )
                     )

        navigator.nextPage(ControllingBodyAddEmailAddressYesNoPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.CheckControllingBodyDetailsController.onPageLoad()
      }

      "should route ControllingBodyAddEmailAddressYesNoPage to SystemErrorController when answer is missing" in {
        val answers = UserAnswers("id", Json.obj())

        navigator.nextPage(ControllingBodyAddEmailAddressYesNoPage, NormalMode, answers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

      "should route ControllingBodyFaxNumberPage to ControllingBodyAddEmailAddressYesNoController" in {

        navigator.nextPage(ControllingBodyFaxNumberPage, NormalMode, emptyAnswers) mustBe
          controllers.controllingbody.routes.ControllingBodyAddEmailAddressYesNoController.onPageLoad()
      }

      "should route ControllingBodyNinoPage to ControllingBodyUTRController" in {

        navigator.nextPage(ControllingBodyNinoPage, NormalMode, emptyAnswers) mustBe
          controllers.controllingbody.routes.ControllingBodyUTRController.onPageLoad()
      }

      "should route ControllingBodyAddNINumberYesNoPage to ControllingBodyUTRController when answer is false" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber" -> "XGM00000001761",
                          "addNINumber"  -> false
                        )
                      )
                     )

        navigator.nextPage(ControllingBodyAddNINumberYesNoPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ControllingBodyUTRController.onPageLoad()
      }

      "should route ControllingBodyAddNINumberYesNoPage to ControllingBodyNINumberController when answer is true" in {
        val answers =
          UserAnswers("id",
                      Json.obj(
                        "controllingBodyDetails" -> Json.obj(
                          "mgdRegNumber" -> "XGM00000001761",
                          "addNINumber"  -> true
                        )
                      )
                     )

        navigator.nextPage(ControllingBodyAddNINumberYesNoPage, NormalMode, answers) mustBe
          controllers.controllingbody.routes.ControllingBodyNINumberController.onPageLoad()
      }

      "should route ControllingBodyAddNINumberYesNoPage to SystemErrorController when answer is missing" in {
        val answers = UserAnswers("id", Json.obj())

        navigator.nextPage(ControllingBodyAddNINumberYesNoPage, NormalMode, answers) mustBe
          routes.SystemErrorController.onPageLoad()
      }

    }

    "Partner details navigation" - new PartnerDetailsHelper {

      private val existingMode: Mode = PartnerUtils.modeFor(businessNumber1)

      private val existingUserAnswers: UserAnswers = UserAnswers(
        mgdRegNumber,
        cleanedDataExistingPartners(
          soleProprietorDob     = testSolePropDOB,
          soleProprietorDetails = testSoleProprietor,
          utr                   = Some(testUtr)
        )
      )
      private val savedNewPartnerAnswers: UserAnswers = UserAnswers(
        mgdRegNumber,
        cleanedDataNewPartners(
          soleProprietorDob      = testSolePropDOB,
          soleProprietorDetails  = testSoleProprietor,
          utr                    = Some(testUtr),
          hasAnsweredAllQuestion = Some(true)
        )
      )

      // --- Helpers ---

      private def withYesNo(page: QuestionPage[Boolean], answer: Boolean, answers: UserAnswers = emptyAnswers): UserAnswers =
        answers.set(page, answer).success.value

      private def checkYourAnswers(index: BusinessNumberOrIndex): Call =
        PartnerDetailsCheckYourAnswersController.onPageLoad(index.toString)

      private def valuePages(index: BusinessNumberOrIndex): Seq[Page] = Seq(
        PartnerDetailsBusinessNamePage(index),
        PartnerDetailsSoleProprietorPage(index),
        PartnerDetailsDateOfBirthPage(index),
        PartnerDetailsTradingNamePage(index),
        PartnerDetailsDateOfJoiningPage(index),
        PartnerDetailsDateOfIncorporationPage(index),
        PartnerDetailsNinoPage(index),
        PartnerDetailsCrnPage(index),
        PartnerDetailsUtrPage(index),
        PartnerDetailsVrnPage(index),
        PartnerDetailsCountryOfIncorporationPage(index),
        PartnerDetailsForeignCorporateReferencePage(index),
        PartnerDetailsAdditionalAddressInfoPage(index),
        PartnerDetailsContactNumberPage(index),
        PartnerDetailsCorrespondenceFaxNumberPage(index),
        PartnerDetailsCorrespondenceEmailAddressPage(index)
      )

      private def addYesNoPages(index: BusinessNumberOrIndex): Seq[QuestionPage[Boolean]] = Seq(
        PartnerDetailsAddTradingNameYesNoPage(index),
        PartnerDetailsAddNationalInsuranceNumberYesNoPage(index),
        PartnerDetailsVatRegistrationNumberYesNoPage(index),
        PartnerDetailsAdditionalAddressInfoYesNoPage(index),
        PartnerDetailsAddFaxNumberYesNoPage(index),
        PartnerDetailsAddEmailAddressYesNoPage(index)
      )

      private def removePages(index: BusinessNumberOrIndex): Seq[Page] = Seq(
        PartnerDetailsRemovePartnerTradingNameYesNoPage(index),
        PartnerDetailsRemoveNationalInsuranceNumberYesNoPage(index),
        PartnerDetailsRemoveVatRegNumberYesNoPage(index),
        PartnerDetailsRemoveEmailAddressYesNoPage(index),
        PartnerDetailsRemoveFaxNumberYesNoPage(index),
        PartnerDetailsRemoveAdditionalInfoForPartnerAddressYesNoPage(index)
      )

      private def addYesNoTargets(): Seq[(QuestionPage[Boolean], Call)] = Seq(
        PartnerDetailsAddTradingNameYesNoPage(businessNumber1) ->
          PartnerDetailsTradingNameController.onPageLoad(businessNumber1, existingMode),
        PartnerDetailsAddNationalInsuranceNumberYesNoPage(businessNumber1) ->
          PartnerDetailsAddNationalInsuranceNumberController.onPageLoad(businessNumber1, existingMode),
        PartnerDetailsVatRegistrationNumberYesNoPage(businessNumber1) ->
          PartnerDetailsVatRegistrationNumberController.onPageLoad(businessNumber1, existingMode),
        PartnerDetailsAdditionalAddressInfoYesNoPage(businessNumber1) ->
          PartnerDetailsAdditionalAddressInfoController.onPageLoad(businessNumber1, existingMode),
        PartnerDetailsAddFaxNumberYesNoPage(businessNumber1) ->
          PartnerDetailsChangePartnerFaxNumberController.onPageLoad(businessNumber1, existingMode),
        PartnerDetailsAddEmailAddressYesNoPage(businessNumber1) ->
          PartnerDetailsEmailAddressController.onPageLoad(businessNumber1, existingMode)
      )

      private def next(page: Page, ua: UserAnswers): Call = navigator.nextPage(page, NormalMode, ua)

      // --- Normal mode: adding a new, unsaved partner ---

      "normal mode: adding new partner details navigation" - {

        // Business type and incorporation

        "should route PartnerDetailsBusinessTypePage to PartnerDetailsChangeBusinessNameController when answered" in {
          val businessData = Json.obj(
            "newPartnersSection" -> Json.arr(
              Json.obj("partnerDetailsBusinessType" -> 2)
            )
          )

          navigator.nextPage(PartnerDetailsBusinessTypePage(newPartnersIndex1), NormalMode, UserAnswers(mgdRegNumber, businessData)) mustBe
            PartnerDetailsChangeBusinessNameController.onPageLoad(
              newPartnersIndex1.toString,
              Corporatebody,
              NormalMode
            )
        }

        "should route PartnerDetailsBusinessTypePage to SystemError when unanswered" in {
          navigator.nextPage(PartnerDetailsBusinessTypePage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        "should route PartnerDetailsIsBusinessIncorporatedUkPage to PartnerDetailsDateOfIncorporationController when the answer is Yes" in {
          navigator.nextPage(
            PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1),
            NormalMode,
            withYesNo(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), true)
          ) mustBe
            PartnerDetailsDateOfIncorporationController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsIsBusinessIncorporatedUkPage to PartnerDetailsAddCountryOfIncorporationController when the answer is No" in {
          navigator.nextPage(
            PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1),
            NormalMode,
            withYesNo(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), false)
          ) mustBe
            PartnerDetailsAddCountryOfIncorporationController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsIsBusinessIncorporatedUkPage to SystemError when unanswered" in {
          navigator.nextPage(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        // Name, trading name and date of joining

        "should route PartnerDetailsBusinessNamePage to PartnerDetailsAddTradingNameYesNoController" in {
          navigator.nextPage(PartnerDetailsBusinessNamePage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            PartnerDetailsAddTradingNameYesNoController.onPageLoad(newPartnersIndex1.toString)
        }

        "should route PartnerDetailsBusinessNamePage to the next add journey page when called with CheckMode for an unsaved new partner" in {
          navigator.nextPage(PartnerDetailsBusinessNamePage(newPartnersIndex1), CheckMode, emptyAnswers) mustBe
            PartnerDetailsAddTradingNameYesNoController.onPageLoad(newPartnersIndex1.toString)
        }

        "should route PartnerDetailsSoleProprietorPage to PartnerDetailsSoleProprietorDobController" in {
          navigator.nextPage(PartnerDetailsSoleProprietorPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            PartnerDetailsSoleProprietorDobController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsDateOfBirthPage to PartnerDetailsAddTradingNameYesNoController" in {
          navigator.nextPage(PartnerDetailsDateOfBirthPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            PartnerDetailsAddTradingNameYesNoController.onPageLoad(newPartnersIndex1.toString)
        }

        "should route PartnerDetailsAddTradingNameYesNoPage to PartnerDetailsTradingNameController when the answer is Yes" in {
          navigator.nextPage(PartnerDetailsAddTradingNameYesNoPage(newPartnersIndex1),
                             NormalMode,
                             withYesNo(PartnerDetailsAddTradingNameYesNoPage(newPartnersIndex1), true)
                            ) mustBe
            PartnerDetailsTradingNameController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsAddTradingNameYesNoPage to PartnerDateOfJoiningController when the answer is No" in {
          navigator.nextPage(PartnerDetailsAddTradingNameYesNoPage(newPartnersIndex1),
                             NormalMode,
                             withYesNo(PartnerDetailsAddTradingNameYesNoPage(newPartnersIndex1), false)
                            ) mustBe
            PartnerDateOfJoiningController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsAddTradingNameYesNoPage to SystemError when unanswered" in {
          navigator.nextPage(PartnerDetailsAddTradingNameYesNoPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        "should route PartnerDetailsTradingNamePage to PartnerDateOfJoiningController" in {
          navigator.nextPage(PartnerDetailsTradingNamePage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            PartnerDateOfJoiningController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        // Date of joining

        "should route PartnerDetailsDateOfJoiningPage to PartnerDetailsAddNationalInsuranceNumberYesNoController when the business type is Soleproprietor" in {
          navigator.nextPage(PartnerDetailsDateOfJoiningPage(newPartnersIndex1),
                             NormalMode,
                             UserAnswers(mgdRegNumber, cleanedDataNewPartnersRouting(businessType = 1))
                            ) mustBe
            PartnerDetailsAddNationalInsuranceNumberYesNoController.onPageLoad(newPartnersIndex1.toString)
        }

        "should route PartnerDetailsDateOfJoiningPage to PartnerDetailsIsBusinessIncorporatedUkController when the business type is Corporatebody" in {
          navigator.nextPage(PartnerDetailsDateOfJoiningPage(newPartnersIndex1),
                             NormalMode,
                             UserAnswers(mgdRegNumber, cleanedDataNewPartnersRouting(businessType = 2))
                            ) mustBe
            PartnerDetailsIsBusinessIncorporatedUkController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsDateOfJoiningPage to PartnerDetailsAddUTRController when the business type is Unincorporatedbody" in {
          navigator.nextPage(PartnerDetailsDateOfJoiningPage(newPartnersIndex1),
                             NormalMode,
                             UserAnswers(mgdRegNumber, cleanedDataNewPartnersRouting(businessType = 3))
                            ) mustBe
            PartnerDetailsAddUTRController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsDateOfJoiningPage to PartnerDetailsVatRegistrationNumberYesNoController when the business type is Partnership" in {
          navigator.nextPage(PartnerDetailsDateOfJoiningPage(newPartnersIndex1),
                             NormalMode,
                             UserAnswers(mgdRegNumber, cleanedDataNewPartnersRouting(businessType = 4))
                            ) mustBe
            PartnerDetailsVatRegistrationNumberYesNoController.onPageLoad(newPartnersIndex1.toString)
        }

        "should route PartnerDetailsDateOfJoiningPage to PartnerDetailsDateOfIncorporationController when the business type is LimitedLiabilityPartnership" in {
          navigator.nextPage(PartnerDetailsDateOfJoiningPage(newPartnersIndex1),
                             NormalMode,
                             UserAnswers(mgdRegNumber, cleanedDataNewPartnersRouting(businessType = 5))
                            ) mustBe
            PartnerDetailsDateOfIncorporationController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsDateOfJoiningPage to SystemError when the business type is unanswered" in {
          navigator.nextPage(PartnerDetailsDateOfJoiningPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        // Date of incorporation

        "should route PartnerDetailsDateOfIncorporationPage to PartnerDetailsCompanyRegistrationNumberController when the business type is Corporatebody and is incorporated in the UK" in {
          navigator.nextPage(PartnerDetailsDateOfIncorporationPage(newPartnersIndex1),
                             NormalMode,
                             UserAnswers(mgdRegNumber, cleanedDataNewPartnersRouting(businessType = 2))
                            ) mustBe
            PartnerDetailsCompanyRegistrationNumberController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsDateOfIncorporationPage to SystemError when the business type is Corporatebody and is not incorporated in the UK" in {
          navigator.nextPage(
            PartnerDetailsDateOfIncorporationPage(newPartnersIndex1),
            NormalMode,
            UserAnswers(mgdRegNumber, cleanedDataNewPartnersRouting(businessType = 2, isIncorporatedInTheUK = false))
          ) mustBe routes.SystemErrorController.onPageLoad()
        }

        "should route PartnerDetailsDateOfIncorporationPage to PartnerDetailsCompanyRegistrationNumberController when the business type is LimitedLiabilityPartnership" in {
          navigator.nextPage(PartnerDetailsDateOfIncorporationPage(newPartnersIndex1),
                             NormalMode,
                             UserAnswers(mgdRegNumber, cleanedDataNewPartnersRouting(businessType = 5))
                            ) mustBe
            PartnerDetailsCompanyRegistrationNumberController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsDateOfIncorporationPage to SystemError for business types that don't incorporate" in {
          Seq(1, 3, 4).foreach { businessType =>
            navigator.nextPage(
              PartnerDetailsDateOfIncorporationPage(newPartnersIndex1),
              NormalMode,
              UserAnswers(mgdRegNumber, cleanedDataNewPartnersRouting(businessType = businessType))
            ) mustBe routes.SystemErrorController.onPageLoad()
          }
        }

        "should route PartnerDetailsDateOfIncorporationPage to SystemError when the business type is unanswered" in {
          navigator.nextPage(PartnerDetailsDateOfIncorporationPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        // Reference numbers

        "should route PartnerDetailsAddNationalInsuranceNumberYesNoPage to PartnerDetailsAddNationalInsuranceNumberController when the answer is Yes" in {
          navigator.nextPage(
            PartnerDetailsAddNationalInsuranceNumberYesNoPage(newPartnersIndex1),
            NormalMode,
            withYesNo(PartnerDetailsAddNationalInsuranceNumberYesNoPage(newPartnersIndex1), true)
          ) mustBe
            PartnerDetailsAddNationalInsuranceNumberController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsAddNationalInsuranceNumberYesNoPage to PartnerDetailsAddUTRController when the answer is No" in {
          navigator.nextPage(
            PartnerDetailsAddNationalInsuranceNumberYesNoPage(newPartnersIndex1),
            NormalMode,
            withYesNo(PartnerDetailsAddNationalInsuranceNumberYesNoPage(newPartnersIndex1), false)
          ) mustBe
            PartnerDetailsAddUTRController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsAddNationalInsuranceNumberYesNoPage to SystemError when unanswered" in {
          navigator.nextPage(PartnerDetailsAddNationalInsuranceNumberYesNoPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        "should route PartnerDetailsNinoPage to PartnerDetailsAddUTRController" in {
          val answers = emptyAnswers.set(PartnerDetailsNinoPage(newPartnersIndex1), "AA123456A").success.value

          navigator.nextPage(PartnerDetailsNinoPage(newPartnersIndex1), NormalMode, answers) mustBe
            PartnerDetailsAddUTRController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsCrnPage to PartnerDetailsAddUTRController for the same new partner" in {
          val answers = emptyAnswers.set(PartnerDetailsCrnPage(newPartnersIndex1), "SC123456").success.value

          navigator.nextPage(PartnerDetailsCrnPage(newPartnersIndex1), NormalMode, answers) mustBe
            PartnerDetailsAddUTRController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsCrnPage to PartnerDetailsAddUTRController for the partner at the given index" in {
          navigator.nextPage(PartnerDetailsCrnPage(newPartnersIndex2), NormalMode, emptyAnswers) mustBe
            PartnerDetailsAddUTRController.onPageLoad(newPartnersIndex2.toString, NormalMode)
        }

        "should route PartnerDetailsCountryOfIncorporationPage to PartnerDetailsForeignCorporateReferenceController" in {
          navigator.nextPage(PartnerDetailsCountryOfIncorporationPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            PartnerDetailsForeignCorporateReferenceController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsForeignCorporateReferencePage to PartnerDetailsAddUTRController" in {
          val answers = emptyAnswers.set(PartnerDetailsForeignCorporateReferencePage(newPartnersIndex1), "ABC-123 456").success.value

          navigator.nextPage(PartnerDetailsForeignCorporateReferencePage(newPartnersIndex1), NormalMode, answers) mustBe
            PartnerDetailsAddUTRController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsUtrPage to PartnerDetailsVatRegistrationNumberYesNoController" in {
          val answers = emptyAnswers.set(PartnerDetailsUtrPage(newPartnersIndex1), "123").success.value

          navigator.nextPage(PartnerDetailsUtrPage(newPartnersIndex1), NormalMode, answers) mustBe
            PartnerDetailsVatRegistrationNumberYesNoController.onPageLoad(newPartnersIndex1.toString)
        }

        "should route PartnerDetailsVatRegistrationNumberYesNoPage to PartnerDetailsVatRegistrationNumberController when the answer is Yes" in {
          navigator.nextPage(
            PartnerDetailsVatRegistrationNumberYesNoPage(newPartnersIndex1),
            NormalMode,
            withYesNo(PartnerDetailsVatRegistrationNumberYesNoPage(newPartnersIndex1), true)
          ) mustBe
            PartnerDetailsVatRegistrationNumberController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        // Address and contact details

        "should route PartnerDetailsAdditionalAddressInfoYesNoPage to PartnerDetailsAdditionalAddressInfoController when the answer is Yes" in {
          navigator.nextPage(
            PartnerDetailsAdditionalAddressInfoYesNoPage(newPartnersIndex1),
            NormalMode,
            withYesNo(PartnerDetailsAdditionalAddressInfoYesNoPage(newPartnersIndex1), true)
          ) mustBe
            PartnerDetailsAdditionalAddressInfoController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsAdditionalAddressInfoYesNoPage to PartnerDetailsContactDetailsController when the answer is No" in {
          navigator.nextPage(
            PartnerDetailsAdditionalAddressInfoYesNoPage(newPartnersIndex1),
            NormalMode,
            withYesNo(PartnerDetailsAdditionalAddressInfoYesNoPage(newPartnersIndex1), false)
          ) mustBe
            PartnerDetailsContactDetailsController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsAdditionalAddressInfoYesNoPage to SystemError when unanswered" in {
          navigator.nextPage(PartnerDetailsAdditionalAddressInfoYesNoPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        "should route PartnerDetailsAdditionalAddressInfoPage to PartnerDetailsContactDetailsController" in {
          navigator.nextPage(PartnerDetailsAdditionalAddressInfoPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            PartnerDetailsContactDetailsController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsContactNumberPage to PartnerDetailsAddFaxNumberYesNoController" in {
          navigator.nextPage(PartnerDetailsContactNumberPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            PartnerDetailsAddFaxNumberYesNoController.onPageLoad(newPartnersIndex1.toString)
        }

        "should route PartnerDetailsAddFaxNumberYesNoPage to PartnerDetailsChangePartnerFaxNumberController when the answer is Yes" in {
          navigator.nextPage(PartnerDetailsAddFaxNumberYesNoPage(newPartnersIndex1),
                             NormalMode,
                             withYesNo(PartnerDetailsAddFaxNumberYesNoPage(newPartnersIndex1), true)
                            ) mustBe
            PartnerDetailsChangePartnerFaxNumberController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsAddFaxNumberYesNoPage to PartnerDetailsAddEmailAddressYesNoPageController when the answer is No" in {
          navigator.nextPage(PartnerDetailsAddFaxNumberYesNoPage(newPartnersIndex1),
                             NormalMode,
                             withYesNo(PartnerDetailsAddFaxNumberYesNoPage(newPartnersIndex1), false)
                            ) mustBe
            PartnerDetailsAddEmailAddressYesNoPageController.onPageLoad(newPartnersIndex1.toString)
        }

        "should route PartnerDetailsAddFaxNumberYesNoPage to SystemError when unanswered" in {
          navigator.nextPage(PartnerDetailsAddFaxNumberYesNoPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        "should route PartnerDetailsCorrespondenceFaxNumberPage to PartnerDetailsAddEmailAddressYesNoPageController" in {
          navigator.nextPage(PartnerDetailsCorrespondenceFaxNumberPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            PartnerDetailsAddEmailAddressYesNoPageController.onPageLoad(newPartnersIndex1.toString)
        }

        "should route PartnerDetailsAddEmailAddressYesNoPage to PartnerDetailsEmailAddressController when the answer is Yes" in {
          navigator.nextPage(PartnerDetailsAddEmailAddressYesNoPage(newPartnersIndex1),
                             NormalMode,
                             withYesNo(PartnerDetailsAddEmailAddressYesNoPage(newPartnersIndex1), true)
                            ) mustBe
            PartnerDetailsEmailAddressController.onPageLoad(newPartnersIndex1.toString, NormalMode)
        }

        "should route PartnerDetailsAddEmailAddressYesNoPage to PartnerDetailsCheckYourAnswersController when the answer is No" in {
          navigator.nextPage(PartnerDetailsAddEmailAddressYesNoPage(newPartnersIndex1),
                             NormalMode,
                             withYesNo(PartnerDetailsAddEmailAddressYesNoPage(newPartnersIndex1), false)
                            ) mustBe
            PartnerDetailsCheckYourAnswersController.onPageLoad(newPartnersIndex1.toString)
        }

        "should route PartnerDetailsAddEmailAddressYesNoPage to SystemError when unanswered" in {
          navigator.nextPage(PartnerDetailsAddEmailAddressYesNoPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            routes.SystemErrorController.onPageLoad()
        }

        // Remove partner: reached from the partner list

        "should route PartnerDetailsRemovePartnerYesNoPage to PartnerDetailsController when the answer is No" in {
          navigator.nextPage(PartnerDetailsRemovePartnerYesNoPage(newPartnersIndex1),
                             NormalMode,
                             withYesNo(PartnerDetailsRemovePartnerYesNoPage(newPartnersIndex1), false)
                            ) mustBe
            PartnerDetailsController.onPageLoad(None)
        }

        "should route PartnerDetailsRemovePartnerYesNoPage to PartnerDetailsController when the answer is Yes and it's a new partner" in {
          navigator.nextPage(PartnerDetailsRemovePartnerYesNoPage(newPartnersIndex1),
                             NormalMode,
                             withYesNo(PartnerDetailsRemovePartnerYesNoPage(newPartnersIndex1), true)
                            ) mustBe
            PartnerDetailsController.onPageLoad(None)
        }

        "should route PartnerDetailsRemovePartnerYesNoPage to PartnerDetailsController when the answer is Yes and it's an existing partner" in {
          navigator.nextPage(PartnerDetailsRemovePartnerYesNoPage(businessNumber1),
                             NormalMode,
                             withYesNo(PartnerDetailsRemovePartnerYesNoPage(businessNumber1), true)
                            ) mustBe
            PartnerDetailsController.onPageLoad(None)
        }

        "should route PartnerDetailsRemovePartnerYesNoPage to SystemError when unanswered" in {
          navigator.nextPage(PartnerDetailsRemovePartnerYesNoPage(newPartnersIndex1), NormalMode, emptyAnswers) mustBe
            routes.SystemErrorController.onPageLoad()
        }
      }

      // --- Changing business type for a new, unsaved partner means going through all mandatory fields ---
      "CYA routing: changing business type" - {

        val idx = newPartnersIndex1.toString

        "when BT is changed to Sole Proprietor" in {

          val businessData = cleanedDataNewPartners()
          val userAnswers = UserAnswers(id = mgdRegNumber, modified = ModifiedAnswers(businessData))
            .set(PartnerDetailsHasAnsweredAllQuestionsPage(newPartnersIndex1), true)
            .success
            .value

          navigator.nextPage(PartnerDetailsBusinessTypePage(newPartnersIndex1), NormalMode, userAnswers) mustBe
            PartnerDetailsChangeBusinessNameController.onPageLoad(idx, Soleproprietor, NormalMode)

          val afterName = userAnswers
            .set(
              PartnerDetailsSoleProprietorPage(newPartnersIndex1),
              SoleProprietorName(
                title      = "Mx",
                firstName  = "Test",
                middleName = None,
                lastName   = "Test"
              )
            )
            .success
            .value

          navigator.nextPage(PartnerDetailsSoleProprietorPage(newPartnersIndex1), NormalMode, afterName) mustBe
            PartnerDetailsSoleProprietorDobController.onPageLoad(idx, NormalMode)

          val afterDob: UserAnswers = afterName
            .set(PartnerDetailsDateOfBirthPage(newPartnersIndex1), LocalDate.of(1985, 12, 31))
            .success
            .value

          navigator.nextPage(PartnerDetailsDateOfBirthPage(newPartnersIndex1), NormalMode, afterDob) mustBe
            PartnerDetailsAddUTRController.onPageLoad(idx, NormalMode)

          val afterUTR = afterDob
            .set(PartnerDetailsNinoPage(newPartnersIndex1), testUtr)
            .success
            .value

          navigator.nextPage(PartnerDetailsNinoPage(newPartnersIndex1), NormalMode, afterUTR) mustBe
            PartnerDetailsCheckYourAnswersController.onPageLoad(idx)
        }

        "when BT is changed to Corporate Body - UK" in {
          val businessData = cleanedDataNewPartners(businessType = 2)
          val afterChangingBT = UserAnswers(id = mgdRegNumber, modified = ModifiedAnswers(businessData))
            .set(PartnerDetailsHasAnsweredAllQuestionsPage(newPartnersIndex1), true)
            .success
            .value

          navigator.nextPage(PartnerDetailsBusinessTypePage(newPartnersIndex1), NormalMode, afterChangingBT) mustBe
            PartnerDetailsChangeBusinessNameController.onPageLoad(idx, Corporatebody, NormalMode)

          val afterName = afterChangingBT
            .set(PartnerDetailsBusinessNamePage(newPartnersIndex1), "Test Name")
            .success
            .value

          navigator.nextPage(PartnerDetailsBusinessNamePage(newPartnersIndex1), NormalMode, afterName) mustBe
            PartnerDetailsIsBusinessIncorporatedUkController.onPageLoad(idx, NormalMode)

          val afterUk = afterChangingBT
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), true)
            .success
            .value

          next(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), afterUk) mustBe PartnerDetailsDateOfIncorporationController.onPageLoad(
            idx,
            NormalMode
          )

          val afterDate = afterUk
            .set(PartnerDetailsDateOfIncorporationPage(newPartnersIndex1), LocalDate.of(2000, 3, 1))
            .success
            .value

          next(PartnerDetailsDateOfIncorporationPage(newPartnersIndex1), afterDate) mustBe PartnerDetailsCompanyRegistrationNumberController
            .onPageLoad(idx, NormalMode)

          val afterCrn = afterDate
            .set(PartnerDetailsCrnPage(newPartnersIndex1), testCRN)
            .success
            .value
          next(PartnerDetailsCrnPage(newPartnersIndex1), afterCrn) mustBe PartnerDetailsAddUTRController.onPageLoad(idx, NormalMode)

          val afterUtr = afterCrn
            .set(PartnerDetailsUtrPage(newPartnersIndex1), testUtr)
            .success
            .value
          next(PartnerDetailsUtrPage(newPartnersIndex1), afterUtr) mustBe PartnerDetailsCheckYourAnswersController.onPageLoad(idx)
        }

        "when BT is changed to Corporate Body - non UK" in {
          val businessData = cleanedDataNewPartners(businessType = 2)
          val afterChangingBT = UserAnswers(id = mgdRegNumber, modified = ModifiedAnswers(businessData))
            .set(PartnerDetailsHasAnsweredAllQuestionsPage(newPartnersIndex1), true)
            .success
            .value

          navigator.nextPage(PartnerDetailsBusinessTypePage(newPartnersIndex1), NormalMode, afterChangingBT) mustBe
            PartnerDetailsChangeBusinessNameController.onPageLoad(idx, Corporatebody, NormalMode)

          val afterName = afterChangingBT
            .set(PartnerDetailsBusinessNamePage(newPartnersIndex1), "Test Name")
            .success
            .value

          navigator.nextPage(PartnerDetailsBusinessNamePage(newPartnersIndex1), NormalMode, afterName) mustBe
            PartnerDetailsIsBusinessIncorporatedUkController.onPageLoad(idx, NormalMode)

          val afterUk = afterChangingBT
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), false)
            .success
            .value

          next(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), afterUk) mustBe PartnerDetailsAddCountryOfIncorporationController
            .onPageLoad(
              idx,
              NormalMode
            )

          val afterCountry = afterUk
            .set(PartnerDetailsCountryOfIncorporationPage(newPartnersIndex1), "France")
            .success
            .value

          next(PartnerDetailsCountryOfIncorporationPage(newPartnersIndex1), afterCountry) mustBe PartnerDetailsForeignCorporateReferenceController
            .onPageLoad(idx, NormalMode)

          val afterFRC = afterCountry
            .set(PartnerDetailsForeignCorporateReferencePage(newPartnersIndex1), testFCR)
            .success
            .value

          next(PartnerDetailsForeignCorporateReferencePage(newPartnersIndex1), afterFRC) mustBe PartnerDetailsAddUTRController.onPageLoad(idx,
                                                                                                                                          NormalMode
                                                                                                                                         )

          val afterUtr = afterFRC
            .set(PartnerDetailsUtrPage(newPartnersIndex1), testUtr)
            .success
            .value
          next(PartnerDetailsUtrPage(newPartnersIndex1), afterUtr) mustBe PartnerDetailsCheckYourAnswersController.onPageLoad(idx)
        }

        "when BT is changed to Unincorporated Body" in {
          val businessData = cleanedDataNewPartners(businessType = 3)
          val afterChangingBT = UserAnswers(id = mgdRegNumber, modified = ModifiedAnswers(businessData))
            .set(PartnerDetailsHasAnsweredAllQuestionsPage(newPartnersIndex1), true)
            .success
            .value

          navigator.nextPage(PartnerDetailsDateOfBirthPage(newPartnersIndex1), NormalMode, afterChangingBT) mustBe
            PartnerDetailsAddUTRController.onPageLoad(idx, NormalMode)

          val afterUTR = afterChangingBT
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), true)
            .success
            .value

          navigator.nextPage(PartnerDetailsNinoPage(newPartnersIndex1), NormalMode, afterUTR) mustBe
            PartnerDetailsCheckYourAnswersController.onPageLoad(idx)
        }

        "when BT is changed to Partnership" in {
          val businessData = cleanedDataNewPartners(businessType = 4)
          val afterChangingBT = UserAnswers(id = mgdRegNumber, modified = ModifiedAnswers(businessData))
            .set(PartnerDetailsHasAnsweredAllQuestionsPage(newPartnersIndex1), true)
            .success
            .value

          navigator.nextPage(PartnerDetailsDateOfBirthPage(newPartnersIndex1), NormalMode, afterChangingBT) mustBe
            PartnerDetailsCheckYourAnswersController.onPageLoad(idx)
        }

        "when BT is changed to Limited Liability Partnership" in {
          val businessData = cleanedDataNewPartners(businessType = 5)
          val afterChangingBT = UserAnswers(id = mgdRegNumber, modified = ModifiedAnswers(businessData))
            .set(PartnerDetailsHasAnsweredAllQuestionsPage(newPartnersIndex1), true)
            .success
            .value

          navigator.nextPage(PartnerDetailsBusinessNamePage(newPartnersIndex1), NormalMode, afterChangingBT) mustBe
            PartnerDetailsDateOfIncorporationController.onPageLoad(idx, NormalMode)

          val afterDate = afterChangingBT
            .set(PartnerDetailsDateOfIncorporationPage(newPartnersIndex1), LocalDate.of(2000, 3, 1))
            .success
            .value

          next(PartnerDetailsDateOfIncorporationPage(newPartnersIndex1), afterDate) mustBe PartnerDetailsCompanyRegistrationNumberController
            .onPageLoad(idx, NormalMode)

          val afterCrn = afterDate
            .set(PartnerDetailsCrnPage(newPartnersIndex1), testCRN)
            .success
            .value
          next(PartnerDetailsCrnPage(newPartnersIndex1), afterCrn) mustBe PartnerDetailsAddUTRController.onPageLoad(idx, NormalMode)

          val afterUtr = afterCrn
            .set(PartnerDetailsUtrPage(newPartnersIndex1), testUtr)
            .success
            .value
          next(PartnerDetailsUtrPage(newPartnersIndex1), afterUtr) mustBe PartnerDetailsCheckYourAnswersController.onPageLoad(idx)
        }

      }

      // --- Check mode: existing partners ---

      "CYA page navigation for existing partners" - {

        valuePages(businessNumber1).foreach { page =>
          s"should route $page to check your answers" in {
            navigator.nextPage(page, CheckMode, existingUserAnswers) mustBe checkYourAnswers(businessNumber1)
          }
        }

        addYesNoTargets().foreach { case (page, target) =>
          s"should route $page to the question it adds when the answer is Yes" in {
            navigator.nextPage(page, CheckMode, withYesNo(page, true)) mustBe target
          }
        }

        addYesNoPages(businessNumber1).foreach { page =>
          s"should route $page to check your answers when the answer is No" in {
            navigator.nextPage(page, CheckMode, withYesNo(page, false)) mustBe checkYourAnswers(businessNumber1)
          }

          s"should route $page to SystemError when unanswered" in {
            navigator.nextPage(page, CheckMode, emptyAnswers) mustBe routes.SystemErrorController.onPageLoad()
          }
        }

      }

      // --- Check mode: new partners ---

      "CYA page navigation for new partners" - {

        val savedNewPartnerAnswersAnsweredAllQuestions =
          savedNewPartnerAnswers.set(PartnerDetailsHasAnsweredAllQuestionsPage(newPartnersIndex1), true).success.value

        valuePages(newPartnersIndex1).foreach { page =>
          s"should route $page to check your answers for a saved new partner" in {
            navigator.nextPage(page, CheckMode, savedNewPartnerAnswersAnsweredAllQuestions) mustBe checkYourAnswers(newPartnersIndex1)
          }
        }

        addYesNoPages(newPartnersIndex1).foreach { page =>
          s"should route $page to check your answers when the answer is No for a saved new partner" in {
            navigator.nextPage(page, CheckMode, withYesNo(page, false, savedNewPartnerAnswersAnsweredAllQuestions)) mustBe checkYourAnswers(
              newPartnersIndex1
            )
          }
        }

      }

      // --- Check mode: removals ---

      "CYA page navigation for removals" - {

        removePages(businessNumber1).foreach { page =>
          s"should route $page to check your answers for an existing partner" in {
            navigator.nextPage(page, CheckMode, emptyAnswers) mustBe checkYourAnswers(businessNumber1)
          }
        }

        removePages(newPartnersIndex1).foreach { page =>
          s"should route $page to check your answers for a new partner" in {
            navigator.nextPage(page, CheckMode, emptyAnswers) mustBe checkYourAnswers(newPartnersIndex1)
          }
        }

      }
    }

    "Cancellation navigation" - {

      def next(page: Page, answers: UserAnswers): Call =
        navigator.nextPage(page, NormalMode, answers)

      val checkDetails = controllers.cancellation.routes.CheckRegistrationCancellationDetailsController
      val dateController = controllers.cancellation.routes.CancelRegistrationDateController
      val reasonController = controllers.cancellation.routes.ReasonForCancellationController
      val confirmation = controllers.cancellation.routes.RegistrationCancellationConfirmationController
      val systemError = routes.SystemErrorController.onPageLoad()

      val date = LocalDate.of(2026, 1, 1)

      val groupMember = emptyAnswers.set(GroupMemberPage, true).success.value
      val nonGroupMember = emptyAnswers.set(GroupMemberPage, false).success.value

      val groupComplete = groupMember.set(CancelRegistrationDatePage, date).success.value

      val nonGroupComplete = nonGroupMember
        .set(CancelRegistrationDatePage, date)
        .success
        .value
        .set(ReasonForCancellationPage, ReasonForCancellation.NoLongerNeedToBeRegistered)
        .success
        .value

      val nonGroupMissingGroupNumber = nonGroupMember
        .set(CancelRegistrationDatePage, date)
        .success
        .value
        .set(ReasonForCancellationPage, ReasonForCancellation.BusinessIsPartOfTheGroup)
        .success
        .value

      val nonGroupCompleteWithGroupNumber = nonGroupMissingGroupNumber
        .set(ChangeGroupRegistrationNumberPage, "ABC123")
        .success
        .value

      "CancelRegistrationDatePage" - {
        "goes to ReasonForCancellation for a non-group member" in {
          next(CancelRegistrationDatePage, nonGroupMember) mustBe reasonController.onPageLoad()
        }
        "goes to group check details for a group member" in {
          next(CancelRegistrationDatePage, groupMember) mustBe checkDetails.onPageLoadGroup()
        }
        "goes to check details when a non-group member has answered everything" in {
          next(CancelRegistrationDatePage, nonGroupComplete) mustBe checkDetails.onPageLoad()
        }
        "goes to check details when everything is answered including group number" in {
          next(CancelRegistrationDatePage, nonGroupCompleteWithGroupNumber) mustBe checkDetails.onPageLoad()
        }
        "still goes to ReasonForCancellation when the group number is missing" in {
          next(CancelRegistrationDatePage, nonGroupMissingGroupNumber) mustBe reasonController.onPageLoad()
        }
        "goes to SystemError when GroupMemberPage is missing" in {
          next(CancelRegistrationDatePage, emptyAnswers) mustBe systemError
        }
      }

      "RegistrationCancellationCancelAgainYesNoPage" - {
        "goes to the date page for a group member" in {
          next(RegistrationCancellationCancelAgainYesNoPage, groupMember) mustBe dateController.onPageLoadGroup()
        }
        "goes to the date page for a non-group member" in {
          next(RegistrationCancellationCancelAgainYesNoPage, nonGroupMember) mustBe dateController.onPageLoad()
        }
        "goes to check details when everything is already answered (group)" in {
          next(RegistrationCancellationCancelAgainYesNoPage, groupComplete) mustBe checkDetails.onPageLoadGroup()
        }
        "goes to check details when everything is already answered (non-group)" in {
          next(RegistrationCancellationCancelAgainYesNoPage, nonGroupComplete) mustBe checkDetails.onPageLoad()
        }
        "goes to SystemError when GroupMemberPage is missing" in {
          next(RegistrationCancellationCancelAgainYesNoPage, emptyAnswers) mustBe systemError
        }
      }

      "ReasonForCancellationPage" - {
        "goes to group registration number when the business is part of the group" in {
          val answers = emptyAnswers.set(ReasonForCancellationPage, ReasonForCancellation.BusinessIsPartOfTheGroup).success.value
          next(ReasonForCancellationPage, answers) mustBe
            controllers.cancellation.routes.ChangeGroupRegistrationNumberController.onPageLoad()
        }
        "goes to check details for any other reason" in {
          val answers = emptyAnswers.set(ReasonForCancellationPage, ReasonForCancellation.NoLongerNeedToBeRegistered).success.value
          next(ReasonForCancellationPage, answers) mustBe checkDetails.onPageLoad()
        }
        "goes to SystemError when unanswered" in {
          next(ReasonForCancellationPage, emptyAnswers) mustBe systemError
        }
      }

      "ChangeGroupRegistrationNumberPage goes to check details" in {
        next(ChangeGroupRegistrationNumberPage, emptyAnswers) mustBe checkDetails.onPageLoad()
      }

      "RegistrationCancellationDeclarationPage" - {
        "goes to confirmation for a non-group member" in {
          next(RegistrationCancellationDeclarationPage, nonGroupMember) mustBe confirmation.onPageLoad()
        }
        "goes to group confirmation for a group member" in {
          next(RegistrationCancellationDeclarationPage, groupMember) mustBe confirmation.onPageLoadGroup()
        }
        "still goes to confirmation when everything is answered (non-group)" in {
          next(RegistrationCancellationDeclarationPage, nonGroupComplete) mustBe confirmation.onPageLoad()
        }
        "still goes to group confirmation when everything is answered (group)" in {
          next(RegistrationCancellationDeclarationPage, groupComplete) mustBe confirmation.onPageLoadGroup()
        }
        "goes to SystemError when GroupMemberPage is missing" in {
          next(RegistrationCancellationDeclarationPage, emptyAnswers) mustBe systemError
        }
      }
    }

    "Return Periods navigation" - {

      "should route ChooseReturnPeriodsPage to the first non-standard period date page" in {
        navigator.nextPage(ChooseReturnPeriodsPage, NormalMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.EnterNonStandardPeriodDateController
            .onPageLoad(1, NormalMode)
      }

      "should route NonStandardPeriodDate1Page to the second non-standard period date page" in {
        navigator.nextPage(NonStandardPeriodDate1Page, NormalMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.EnterNonStandardPeriodDateController
            .onPageLoad(2, NormalMode)
      }

      "should route NonStandardPeriodDate2Page to the third non-standard period date page" in {
        navigator.nextPage(NonStandardPeriodDate2Page, NormalMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.EnterNonStandardPeriodDateController
            .onPageLoad(3, NormalMode)
      }

      "should route NonStandardPeriodDate3Page to the fourth non-standard period date page" in {
        navigator.nextPage(NonStandardPeriodDate3Page, NormalMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.EnterNonStandardPeriodDateController
            .onPageLoad(4, NormalMode)
      }

      "should route NonStandardPeriodDate4Page to the fifth non-standard period date page" in {
        navigator.nextPage(NonStandardPeriodDate4Page, NormalMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.EnterNonStandardPeriodDateController
            .onPageLoad(5, NormalMode)
      }

      "should route NonStandardPeriodDate5Page to the sixth non-standard period date page" in {
        navigator.nextPage(NonStandardPeriodDate5Page, NormalMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.EnterNonStandardPeriodDateController
            .onPageLoad(6, NormalMode)
      }

      "should route NonStandardPeriodDate6Page to the seventh non-standard period date page" in {
        navigator.nextPage(NonStandardPeriodDate6Page, NormalMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.EnterNonStandardPeriodDateController
            .onPageLoad(7, NormalMode)
      }

      "should route NonStandardPeriodDate7Page to the eighth non-standard period date page" in {
        navigator.nextPage(NonStandardPeriodDate7Page, NormalMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.EnterNonStandardPeriodDateController
            .onPageLoad(8, NormalMode)
      }

      "should route NonStandardPeriodDate8Page to CheckReturnPeriods" in {
        navigator.nextPage(NonStandardPeriodDate8Page, NormalMode, emptyAnswers) mustBe
          controllers.returnperiods.routes.CheckReturnPeriodsController
            .onPageLoad()
      }

    }

  }
}
