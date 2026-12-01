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

import play.api.libs.json.*

// Reads for the yes or no values the backend sends as "1" or "0"
object BackendFlagReads {

  // An empty or blank value is read as a missing value. A flag outside 0 and 1 fails the load rather than being
  // dropped, as a dropped value would look like a removal
  def optionalFlag(key: String): Reads[Option[Boolean]] =
    Reads { json =>
      (__ \ key).readNullable[String].reads(json).flatMap {
        case Some(value) =>
          value.trim match {
            case "1" => JsSuccess(Some(true))
            case "0" => JsSuccess(Some(false))
            case ""  => JsSuccess(None)
            case _   => JsError("error.invalid")
          }
        case None => JsSuccess(None)
      }
    }
}
