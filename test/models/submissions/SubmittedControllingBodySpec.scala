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

import models.BusinessType
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.Json

import java.time.LocalDate

class SubmittedControllingBodySpec extends AnyFreeSpec with Matchers {

  "SubmittedControllingBody.format" - {

    "must write controlling body details using the backend field names" in {

      val details = SubmittedControllingBody(
        isRepMemSameAsCb      = Some(false),
        businessPartnerNumber = Some("0100053066"),
        typeOfControllingBody = Some(BusinessType.LimitedLiabilityPartnership),
        businessName          = Some("Example Business"),
        tradingName           = Some("Updated Trading Name"),
        utr                   = Some("7177003327"),
        crn                   = Some("AC123456"),
        dateOfIncorporation   = Some(LocalDate.of(1981, 11, 25))
      )

      Json.toJson(details) mustBe Json.obj(
        "isRepMemSameAsCb"      -> false,
        "businessPartnerNumber" -> "0100053066",
        "typeOfControllingBody" -> 5,
        "businessName"          -> "Example Business",
        "tradingName"           -> "Updated Trading Name",
        "utr"                   -> "7177003327",
        "crn"                   -> "AC123456",
        "dateOfIncorporation"   -> "1981-11-25"
      )
    }

    "must read controlling body details from JSON" in {

      val json = Json.obj(
        "isRepMemSameAsCb"      -> false,
        "typeOfControllingBody" -> 5,
        "businessName"          -> "Example Business"
      )

      json.as[SubmittedControllingBody] mustBe SubmittedControllingBody(
        isRepMemSameAsCb      = Some(false),
        typeOfControllingBody = Some(BusinessType.LimitedLiabilityPartnership),
        businessName          = Some("Example Business")
      )
    }

    "must write representative member as controlling body" in {

      Json.toJson(
        SubmittedControllingBody(isRepMemSameAsCb = Some(true))
      ) mustBe Json.obj(
        "isRepMemSameAsCb" -> true
      )
    }

    "must omit optional fields when they are not provided" in {

      Json.toJson(SubmittedControllingBody()) mustBe Json.obj()
    }
  }
}
