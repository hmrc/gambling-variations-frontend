package controllers

import models.{Address, UserAnswers}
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

}
