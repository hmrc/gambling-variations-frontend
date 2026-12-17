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

import models.submissions.SubmittedPartner
import models.{NoReturnPeriodsSet, NonStandardNotSubmittedReturnPeriodsOptions, NonStandardReturnPeriodsOptions, Section, StandardReturnPeriodsOptions, UserAnswers}
import pages.businessaddress.*
import pages.businessname.{BusinessNamePage, BusinessNameSection, SoleProprietorPage, TradingNamePage}
import pages.contactdetails.BusinessContactDetailsSection
import pages.correspondencedetails.CorrespondenceDetailsSection
import pages.controllingbody.ControllingBodySection
import pages.licencespremises.LicencesPremisesSection
import pages.partnerdetails.{ExistingPartnerDetailsSection, PartnerDetailsAddPartnerCompletedPage}
import pages.returnperiods.*
import pages.tradingdetails.associatedregnumbers.AssociatedRegistrationNumbersPage
import pages.tradingdetails.previousregnumbers.{PreviousRegistrationNumbersListPage, UnsubmittedPreviousRegNumbersPage}
import pages.tradingdetails.{BusinessTradeClassPage, IsSeasonalBusinessPage, OtherTradeClassPage, TradingDetailsSection}
import play.api.libs.json.{JsObject, JsPath}
import queries.{Gettable, NewPartnersQuery}

/** Determines which sections the user has changed, and needs to be submitted to the backend, by comparing user answers with what was loaded.
  *
  * A new section is one line: `whole` for when a section needs to be sent in full when any element in it is changed; `parts` for when parts need to
  * be sent.
  */
object VariationChanges {

  def businessName(answers: UserAnswers): Boolean = parts(answers, BusinessNameSection, SoleProprietorPage, BusinessNamePage)

  def tradingName(answers: UserAnswers): Boolean = parts(answers, BusinessNameSection, TradingNamePage)

  def businessAddress(answers: UserAnswers): Boolean = parts(
    answers,
    BusinessAddressSection,
    BusinessAddressUkPage,
    BusinessAddressNonUkPage,
    BusinessAddressIsleMOrChannelFlagPage,
    BusinessAddressAdditionalInformationPage
  )

  def contactDetails(answers: UserAnswers): Boolean = whole(answers, BusinessContactDetailsSection)

  def controllingBody(answers: UserAnswers): Boolean =
    whole(answers, ControllingBodySection)

  def licencesPremises(answers: UserAnswers): Boolean = whole(answers, LicencesPremisesSection)

  def tradingDetails(answers: UserAnswers): Boolean =
    parts(
      answers,
      TradingDetailsSection,
      IsSeasonalBusinessPage,
      PreviousRegistrationNumbersListPage,
      AssociatedRegistrationNumbersPage,
      BusinessTradeClassPage,
      OtherTradeClassPage
    ) ||
      answers.get(UnsubmittedPreviousRegNumbersPage).exists(_.nonEmpty)

  enum ReturnPeriodsChange {
    case CeaseNonStandard, ChangeStandard, ChangeNonStandard
  }

  // Use journey's answers rather than the loaded ones: three flags, and "keep" is no change.
  // Any switch to standard ceases non-standard periods; then changing the standard stagger; then switching to, or changing,
  // non-standard periods; else choice made where no periods set.
  def returnPeriods(answers: UserAnswers): Option[ReturnPeriodsChange] = {
    val standard = answers.get(StandardReturnPeriodsPage)
    val nonStandard = answers.get(NonStandardReturnPeriodsPage)
    val notSubmitted = answers.get(NonStandardNotSubmittedReturnPeriodsPage)

    // TODO: simplify? complicated - too many conditions but follows confluence!
    if (
      nonStandard.contains(NonStandardReturnPeriodsOptions.SwitchToStandard) ||
      answers.get(NonStandardNotLastReturnPeriodsYesNoPage).contains(true) ||
      notSubmitted.contains(NonStandardNotSubmittedReturnPeriodsOptions.SwitchToStandard)
    ) Some(ReturnPeriodsChange.CeaseNonStandard)
    else if (standard.contains(StandardReturnPeriodsOptions.ChangeMonthsStandardPeriodCover)) Some(ReturnPeriodsChange.ChangeStandard)
    else if (
      standard.contains(StandardReturnPeriodsOptions.SwitchToNonStandard) ||
      nonStandard.contains(NonStandardReturnPeriodsOptions.KeepNonStandardAndChangeDates) ||
      notSubmitted.contains(NonStandardNotSubmittedReturnPeriodsOptions.ChangeNonStandard)
    ) Some(ReturnPeriodsChange.ChangeNonStandard)
    else
      answers.get(ReturnPeriodsChoicePage).map {
        case NoReturnPeriodsSet.Standard    => ReturnPeriodsChange.ChangeStandard
        case NoReturnPeriodsSet.Nonstandard => ReturnPeriodsChange.ChangeNonStandard
      }
  }

  def correspondenceDetails(answers: UserAnswers): Boolean = whole(answers, CorrespondenceDetailsSection)

  def partners(answers: UserAnswers): Boolean = changedPartners(answers).nonEmpty || completedNewPartners(answers).nonEmpty

  // Existing partners whose details, as the backend reads them, differ from the loaded ones;
  // a deleted one has a dateof leaving.
  // can't use whole and parts here - session-only answers are QuestionPages and would count as changes.
  def changedPartners(answers: UserAnswers): Seq[String] =
    ExistingPartnerDetailsSection.path
      .asSingleJson(answers.changes(ExistingPartnerDetailsSection))
      .asOpt[JsObject]
      .toSeq
      .flatMap(_.keys)
      .filter { bpn =>
        val path = ExistingPartnerDetailsSection.path \ bpn
        partnerAt(answers.original.data, path) != partnerAt(answers.data, path)
      }

  // Partners added in the session, once finished; a removed one is no longer in the list
  def completedNewPartners(answers: UserAnswers): Seq[Int] =
    answers
      .get(NewPartnersQuery)
      .toSeq
      .flatMap(_.value.indices)
      .filter(index => answers.get(PartnerDetailsAddPartnerCompletedPage(index)).contains(true))

  private def partnerAt(data: JsObject, path: JsPath): Option[SubmittedPartner] =
    path.asSingleJson(data).asOpt[SubmittedPartner]

  // Anything in the section differs from what was loaded: a removed value counts, a value changed back does not.
  // Flags are not answers, so they never count.
  private[services] def whole(answers: UserAnswers, section: Section): Boolean =
    answers.hasChanges(section)

  // Any part differs from what was loaded, for parts of a section sent separately
  private[services] def parts(answers: UserAnswers, section: Section, pages: Gettable[?]*): Boolean = {
    val changes = answers.changes(section)
    pages.exists(_.path.asSingleJson(changes).isDefined)
  }
}
