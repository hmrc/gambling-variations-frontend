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

import models.UserAnswers
import pages.FlagPage
import play.api.libs.json.JsPath

import scala.util.Try

// Whether the user wants to give a trading name for the controlling body. A No removes the trading name.
case object ControllingBodyAddTradingNameYesNoPage extends FlagPage[Boolean] {
  override def path: JsPath = ControllingBodySection.path \ toString
  override def toString: String = "addTradingName"

  override def cleanup(value: Option[Boolean], userAnswers: UserAnswers): Try[UserAnswers] =
    value match {
      case Some(false) => userAnswers.remove(ControllingBodyTradingNamePage)
      case _           => Try(userAnswers)
    }
}
