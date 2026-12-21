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

// Set when the user continues from the check page with the details of a new controlling body complete. From then on
// the body is in the change flow, as an existing body is through its business partner number.
case object ControllingBodyChangeFlowPage extends FlagPage[Boolean] {
  override def path: JsPath = ControllingBodySection.path \ toString
  override def toString: String = "isInChangeFlow"
}
