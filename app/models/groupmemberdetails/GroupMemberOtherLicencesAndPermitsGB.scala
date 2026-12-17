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

sealed trait GroupMemberOtherLicencesAndPermitsGB

object GroupMemberOtherLicencesAndPermitsGBWithIndex extends Enumerable.Implicits {

  case object clubGaming                extends WithName("clubGaming") with GroupMemberOtherLicencesAndPermitsGB
  case object clubMachine               extends WithName("clubMachine") with GroupMemberOtherLicencesAndPermitsGB
  case object clubPremises              extends WithName("clubPremises") with GroupMemberOtherLicencesAndPermitsGB
  case object familyEntertainment       extends WithName("familyEntertainment") with GroupMemberOtherLicencesAndPermitsGB
  case object localAuthority            extends WithName("localAuthority") with GroupMemberOtherLicencesAndPermitsGB
  case object onPremises                extends WithName("onPremises") with GroupMemberOtherLicencesAndPermitsGB
  case object prizeGaming               extends WithName("prizeGaming") with GroupMemberOtherLicencesAndPermitsGB
  case object noOtherLicencesAndPermits extends WithName("noOtherLicencesAndPremisesGBSelected") with GroupMemberOtherLicencesAndPermitsGB

  val positiveValues: Seq[GroupMemberOtherLicencesAndPermitsGB] =
    Seq(clubGaming, clubMachine, clubPremises, familyEntertainment, localAuthority, onPremises, prizeGaming)

  val values: Seq[GroupMemberOtherLicencesAndPermitsGB] =
    positiveValues :+ noOtherLicencesAndPermits

  implicit val enumerable: Enumerable[GroupMemberOtherLicencesAndPermitsGB] =
    Enumerable(values.map(v => v.toString -> v)*)
}

case class GroupMemberOtherLicencesAndPermitsGBWithIndex(index: String, mode: Mode) {

  import GroupMemberOtherLicencesAndPermitsGBWithIndex.*

  val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

  val mappedValuesWithPages: Map[GroupMemberOtherLicencesAndPermitsGB, QuestionPage[Boolean]] = Map(
    clubGaming          -> MemberDetailsLicenceClubGamingPage(businessNumberOrIndex),
    clubMachine         -> MemberDetailsLicenceClubMachinePage(businessNumberOrIndex),
    clubPremises        -> MemberDetailsLicenceClubPremisesPage(businessNumberOrIndex),
    familyEntertainment -> MemberDetailsLicenceFamilyEntertainmentPage(businessNumberOrIndex),
    localAuthority      -> MemberDetailsLicenceLocalAuthorityPage(businessNumberOrIndex),
    onPremises          -> MemberDetailsLicenceOnPremisesPage(businessNumberOrIndex),
    prizeGaming         -> MemberDetailsLicencePrizeGamingPage(businessNumberOrIndex)
  )

  def getSelectedLicencesAndPermits(ua: UserAnswers): Set[GroupMemberOtherLicencesAndPermitsGB] = {
    // iterates the licence/permit pages to check which are selected, and the page for no other licences and permits
    // then converts to a Set type so the form can populate previous answers
    // defaults to noOtherLicencesAndPermits if none is selected
    val setOfLicencesAndPremises = mappedValuesWithPages.keys
      .filter(value =>
        ua.get(mappedValuesWithPages(value))
          .contains(true)
      )
      .toSet ++ Option.when(ua.get(MemberDetailsNoOtherLicencesAndPermitsGBPage(businessNumberOrIndex)).contains(true))(noOtherLicencesAndPermits)

    if (setOfLicencesAndPremises.isEmpty) Set(noOtherLicencesAndPermits) else setOfLicencesAndPremises
  }
}
