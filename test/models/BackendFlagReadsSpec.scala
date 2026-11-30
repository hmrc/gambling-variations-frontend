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

import models.BackendFlagReads.optionalFlag
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.*

class BackendFlagReadsSpec extends AnyFreeSpec with Matchers {

  private val reads = optionalFlag("flag")

  "optionalFlag must" - {

    "read 1 as yes and 0 as no, also when padded with spaces" in {
      Json.obj("flag" -> "1").validate(reads).get mustBe Some(true)
      Json.obj("flag" -> "0").validate(reads).get mustBe Some(false)
      Json.obj("flag" -> " 1 ").validate(reads).get mustBe Some(true)
    }

    "read a missing, null, empty or blank value as a missing value" in {
      Json.obj().validate(reads).get mustBe None
      Json.obj("flag" -> JsNull).validate(reads).get mustBe None
      Json.obj("flag" -> "").validate(reads).get mustBe None
      Json.obj("flag" -> "  ").validate(reads).get mustBe None
    }

    "fail on any other value, with the path of the flag" in {
      Seq(Json.obj("flag" -> "Y"), Json.obj("flag" -> "true"), Json.obj("flag" -> "2"), Json.obj("flag" -> 1), Json.obj("flag" -> true)).foreach {
        json =>
          withClue(json) {
            json.validate(reads) match {
              case JsError(errors) => errors.map(_._1) mustBe Seq(__ \ "flag")
              case success         => fail(s"Expected an error, got $success")
            }
          }
      }
    }
  }
}
