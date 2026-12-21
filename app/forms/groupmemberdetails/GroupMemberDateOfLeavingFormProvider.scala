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
import play.api.i18n.Messages
import utils.DateTimeFormats.formatDate

import java.time.LocalDate
import javax.inject.Inject

class GroupMemberDateOfLeavingFormProvider @Inject() () extends Mappings {

  def apply(firstInvalidDate: LocalDate)(implicit messages: Messages): Form[LocalDate] =
    Form(
      "value" -> localDate(
        invalidKey     = "groupMemberDateOfLeaving.error.invalid",
        allRequiredKey = "groupMemberDateOfLeaving.error.required.all",
        twoRequiredKey = "groupMemberDateOfLeaving.error.required.two",
        requiredKey    = "groupMemberDateOfLeaving.error.required"
      ).verifying(maxDate(firstInvalidDate.minusDays(1), "groupMemberDateOfLeaving.error.afterLatestDate", formatDate(firstInvalidDate)))
    )
}
