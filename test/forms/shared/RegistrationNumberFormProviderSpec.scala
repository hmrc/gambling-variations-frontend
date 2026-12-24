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

package forms.shared

import models.GroupMembersJourney
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class RegistrationNumberFormProviderSpec extends AnyWordSpec with Matchers {

  private val formProvider = new RegistrationNumberFormProvider()

  private val form =
    formProvider()(GroupMembersJourney, "AssociatedRegNumber")

  "RegistrationNumberFormProvider" should {

    "bind a valid registration number successfully" in {
      val result = form.bind(Map("value" -> "XRM00000000574"))

      result.hasErrors shouldBe false
      result.value     shouldBe Some("XRM00000000574")
    }

    "remove whitespace and convert the registration number to uppercase" in {
      val result = form.bind(Map("value" -> " xrm 0000 0000574 "))

      result.hasErrors shouldBe false
      result.value     shouldBe Some("XRM00000000574")
    }

    "fail to bind when no registration number is provided" in {
      val result = form.bind(Map.empty[String, String])

      result.hasErrors shouldBe true
      result.errors.map(_.message) should contain(
        "groupMemberDetailsAssociatedRegNumber.error.required"
      )
    }

    "fail to bind when invalid characters are provided" in {
      val result = form.bind(Map("value" -> "XAM0000123456!"))

      result.hasErrors shouldBe true
      result.errors.map(_.message) should contain(
        "groupMemberDetailsAssociatedRegNumber.error.invalid.characters"
      )
    }

    "fail to bind when the registration number has an invalid format" in {
      val result = form.bind(Map("value" -> "INVALID1234567"))

      result.hasErrors shouldBe true
    }

    "fail to bind when the registration number has an invalid checksum" in {
      val result = form.bind(Map("value" -> "XAM00001234568"))

      result.hasErrors shouldBe true
    }

    "contain the value field" in {
      form.mapping.key shouldBe "value"
    }
  }
}
