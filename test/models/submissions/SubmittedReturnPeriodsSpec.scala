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

import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.Json

import java.time.LocalDate

class SubmittedReturnPeriodsSpec extends AnyFreeSpec with Matchers {

  "SubmittedReturnPeriods.writes" - {

    "must write ceasing non-standard periods as the switch to standard, and nothing else" in {
      Json.toJson(SubmittedReturnPeriods.CeaseNonStandard) mustBe Json.obj("nonStandardReturnPeriods" -> "switchToStandard")
    }

    "must write a standard stagger on its own" in {
      Json.toJson(SubmittedReturnPeriods.Standard(2)) mustBe Json.obj("chooseReturnPeriods" -> 2)
    }

    "must write non-standard periods as the stagger and the end dates, numbered in order" in {
      val dates = Seq(LocalDate.of(2026, 11, 15), LocalDate.of(2027, 2, 12))

      Json.toJson(SubmittedReturnPeriods.NonStandard(2, dates)) mustBe
        Json.obj("chooseReturnPeriods" -> 2, "nstpEndDate1" -> "2026-11-15", "nstpEndDate2" -> "2027-02-12")
    }
  }
}
