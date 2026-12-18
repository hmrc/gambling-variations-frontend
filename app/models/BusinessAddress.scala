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

import play.api.libs.functional.syntax.toFunctionalBuilderOps
import play.api.libs.json.*

case class BusinessAddress(
  mgdRegNumber: String,
  adi: Option[String],
  address: Option[Address],
  iomOrCiFlag: Option[Boolean]
)

object BusinessAddress {

  private val booleanYNFormat: Format[Boolean] = Format(
    Reads {
      case JsString(value) =>
        value.trim.toLowerCase match {
          case "true"  => JsSuccess(true)
          case "false" => JsSuccess(false)
          case _ =>
            JsError("Expected true/false")
        }

      case JsNull => JsError("Expected a boolean value, got null")
      case _      => JsError("Expected a string representing a boolean")
    },
    Writes {
      case true  => JsString("true")
      case false => JsString("false")
    }
  )

  implicit val writes: OWrites[BusinessAddress] = Json.writes[BusinessAddress]

  // Address.reads requires address1, so the entire address block would need to be omitted if no address exists
  private val optionalAddressReads: Reads[Option[Address]] =
    Address.format.map(Option(_)).orElse(Reads.pure(None))

  implicit val reads: Reads[BusinessAddress] = (
    (__ \ "mgdRegNumber").read[String] and
      (__ \ "adi").readNullable[String].map(_.filter(_.nonEmpty)) and
      optionalAddressReads and
      (__ \ "iomOrCiFlag").readNullable[Boolean](booleanYNFormat).orElse(Reads.pure(None))
  )(BusinessAddress.apply _)

}
