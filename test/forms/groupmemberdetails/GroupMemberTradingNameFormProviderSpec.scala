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

class GroupMemberTradingNameFormProviderSpec extends SpecBase {

  private val form = new GroupMemberTradingNameFormProvider()()

  "GroupMemberTradingNameFormProvider" - {

    "requires a trading name for missing, empty and whitespace-only values" in {
      Seq(Map.empty[String, String], Map("groupMemberTradingName" -> ""), Map("groupMemberTradingName" -> " \t\r\n ")).foreach { data =>
        form.bind(data).error("groupMemberTradingName").value.message mustBe "groupMemberTradingName.error.required"
      }
    }

    "accepts letters, numbers, apostrophes, hyphens, slashes and spaces" in {
      val name = "A1 Bob's Shop / A-B"
      form.bind(Map("groupMemberTradingName" -> name)).value.value mustBe name
    }

    "rejects characters outside the allowed set" in {
      Seq("ABC#", "ABC&Co", "Café", "Bob’s Shop").foreach { name =>
        form.bind(Map("groupMemberTradingName" -> name)).error("groupMemberTradingName").value.message mustBe "groupMemberTradingName.error.invalid"
      }
    }

    "normalises spaces, tabs and line breaks before checking the 100-character limit" in {
      val name = "A" * 98 + " B"
      form.bind(Map("groupMemberTradingName" -> (" \t" + "A" * 98 + " \t\r\n B\n "))).value.value mustBe name
      form
        .bind(Map("groupMemberTradingName" -> (name + "C")))
        .error("groupMemberTradingName")
        .value
        .message mustBe "groupMemberTradingName.error.length"
    }
  }
}
