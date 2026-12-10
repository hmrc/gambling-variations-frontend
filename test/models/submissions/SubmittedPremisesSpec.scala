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

package models.submissions

import models.Address
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.Json

class SubmittedPremisesSpec extends AnyFreeSpec with Matchers {

  private val address = Address("1 high Street", Some("Newcastle"), None, None, Some("NE1 1AA"), Some("UK"))

  "SubmittedPremises.apply" - {

    "must carry the reg number and drop country" in {
      Json.toJson(SubmittedPremises("XZM00000001161", address)) mustBe
        Json.obj("mgdRegNumber" -> "XZM00000001161", "address1" -> "1 high Street", "address2" -> "Newcastle", "postcode" -> "NE1 1AA")
    }
  }

  "SubmittedPremises.premisesDetails" - {
    "must wrap the premises as read in the backend" in {

      val premises = SubmittedPremises("XZM00000001161", address)

      SubmittedPremises.premisesDetails(Seq(premises)) mustBe Json.obj("premisesDetails" -> Json.obj("premises" -> Json.arr(Json.toJson(premises))))
    }

    "must be empty when there are no premises" in {
      SubmittedPremises.premisesDetails(Nil) mustBe Json.obj()
    }

  }
}
