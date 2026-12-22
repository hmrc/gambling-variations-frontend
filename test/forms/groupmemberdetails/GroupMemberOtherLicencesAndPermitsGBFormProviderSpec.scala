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

package forms.groupmemberdetails

import forms.behaviours.CheckboxFieldBehaviours
import models.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGB
import models.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGBWithIndex.*

class GroupMemberOtherLicencesAndPermitsGBFormProviderSpec extends CheckboxFieldBehaviours {

  val form = new GroupMemberOtherLicencesAndPermitsGBFormProvider()()

  ".permitsGB" - {

    val fieldName = "permitsGB"
    val requiredKey = "groupMemberOtherLicencesAndPermitsGB.error.required"


    "must bind multiple valid licence selections" in {
      val result = form.bind(
        Map(
          s"$fieldName[0]" -> clubGaming.toString,
          s"$fieldName[1]" -> familyEntertainment.toString,
          s"$fieldName[2]" -> onPremises.toString
        )
      )

      result.hasErrors mustBe false
      result.value mustBe Some(Set[GroupMemberOtherLicencesAndPermitsGB](clubGaming, familyEntertainment, onPremises))
    }

    behave like mandatoryCheckboxField(
      form,
      fieldName,
      requiredKey
    )
  }
}
