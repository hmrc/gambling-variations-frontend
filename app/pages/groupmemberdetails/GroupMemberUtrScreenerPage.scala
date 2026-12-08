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

// GR-UTR-SC, whether the user wants to give a Unique Taxpayer Reference (UTR) for the group member.
// The answer is journey state, so it is never submitted. A No removes the Unique Taxpayer Reference.
final case class GroupMemberUtrScreenerPage(businessNumberOrIndex: BusinessNumberOrIndex) extends FlagPage[Boolean] {

  override val path: JsPath = businessNumberOrIndex match {
    case businessPartnerNumber: String =>
      GroupMemberDetailsSection(businessPartnerNumber).path \ toString

    case index: Int =>
      NewMemberDetailsSection.path \ index \ toString
  }

  override def toString: String = "utrScreener"

  override def cleanup(value: Option[Boolean], userAnswers: UserAnswers): Try[UserAnswers] =
    value match {
      case Some(false) => userAnswers.remove(MemberDetailsUtrPage(businessNumberOrIndex))
      case _           => Try(userAnswers)
    }
}

object GroupMemberUtrScreenerPage {
  def apply(index: Int): GroupMemberUtrScreenerPage =
    new GroupMemberUtrScreenerPage(index)

  def apply(partnerBusinessNumber: String): GroupMemberUtrScreenerPage =
    new GroupMemberUtrScreenerPage(partnerBusinessNumber)
}
