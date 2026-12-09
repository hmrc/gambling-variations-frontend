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

package forms.partnerdetails

import forms.mappings.Mappings
import forms.partnerdetails.PartnerDetailsCompanyRegistrationNumberFormProvider.*
import play.api.data.Form
import utils.CompanyRegistrationNumber.{charactersRegex, formatRegex}

import javax.inject.Inject

class PartnerDetailsCompanyRegistrationNumberFormProvider @Inject() extends Mappings {

  def apply(): Form[String] =
    Form(
      "value" ->
        text(requiredKey)
          .transform[String](
            _.replaceAll("\\s+", ""),
            identity
          )
          .verifying(
            regexp(charactersRegex, invalidCharactersKey)
          )
          .verifying(regexp(formatRegex, invalidFormatKey))
    )
}

object PartnerDetailsCompanyRegistrationNumberFormProvider {

  private[forms] val requiredKey = "partnerDetailsCompanyRegistrationNumber.error.required"
  private[forms] val invalidCharactersKey = "partnerDetailsCompanyRegistrationNumber.error.invalid.characters"
  private[forms] val invalidFormatKey = "partnerDetailsCompanyRegistrationNumber.error.invalid.format"
}
