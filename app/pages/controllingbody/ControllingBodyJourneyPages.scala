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

import pages.{ControllingBodyVATScreenerPage, QuestionPage}

// The flag pages that hold the journey state of the details of a controlling body of its own, such as the screeners,
// the remove confirmations and the type the body had before a change of type. They are removed together with the
// details when a new controlling body is to be added, so that its screens start empty and its journey is not taken
// for a change of type. A new flag page of the section belongs here, unless it records how the user entered the
// journey.
object ControllingBodyJourneyPages {

  val all: Seq[QuestionPage[?]] = Seq(
    ControllingBodyAddTradingNameYesNoPage,
    ControllingBodyAddNINumberYesNoPage,
    ControllingBodyVATScreenerPage,
    ControllingBodyAdditionalAddressInformationYesNoPage,
    ControllingBodyAddFaxNumberYesNoPage,
    ControllingBodyAddEmailAddressYesNoPage,
    RemoveControllingBodyTradeNamePage,
    RemoveControllingBodyNINumberPage,
    ControllingBodyRemoveVATRegistrationNumberPage,
    RemoveControllingBodyFaxNumberPage,
    RemoveControllingBodyEmailPage,
    ControllingBodyPreviousBusinessTypePage,
    ControllingBodyChangeFlowPage,
    ControllingBodyCheckDetailsShownPage
  )
}
