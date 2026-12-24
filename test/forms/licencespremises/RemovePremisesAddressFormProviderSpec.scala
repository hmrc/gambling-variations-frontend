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

package forms.licencespremises

import forms.behaviours.BooleanFieldBehaviours
import play.api.data.FormError
import models.{GroupMembersJourney, LicensePremisesJourney}

class RemovePremisesAddressFormProviderSpec extends BooleanFieldBehaviours {

  private val invalidKey = "error.boolean"
  private val fieldName = "value"

  private val licencePremisesJourney = LicensePremisesJourney
  private val groupMembersJourney = GroupMembersJourney

  private val licencePremisesForm =
    new RemovePremisesAddressFormProvider()(licencePremisesJourney)

  private val groupMembersForm =
    new RemovePremisesAddressFormProvider()(groupMembersJourney)

  ".value for the licence premises journey" - {

    behave like booleanField(
      licencePremisesForm,
      fieldName,
      invalidError = FormError(fieldName, invalidKey)
    )

    behave like mandatoryField(
      licencePremisesForm,
      fieldName,
      requiredError = FormError(
        fieldName,
        licencePremisesJourney.messageKey("RemovePremisesAddress.error.required")
      )
    )
  }

  ".value for the group members journey" - {

    behave like booleanField(
      groupMembersForm,
      fieldName,
      invalidError = FormError(fieldName, invalidKey)
    )

    behave like mandatoryField(
      groupMembersForm,
      fieldName,
      requiredError = FormError(
        fieldName,
        groupMembersJourney.messageKey("RemovePremisesAddress.error.required")
      )
    )
  }
}
