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
import play.api.data.{Form, FormError}

class GroupMemberBusinessNameFormProviderSpec extends StringFieldBehaviours {

  val maxLength = 160

  val requiredKey = "groupMemberBusinessName.error.required"
  val invalidKey = "groupMemberBusinessName.error.invalid"
  val lengthKey = "groupMemberBusinessName.error.length"

  val formProvider: GroupMemberBusinessNameFormProvider =
    new GroupMemberBusinessNameFormProvider()

  val form: Form[String] = formProvider()

  ".groupMemberBusinessName" - {

    val fieldName = "groupMemberBusinessName"

    behave like mandatoryField(
      form,
      fieldName,
      requiredError = FormError(fieldName, requiredKey)
    )

    "must not bind strings longer than 160 characters" in {
      val longString = "a" * (maxLength + 1)
      val result = form.bind(Map(fieldName -> longString))

      result.errors must contain only FormError(fieldName, lengthKey, Seq(maxLength))
    }

    "must bind strings up to 160 characters" in {
      val validString = "a" * maxLength
      val result = form.bind(Map(fieldName -> validString))

      result.value.value mustEqual validString
    }

    "must fail when invalid characters are used" in {
      val result = form.bind(Map(fieldName -> "@@@@"))

      result.errors must contain only
        FormError(fieldName, invalidKey, Seq("^[A-Za-z 0-9-']+$"))
    }

    "accept every documented character" in {
      val validString = "ABC abc 123 - '"
      val result = form.bind(Map(fieldName -> validString))

      result.value.value mustEqual validString
      result.errors mustBe empty
    }

    "trim leading and trailing spaces and replace multiple consecutive spaces with a single space" in {
      val input = "  ABC    123    XYZ  "
      val expected = "ABC 123 XYZ"

      val result = form.bind(Map(fieldName -> input))

      result.value.value mustEqual expected
      result.errors mustBe empty
    }

    "replace multiple consecutive whitespace characters between characters with a single space" in {
      Seq(
        "ABC    123    Trading"   -> "ABC 123 Trading",
        "ABC\t\t123\t\tTrading"   -> "ABC 123 Trading",
        "ABC\t\n123\n\n\tTrading" -> "ABC 123 Trading",
        "AB\t\n123"               -> "AB 123"
      ).foreach { case (input, expected) =>
        val result = form.bind(Map(fieldName -> input))

        result.value.value mustBe expected
        result.errors mustBe empty
      }
    }

    Seq(",", ".", "@", ":", "_", "[", "]", "&", "(", ")", "!", "/", "\\", "+", "=").foreach { character =>
      s"reject the undocumented character $character" in {
        val result = form.bind(Map(fieldName -> s"Name${character}Name"))

        result.errors.map(_.message) must contain only invalidKey
      }
    }

    "accept an empty string after trimming only if it passes required validation" in {
      val result = form.bind(Map(fieldName -> "   "))

      result.errors.map(_.message) must contain(requiredKey)
    }
  }
}
