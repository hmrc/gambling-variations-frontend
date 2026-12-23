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

package forms.groupmemberdetails

import forms.behaviours.DateBehaviours
import play.api.data.FormError
import play.api.i18n.Messages
import play.api.test.Helpers.stubMessages

import java.time.LocalDate

class GroupMemberDateOfLeavingFormProviderSpec extends DateBehaviours {

  private implicit val messages: Messages = stubMessages()
  private val limit = LocalDate.of(2026, 10, 28)
  private val form = new GroupMemberDateOfLeavingFormProvider()(limit)

  private def bind(day: String, month: String, year: String) =
    form.bind(Map("value.day" -> day, "value.month" -> month, "value.year" -> year))

  ".value" - {
    behave like dateField(form, "value", datesBetween(LocalDate.of(1900, 1, 1), limit.minusDays(1)))
    behave like dateFieldWithMax(form,
                                 "value",
                                 limit.minusDays(1),
                                 FormError("value", "groupMemberDateOfLeaving.error.afterLatestDate", Seq("28 October 2026"))
                                )
    behave like mandatoryDateField(form, "value", "groupMemberDateOfLeaving.error.required.all")

    "must remove whitespace and accept leading zeros and month names" in {
      Seq("09", "Sep", "S eptember", "Medi").foreach { month =>
        bind(" 0 4 ", month, "2  0\t2 4 ").value.value mustBe LocalDate.of(2024, 9, 4)
      }
    }

    "must reject invalid date parts and impossible dates" in {
      Seq(("004", "9", "2024"), ("4", "009", "2024"), ("4", "Septem", "2024"), ("4", "9", "24"), ("31", "9", "2024")).foreach {
        case (day, month, year) =>
          bind(day, month, year).error("value").value.message mustBe "groupMemberDateOfLeaving.error.invalid"
      }
    }
  }
}
