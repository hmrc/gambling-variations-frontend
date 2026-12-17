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

import models.BusinessType.Corporatebody
import models.UserAnswers
import play.api.libs.json.JsPath

import scala.util.Try

case object ControllingBodyIsUkIncorporatedPage extends ControllingBodyLockablePage[Boolean](Set(Corporatebody)) {

  override def path: JsPath = ControllingBodySection.path \ toString

  override def toString: String =
    "isUkIncorporated"

  // A corporate body incorporated in the UK has a date of incorporation and a company registration number, one
  // incorporated abroad has a country of incorporation and a foreign corporate reference. The answer removes the pair
  // that does not apply.
  override def cleanup(value: Option[Boolean], userAnswers: UserAnswers): Try[UserAnswers] =
    value match {
      case Some(true) =>
        userAnswers.remove(ControllingBodyCountryOfIncorporationPage).flatMap(_.remove(ControllingBodyForeignCorpRefPage))
      case Some(false) =>
        userAnswers.remove(ControllingBodyDateOfIncorporationPage).flatMap(_.remove(ControllingBodyCrnPage))
      case None =>
        Try(userAnswers)
    }
}
