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

package viewmodels.licencespremises

import models.Address
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.{ActionItem, SummaryList}
import viewmodels.govuk.all.{FluentKey, FluentValue, KeyViewModel, SummaryListRowViewModel, SummaryListViewModel, ValueViewModel}
import viewmodels.implicits.*

case object PremisesAddressListViewModel {

  // The Licences and Premises list, in the order the addresses are stored
  def from(premisesList: Seq[Address])(implicit messages: Messages): SummaryList =
    from(
      premisesList.zipWithIndex,
      changeUrl = index => controllers.licencespremises.routes.PremisesAddressLookupController.initialise(Some(index)).url,
      removeUrl = index => controllers.licencespremises.routes.RemovePremisesAddressController.onPageLoad(index).url
    )

  // Each address comes with its position in the stored list, and the links are made from that position. The list can then be shown
  // in another order than it is stored in.
  def from(premises: Seq[(Address, Int)], changeUrl: Int => String, removeUrl: Int => String)(implicit messages: Messages): SummaryList = {
    // we map each address line to a summary row, which is then fed into the summary list vm
    SummaryListViewModel(
      premises.map((addr, index) =>

        val address = Seq(Some(addr.address1), addr.address2, addr.address3, addr.address4, addr.postcode).flatten.mkString(", ")

        SummaryListRowViewModel(
          key   = KeyViewModel("").withCssClass("govuk-!-display-none"),
          value = ValueViewModel(address).withCssClass("govuk-!-width-one-half"),
          actions = Seq(
            ActionItem(
              href               = changeUrl(index),
              content            = "site.change",
              visuallyHiddenText = Some(Seq(Some(addr.address1), addr.postcode).flatten.mkString(", "))
            ),
            ActionItem(
              href               = removeUrl(index),
              content            = "site.remove",
              visuallyHiddenText = Some(Seq(Some(addr.address1), addr.postcode).flatten.mkString(", "))
            )
          )
        )
      )
    )
  }
}
