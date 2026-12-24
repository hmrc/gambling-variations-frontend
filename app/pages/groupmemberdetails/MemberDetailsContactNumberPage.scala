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

import models.ContactNumber
import pages.{BusinessNumberOrIndex, QuestionPage}
import play.api.libs.json.JsPath

final case class MemberDetailsContactNumberPage(businessNumberOrIndex: BusinessNumberOrIndex) extends QuestionPage[ContactNumber] {

  override val path: JsPath = businessNumberOrIndex match {
    case businessPartnerNumber: String =>
      GroupMemberDetailsSection(businessPartnerNumber).path \ "correspondenceSection" \ toString

    case index: Int =>
      NewMemberDetailsSection.path \ index \ "correspondenceSection" \ toString
  }

  override def toString: String = "contactNumber"

}

object MemberDetailsContactNumberPage {
  def apply(index: Int): MemberDetailsContactNumberPage =
    new MemberDetailsContactNumberPage(index)

  def apply(partnerBusinessNumber: String): MemberDetailsContactNumberPage =
    new MemberDetailsContactNumberPage(partnerBusinessNumber)
}
