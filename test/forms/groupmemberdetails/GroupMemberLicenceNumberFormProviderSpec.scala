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

class GroupMemberLicenceNumberFormProviderSpec extends StringFieldBehaviours {

  val requiredKey = "groupMemberLicenceNumber.error.required"
  val invalidCharactersKey = "groupMemberLicenceNumber.error.invalidCharacters"
  val invalidFormatKey = "groupMemberLicenceNumber.error.invalidFormat"

  val formProvider: GroupMemberLicenceNumberFormProvider =
    new GroupMemberLicenceNumberFormProvider()

  val form: Form[String] = formProvider()

  ".gamblingLicenceNo" - {

    val fieldName = "gamblingLicenceNo"

    behave like mandatoryField(
      form,
      fieldName,
      requiredError = FormError(fieldName, requiredKey)
    )

    "must accept a valid licence number" in {
      val validLicenceNumber = "123-456789-A-123456-001"

      val result = form.bind(Map(fieldName -> validLicenceNumber))

      result.value.value mustBe validLicenceNumber
      result.errors mustBe empty
    }

    "must accept all valid licence number formats" in {
      val validLicenceNumbers = Seq(
        "123-456789-A-123456-001",
        "000-000000-Z-000000-000",
        "999-999999-B-999999-999",
        "111-222333-C-444555-003"
      )

      validLicenceNumbers.foreach { licenceNumber =>
        val result = form.bind(Map(fieldName -> licenceNumber))

        result.value.value mustBe licenceNumber
        result.errors mustBe empty
      }
    }

    "must reject licence numbers with an invalid format" in {
      val invalidLicenceNumbers = Seq(
        "123456789-A-123456-001",
        "123-45678-A-123456-001",
        "123-456789-AB-123456-001",
        "123-456789-A-12345-001",
        "123-456789-A-123456-01",
        "12A-456789-A-123456-001",
        "123-456789-A-123456-0011",
        "123-456789-a-123456-001",
        "123-456789-A-123456-00@",
        "123-456789-A-123456-00_"
      )

      invalidLicenceNumbers.foreach { licenceNumber =>
        val result = form.bind(Map(fieldName -> licenceNumber))

        result.errors.map(_.message) must contain(invalidFormatKey)
      }
    }

    "must remove whitespace from the licence number before validation" in {
      val input = " 123 - 456789 - A - 123456 - 001 "
      val expected = "123-456789-A-123456-001"

      val result = form.bind(Map(fieldName -> input))

      result.value.value mustBe expected
      result.errors mustBe empty
    }

    "must remove tabs and newlines before validation" in {
      val input = "123-\t456789-\nA-123456-\t001"
      val expected = "123-456789-A-123456-001"

      val result = form.bind(Map(fieldName -> input))

      result.value.value mustBe expected
      result.errors mustBe empty
    }

    "must return the required error when only whitespace is submitted" in {
      val result = form.bind(Map(fieldName -> "   "))

      result.errors.map(_.message) must contain(requiredKey)
    }

    "must reject lowercase letters" in {
      val result =
        form.bind(Map(fieldName -> "123-456789-a-123456-001"))

      result.errors.map(_.message) must contain(invalidFormatKey)
    }

    "must reject missing hyphens" in {
      val result =
        form.bind(Map(fieldName -> "123456789A123456001"))

      result.errors.map(_.message) must contain(invalidFormatKey)
    }

    "must reject incorrect numeric section lengths" in {
      val invalidLicenceNumbers = Seq(
        "12-456789-A-123456-001",
        "123-45678-A-123456-001",
        "123-456789-A-12345-001",
        "123-456789-A-123456-01"
      )

      invalidLicenceNumbers.foreach { licenceNumber =>
        val result = form.bind(Map(fieldName -> licenceNumber))

        result.errors.map(_.message) must contain(invalidFormatKey)
      }
    }
  }
}