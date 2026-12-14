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

import play.api.libs.json.{Format, Json, OWrites, Reads}

case class Address(
  address1: String,
  address2: Option[String],
  address3: Option[String],
  address4: Option[String],
  postcode: Option[String],
  country: Option[String]
) {
  def fullAddress: String = Seq(
    Some(address1),
    address2,
    address3,
    address4,
    postcode,
    country
  ).flatten.mkString(" ")

  def isMandatoryEmpty: Boolean =
    address2.isEmpty

  def emptyFields: Seq[String] =
    Seq("address2" -> address2, "address3" -> address3, "address4" -> address4, "postcode" -> postcode).collect { case (name, None) =>
      name
    }
}

case class AddressWithOrganisation(
  organisation: String,
  address1: String,
  address2: Option[String],
  address3: Option[String],
  address4: Option[String],
  postcode: Option[String],
  country: Option[String]
) {
  def isMandatoryEmpty: Boolean =
    address2.isEmpty

  def mapOrganisationToSecondLineUk: Address = {
    Address(
      address1,
      Some(organisation),
      address3,
      address4,
      postcode,
      country
    )
  }

  def mapToUkAddress(addressWithOrganisation: AddressWithOrganisation): Address = {
    Address(address1, address2, address3, address4, postcode, country)
  }

}

object Address {
  val reads: Reads[Address] = Json.reads[Address]
  val writes: OWrites[Address] = Json.writes[Address]
  implicit val format: Format[Address] =
    Format(reads, writes)
}

object AddressWithOrganisation {
  val reads: Reads[AddressWithOrganisation] = Json.reads[AddressWithOrganisation]
  val writes: OWrites[AddressWithOrganisation] = Json.writes[AddressWithOrganisation]
  implicit val format: Format[AddressWithOrganisation] =
    Format(reads, writes)
}
