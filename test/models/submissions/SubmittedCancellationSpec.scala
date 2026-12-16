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

package models.submissions

import models.cancellation.ReasonForCancellation
import models.cancellation.ReasonForCancellation.{AllMachineGamesAreExcluded, AllTakingsFromMGDAreExcluded, BusinessIsPartOfTheGroup, NoLongerNeedToBeRegistered, NoMachineGamesAreAvailableToPlay}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.Json

import java.time.LocalDate

class SubmittedCancellationSpec extends AnyFreeSpec with Matchers {

  private val date = LocalDate.of(2026, 12, 25)

  "SubmittedCancellation.disband" - {

    "must send the date as the group's cancellation date" in {
      Json.toJson(SubmittedCancellation.disband(date)) mustBe Json.obj("isGroupMember" -> true, "cancelGroupRegistrationDate" -> "2026-12-25")
    }
  }

  "SubmittedCancellation.deRegister" - {

    "must send the date and iForm text of each reason" in {
      val expected = Seq(
        NoLongerNeedToBeRegistered       -> "Cease to be registerable person",
        AllMachineGamesAreExcluded       -> "Machine Games located on premises are all excluded machines",
        NoMachineGamesAreAvailableToPlay -> "Machine Games located on premises cease to be made available to others for play",
        AllTakingsFromMGDAreExcluded     -> "All takings from machines are excluded (e.g. Charity)",
        BusinessIsPartOfTheGroup         -> "Join Machine Games duty group"
      )
      expected.map(_._1) must contain theSameElementsAs ReasonForCancellation.values

      expected.foreach { case (reason, iFormText) =>
        Json.toJson(SubmittedCancellation.deRegister(date, reason, None)) mustBe
          Json.obj("isGroupMember" -> false, "cancelRegistrationDate" -> "2026-12-25", "reasonForCancellation" -> iFormText)
      }
    }

    "must send the group's registration number when the business is joining a group" in {
      Json.toJson(SubmittedCancellation.deRegister(date, BusinessIsPartOfTheGroup, Some("XGM00000001761"))) mustBe Json.obj(
        "isGroupMember"                 -> false,
        "cancelRegistrationDate"        -> "2026-12-25",
        "reasonForCancellation"         -> "Join Machine Games duty group",
        "changeGroupRegistrationNumber" -> "XGM00000001761"
      )
    }

    "must leave out a group registration number for any other reason" in {
      SubmittedCancellation.deRegister(date, NoLongerNeedToBeRegistered, Some("XGM00000001761")).changeGroupRegistrationNumber mustBe None
    }
  }
}
