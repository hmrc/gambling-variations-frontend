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

import models.addresslookup.{ConfirmPageLabels, EditPageLabels, LookupPageLabels, SelectPageLabels}
import play.api.i18n.Messages

object PremisesAddressMessages {

  def selectPageLabels(implicit messages: Messages): SelectPageLabels = SelectPageLabels(
    title               = Some("premisesAddressSelectAddress.title"),
    heading             = Some("premisesAddressSelectAddress.heading"),
    headingWithPostcode = Some("premisesAddressSelectAddress.headingWithPostcode"),
    proposalListLabel   = Some("premisesAddressSelectAddress.proposalListLabel"),
    submitLabel         = Some("site.continue"),
    searchAgainLinkText = Some("premisesAddressSelectAddress.searchAgain"),
    editAddressLinkText = None
  ).messages

  def lookupPageLabels(implicit messages: Messages): LookupPageLabels = LookupPageLabels(
    title                      = Some("premisesAddressLookupAddress.title"),
    heading                    = Some("premisesAddressLookupAddress.heading"),
    filterLabel                = None,
    postcodeLabel              = Some("premisesAddressLookupAddress.postcode"),
    submitLabel                = Some("site.continue"),
    noResultsFoundMessage      = Some("premisesAddressLookupAddress.noResults"),
    resultLimitExceededMessage = Some("premisesAddressLookupAddress.tooManyResults"),
    manualAddressLinkText      = Some("premisesAddressLookupAddress.manualAddress")
  ).messages

  def confirmPageLabels(implicit messages: Messages): ConfirmPageLabels = ConfirmPageLabels(
    title               = Some("premisesAddressConfirmPage.title"),
    heading             = Some("premisesAddressConfirmPage.heading"),
    submitLabel         = Some("premisesAddressConfirmPage.submit"),
    searchAgainLinkText = None,
    changeLinkText      = Some("premisesAddressConfirmPage.changeLinkText")
  ).messages

  def editPageLabels(implicit messages: Messages): EditPageLabels = EditPageLabels(
    title         = Some("premisesAddressEditAddress.title"),
    heading       = Some("premisesAddressEditAddress.heading"),
    line1Label    = Some("premisesAddressEditAddress.addressLine1"),
    line2Label    = Some("premisesAddressEditAddress.addressLine2"),
    line3Label    = Some("premisesAddressEditAddress.county"),
    townLabel     = Some("premisesAddressEditAddress.townOrCity"),
    postcodeLabel = Some("premisesAddressEditAddress.postcode"),
    countryLabel  = None,
    submitLabel   = Some("site.continue")
  ).messages
}
