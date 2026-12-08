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

import forms.groupmemberdetails.GroupMemberVatRegistrationNumberFormProvider.*
import forms.mappings.{ChecksumConstraints, Mappings}
import play.api.data.Form

import javax.inject.Inject

// All whitespace is removed before validation, since a VAT registration number is often written in groups of digits.
// Only the first failing check is reported, so the checksum error is shown only for 9 digits.
class GroupMemberVatRegistrationNumberFormProvider @Inject() extends Mappings with ChecksumConstraints {

  def apply(): Form[String] =
    Form(
      "value" ->
        text(requiredKey)
          .transform[String](_.filterNot(_.isWhitespace), identity)
          .verifying(
            firstError(
              regexp(zeroToNineRegex, invalidCharactersKey),
              fixedLength(vrnLength, invalidLengthKey),
              vatChecksum(invalidKey)
            )
          )
    )
}

object GroupMemberVatRegistrationNumberFormProvider {

  private[forms] val vrnLength = 9
  private[forms] val zeroToNineRegex = "^[0-9]+$"

  private[forms] val requiredKey = "groupMemberVatRegNumber.error.required"
  private[forms] val invalidCharactersKey = "groupMemberVatRegNumber.error.invalid.characters"
  private[forms] val invalidLengthKey = "groupMemberVatRegNumber.error.length"
  private[forms] val invalidKey = "groupMemberVatRegNumber.error.invalid"
}
