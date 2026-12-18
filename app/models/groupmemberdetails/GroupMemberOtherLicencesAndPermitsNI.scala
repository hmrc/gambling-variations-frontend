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

package models.groupmemberdetails

import models.{Enumerable, Mode, UserAnswers, WithName}
import pages.QuestionPage
import pages.groupmemberdetails.*
import utils.PartnerUtils
import viewmodels.govuk.checkbox.*

sealed trait GroupMemberOtherLicencesAndPermitsNI

object GroupMemberOtherLicencesAndPermitsNIWithIndex extends Enumerable.Implicits {

  case object amusement                 extends WithName("amusement") with GroupMemberOtherLicencesAndPermitsNI
  case object bingo                     extends WithName("bingo") with GroupMemberOtherLicencesAndPermitsNI
  case object bookmaking                extends WithName("bookmaking") with GroupMemberOtherLicencesAndPermitsNI
  case object serveAlcohol              extends WithName("serveAlcohol") with GroupMemberOtherLicencesAndPermitsNI
  case object regCert                   extends WithName("regCert") with GroupMemberOtherLicencesAndPermitsNI
  case object noOtherLicencesAndPermits extends WithName("noOtherLicencesAndPremisesNISelected") with GroupMemberOtherLicencesAndPermitsNI

  val positiveValues: Seq[GroupMemberOtherLicencesAndPermitsNI] =
    Seq(amusement, bingo, bookmaking, serveAlcohol, regCert)

  val values: Seq[GroupMemberOtherLicencesAndPermitsNI] =
    positiveValues :+ noOtherLicencesAndPermits

  implicit val enumerable: Enumerable[GroupMemberOtherLicencesAndPermitsNI] =
    Enumerable(values.map(v => v.toString -> v)*)
}

case class GroupMemberOtherLicencesAndPermitsNIWithIndex(index: String, mode: Mode) {

  import GroupMemberOtherLicencesAndPermitsNIWithIndex.*

  val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

  val mappedValuesWithPages: Map[GroupMemberOtherLicencesAndPermitsNI, QuestionPage[Boolean]] = Map(
    amusement    -> MemberDetailsLicenceAmusementPage(businessNumberOrIndex),
    bingo        -> MemberDetailsLicenceBingoPage(businessNumberOrIndex),
    bookmaking   -> MemberDetailsLicenceBookmakingPage(businessNumberOrIndex),
    serveAlcohol -> MemberDetailsLicenceServeAlcoholPage(businessNumberOrIndex),
    regCert      -> MemberDetailsLicenceRegCertPage(businessNumberOrIndex)
  )

  def getSelectedLicencesAndPermits(ua: UserAnswers): Set[GroupMemberOtherLicencesAndPermitsNI] = {
    // iterates the licence/permit pages to check which are selected, and the page for no other licences and permits
    // then converts to a Set type so the form can populate previous answers
    // defaults to noOtherLicencesAndPermits if none is selected
    val setOfLicencesAndPremises = mappedValuesWithPages.keys
      .filter(value =>
        ua.get(mappedValuesWithPages(value))
          .contains(true)
      )
      .toSet ++ Option.when(ua.get(MemberDetailsNoOtherLicencesAndPermitsNIPage(businessNumberOrIndex)).contains(true))(noOtherLicencesAndPermits)

    if (setOfLicencesAndPremises.isEmpty) Set(noOtherLicencesAndPermits) else setOfLicencesAndPremises
  }
}
