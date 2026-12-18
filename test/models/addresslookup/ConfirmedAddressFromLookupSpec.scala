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

package models.addresslookup

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.*
import models.{Address, ConfirmedAddressFromLookup}

import java.time.LocalDate

class ConfirmedAddressFromLookupSpec extends AnyWordSpec with Matchers {

  private val model =
    ConfirmedAddressFromLookup(Some("Org"), "18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), Some("GB"), Some("United Kingdom"))
  private val modelWithoutMandatory =
    ConfirmedAddressFromLookup(Some("Org"), "18 Arundel Mews", None, None, None, Some("BN11 5RG"), Some("GB"), Some("United Kingdom"))
  private val mappedAddress = Address("18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), Some("GB"))

  "ConfirmedAddressFromLookup" should {

    "read and write JSON correctly" in {

      val json = Json.toJson(model)

      json.as[ConfirmedAddressFromLookup] shouldBe model
    }
  }

  "ConfirmedAddressFromLookup.isMandatoryEmpty" should {

    "return true when address line 2 is empty" in {

      modelWithoutMandatory.isMandatoryEmpty shouldBe true
    }

    "return false if address line 2 is populated" in {

      model.isMandatoryEmpty shouldBe false
    }
  }

  "ConfirmedAddressFromLookup.mapToUKAddress" should {

    "convert ConfirmedAddressFromLookup to Address model" in {
      model.mapToUkAddress shouldBe mappedAddress
    }

  }

  "ConfirmedAddressFromLookup format" should {

    "round trip successfully" in {
      val json =
        Json.toJson(model)

      json.validate[ConfirmedAddressFromLookup] shouldBe
        JsSuccess(model)
    }
  }
}
