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

import models.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGB
import pages.{BusinessNumberOrIndex, QuestionPage}
import play.api.libs.json.JsPath

final case class MemberDetailsNoOtherLicencesAndPermitsGBPage(businessNumberOrIndex: BusinessNumberOrIndex) extends QuestionPage[Set[GroupMemberOtherLicencesAndPermitsGB]] {

  override val path: JsPath = businessNumberOrIndex match {
    case businessPartnerNumber: String =>
      GroupMemberDetailsSection(businessPartnerNumber).path \ toString

    case index: Int =>
      NewMemberDetailsSection.path \ index \ toString
  }

  override def toString: String = "noOtherLicencesAndPremisesGBSelected"
}

object MemberDetailsNoOtherLicencesAndPermitsGBPage {
  def apply(index: Int): MemberDetailsNoOtherLicencesAndPermitsGBPage =
    new MemberDetailsNoOtherLicencesAndPermitsGBPage(index)

  def apply(partnerBusinessNumber: String): MemberDetailsNoOtherLicencesAndPermitsGBPage =
    new MemberDetailsNoOtherLicencesAndPermitsGBPage(partnerBusinessNumber)
}
