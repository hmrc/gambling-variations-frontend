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

package models.submissions

import models.{Section, UserAnswers}
import pages.contactdetails.BusinessContactDetailsSection
import queries.Gettable

/** Determines which sections of the registration have a change to submit. */
object VariationChanges {

  def contactDetails(answers: UserAnswers): Boolean = whole(answers, BusinessContactDetailsSection)
  // Next, for example:
  // def businessName(answers: UserAnswers): Boolean = parts(answers, BusinessNameSection, SoleProprietorPage, BusinessNamePage)

  // Anything in the section differs from what was loaded: a removed value counts, a value changed back does not.
  // Flags are not answers, so they never count.
  private[submissions] def whole(answers: UserAnswers, section: Section): Boolean =
    answers.hasChanges(section)

  // Any part differs from what was loaded, for parts of a section sent separately
  private[submissions] def parts(answers: UserAnswers, section: Section, pages: Gettable[?]*): Boolean = {
    val changes = answers.changes(section)
    pages.exists(_.path.asSingleJson(changes).isDefined)
  }
}
