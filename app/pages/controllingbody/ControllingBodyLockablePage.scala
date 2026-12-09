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

package pages.controllingbody

import models.{BusinessType, UserAnswers}
import pages.LockablePage

/** A detail that cannot be changed online for an existing controlling body of one of the given types, as listed in the table "Restrictions on editing
  * existing data" of CB-CYA. A controlling body exists when it has a business partner number.
  */
trait ControllingBodyLockablePage[A](businessTypes: Set[BusinessType]) extends LockablePage[A] {

  override protected def isRestricted(answers: UserAnswers): Boolean =
    answers.get(ControllingBodyBusinessPartnerNumberPage).exists(_.trim.nonEmpty) &&
      answers.get(ControllingBodyBusinessTypePage).exists(businessTypes.contains)
}
