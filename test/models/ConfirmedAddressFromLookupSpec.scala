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

package models

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.*


class ConfirmedAddressFromLookupSpec extends AnyWordSpec with Matchers {

  private val ukModel =
    ConfirmedAddressFromLookup(Some("Org"), "18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), Some("GB"), Some("United Kingdom"))
  private val nonUkModel =
    ConfirmedAddressFromLookup(Some("Org"), "123, rue", Some("Lille"), None, None, Some("FR123"), Some("FR"), Some("FRANCE"))

  private val modelWithoutMandatory =
    ConfirmedAddressFromLookup(Some("Org"), "18 Arundel Mews", None, None, None, Some("BN11 5RG"), Some("GB"), Some("United Kingdom"))

  private val mappedUkAddress = Address("18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), Some("GB"))
  private val mappedNonUkAddress = Address("123, rue", Some("Lille"), None, None, Some("FR123"), Some("FR"))

  "ConfirmedAddressFromLookup" should {

    "read and write JSON correctly" in {

      val json = Json.toJson(ukModel)

      json.as[ConfirmedAddressFromLookup] shouldBe ukModel
    }
  }

  "ConfirmedAddressFromLookup.isMandatoryEmpty" should {

    "return true when address line 2 is empty" in {

      modelWithoutMandatory.isMandatoryEmpty shouldBe true
    }

    "return false if address line 2 is populated" in {

      ukModel.isMandatoryEmpty shouldBe false
    }
  }

  "ConfirmedAddressFromLookup.mapToUKAddress" should {

    "convert ConfirmedAddressFromLookup to UK Address model" in {
      val address = ukModel.mapToAddress
      address shouldBe mappedUkAddress
    }

    "convert ConfirmedAddressFromLookup to Non UK Address model" in {
      val address = nonUkModel.mapToAddress
      address shouldBe mappedNonUkAddress
    }

  }

  "ConfirmedAddressFromLookup format" should {

    "round trip successfully" in {
      val json =
        Json.toJson(ukModel)

      json.validate[ConfirmedAddressFromLookup] shouldBe
        JsSuccess(ukModel)
    }
  }
}
