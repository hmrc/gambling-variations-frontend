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
import forms.groupmemberdetails.GroupMemberUtrFormProvider.{utrLength, zeroToNineRegex}
import play.api.data.FormError

class GroupMemberUtrFormProviderSpec extends StringFieldBehaviours {

  private val requiredKey = "groupMemberUtr.error.required"
  private val invalidCharactersKey = "groupMemberUtr.error.invalid.characters"
  private val lengthKey = "groupMemberUtr.error.length"
  private val invalidKey = "groupMemberUtr.error.invalid"

  private val form = new GroupMemberUtrFormProvider()()

  ".value" - {

    val fieldName = "value"

    behave like mandatoryField(
      form,
      fieldName,
      requiredError = FormError(fieldName, requiredKey)
    )

    "must bind a valid Unique Taxpayer Reference" in {
      Seq("1121766916", "5202020208", "2234567890").foreach { input =>
        val result = form.bind(Map(fieldName -> input)).apply(fieldName)
        result.value.value mustBe input
        result.errors mustBe empty
      }
    }

    "must trim leading and trailing spaces before validation" in {
      val bound = form.bind(Map(fieldName -> "  1121766916  "))
      bound.value.value mustBe "1121766916"
      bound.errors mustBe empty
    }

    "must remove spaces within the value before validation" in {
      Seq("1 1 2 1 7 6 6 9 1 6", "11217 66916", "11217\t66916").foreach { input =>
        val bound = form.bind(Map(fieldName -> input))
        bound.value.value mustBe "1121766916"
        bound.errors mustBe empty
      }
    }

    "must report only the required error for a value of spaces only" in {
      form.bind(Map(fieldName -> "   ")).apply(fieldName).errors mustEqual Seq(FormError(fieldName, requiredKey))
    }

    "must report only the invalid characters error when the value has characters other than 0 to 9" in {
      Seq("123456789@", "112176691A", "11217-66916", "K1121766916").foreach { input =>
        form.bind(Map(fieldName -> input)).apply(fieldName).errors mustEqual
          Seq(FormError(fieldName, invalidCharactersKey, Seq(zeroToNineRegex)))
      }
    }

    "must report only the length error when the value is too short or too long" in {
      Seq("112176691", "11217669160", "1 1 2 1 7 6 6 9 1").foreach { input =>
        form.bind(Map(fieldName -> input)).apply(fieldName).errors mustEqual
          Seq(FormError(fieldName, lengthKey, Seq(utrLength)))
      }
    }

    "must report the real Unique Taxpayer Reference error only when the other validation has passed" in {
      Seq("1121766917", "1234567890").foreach { input =>
        form.bind(Map(fieldName -> input)).apply(fieldName).errors mustEqual Seq(FormError(fieldName, invalidKey))
      }
    }

    "must unbind a Unique Taxpayer Reference unchanged" in {
      form.fill("1121766916").data mustBe Map(fieldName -> "1121766916")
    }
  }
}
