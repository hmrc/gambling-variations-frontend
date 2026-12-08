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

import forms.behaviours.StringFieldBehaviours
import forms.groupmemberdetails.GroupMemberVatRegistrationNumberFormProvider.{vrnLength, zeroToNineRegex}
import play.api.data.FormError

class GroupMemberVatRegistrationNumberFormProviderSpec extends StringFieldBehaviours {

  private val requiredKey = "groupMemberVatRegNumber.error.required"
  private val invalidCharactersKey = "groupMemberVatRegNumber.error.invalid.characters"
  private val lengthKey = "groupMemberVatRegNumber.error.length"
  private val invalidKey = "groupMemberVatRegNumber.error.invalid"

  private val form = new GroupMemberVatRegistrationNumberFormProvider()()

  ".value" - {

    val fieldName = "value"

    behave like mandatoryField(
      form,
      fieldName,
      requiredError = FormError(fieldName, requiredKey)
    )

    "must bind a valid VAT registration number" in {
      Seq("353868127", "127207785").foreach { input =>
        val result = form.bind(Map(fieldName -> input)).apply(fieldName)
        result.value.value mustBe input
        result.errors mustBe empty
      }
    }

    "must trim leading and trailing spaces before validation" in {
      val bound = form.bind(Map(fieldName -> "  353868127  "))
      bound.value.value mustBe "353868127"
      bound.errors mustBe empty
    }

    "must remove spaces within the value before validation" in {
      Seq("3 5 3 8 6 8 1 2 7", "353 868 127", "353\t868\t127").foreach { input =>
        val bound = form.bind(Map(fieldName -> input))
        bound.value.value mustBe "353868127"
        bound.errors mustBe empty
      }
    }

    "must report only the required error for a value of spaces only" in {
      form.bind(Map(fieldName -> "   ")).apply(fieldName).errors mustEqual Seq(FormError(fieldName, requiredKey))
    }

    "must report only the invalid characters error when the value has characters other than 0 to 9" in {
      Seq("GB123456789", "3538X8127", "353-868-127").foreach { input =>
        form.bind(Map(fieldName -> input)).apply(fieldName).errors mustEqual
          Seq(FormError(fieldName, invalidCharactersKey, Seq(zeroToNineRegex)))
      }
    }

    "must report only the length error when the value is too short or too long" in {
      Seq("12345678", "1234567890", "1 2 3 4 5 6 7 8 9 0").foreach { input =>
        form.bind(Map(fieldName -> input)).apply(fieldName).errors mustEqual
          Seq(FormError(fieldName, lengthKey, Seq(vrnLength)))
      }
    }

    "must report the real VAT registration number error only when the other validation has passed" in {
      Seq("353868128", "123456789").foreach { input =>
        form.bind(Map(fieldName -> input)).apply(fieldName).errors mustEqual Seq(FormError(fieldName, invalidKey))
      }
    }

    "must unbind a VAT registration number unchanged" in {
      form.fill("353868127").data mustBe Map(fieldName -> "353868127")
    }
  }
}
