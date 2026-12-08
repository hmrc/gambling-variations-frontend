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

package pages

import models.UserAnswers
import play.api.libs.json.{JsNull, JsString, JsValue}

/** A page whose value is locked, so that it cannot be changed online, once the backend holds it and the restriction of its section applies, such as
  * for an existing controlling body of a given type. A value that was added in this session is not locked, and can be changed until it is submitted.
  * The lock is a rule about what the user may change on a screen, not a constraint on the answers: set and remove do not check it, since a locked
  * value may still have to go together with its entity, for example when the entity is replaced.
  */
trait LockablePage[A] extends QuestionPage[A] {

  // Whether the restriction of the section applies to the entity that the page belongs to
  protected def isRestricted(answers: UserAnswers): Boolean

  def isLocked(answers: UserAnswers): Boolean =
    isRestricted(answers) && isLoaded(answers)

  // A blank text from the backend counts as no value, so that it can still be provided
  private def isLoaded(answers: UserAnswers): Boolean =
    answers.original.get[JsValue](path).exists {
      case JsString(text) => text.trim.nonEmpty
      case JsNull         => false
      case _              => true
    }
}
