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

import models.BackendFlag.optionalFlag
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.*

class BackendFlagSpec extends AnyFreeSpec with Matchers {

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

  "flagFormat must" - {

    "read 1 as true and 0 as false, also when padded with spaces" in {
      JsString("1").validate[Boolean](BackendFlag.flagFormat).get mustBe true
      JsString("0").validate[Boolean](BackendFlag.flagFormat).get mustBe false
      JsString(" 1 ").validate[Boolean](BackendFlag.flagFormat).get mustBe true
    }

    "fail on any other value, also when empty or blank" in {
      Seq(JsString(""), JsString("  "), JsString("Y"), JsString("2"), JsNumber(1), JsBoolean(true), JsNull).foreach { json =>
        withClue(json) {
          json.validate[Boolean](BackendFlag.flagFormat).isError mustBe true
        }
      }
    }

    "write true as 1 and false as 0" in {
      Json.toJson(true)(BackendFlag.flagFormat) mustBe JsString("1")
      Json.toJson(false)(BackendFlag.flagFormat) mustBe JsString("0")
    }

    "read a missing or null flag in an optional field as a missing value, and write None as a missing flag" in {
      // Imported here only, as it also changes how this spec builds JSON from Booleans
      import BackendFlag.flagFormat
      case class Model(flag: Option[Boolean])
      val format = Json.format[Model]
      Json.obj().validate(format).get mustBe Model(None)
      Json.obj("flag" -> JsNull).validate(format).get mustBe Model(None)
      Json.obj("flag" -> "1").validate(format).get mustBe Model(Some(true))
      Json.toJson(Model(Some(false)))(format) mustBe Json.obj("flag" -> "0")
      Json.toJson(Model(None))(format) mustBe Json.obj()
    }
  }
}
