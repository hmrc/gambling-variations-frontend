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
import play.api.data.{Form, FormError}
import play.api.i18n.Messages
import play.api.test.Helpers.stubMessages

import java.time.{Clock, LocalDate, ZoneOffset}

class GroupMemberDateOfJoiningFormProviderSpec extends DateBehaviours {

  private implicit val messages: Messages = stubMessages()

  private val today: LocalDate = LocalDate.of(2026, 10, 13)

  private val clock: Clock = Clock.fixed(today.atStartOfDay(ZoneOffset.UTC).toInstant, ZoneOffset.UTC)

  private val formProvider = new GroupMemberDateOfJoiningFormProvider(clock)

  private val form: Form[LocalDate] = formProvider()

  private def bind(day: String, month: String, year: String) =
    form.bind(Map("value.day" -> day, "value.month" -> month, "value.year" -> year))

  ".value" - {

    behave like dateField(form, "value", datesBetween(min = LocalDate.of(1900, 1, 1), max = today.plusDays(14)))

    behave like dateFieldWithMax(
      form,
      "value",
      max       = today.plusDays(14),
      formError = FormError("value", "groupMemberDateOfJoining.error.afterLatestDate", Seq("28 October 2026"))
    )

    behave like mandatoryDateField(form, "value", "groupMemberDateOfJoining.error.required.all")
  }

  "firstInvalidDate must be 15 days after today" in {
    formProvider.firstInvalidDate mustBe LocalDate.of(2026, 10, 28)
  }

  "must accept the day before the first invalid date" in {
    bind("27", "10", "2026").value.value mustBe LocalDate.of(2026, 10, 27)
  }

  "must reject the first invalid date and name it in the error" in {
    bind("28", "10", "2026").errors must contain only FormError(
      "value",
      "groupMemberDateOfJoining.error.afterLatestDate",
      Seq("28 October 2026")
    )
  }

  "must trim leading and trailing spaces" in {
    bind(" 27 ", " 3 ", " 2026 ").value.value mustBe LocalDate.of(2026, 3, 27)
  }

  "must remove spaces within the fields" in {
    bind("2 7", "3", "2 0 2 6").value.value mustBe LocalDate.of(2026, 3, 27)
  }

  "must accept leading zeros" in {
    bind("03", "07", "2026").value.value mustBe LocalDate.of(2026, 7, 3)
  }

  "must accept a month given by name" - {

    Seq("Sep", "sep", "SEP", "Sept", "September", "september", "Medi", "medi").foreach { month =>
      s"as $month" in {
        bind("4", month, "2024").value.value mustBe LocalDate.of(2024, 9, 4)
      }
    }
  }

  "must accept a Welsh month name on an English page" in {
    bind("20", "Rhag", "2024").value.value mustBe LocalDate.of(2024, 12, 20)
  }

  "must reject a month name that is neither a full nor an abbreviated name" in {
    bind("4", "Septem", "2024").errors.map(_.message) must contain("groupMemberDateOfJoining.error.invalid")
  }

  "must reject a year that is not four digits" in {
    bind("4", "9", "24").errors.map(_.message) must contain("groupMemberDateOfJoining.error.invalid")
  }

  "must reject a date that does not exist" in {
    bind("31", "Sep", "2024").errors must contain only FormError("value", "groupMemberDateOfJoining.error.invalid")
  }

  "must name the missing field" in {
    bind("4", "", "2024").errors must contain only FormError("value", "groupMemberDateOfJoining.error.required", Seq("date.error.month"))
  }

  "must name the two missing fields" in {
    bind("", "", "2024").errors must contain only FormError(
      "value",
      "groupMemberDateOfJoining.error.required.two",
      Seq("date.error.day", "date.error.month")
    )
  }
}
