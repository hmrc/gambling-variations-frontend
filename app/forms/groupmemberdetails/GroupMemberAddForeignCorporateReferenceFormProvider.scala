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

import forms.mappings.Mappings
import forms.groupmemberdetails.GroupMembersAddForeignCorporateReferenceFormProvider.*
import play.api.data.Form

import javax.inject.Inject

class GroupMemberAddForeignCorporateReferenceFormProvider @Inject() extends Mappings {
  def apply(): Form[String] =
    Form(
      "foreignCorporateRef" -> text("groupMemberAddForeignCorporateReference.error.required")
        .transform[String](
          _.trim.replaceAll("\\s+", " "),
          identity
        )
        .verifying(
          regexp(Regex, "groupMemberAddForeignCorporateReference.error.invalid"),
          maxLength(maxStringLength, "groupMemberAddForeignCorporateReference.error.length")
        )
    )
}

object GroupMembersAddForeignCorporateReferenceFormProvider {
  private[forms] val Regex: String = """^[A-Za-z 0-9-\']+$"""
  private[forms] val maxStringLength = 100
}
