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

// Reads and writes for the yes or no values the backend sends as "1" or "0"
object BackendFlag {

  // Reads and writes a flag as the "1" or "0" of the backend, so that a model can use Json.reads and Json.writes for its
  // Option[Boolean] fields. A missing or null flag is then read as None, but an empty or blank value fails, as only "1"
  // and "0" are accepted. Import it only where backend JSON is read or written: the session holds the flags as JSON
  // booleans.
  implicit val flagFormat: Format[Boolean] = Format(
    Reads {
      case JsString(value) =>
        value.trim match {
          case "1" => JsSuccess(true)
          case "0" => JsSuccess(false)
          case _   => JsError("error.invalid")
        }
      case _ => JsError("error.expected.jsstring")
    },
    Writes(value => JsString(if (value) "1" else "0"))
  )

  // An empty or blank value is read as a missing value. A flag outside 0 and 1 fails the load rather than being
  // dropped, as a dropped value would look like a removal
  def optionalFlag(key: String): Reads[Option[Boolean]] =
    (__ \ key).readNullable[String].flatMap {
      case Some(value) if value.trim.isEmpty => Reads.pure(None)
      case Some(_)                           => (__ \ key).read[Boolean](flagFormat).map(Some(_))
      case None                              => Reads.pure(None)
    }
}
