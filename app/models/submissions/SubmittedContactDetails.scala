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

package models.submissions

import play.api.libs.json.{Json, OFormat}

//The contact details as the backend reads them: field names are the backend's keys
final case class SubmittedContactDetails(
  businessContactNumber: Option[SubmittedContactNumber] = None,
  businessFaxNumber: Option[String] = None,
  businessEmailAddress: Option[String] = None
)

object SubmittedContactDetails {
  given format: OFormat[SubmittedContactDetails] = Json.format[SubmittedContactDetails]
}
