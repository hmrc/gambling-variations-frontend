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

package models.controllingbody

import models.BackendFlag.optionalFlag
import models.BusinessType.Soleproprietor
import models.{Address, BusinessType, ContactDetails, ContactNumber, SoleProprietorName}
import play.api.libs.functional.syntax.*
import play.api.libs.json.*

import java.time.LocalDate

// The controlling body of the group as the backend returns it (I1.36). When the representative member is also the
// controlling body, there are no details of a controlling body of its own to hold.
sealed trait ControllingBody

case object RepresentativeMemberIsControllingBody extends ControllingBody

// The details of a controlling body that is not the representative member. A sole proprietor and a business are asked
// for different details, so each has its own case.
sealed trait ControllingBodyDetails extends ControllingBody {
  def businessType: BusinessType
  def businessPartnerNumber: Option[String]
  def dateOfJoining: Option[LocalDate]
  def dateOfLeaving: Option[LocalDate]
  def businessName: Option[String]
  def tradingName: Option[String]
  def utr: Option[String]
  def vrn: Option[String]
  def contactDetails: ContactDetails
}

// A sole proprietor keeps its business name, as the backend may hold one for it
final case class SoleProprietorControllingBodyDetails(
  businessPartnerNumber: Option[String],
  dateOfJoining: Option[LocalDate],
  dateOfLeaving: Option[LocalDate],
  soleProprietorName: Option[SoleProprietorName],
  businessName: Option[String],
  tradingName: Option[String],
  dateOfBirth: Option[LocalDate],
  nino: Option[String],
  utr: Option[String],
  vrn: Option[String],
  contactDetails: ContactDetails
) extends ControllingBodyDetails {
  override val businessType: BusinessType = Soleproprietor
}

final case class BusinessControllingBodyDetails(
  businessType: BusinessType,
  businessPartnerNumber: Option[String],
  dateOfJoining: Option[LocalDate],
  dateOfLeaving: Option[LocalDate],
  businessName: Option[String],
  tradingName: Option[String],
  isUkIncorporated: Option[Boolean],
  dateOfIncorporation: Option[LocalDate],
  crn: Option[String],
  countryOfIncorporation: Option[String],
  foreignCorporateRef: Option[String],
  utr: Option[String],
  vrn: Option[String],
  contactDetails: ContactDetails
) extends ControllingBodyDetails

object ControllingBody {

  // The backend may send the details of a controlling body together with the flag that the representative member is the
  // controlling body. They are neither shown nor submitted, so they are not read. A response without the flag, or
  // without the type of a controlling body of its own, is neither case and fails the load.
  implicit val reads: Reads[ControllingBody] =
    optionalFlag("isRepMemSameAsCb").flatMap {
      case Some(true)  => Reads.pure(RepresentativeMemberIsControllingBody)
      case Some(false) => ControllingBodyDetails.reads.widen[ControllingBody]
      case None        => Reads(_ => JsError(__ \ "isRepMemSameAsCb", "error.path.missing"))
    }
}

object ControllingBodyDetails {

  // The backend pads some texts with spaces and returns an empty string for a text it does not hold, so a text is
  // trimmed, and an empty text is read as a missing value
  private def text(key: String): Reads[Option[String]] =
    (__ \ key).readNullable[String].map(_.map(_.trim).filter(_.nonEmpty))

  private def date(key: String): Reads[Option[LocalDate]] =
    Reads { json =>
      text(key).reads(json).flatMap {
        case Some(value) => JsString(value).validate[LocalDate].map(Some(_)).repath(__ \ key)
        case None        => JsSuccess(None)
      }
    }

  // The UTR and the VRN are numbers in the payload but texts in the answers
  private def number(key: String): Reads[Option[String]] =
    Reads { json =>
      (__ \ key).asSingleJson(json).toOption match {
        case None | Some(JsNull)   => JsSuccess(None)
        case Some(JsNumber(value)) => JsSuccess(Some(value.bigDecimal.toPlainString))
        case Some(JsString(value)) => JsSuccess(Some(value.trim).filter(_.nonEmpty))
        case Some(_)               => JsError(__ \ key, "error.expected.jsnumber")
      }
    }

  private val addressReads: Reads[Option[Address]] = (
    text("address1") and
      text("address2") and
      text("address3") and
      text("address4") and
      text("postcode") and
      text("country")
  )((address1, address2, address3, address4, postcode, country) => address1.map(Address(_, address2, address3, address4, postcode, country)))

  private val contactNumberReads: Reads[Option[ContactNumber]] =
    (text("phoneNumber") and text("mobilePhoneNumber"))((phoneNumber, mobilePhoneNumber) =>
      Option.when(phoneNumber.isDefined || mobilePhoneNumber.isDefined)(ContactNumber(phoneNumber, mobilePhoneNumber))
    )

  // A controlling body has no name lines of its own: its name is held in the details of the business
  private val contactDetailsReads: Reads[ContactDetails] = (
    (__ \ "mgdRegNumber").readWithDefault[String]("").map(_.trim) and
      addressReads and
      text("adi") and
      optionalFlag("isIomOrCiFlag") and
      contactNumberReads and
      text("faxNumber") and
      text("emailAddr")
  )((mgdRegNumber, address, additionalInformation, iomOrCiFlag, contactNumber, faxNumber, emailAddr) =>
    ContactDetails(mgdRegNumber, None, None, address, additionalInformation, iomOrCiFlag, contactNumber, faxNumber, emailAddr)
  )

  // The name of a sole proprietor is read when any part of it is there, with a missing part as an empty text
  private val soleProprietorNameReads: Reads[Option[SoleProprietorName]] = (
    text("solePropTitle") and
      text("solePropFirstName") and
      text("solePropMiddleName") and
      text("solePropLastName")
  )((title, firstName, middleName, lastName) =>
    Option.when(Seq(title, firstName, middleName, lastName).exists(_.isDefined))(
      SoleProprietorName(title.getOrElse(""), firstName.getOrElse(""), middleName, lastName.getOrElse(""))
    )
  )

  private val soleProprietorReads: Reads[SoleProprietorControllingBodyDetails] = (
    text("businessPartnerNumber") and
      date("dateOfJoining") and
      date("dateOfLeaving") and
      soleProprietorNameReads and
      text("businessName") and
      text("tradingName") and
      date("dateOfBirth") and
      text("nino") and
      number("utr") and
      number("vrn") and
      contactDetailsReads
  )(SoleProprietorControllingBodyDetails.apply)

  private def businessReads(businessType: BusinessType): Reads[BusinessControllingBodyDetails] = (
    text("businessPartnerNumber") and
      date("dateOfJoining") and
      date("dateOfLeaving") and
      text("businessName") and
      text("tradingName") and
      optionalFlag("isUkIncorporated") and
      date("dateOfIncorporation") and
      text("crn") and
      text("countryOfIncorporation") and
      text("foreignCorporateRef") and
      number("utr") and
      number("vrn") and
      contactDetailsReads
  )(BusinessControllingBodyDetails(businessType, _, _, _, _, _, _, _, _, _, _, _, _, _))

  implicit val reads: Reads[ControllingBodyDetails] =
    (__ \ "typeOfControllingBody").read[BusinessType].flatMap {
      case Soleproprietor => soleProprietorReads.widen[ControllingBodyDetails]
      case businessType   => businessReads(businessType).widen[ControllingBodyDetails]
    }
}
