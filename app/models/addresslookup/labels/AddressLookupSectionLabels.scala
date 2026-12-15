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

import models.addresslookup.*
import play.api.i18n.Messages

object AddressLookupSectionLabels {
  def correspondenceAddress(implicit messages: Messages): AddressLookupLabels = {

    AddressLookupLabels(
      en = AddressLookupLabelContent(
        appLevelLabels = AppLevelLabels(
          navTitle = messages("service.name")
        ),
        selectPageLabels  = Some(CorrespondenceAddressMessages.selectPageLabels),
        lookupPageLabels  = Some(CorrespondenceAddressMessages.lookupPageLabels),
        confirmPageLabels = Some(CorrespondenceAddressMessages.confirmPageLabels),
        editPageLabels    = Some(CorrespondenceAddressMessages.editPageLabels),
        international     = Some(CorrespondenceAddressMessages.international)
      ),
      cy = AddressLookupLabelContent(
        appLevelLabels = AppLevelLabels(
          navTitle = messages("service.name")
        ),
        selectPageLabels  = Some(CorrespondenceAddressMessages.selectPageLabels),
        lookupPageLabels  = Some(CorrespondenceAddressMessages.lookupPageLabels),
        confirmPageLabels = Some(CorrespondenceAddressMessages.confirmPageLabels),
        editPageLabels    = Some(CorrespondenceAddressMessages.editPageLabels),
        international     = Some(CorrespondenceAddressMessages.international)
      )
    )
  }

  def premisesAddress(implicit messages: Messages): AddressLookupLabels = {
    AddressLookupLabels(
      en = AddressLookupLabelContent(
        appLevelLabels = AppLevelLabels(
          navTitle = messages("service.name")
        ),
        selectPageLabels  = Some(PremisesAddressMessages.selectPageLabels),
        lookupPageLabels  = Some(PremisesAddressMessages.lookupPageLabels),
        confirmPageLabels = Some(PremisesAddressMessages.confirmPageLabels),
        editPageLabels    = Some(PremisesAddressMessages.editPageLabels)
      ),
      cy = AddressLookupLabelContent(
        appLevelLabels = AppLevelLabels(
          navTitle = messages("service.name")
        ),
        lookupPageLabels = Some(PremisesAddressMessages.lookupPageLabels)
      )
    )

  }

  def partnerDetailsAddress(implicit messages: Messages): AddressLookupLabels = {
    AddressLookupLabels(
      en = AddressLookupLabelContent(
        appLevelLabels = AppLevelLabels(
          navTitle = messages("service.name")
        ),
        selectPageLabels  = Some(CorrespondenceAddressMessages.selectPageLabels),
        lookupPageLabels  = Some(CorrespondenceAddressMessages.lookupPageLabels),
        confirmPageLabels = Some(CorrespondenceAddressMessages.confirmPageLabels),
        editPageLabels    = Some(CorrespondenceAddressMessages.editPageLabels),
        international     = Some(CorrespondenceAddressMessages.international)
      ),
      cy = AddressLookupLabelContent(
        appLevelLabels = AppLevelLabels(
          navTitle = messages("service.name")
        ),
        selectPageLabels  = Some(CorrespondenceAddressMessages.selectPageLabels),
        lookupPageLabels  = Some(CorrespondenceAddressMessages.lookupPageLabels),
        confirmPageLabels = Some(CorrespondenceAddressMessages.confirmPageLabels),
        editPageLabels    = Some(CorrespondenceAddressMessages.editPageLabels),
        international     = Some(CorrespondenceAddressMessages.international)
      )
    )
  }

}
