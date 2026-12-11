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

import play.api.libs.json.{JsObject, Json, OWrites}

import java.time.LocalDate

// return periods as the backend reads them at the top-level, see confluence
// use enum rather than case class as backend reads 3 different shapes.
enum SubmittedReturnPeriods {
  case CeaseNonStandard
  case Standard(stagger: Int)
  case NonStandard(stagger: Int, periodEndDates: Seq[LocalDate])
}

object SubmittedReturnPeriods {

  given writes: OWrites[SubmittedReturnPeriods] = OWrites { // TODO: possibly simplify
    case CeaseNonStandard  => Json.obj("nonStandardReturnPeriods" -> "switchToStandard")
    case Standard(stagger) => Json.obj("chooseReturnPeriods" -> stagger)
    case NonStandard(stagger, periodEndDates) =>
      Json.obj("chooseReturnPeriods" -> stagger) ++
        JsObject(periodEndDates.zipWithIndex.map { case (date, index) =>
          s"nstpEndDate${index + 1}" -> Json.toJson(date)
        })
  }
}
