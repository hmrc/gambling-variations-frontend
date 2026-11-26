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

package models.groupmemberdetails

import models.BusinessTradeClass
import models.licencespremises.PremisesDetails
import play.api.libs.functional.syntax.*
import play.api.libs.json.*

import java.time.LocalDate

// The details of one member of the group as the backend returns them (I1.37), grouped as the sections of the member are.
// The registration number, the business partner number and the system date are not read: the first two are the id of
// the answers and the key of the member, and the system date is not an answer.
final case class MemberDetails(
  entity: MemberEntity,
  contact: MemberContact,
  trading: MemberTrading,
  licences: MemberLicences,
  premises: Seq[PremisesDetails]
)

final case class MemberEntity(
  businessName: Option[String],
  tradingName: Option[String],
  crn: Option[String],
  dateOfIncorporation: Option[LocalDate],
  countryOfIncorporation: Option[String],
  foreignCorporateRef: Option[String],
  utr: Option[String],
  vrn: Option[String],
  isUkIncorporated: Option[String],
  isRepMemSameAsCb: Option[String],
  dateOfJoining: Option[LocalDate],
  dateOfLeaving: Option[LocalDate],
  isRepMemberOfGroup: Option[String]
)

final case class MemberContact(
  address1: Option[String],
  address2: Option[String],
  address3: Option[String],
  address4: Option[String],
  postcode: Option[String],
  additionalInformation: Option[String],
  iomOrCiFlag: Option[Boolean],
  phoneNumber: Option[String],
  mobilePhoneNumber: Option[String],
  faxNumber: Option[String],
  emailAddr: Option[String]
)

final case class MemberTrading(
  tradeClass: Option[BusinessTradeClass],
  businessActivityDesc: Option[String],
  previousRegistrationNumbers: Seq[String],
  associatedRegistrationNumbers: Seq[String]
)

final case class MemberLicences(
  haveGamblingLicenceNo: Option[String],
  gamblingLicenceNo: Option[String],
  heldByLandlord: Option[String],
  localAuthority: Option[String],
  familyEntertainment: Option[String],
  clubGaming: Option[String],
  clubLicence: Option[String],
  prizeGaming: Option[String],
  onPremises: Option[String],
  clubPremises: Option[String],
  regCert: Option[String],
  bookmaking: Option[String],
  bingo: Option[String],
  amusement: Option[String],
  serveAlcohol: Option[String],
  premisesNotCovered: Option[String]
)

object MemberDetails {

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

  // The UTR and the VRN are numbers in the payload but texts in the answers, as for the controlling body
  private def number(key: String): Reads[Option[String]] =
    Reads { json =>
      (__ \ key).asSingleJson(json).toOption match {
        case None | Some(JsNull)   => JsSuccess(None)
        case Some(JsNumber(value)) => JsSuccess(Some(value.bigDecimal.toPlainString))
        case Some(JsString(value)) => JsSuccess(Some(value.trim).filter(_.nonEmpty))
        case Some(_)               => JsError(__ \ key, "error.expected.jsnumber")
      }
    }

  // A flag outside 0 and 1 fails the load rather than being dropped, as a dropped value would look like a removal
  private def flag(key: String): Reads[Option[Boolean]] =
    Reads { json =>
      text(key).reads(json).flatMap {
        case Some("1") => JsSuccess(Some(true))
        case Some("0") => JsSuccess(Some(false))
        case Some(_)   => JsError(__ \ key, "error.invalid")
        case None      => JsSuccess(None)
      }
    }

  private def tradeClass(key: String): Reads[Option[BusinessTradeClass]] =
    Reads { json =>
      number(key).reads(json).flatMap {
        case Some(value) =>
          value.toIntOption.flatMap(BusinessTradeClass.fromCode) match {
            case Some(tradeClass) => JsSuccess(Some(tradeClass))
            case None             => JsError(__ \ key, "error.invalid")
          }
        case None => JsSuccess(None)
      }
    }

  // The registration numbers come as three numbered fields each, and are held as a list as for the registration
  private def registrationNumbers(prefix: String): Reads[Seq[String]] =
    (text(s"${prefix}1") and text(s"${prefix}2") and text(s"${prefix}3"))((first, second, third) => Seq(first, second, third).flatten)

  private val entityReads: Reads[MemberEntity] = (
    text("businessName") and
      text("tradingName") and
      text("crn") and
      date("dateOfIncorporation") and
      text("countryOfIncorporation") and
      text("foreignCorporateRef") and
      number("utr") and
      number("vrn") and
      text("isUkIncorporated") and
      text("isRepMemSameAsCb") and
      date("dateOfJoining") and
      date("dateOfLeaving") and
      text("isRepMemberOfGroup")
  )(MemberEntity.apply)

  private val contactReads: Reads[MemberContact] = (
    text("address1") and
      text("address2") and
      text("address3") and
      text("address4") and
      text("postcode") and
      text("adi") and
      flag("isIomOrCiFlag") and
      text("phoneNumber") and
      text("mobilePhoneNumber") and
      text("faxNumber") and
      text("emailAddr")
  )(MemberContact.apply)

  private val tradingReads: Reads[MemberTrading] = (
    tradeClass("tradeClass") and
      text("businessActivityDesc") and
      registrationNumbers("previousMgdrn") and
      registrationNumbers("associatedMgdrn")
  )(MemberTrading.apply)

  private val licencesReads: Reads[MemberLicences] = (
    text("haveGamblingLicenceNo") and
      text("gamblingLicenceNo") and
      text("heldByLandlord") and
      text("localAuthority") and
      text("familyEntertainment") and
      text("clubGaming") and
      text("clubLicence") and
      text("prizeGaming") and
      text("onPremises") and
      text("clubPremises") and
      text("regCert") and
      text("bookmaking") and
      text("bingo") and
      text("amusement") and
      text("serveAlcohol") and
      text("premisesNotCovered")
  )(MemberLicences.apply)

  // The system date of a premises is not read, as it is not an answer (and the specification shows an invalid one)
  private val premisesReads: Reads[PremisesDetails] = (
    (__ \ "mgdRegNumber").readWithDefault[String]("").map(_.trim) and
      text("address1") and
      text("address2") and
      text("address3") and
      text("address4") and
      text("postcode")
  )((mgdRegNumber, address1, address2, address3, address4, postcode) =>
    PremisesDetails(mgdRegNumber, address1, address2, address3, address4, postcode, systemDate = None)
  )

  // A member without premises may come without the premises list, which is then read as empty
  implicit val reads: Reads[MemberDetails] = (
    entityReads and
      contactReads and
      tradingReads and
      licencesReads and
      (__ \ "premises").readWithDefault[Seq[PremisesDetails]](Nil)(Reads.seq(premisesReads))
  )(MemberDetails.apply)
}
