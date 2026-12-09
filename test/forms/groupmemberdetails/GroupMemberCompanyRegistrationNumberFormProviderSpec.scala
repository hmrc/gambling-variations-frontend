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
import forms.groupmemberdetails.GroupMemberCompanyRegistrationNumberFormProvider.*
import org.scalacheck.Gen
import play.api.data.FormError
import utils.CompanyRegistrationNumber.{charactersRegex, formatRegex}

class GroupMemberCompanyRegistrationNumberFormProviderSpec extends StringFieldBehaviours {

  private val form = new GroupMemberCompanyRegistrationNumberFormProvider()()

  // One or more examples of each alternative in the regex of the screen specification.
  private val validCrns = Seq(
    "AC123456", // hint examples
    "IPCFGEDT",
    "000123",
    "1", // 1 to 8 digits
    "12345678",
    "SC123456", // AC FC IC OC RC SC ZC + 1 to 6 digits
    "OC303030",
    "ZC9",
    "CU123456", // CU + 1 to 6 digits
    "SA123456", // SA SE SF SI SR SZ + 1 to 6 digits
    "SZ001234",
    "ES123456", // ES + 1 to 6 digits
    "IP12345A", // IP SP + 1 to 6 letters or digits
    "SP0001AB",
    "NI123456", // NA NF NI NO NP NR NV NZ + 1 to 6 letters or digits
    "NPABCDEF",
    "RO123ABC" // RO + 1 to 6 letters or digits
  )

  ".value" - {

    val fieldName = "value"

    val requiredError = FormError(fieldName, requiredKey)
    val invalidCharactersError = FormError(fieldName, invalidCharactersKey, Seq(charactersRegex))
    val invalidFormatError = FormError(fieldName, invalidFormatKey, Seq(formatRegex))

    def errorsFor(value: String): Seq[FormError] = form.bind(Map(fieldName -> value)).errors

    behave like mandatoryField(
      form,
      fieldName,
      requiredError = requiredError
    )

    behave like fieldThatBindsValidData(
      form,
      fieldName,
      Gen.oneOf(validCrns)
    )

    "must bind every valid format with no errors" in {
      validCrns.foreach { crn =>
        withClue(s"$crn: ") {
          val result = form.bind(Map(fieldName -> crn))
          result.errors mustBe empty
          result.value.value mustBe crn
        }
      }
    }

    "must bind a number with a lowercase prefix unchanged" in {
      Seq("sc123456", "np123456", "ro123abc").foreach { crn =>
        withClue(s"$crn: ") {
          val result = form.bind(Map(fieldName -> crn))
          result.errors mustBe empty
          result.value.value mustBe crn
        }
      }
    }

    "must trim leading and trailing spaces before validation" in {
      Seq(" AC123456", "AC123456 ", "   AC123456   ").foreach { input =>
        val result = form.bind(Map(fieldName -> input))
        result.errors mustBe empty
        result.value.value mustBe "AC123456"
      }
    }

    "must remove spaces and other whitespace within the value before validation" in {
      Seq("A C 1 2 3 4 5 6", "AC 123 456", "AC1\t2345\t6", "AC123456\n").foreach { input =>
        val result = form.bind(Map(fieldName -> input))
        result.errors mustBe empty
        result.value.value mustBe "AC123456"
      }
    }

    "must report only the required error for a value of spaces only" in {
      errorsFor("   ") mustBe Seq(requiredError)
    }

    "must report only the invalid characters error for the specification example C@345678" in {
      errorsFor("C@345678") mustBe Seq(invalidCharactersError)
    }

    "must report only the invalid characters error for other characters than letters and numbers" in {
      Seq("SC-12345", "SC'12345", "SC12@456", "12345#78", "NP12!456", "SC@1").foreach { crn =>
        withClue(s"$crn: ")(errorsFor(crn) mustBe Seq(invalidCharactersError))
      }
    }

    "must report the format error for the specification example ZZ345678" in {
      errorsFor("ZZ345678") mustBe Seq(invalidFormatError)
    }

    "must report the format error for a number that is too long" in {
      Seq("123456789", "SC1234567", "IP1234567").foreach { crn =>
        withClue(s"$crn: ")(errorsFor(crn) mustBe Seq(invalidFormatError))
      }
    }

    "must report the format error for letters without a valid prefix" in {
      Seq("dddddddd", "ABCDEFGH", "AB123456", "XM123456", "NX123456").foreach { crn =>
        withClue(s"$crn: ")(errorsFor(crn) mustBe Seq(invalidFormatError))
      }
    }

    "must report the format error for a prefix with nothing after it" in {
      Seq("SC", "IP").foreach { crn =>
        withClue(s"$crn: ")(errorsFor(crn) mustBe Seq(invalidFormatError))
      }
    }

    "must report the format error for letters after a prefix that only allows digits" in {
      Seq("SC12A456", "CU12345A", "ES12345A").foreach { crn =>
        withClue(s"$crn: ")(errorsFor(crn) mustBe Seq(invalidFormatError))
      }
    }

    "must unbind a company registration number unchanged" in {
      form.fill("AC123456").data mustBe Map(fieldName -> "AC123456")
    }
  }
}
