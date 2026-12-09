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

package utils

// The validation rules for a UK company registration number (CRN). A CRN has no check digit, so a value
// is valid when it passes both regexes.
object CompanyRegistrationNumber {

  val charactersRegex: String = "^[A-Za-z0-9]+$"

  // Up to 8 digits, or a two-letter Companies House prefix followed by up to 6 characters: only digits after some
  // prefixes, letters or digits after the others. The regex is the one given in the screen specifications.
  val formatRegex: String =
    "^(\\d{1,8}|([AaFfIiOoRrSsZz][Cc]|[Cc][Uu]|[Ss][AaEeFfIiRrZz]|[Ee][Ss])\\d{1,6}|([IiSs][Pp]|[Nn][AaFfIiOoPpRrVvZz]|[Rr][Oo])[\\da-zA-Z]{1,6})$"
}
