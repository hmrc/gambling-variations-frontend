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

import models.UserAnswers
import pages.{BusinessNumberOrIndex, FlagPage}
import play.api.libs.json.JsPath

import scala.util.Try

// GR-VAT-SC, whether the user wants to give a VAT registration number for the group member.
// The answer is journey state, so it is never submitted. A No removes the VAT registration number.
final case class GroupMemberVatScreenerPage(businessNumberOrIndex: BusinessNumberOrIndex) extends FlagPage[Boolean] {

  override val path: JsPath = businessNumberOrIndex match {
    case businessPartnerNumber: String =>
      GroupMemberDetailsSection(businessPartnerNumber).path \ toString

    case index: Int =>
      NewMemberDetailsSection.path \ index \ toString
  }

  override def toString: String = "vrnScreener"

  override def cleanup(value: Option[Boolean], userAnswers: UserAnswers): Try[UserAnswers] =
    value match {
      case Some(false) => userAnswers.remove(MemberDetailsVrnPage(businessNumberOrIndex))
      case _           => Try(userAnswers)
    }
}

object GroupMemberVatScreenerPage {
  def apply(index: Int): GroupMemberVatScreenerPage =
    new GroupMemberVatScreenerPage(index)

  def apply(partnerBusinessNumber: String): GroupMemberVatScreenerPage =
    new GroupMemberVatScreenerPage(partnerBusinessNumber)
}
