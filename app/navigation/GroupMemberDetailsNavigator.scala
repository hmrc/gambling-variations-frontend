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

import controllers.groupmemberdetails.routes.*
import controllers.routes
import models.{Mode, UserAnswers}
import pages.Page
import pages.groupmemberdetails.*
import play.api.mvc.Call

import javax.inject.{Inject, Singleton}

@Singleton
class GroupMemberDetailsNavigator @Inject() () {

  private val normalRoutes: Page => UserAnswers => Call = {
    case RemoveTradingNameForGroupMemberPage(_) =>
      _ => Call("GET", "#")

    // TODO: Go to GR-CR in the add journey and to GR-CYA in the change journey.
    case MemberDetailsDateOfIncorporationPage(_) =>
      _ => Call("GET", "#")

    // TODO: Go to GR-UTR-SC in the add journey and to GR-CYA in the change journey.
    case MemberDetailsCrnPage(_) =>
      _ => Call("GET", "#")
    // TODO: Go to GR-IN in the add journey and back to GR-CYA in the change journey, when those screens exist.
    case MemberDetailsDateOfJoiningPage(_) =>
      _ => Call("GET", "#")
    // TODO: Go to GR-RM-CYA when that screen exists.
    case MemberDetailsDateOfLeavingPage(_) =>
      _ => Call("GET", "#")
    // TODO: Yes goes to GR-VAT. No goes to the group member address screen in the add journey and to GR-CYA in the change journey.
    case GroupMemberVatScreenerPage(_) =>
      _ => Call("GET", "#")
    // TODO: Redirect to the group member address screen in the add journey and to GR-CYA in the change journey.
    case MemberDetailsVrnPage(_) =>
      _ => routes.PageNotFoundController.onPageLoad()
    // TODO: Yes goes to GR-UTR. No goes to GR-VAT-SC in the add journey and to GR-CYA in the change journey.
    case GroupMemberUtrScreenerPage(_) =>
      _ => Call("GET", "#")

    // TODO: Go to GR-VAT-SC in the add journey and to GR-CYA in the change journey.
    case MemberDetailsUtrPage(_) =>
      _ => Call("GET", "#")

    // TODO: Yes goes to GR-FX and No goes to GR-EA-SC, when those screens exist.
    case GroupMemberFaxScreenerPage(_) =>
      _ => Call("GET", "#")

    // TODO: Yes goes to GR-LI-GC, when that screen exists.
    case MemberDetailsHaveGamblingLicenceNoPage(_) =>
      _ => routes.PageNotFoundController.onPageLoad()

    // TODO: Go to GR-CYA, when that screen exists.
    case RemoveMemberDetailsLicenceNumberPage(_) =>
      _ => Call("GET", "#")

    // TODO: Go to the next licence screen in the add journey and to GR-CYA in the change journey, when those screens exist.
    case MemberDetailsLicenceHeldByLandlordPage(_) =>
      _ => Call("GET", "#")

    // TODO: Yes goes to GR-LI-ADLK-F and No goes to GR-CYA, when those screens exist.
    case MemberDetailsLicencePremisesNotCoveredPage(_) =>
      _ => Call("GET", "#")

    // TODO: Online goes to GR-LI-ADLK-F when no premises have been provided and to GR-CYA otherwise, and by post goes to GR-CYA,
    // when those screens exist.
    case MemberDetailsLicencesPremisesPage(_) =>
      _ => Call("GET", "#")

    // TODO: Goes to GR-CYA when that screen exists.
    case MemberDetailsRemovePremisesDetailsYesNoPage(_) =>
      _ => Call("GET", "#")

    // TODO : Yes or No goes to GR-LI-AD
    case MemberDetailsRemovePremisesAddressPage(_) =>
      _ => routes.ChangeRegistrationDetailsController.onPageLoad()

    // TODO : Yes to GR-AS-ADD and no to GR-LI-GC-SC
    case MemberDetailsPreviousRegNumberYesNoPage(_) =>
      _ => Call("GET", "#")

    // TODO: Goes to GR-EA-SC when that screen exists.
    case MemberDetailsContactNumberPage(_) =>
      _ => Call("GET", "#")

    // TODO: Yes goes to GR-LI-ADLK-F and No goes to GR-CYA, when those screens exist.
    case MemberDetailsAddPremisesAddressPage(_) =>
      _ => Call("GET", "#")

    // TODO : Yes goes to GR-AS-ADD
    case MemberDetailsAssociatedRegNumberYesNoPage(_) =>
      _ => Call("GET", "#")

    case _ =>
      _ => routes.ChangeRegistrationDetailsController.onPageLoad()
  }

  def nextPage(page: Page, mode: Mode, userAnswers: UserAnswers): Call =
    (page, mode) match {
      case (MemberDetailsBusinessNamePage(index), mode) =>
        TradingNameForGroupMemberController.onPageLoad(index.toString, mode, remove = false)

      case (screener @ TradingNameForGroupMemberPage(index), _) if userAnswers.get(screener).contains(true) =>
        GroupMemberTradingNameController.onPageLoad(index.toString, mode)

      case (screener @ MemberDetailsHaveGamblingLicenceNoPage(businessNumberOrIndex), _) if userAnswers.get(screener).contains(false) =>
        GroupMemberDetailsLandlordLicenceYesNoController.onPageLoad(businessNumberOrIndex.toString, mode)

      case (screener @ MemberDetailsHaveGamblingLicenceNoPage(businessNumberOrIndex), _) if userAnswers.get(screener).contains(true) =>
        GroupMemberLicenceNumberController.onPageLoad(businessNumberOrIndex.toString, mode)

      case (MemberDetailsLicenceNumberPage(index), mode) =>
        GroupMemberDetailsLandlordLicenceYesNoController.onPageLoad(index.toString, mode)

      case (screener @ MemberDetailsAssociatedRegNumberYesNoPage(businessNumberOrIndex), _) if userAnswers.get(screener).contains(false) =>
        GroupMemberLicenceNumberScreenerController.onPageLoad(businessNumberOrIndex.toString, mode)

      case _ =>
        normalRoutes(page)(userAnswers)
    }
}
