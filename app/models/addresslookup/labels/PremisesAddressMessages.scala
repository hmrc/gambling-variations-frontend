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

package models.addresslookup.labels

import models.addresslookup.LookupPageLabels
import play.api.i18n.Messages

object PremisesAddressMessages {
  def lookupPageLabels(implicit messages: Messages): LookupPageLabels = LookupPageLabels(
    title                      = Some("premisesAddressesLookupAddress.title"),
    heading                    = Some("premisesAddressesLookupAddress.heading"),
    filterLabel                = None,
    postcodeLabel              = Some("premisesAddressesLookupAddress.postcode"),
    submitLabel                = Some("premisesAddressesLookupAddress.submit"),
    noResultsFoundMessage      = Some("premisesAddressesLookupAddress.noResults"),
    resultLimitExceededMessage = Some("premisesAddressesLookupAddress.tooManyResults"),
    manualAddressLinkText      = Some("premisesAddressesLookupAddress.manualAddress")
  ).messages
}
