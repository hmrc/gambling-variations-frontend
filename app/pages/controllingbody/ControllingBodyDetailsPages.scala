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

package pages.controllingbody

import pages.QuestionPage

// The data pages that hold the details of a controlling body of its own. They are all removed when the representative
// member becomes the controlling body, so a new data page of the section belongs here.
object ControllingBodyDetailsPages {

  val all: Seq[QuestionPage[?]] = Seq(
    ControllingBodyBusinessTypePage,
    ControllingBodyBusinessPartnerNumberPage,
    ControllingBodyDateOfJoiningPage,
    ControllingBodyDateOfLeavingPage,
    ControllingBodySoleProprietorPage,
    ControllingBodyBusinessNamePage,
    ControllingBodyTradingNamePage,
    ControllingBodyDateOfBirthPage,
    ControllingBodyNinoPage,
    ControllingBodyIsUkIncorporatedPage,
    ControllingBodyDateOfIncorporationPage,
    ControllingBodyCrnPage,
    ControllingBodyCountryOfIncorporationPage,
    ControllingBodyForeignCorpRefPage,
    ControllingBodyUtrPage,
    ControllingBodyVrnPage,
    ControllingBodyAddressPage,
    ControllingBodyAdditionalInfoPage,
    ControllingBodyIomOrCiFlagPage,
    ControllingBodyContactDetailsPage,
    ControllingBodyFaxNumberPage,
    ControllingBodyEmailPage
  )
}
