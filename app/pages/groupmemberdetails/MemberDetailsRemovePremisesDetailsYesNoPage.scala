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

import pages.{BusinessNumberOrIndex, FlagPage}
import play.api.libs.json.JsPath

// The answer to the warning that choosing to provide the premises addresses of a group member by post removes the premises
// already provided. It is journey state and is never submitted, as for the same warning in the Licences and Premises section.
final case class MemberDetailsRemovePremisesDetailsYesNoPage(businessNumberOrIndex: BusinessNumberOrIndex) extends FlagPage[Boolean] {

  override val path: JsPath = businessNumberOrIndex match {
    case businessPartnerNumber: String =>
      GroupMemberDetailsSection(businessPartnerNumber).path \ toString

    case index: Int =>
      NewMemberDetailsSection.path \ index \ toString
  }

  override def toString: String = "removePremisesDetailsYesNo"
}

object MemberDetailsRemovePremisesDetailsYesNoPage {
  def apply(index: Int): MemberDetailsRemovePremisesDetailsYesNoPage =
    new MemberDetailsRemovePremisesDetailsYesNoPage(index)

  def apply(partnerBusinessNumber: String): MemberDetailsRemovePremisesDetailsYesNoPage =
    new MemberDetailsRemovePremisesDetailsYesNoPage(partnerBusinessNumber)
}
