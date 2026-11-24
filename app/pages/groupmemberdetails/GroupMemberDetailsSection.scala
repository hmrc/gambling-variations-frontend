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

package pages.groupmemberdetails

import models.Section
import play.api.libs.json.JsPath

// The details of one existing member of the group, under the member's business partner number. The backend returns the
// details of one member at a time, and they are loaded when a screen of the member is first opened, so each member is
// a section of its own. The group members section (DTR-9627) holds the list of the members.
final case class GroupMemberDetailsSection(businessPartnerNumber: String) extends Section {

  val key: String = s"groupMemberDetails/$businessPartnerNumber"

  override def path: JsPath = JsPath \ "groupMemberDetailsSection" \ businessPartnerNumber
}

object GroupMemberDetailsSection {

  case object TradingNameAnswers extends Section {

    val key = "groupmemberdetails"

    override def path: JsPath = JsPath \ s"${key}section"
  }
}
