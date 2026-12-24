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

package controllers

import models.{Address, UserAnswers}
import pages.QuestionPage
import pages.licencespremises.PremisesAddressIndexPage

object AddressLookupHelper {

  /** If there's no index, it means that the address has been added in the add flow, and therefore can be appended rather than replace its predecessor
    */
  private[controllers] def appendNewAddress(ua: UserAnswers, addressList: Seq[Address], address: Address): Seq[Address] =
    ua.get(PremisesAddressIndexPage).fold(addressList :+ address)(index => addressList.updated(index, address))

  private[controllers] def isIomOrCiAddress(address: Address): Boolean =
    address.postcode.exists { postcode =>
      val normalised = postcode.trim.toUpperCase

      normalised.startsWith("IM") ||
      normalised.startsWith("JE") ||
      normalised.startsWith("GY")
    }

  object UkOrInternationalHelper {
    def getUkOrNonUkPage(
      isUk: Boolean,
      ukPage: QuestionPage[Address],
      nonUkPage: QuestionPage[Address]
    ): QuestionPage[Address] =
      if (isUk) ukPage else nonUkPage

    def getCountryPageToRemove(
      isUk: Boolean,
      ukPage: QuestionPage[Address],
      nonUkPage: QuestionPage[Address]
    ): QuestionPage[Address] =
      if (isUk) nonUkPage else ukPage
  }
}
