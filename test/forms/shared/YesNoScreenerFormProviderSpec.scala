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

class YesNoScreenerFormProviderSpec extends AnyWordSpec with Matchers {

  private val formProvider = new YesNoScreenerFormProvider()

  private val form =
    formProvider(GroupMembersJourney, "TestScreener")

  "YesNoScreenerFormProvider" should {

    "bind a yes answer successfully" in {
      val result = form.bind(Map("value" -> "true"))

      result.hasErrors shouldBe false
      result.value     shouldBe Some(true)
    }

    "bind a no answer successfully" in {
      val result = form.bind(Map("value" -> "false"))

      result.hasErrors shouldBe false
      result.value     shouldBe Some(false)
    }

    "fail to bind when no answer is provided" in {
      val result = form.bind(Map.empty[String, String])

      result.hasErrors shouldBe true
      result.errors.map(_.message) should contain(
        "groupMemberDetailsTestScreener.error.required"
      )
    }

    "fail to bind when an invalid answer is provided" in {
      val result = form.bind(Map("value" -> "invalid"))

      result.hasErrors shouldBe true
    }

    "contain the value field" in {
      form.mapping.key shouldBe "value"
    }
  }
}
