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

import base.SpecBase

class MemberTradingNameFormProviderSpec extends SpecBase {

  private val form = new MemberTradingNameFormProvider()()

  "MemberTradingNameFormProvider" - {

    "requires a trading name for missing, empty and space-only values" in {
      Seq(Map.empty[String, String], Map("value" -> ""), Map("value" -> "   ")).foreach { data =>
        form.bind(data).error("value").value.message mustBe "memberTradingName.error.required"
      }
    }

    "accepts letters, numbers, apostrophes, hyphens, slashes and spaces" in {
      val name = "A1 Bob's Shop / A-B"
      form.bind(Map("value" -> name)).value.value mustBe name
    }

    "rejects characters outside the allowed set" in {
      Seq("ABC#", "ABC&Co", "ABC\tCo", "Café", "Bob’s Shop").foreach { name =>
        form.bind(Map("value" -> name)).error("value").value.message mustBe "memberTradingName.error.invalid"
      }
    }

    "normalises spaces before checking the 100-character limit" in {
      val name = "A" * 98 + " B"
      form.bind(Map("value" -> ("  " + "A" * 98 + "   B  "))).value.value mustBe name
      form.bind(Map("value" -> (name + "C"))).error("value").value.message mustBe "memberTradingName.error.length"
    }
  }
}
