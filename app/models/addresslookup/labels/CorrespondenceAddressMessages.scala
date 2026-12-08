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

import models.addresslookup.{ConfirmPageLabels, EditPageLabels, International, LookupPageLabels, SelectPageLabels}
import play.api.i18n.Messages

object CorrespondenceAddressMessages {
  def selectPageLabels(implicit messages: Messages): SelectPageLabels = SelectPageLabels(
    title               = Some("correspondenceAddressSelectAddress.title"),
    heading             = Some("correspondenceAddressSelectAddress.heading"),
    headingWithPostcode = Some("correspondenceAddressSelectAddress.headingWithPostcode"),
    proposalListLabel   = Some("correspondenceAddressSelectAddress.proposalListLabel"),
    submitLabel         = Some("correspondenceAddressSelectAddress.submit"),
    searchAgainLinkText = Some("correspondenceAddressSelectAddress.searchAgain"),
    editAddressLinkText = Some("correspondenceAddressSelectAddress.manualAddress")
  ).messages

  def lookupPageLabels(implicit messages: Messages): LookupPageLabels = LookupPageLabels(
    title                      = Some("correspondenceAddressLookupAddress.title"),
    heading                    = Some("correspondenceAddressLookupAddress.heading"),
    filterLabel                = Some("correspondenceAddressLookupAddress.filter"),
    postcodeLabel              = Some("correspondenceAddressLookupAddress.postcode"),
    submitLabel                = Some("correspondenceAddressLookupAddress.submit"),
    noResultsFoundMessage      = Some("correspondenceAddressLookupAddress.noResults"),
    resultLimitExceededMessage = Some("correspondenceAddressLookupAddress.tooManyResults"),
    manualAddressLinkText      = Some("correspondenceAddressLookupAddress.manualAddress")
  ).messages

  def confirmPageLabels(implicit messages: Messages): ConfirmPageLabels = ConfirmPageLabels(
    title               = Some("correspondenceAddressConfirmAddress.title"),
    heading             = Some("correspondenceAddressConfirmAddress.heading"),
    submitLabel         = Some("correspondenceAddressConfirmAddress.submit"),
    searchAgainLinkText = Some("correspondenceAddressConfirmAddress.searchAgain"),
    changeLinkText      = Some("correspondenceAddressConfirmAddress.change")
  ).messages

  def editPageLabels(implicit messages: Messages): EditPageLabels = EditPageLabels(
    title         = Some("correspondenceAddressManualAddressUk.title"),
    heading       = Some("correspondenceUKAddress.heading"),
    line1Label    = Some("correspondenceUKAddress.addressLine1"),
    line2Label    = Some("correspondenceUKAddress.addressLine2"),
    line3Label    = Some("correspondenceUKAddress.County"),
    townLabel     = Some("correspondenceUKAddress.townOrCity"),
    postcodeLabel = Some("correspondenceUKAddress.Postcode"),
    countryLabel  = None,
    submitLabel   = Some("site.continue")
  ).messages

  def international(implicit messages: Messages) = International(
    EditPageLabels(
      title         = Some("correspondenceNonUKAddress.title"),
      heading       = Some("correspondenceNonUKAddress.heading"),
      line1Label    = Some("correspondenceNonUKAddress.addressLine1"),
      line2Label    = Some("correspondenceNonUKAddress.addressLine2"),
      line3Label    = Some("correspondenceNonUKAddress.Region"),
      townLabel     = Some("correspondenceNonUKAddress.townOrCity"),
      postcodeLabel = None,
      countryLabel  = Some("correspondenceNonUKAddress.Country"),
      submitLabel   = Some("site.continue")
    ).messages
  )
}
