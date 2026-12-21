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

package controllers.controllingbody

import models.{BusinessType, OriginalAnswers, SoleProprietorName, UserAnswers}
import pages.ControllingBodyVATScreenerPage
import pages.controllingbody.*
import play.api.libs.json.{JsObject, Json}

import java.time.{Instant, LocalDate}

// Answers in which the controlling body has already been loaded from the backend, with the given original data
object LoadedControllingBody {

  def apply(id: String, data: JsObject = Json.obj()): UserAnswers =
    UserAnswers(id, OriginalAnswers(data, Map(ControllingBodySection.key -> Instant.EPOCH)))

  // An existing controlling body of the given type, for which the backend returned a value for every detail, also the
  // details that do not apply to the type
  def withEveryDetail(id: String, businessType: BusinessType): UserAnswers =
    (for {
      answers <- apply(id).setOriginal(ControllingBodyBusinessPartnerNumberPage, "0123456789")
      answers <- answers.setOriginal(ControllingBodyBusinessTypePage, businessType)
      answers <- answers.setOriginal(ControllingBodySoleProprietorPage, SoleProprietorName("Mr", "Sole", Some("M"), "Proprietor"))
      answers <- answers.setOriginal(ControllingBodyDateOfBirthPage, LocalDate.of(1980, 4, 1))
      answers <- answers.setOriginal(ControllingBodyNinoPage, "QQ123456C")
      answers <- answers.setOriginal(ControllingBodyBusinessNamePage, "Controlling Body Ltd")
      answers <- answers.setOriginal(ControllingBodyTradingNamePage, "Controlling Body Trading")
      answers <- answers.setOriginal(ControllingBodyUtrPage, "1234567890")
      answers <- answers.setOriginal(ControllingBodyVrnPage, "123456789")
      answers <- answers.setOriginal(ControllingBodyIsUkIncorporatedPage, true)
      answers <- answers.setOriginal(ControllingBodyDateOfIncorporationPage, LocalDate.of(2000, 1, 1))
      answers <- answers.setOriginal(ControllingBodyCrnPage, "CR345678")
      answers <- answers.setOriginal(ControllingBodyCountryOfIncorporationPage, "France")
      answers <- answers.setOriginal(ControllingBodyForeignCorpRefPage, "FR-123")
      answers <- answers.setOriginal(ControllingBodyFaxNumberPage, "0191 123 4567")
      answers <- answers.setOriginal(ControllingBodyEmailPage, "cb@example.com")
    } yield answers).get

  // The answers with a value for every flag of ControllingBodyJourneyPages, as left by the journey of a controlling
  // body whose details the user has changed. The screeners are answered Yes, so that they keep the details.
  def withEveryJourneyFlag(answers: UserAnswers): UserAnswers =
    (for {
      answers <- answers.set(ControllingBodyAddTradingNameYesNoPage, true)
      answers <- answers.set(ControllingBodyAddNINumberYesNoPage, true)
      answers <- answers.set(ControllingBodyVATScreenerPage, true)
      answers <- answers.set(ControllingBodyAdditionalAddressInformationYesNoPage, true)
      answers <- answers.set(ControllingBodyAddFaxNumberYesNoPage, true)
      answers <- answers.set(ControllingBodyAddEmailAddressYesNoPage, true)
      answers <- answers.set(RemoveControllingBodyTradeNamePage, false)
      answers <- answers.set(RemoveControllingBodyNINumberPage, false)
      answers <- answers.set(ControllingBodyRemoveVATRegistrationNumberPage, false)
      answers <- answers.set(RemoveControllingBodyFaxNumberPage, false)
      answers <- answers.set(RemoveControllingBodyEmailPage, false)
      answers <- answers.set(ControllingBodyPreviousBusinessTypePage, BusinessType.LimitedLiabilityPartnership)
      answers <- answers.set(ControllingBodyChangeFlowPage, true)
      answers <- answers.set(ControllingBodyCheckDetailsShownPage, true)
    } yield answers).get
}
