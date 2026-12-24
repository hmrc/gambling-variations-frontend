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

import play.api.mvc.JavascriptLiteral

/** The journey that a shared screen is shown in.
  *
  * Some screens are shown in more than one journey with the same form and layout, and differ only in their copy. The view and the form provider of
  * such a screen take the journey and look up each message key through [[messageKey]], so that the choice of copy is made in one place.
  *
  * Each journey has a prefix of its own for the message keys, its [[messagePrefix]]. A shared screen gives the rest of the key, which is the same in
  * every journey, for example `LandlordLicenceYesNo.title` becomes `licenceDetailsLandlordLicenceYesNo.title` in the Licences and Premises journey
  * and `groupMemberDetailsLandlordLicenceYesNo.title` in the group member journey.
  */
enum Journey(private val messagePrefix: String):
  case LicensePremisesJourney extends Journey("licenceDetails")
  case GroupMembersJourney    extends Journey("groupMemberDetails")
  case CorrespondenceJourney  extends Journey("correspondence")

  // We provide a function here rather than performing a plain concatenation at each call site, so that we can add exceptions for keys that do not
  // follow the prefix scheme. Some Licences and Premises keys are named without the prefix, for example otherLicencesAndPermitsGB, licenceNumber
  // and premisesNotCoveredYesNo, and the Correspondence key faxNumberForCorrespondenceYesNo. A screen that shares one of them can be handled here
  // without renaming its keys.
  def messageKey(key: String): String = (this, key) match
    // TODO: Rename the premisesNotCoveredYesNo keys with the licenceDetails prefix and remove this case.
    case (LicensePremisesJourney, s"PremisesNotCoveredYesNo.$rest") => s"premisesNotCoveredYesNo.$rest"
    // TODO: Rename the licencesPremises keys with the licenceDetails prefix and remove this case.
    case (LicensePremisesJourney, s"LicencesPremises.$rest") => s"licencesPremises.$rest"
    // TODO: Rename the removePremisesDetailsYesNo keys with the licenceDetails prefix and remove this case.
    case (LicensePremisesJourney, s"RemovePremisesDetailsYesNo.$rest") => s"removePremisesDetailsYesNo.$rest"
    // TODO: Rename the premisesAddressList keys with the licenceDetails prefix and remove this case.
    case (LicensePremisesJourney, s"PremisesAddressList.$rest") => s"premisesAddressList.$rest"
    // TODO: Rename the faxNumberForCorrespondenceYesNo keys with the correspondence prefix and remove this case.
    case (CorrespondenceJourney, s"FaxNumberYesNo.$rest") => s"faxNumberForCorrespondenceYesNo.$rest"
    case _                                                => s"$messagePrefix$key"

object Journey:

  // Needed where a journey is a fixed parameter value in a routes file
  implicit val jsLiteral: JavascriptLiteral[Journey] = _.toString

// The cases are exported so that they can be named directly from models, for example models.LicensePremisesJourney
export Journey.{jsLiteral as _, *}
