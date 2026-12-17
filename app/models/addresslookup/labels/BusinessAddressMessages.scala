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

object BusinessAddressMessages {

  def selectPageLabels(implicit messages: Messages): SelectPageLabels = SelectPageLabels(
    title               = Some("businessAddressSelectAddress.title"),
    heading             = Some("businessAddressSelectAddress.heading"),
    headingWithPostcode = None,
    proposalListLabel   = Some("businessAddressSelectAddress.proposalListLabel"),
    submitLabel         = Some("site.continue"),
    searchAgainLinkText = Some("businessAddressSelectAddress.searchAgain"),
    editAddressLinkText = None
  ).messages

  def lookupPageLabels(implicit messages: Messages): LookupPageLabels = LookupPageLabels(
    title                      = Some("businessAddressLookupAddress.title"),
    heading                    = Some("businessAddressLookupAddress.heading"),
    filterLabel                = None,
    postcodeLabel              = Some("businessAddressLookupAddress.postcode"),
    submitLabel                = Some("site.continue"),
    noResultsFoundMessage      = Some("businessAddressLookupAddress.noResults"),
    resultLimitExceededMessage = Some("businessAddressLookupAddress.tooManyResults"),
    manualAddressLinkText      = Some("businessAddressLookupAddress.manualAddress")
  ).messages

  def confirmPageLabels(implicit messages: Messages): ConfirmPageLabels = ConfirmPageLabels(
    title               = Some("businessAddressConfirmAddress.title"),
    heading             = Some("businessAddressConfirmAddress.heading"),
    submitLabel         = Some("businessAddressConfirmAddress.submit"),
    searchAgainLinkText = None,
    changeLinkText      = Some("businessAddressConfirmAddress.changeLinkText")
  ).messages

  def editPageLabels(implicit messages: Messages): EditPageLabels = EditPageLabels(
    title         = Some("businessAddressEditUkAddress.title"),
    heading       = Some("businessAddressEditUkAddress.heading"),
    line1Label    = Some("businessAddressEditUkAddress.addressLine1"),
    line2Label    = Some("businessAddressEditUkAddress.addressLine2"),
    line3Label    = Some("businessAddressEditUkAddress.county"),
    townLabel     = Some("businessAddressEditUkAddress.townOrCity"),
    postcodeLabel = Some("businessAddressEditUkAddress.postcode"),
    countryLabel  = Some("businessAddressEditUkAddress.country"),
    submitLabel   = Some("site.continue")
  ).messages

  def international(implicit messages: Messages) = International(
    EditPageLabels(
      title         = Some("businessNonUkAddressEditAddress.title"),
      heading       = Some("businessNonUkAddressEditAddress.heading"),
      line1Label    = Some("businessNonUkAddressEditAddress.addressLine1"),
      line2Label    = Some("businessNonUkAddressEditAddress.addressLine2"),
      line3Label    = Some("businessNonUkAddressEditAddress.Region"),
      townLabel     = Some("businessNonUkAddressEditAddress.townOrCity"),
      postcodeLabel = Some("businessNonUkAddressEditAddress.region"),
      countryLabel  = Some("businessNonUkAddressEditAddress.Country"),
      submitLabel   = Some("site.continue")
    ).messages
  )
}
