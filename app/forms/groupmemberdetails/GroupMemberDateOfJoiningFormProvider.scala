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

import forms.mappings.Mappings
import play.api.data.Form
import play.api.data.validation.{Constraint, Invalid, Valid}
import play.api.i18n.Messages
import utils.DateTimeFormats.formatDate

import java.time.{Clock, LocalDate}
import javax.inject.Inject

// GR-DJ. The date of joining must be before the first invalid date, which is 15 days after today. The hint and
// the error message both show the first invalid date. Month names are accepted, as the screen's sanitising rules ask.
class GroupMemberDateOfJoiningFormProvider @Inject() (clock: Clock) extends Mappings {

  def firstInvalidDate: LocalDate = LocalDate.now(clock).plusDays(15)

  def apply()(implicit messages: Messages): Form[LocalDate] = {

    val limit = firstInvalidDate

    Form(
      "value" -> localDate(
        invalidKey       = "groupMemberDateOfJoining.error.invalid",
        allRequiredKey   = "groupMemberDateOfJoining.error.required.all",
        twoRequiredKey   = "groupMemberDateOfJoining.error.required.two",
        requiredKey      = "groupMemberDateOfJoining.error.required",
        acceptMonthNames = true
      ).verifying(beforeConstraint(limit))
    )
  }

  private def beforeConstraint(limit: LocalDate)(implicit messages: Messages): Constraint[LocalDate] =
    Constraint { date =>
      if (date.isBefore(limit)) Valid
      else Invalid("groupMemberDateOfJoining.error.afterLatestDate", formatDate(limit))
    }
}
