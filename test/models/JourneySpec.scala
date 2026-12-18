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

import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers

class JourneySpec extends AnyFreeSpec with Matchers {

  "messageKey" - {

    "must prefix the key with the prefix of the journey" in {
      LicensePremisesJourney.messageKey("LandlordLicenceYesNo.title") mustBe "licenceDetailsLandlordLicenceYesNo.title"
      GroupMembersJourney.messageKey("LandlordLicenceYesNo.title") mustBe "groupMemberDetailsLandlordLicenceYesNo.title"
      CorrespondenceJourney.messageKey("FaxNumber.title") mustBe "correspondenceFaxNumber.title"
    }

    "must leave the prefix out for a Licences and Premises screen whose keys have none" in {
      LicensePremisesJourney.messageKey("PremisesNotCoveredYesNo.error.required") mustBe "premisesNotCoveredYesNo.error.required"
      LicensePremisesJourney.messageKey("LicencesPremises.error.required") mustBe "licencesPremises.error.required"
      LicensePremisesJourney.messageKey("RemovePremisesDetailsYesNo.error.required") mustBe "removePremisesDetailsYesNo.error.required"
    }

    "must prefix the key of such a screen in the group member journey" in {
      GroupMembersJourney.messageKey("PremisesNotCoveredYesNo.error.required") mustBe "groupMemberDetailsPremisesNotCoveredYesNo.error.required"
      GroupMembersJourney.messageKey("LicencesPremises.error.required") mustBe "groupMemberDetailsLicencesPremises.error.required"
      GroupMembersJourney.messageKey("RemovePremisesDetailsYesNo.error.required") mustBe "groupMemberDetailsRemovePremisesDetailsYesNo.error.required"
    }

    "must use the existing keys of the Correspondence fax number screener" in {
      CorrespondenceJourney.messageKey("FaxNumberYesNo.error.required") mustBe "faxNumberForCorrespondenceYesNo.error.required"
    }

    "must prefix the key of the fax number screener in the group member journey" in {
      GroupMembersJourney.messageKey("FaxNumberYesNo.error.required") mustBe "groupMemberDetailsFaxNumberYesNo.error.required"
    }
  }
}
