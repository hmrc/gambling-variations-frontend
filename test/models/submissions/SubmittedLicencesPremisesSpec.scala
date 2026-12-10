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

class SubmittedLicencesPremisesSpec extends AnyFreeSpec with Matchers {

  private val licences =
    SubmittedLicences(haveGamblingLicenceNo = Some(true), gamblingLicenceNo = Some("123-456789-X-987654-999"), bookmaking = Some(true))

  "SubmittedLicencesPremises.writes" - {

    "must write the licences, each of the premises with the reg number, as one flat object" in {
      val premises = SubmittedPremises("XZM00000001161", Address("1 high Street", Some("Newcastle"), None, None, Some("NE1 1AA"), None))

      Json.toJson(SubmittedLicencesPremises(licences, Seq(premises), "online")) mustBe Json.obj(
        "haveGamblingLicenceNo" -> true,
        "gamblingLicenceNo"     -> "123-456789-X-987654-999",
        "bookmaking"            -> true,
        "premisesDetails" -> Json.obj(
          "premises" -> Json.arr(
            Json.obj("mgdRegNumber" -> "XZM00000001161", "address1" -> "1 high Street", "address2" -> "Newcastle", "postcode" -> "NE1 1AA")
          )
        ),
        "licencesPremises" -> "online"
      )
    }

    "must not write any premises, and by post, when there are none" in {
      Json.toJson(SubmittedLicencesPremises(licences, Nil, "byPost")) mustBe Json.toJsObject(licences) ++ Json.obj("licencesPremises" -> "byPost")
    }
  }
}
