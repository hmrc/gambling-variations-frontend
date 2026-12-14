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

package base

import controllers.businesscontactdetails.LoadedPartnerDetails
import models.{ModifiedAnswers, OriginalAnswers, Section, UserAnswers}
import pages.partnerdetails.{ExistingPartnerDetailsSection, NewPartnerDetailsSection}
import pages.tradingdetails.TradingDetailsSection
import play.api.libs.json.{JsArray, JsObject, JsString, Json}

import java.time.Instant

object UserAnswersExtension {
  extension (userAnswers: UserAnswers) {

    def withLoaded(loaded: Map[String, Instant]): UserAnswers =
      userAnswers.copy(
        original = userAnswers.original.copy(userAnswers.original.data, loaded)
      )

    def withLoadedSection(section: Section): UserAnswers =
      userAnswers.copy(
        original = userAnswers.original.copy(userAnswers.original.data, userAnswers.original.loaded ++ Map(section.key -> Instant.EPOCH))
      )

    def withTradingDetailsSectionLoaded: UserAnswers =
      userAnswers.copy(
        original =
          userAnswers.original.copy(userAnswers.original.data, userAnswers.original.loaded ++ Map(TradingDetailsSection.key -> Instant.EPOCH))
      )

  }

  val partnerMgdRegNumber = "XGM00000001784"

  val contactJson: JsObject = Json.obj(
    "mgdRegNumber" -> partnerMgdRegNumber,
    "correspondenceAddress" -> Json.obj(
      "address1" -> "1 address",
      "address2" -> "2 address",
      "postcode" -> "AD34 4FD"
    ),
    "contactNumber" -> Json.obj(
      "phoneNumber"       -> "02071234567",
      "mobilePhoneNumber" -> "07700123456"
    ),
    "faxNumber"             -> "02071234568",
    "emailAddr"             -> "john.doe@example.com",
    "additionalInformation" -> "add",
    "iomOrCiFlag"           -> "N"
  )

  def partnerJson(bpn: Option[String], businessType: Int): JsObject = Json.obj(
    "partnerDetailsBusinessType"                 -> businessType,
    "partnerDetailsTradingName"                  -> "Corporate Trading Name",
    "partnerDetailsBusinessName"                 -> "Corporate Body Name",
    "partnerDetailsBusinessPartnerNumber"        -> bpn,
    "partnerDetailsDateOfJoining"                -> "2013-02-01",
    "partnerDetailsCorrespondenceDetailsSection" -> contactJson,
    "partnerDetailsDateOfIncorporation"          -> "2012-10-29",
    "partnerDetailsUtr"                          -> "4444444444",
    "partnerDetailsCrn"                          -> "01234556"
  )

  def existingPartnerJson(bpn: Option[String]): JsObject =
    partnerJson(bpn, businessType = 2) + ("partnerDetailsMgdRegNumber" -> JsString(partnerMgdRegNumber))

  val existing: JsObject = Json.obj(
    "partnersSection" -> JsObject(
      Seq("0100017841", "0100017842").map(bpn => bpn -> existingPartnerJson(Some(bpn)))
    )
  )

  val newPartners: JsObject = Json.obj(
    "newPartnersSection" -> JsArray(Seq.fill(2)(partnerJson(None, businessType = 4)))
  )

  def applyModified(id: String, originalData: JsObject, modifiedData: JsObject, sections: Section*): UserAnswers =
    UserAnswers(id, OriginalAnswers(originalData, sections.map(section => section.key -> Instant.EPOCH).toMap), ModifiedAnswers(modifiedData))

  def answers(newPartnersJson: JsObject = JsObject.empty): UserAnswers =
    applyModified(
      partnerMgdRegNumber,
      existing,
      newPartnersJson,
      ExistingPartnerDetailsSection,
      NewPartnerDetailsSection
    )

}
