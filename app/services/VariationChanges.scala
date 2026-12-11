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

import models.{Section, UserAnswers}
import pages.businessaddress.{BusinessAddressAdditionalInformationPage, BusinessAddressIsleMOrChannelFlagPage, BusinessAddressNonUkPage, BusinessAddressSection, BusinessAddressUkPage}
import pages.businessname.{BusinessNamePage, BusinessNameSection, SoleProprietorPage, TradingNamePage}
import pages.contactdetails.BusinessContactDetailsSection
import pages.licencespremises.LicencesPremisesSection
import pages.tradingdetails.{IsSeasonalBusinessPage, TradingDetailsSection}
import pages.tradingdetails.associatedregnumbers.AssociatedRegistrationNumbersPage
import pages.tradingdetails.previousregnumbers.{PreviousRegistrationNumbersListPage, UnsubmittedPreviousRegNumbersPage}
import queries.Gettable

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

  def licencesPremises(answers: UserAnswers): Boolean = whole(answers, LicencesPremisesSection)

  def tradingDetails(answers: UserAnswers): Boolean =
    parts(answers, TradingDetailsSection, IsSeasonalBusinessPage, PreviousRegistrationNumbersListPage, AssociatedRegistrationNumbersPage) ||
      answers.get(UnsubmittedPreviousRegNumbersPage).exists(_.nonEmpty)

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
