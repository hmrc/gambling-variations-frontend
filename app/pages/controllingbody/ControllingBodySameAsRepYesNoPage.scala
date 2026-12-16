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

// Whether the user wants to provide a controlling body other than the representative member. Yes starts the journey to
// add a new controlling body, and removes the details and the journey state left by an earlier attempt, so that its
// screens start empty. The representative member stays the controlling body until the new details are complete on the
// check page.
case object ControllingBodySameAsRepYesNoPage extends FlagPage[Boolean] {

  override def path: JsPath = ControllingBodySection.path \ toString

  override def toString: String = "controllingBodySameAsRepYesNo"

  override def cleanup(value: Option[Boolean], userAnswers: UserAnswers): Try[UserAnswers] =
    value match {
      case Some(true) =>
        (ControllingBodyDetailsPages.all ++ ControllingBodyJourneyPages.all).foldLeft(Try(userAnswers)) { (updatedAnswers, page) =>
          updatedAnswers.flatMap(_.remove(page))
        }
      case _ =>
        Try(userAnswers)
    }
}
