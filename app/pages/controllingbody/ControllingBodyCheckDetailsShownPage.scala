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

import pages.FlagPage
import play.api.libs.json.JsPath

/** Whether the page to check the controlling body details has been shown, so that a page opened afterwards may have been opened from it. */
case object ControllingBodyCheckDetailsShownPage extends FlagPage[Boolean] {
  override def path: JsPath = ControllingBodySection.path \ toString
  override def toString: String = "checkDetailsShown"
}
