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

package services

import base.SpecBase
import config.FrontendAppConfig
import connectors.AddressLookupConnector
import models.Address
import models.addresslookup.labels.AddressLookupSectionLabels
import models.addresslookup.{AddressLookupConfigSettings, ConfigBooleanValues, SectionConfig}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import play.api.Application
import play.api.i18n.{Messages, MessagesApi}
import play.api.test.FakeRequest
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class AddressLookupServiceSpec extends SpecBase with MockitoSugar {

  trait Setup {
    implicit val ec: ExecutionContext = ExecutionContext.global
    implicit val hc: HeaderCarrier = HeaderCarrier()
    val app: Application = applicationBuilder().build()

    val mockConnector = mock[AddressLookupConnector]
    val mockConfig: FrontendAppConfig = testFrontendAppConfig
    val service = new AddressLookupService(mockConnector, testFrontendAppConfig)

    val correspondenceAddressConfig = SectionConfig(
      callback =
        mockConfig.host + controllers.correspondencedetails.routes.CorrespondenceAddressLookupController.callback("").url.stripSuffix("?id="),
      labels   = AddressLookupSectionLabels.correspondenceAddress,
      booleans = ConfigBooleanValues(ukMode = true, showOrganisation = false, showSearchAgain = true)
    )

    val premisesAddressConfig = SectionConfig(
      callback = mockConfig.host + controllers.licencespremises.routes.PremisesAddressLookupController.callback("").url.stripSuffix("?id="),
      labels   = AddressLookupSectionLabels.premisesAddress,
      booleans = ConfigBooleanValues(ukMode = true, showOrganisation = false, showSearchAgain = true)
    )
    implicit lazy val messages: Messages = app.injector.instanceOf[MessagesApi].preferred(FakeRequest())

  }

  "Correspondence Address" - {
    ".initJourney" - {

      "must initialise an Address Lookup journey with a callback URL and return the on-ramp URL" in new Setup {

        val configCaptor = ArgumentCaptor.forClass(classOf[AddressLookupConfigSettings])
        val onRampUrl = "/change-registration-details/correspondence-details/address-lookup/on-ramp"

        when(mockConnector.initJourney(any[AddressLookupConfigSettings])(any[HeaderCarrier]))
          .thenReturn(Future.successful(onRampUrl))

        val result = service.initJourney(correspondenceAddressConfig).futureValue

        result mustBe onRampUrl

        verify(mockConnector).initJourney(configCaptor.capture())(any[HeaderCarrier])
        val config = configCaptor.getValue

        config.version mustBe 2
        config.options.continueUrl mustBe
          "http://localhost:9000/manage-gambling-tax/change-registration-details/correspondence-details/address-lookup/callback"
        config.options.homeNavHref mustBe "http://gambling-variations/home"
        config.options.serviceHref mustBe "http://gambling-variations/home"
        config.options.accessibilityFooterUrl mustBe
          "http://localhost:12346/accessibility-statement/gambling-variations-frontend"
        config.options.deskProServiceName mustBe "gambling-variations-frontend"
        config.options.ukMode mustBe true
        config.options.selectPageConfig.showSearchAgainLink mustBe true
        config.options.timeoutConfig mustBe models.addresslookup.TimeoutConfig(
          timeoutAmount       = 900,
          timeoutUrl          = "http://localhost:9000/gambling-variations/there-is-a-problem",
          timeoutKeepAliveUrl = "http://localhost:9000/gambling-variations/refresh-session"
        )

        config.labels.en.lookupPageLabels.value.title.get mustBe "Find the correspondence address"
        config.labels.en.lookupPageLabels.value.heading.get mustBe "Find the correspondence address"
        config.labels.en.lookupPageLabels.value.postcodeLabel.get mustBe "Postcode"
        config.labels.en.lookupPageLabels.value.filterLabel.get mustBe "Property name or number (optional)"
        config.labels.en.lookupPageLabels.value.submitLabel.get mustBe "Continue"
        config.labels.en.lookupPageLabels.value.manualAddressLinkText.get mustBe "Enter the address manually"
        config.labels.en.confirmPageLabels.value.heading.get mustBe "Review and confirm the correspondence address"
        config.labels.en.confirmPageLabels.value.changeLinkText.get mustBe "Edit address"
        config.labels.en.confirmPageLabels.value.submitLabel.get mustBe "Confirm address"
        config.labels.en.editPageLabels.value.townLabel.get mustBe "Town or city"
        config.options.manualAddressEntryConfig.maxLengthErrorMessages.en.addressLine1 mustBe
          "Address line 1 must be 35 characters or less"
        config.options.manualAddressEntryConfig.maxLengthErrorMessages.en.town mustBe
          "County must be 35 characters or less"

        config.options.manualAddressEntryConfig.mandatoryFields mustBe Map(
          "addressLine1" -> true,
          "addressLine2" -> true,
          "addressLine3" -> false,
          "town"         -> false,
          "postcode"     -> false
        )
      }
    }
  }

  ".retrieveAddress" - {

    "must return an address from the connector" in new Setup {

      val address = Address("1 Test Street", Some("Testtown"), None, None, Some("AA1 1AA"), Some("GB"))

      when(mockConnector.retrieveAddress(any[String])(any[HeaderCarrier], any[ExecutionContext]))
        .thenReturn(Future.successful(address))

      service.retrieveAddress("journey-id").futureValue mustBe address
    }
  }

  "Premises Address" - {
    ".initJourney" - {

      "must initialise an Address Lookup journey with a callback URL and return the on-ramp URL" in new Setup {

        val configCaptor = ArgumentCaptor.forClass(classOf[AddressLookupConfigSettings])
        val onRampUrl = "/change-registration-details/licences-and-premises/address-lookup/on-ramp"

        when(mockConnector.initJourney(any[AddressLookupConfigSettings])(any[HeaderCarrier]))
          .thenReturn(Future.successful(onRampUrl))

        val result = service.initJourney(premisesAddressConfig).futureValue

        result mustBe onRampUrl

        verify(mockConnector).initJourney(configCaptor.capture())(any[HeaderCarrier])
        val config = configCaptor.getValue

        config.version mustBe 2
        config.options.continueUrl mustBe
          "http://localhost:9000/manage-gambling-tax/change-registration-details/licences-and-premises/address-lookup/callback"
        config.options.homeNavHref mustBe "http://gambling-variations/home"
        config.options.serviceHref mustBe "http://gambling-variations/home"
        config.options.accessibilityFooterUrl mustBe
          "http://localhost:12346/accessibility-statement/gambling-variations-frontend"
        config.options.deskProServiceName mustBe "gambling-variations-frontend"
        config.options.ukMode mustBe true
        config.options.selectPageConfig.showSearchAgainLink mustBe true
        config.options.timeoutConfig mustBe models.addresslookup.TimeoutConfig(
          timeoutAmount       = 900,
          timeoutUrl          = "http://localhost:9000/gambling-variations/there-is-a-problem",
          timeoutKeepAliveUrl = "http://localhost:9000/gambling-variations/refresh-session"
        )
        config.version mustBe 2
        config.options.continueUrl mustBe
          "http://localhost:9000/manage-gambling-tax/change-registration-details/licences-and-premises/address-lookup/callback"
        config.options.homeNavHref mustBe "http://gambling-variations/home"
        config.options.serviceHref mustBe "http://gambling-variations/home"
        config.options.accessibilityFooterUrl mustBe
          "http://localhost:12346/accessibility-statement/gambling-variations-frontend"
        config.options.deskProServiceName mustBe "gambling-variations-frontend"
        config.options.ukMode mustBe true
        config.options.selectPageConfig.showSearchAgainLink mustBe true
        config.options.timeoutConfig mustBe models.addresslookup.TimeoutConfig(
          timeoutAmount       = 900,
          timeoutUrl          = "http://localhost:9000/gambling-variations/there-is-a-problem",
          timeoutKeepAliveUrl = "http://localhost:9000/gambling-variations/refresh-session"
        )

        config.labels.en.selectPageLabels.value.title.get mustBe "Select the premises address"
        config.labels.en.selectPageLabels.value.heading.get mustBe "Select the premises address"
        config.labels.en.selectPageLabels.value.proposalListLabel.get mustBe "Select an address"
        config.labels.en.selectPageLabels.value.submitLabel.get mustBe "Continue"
        config.labels.en.selectPageLabels.value.searchAgainLinkText.get mustBe "Search again"
        config.labels.en.lookupPageLabels.value.title.get mustBe "Find the premises address"
        config.labels.en.lookupPageLabels.value.heading.get mustBe "Find the premises address"
        config.labels.en.lookupPageLabels.value.postcodeLabel.get mustBe "Postcode"
        config.labels.en.lookupPageLabels.value.noResultsFoundMessage.get mustBe "We could not find any results to match that postcode"
        config.labels.en.lookupPageLabels.value.resultLimitExceededMessage.get mustBe
          "There were too many results, add additional details to limit the number of results"
        config.labels.en.lookupPageLabels.value.submitLabel.get mustBe "Continue"
        config.labels.en.lookupPageLabels.value.manualAddressLinkText.get mustBe "Enter the address manually"
        config.labels.en.confirmPageLabels.value.title.get mustBe "Review and confirm the premises address"
        config.labels.en.confirmPageLabels.value.heading.get mustBe "Review and confirm the premises address"
        config.labels.en.confirmPageLabels.value.changeLinkText.get mustBe "Edit address"
        config.labels.en.confirmPageLabels.value.submitLabel.get mustBe "Confirm"
        config.labels.en.editPageLabels.value.title.get mustBe "Enter the premises address"
        config.labels.en.editPageLabels.value.heading.get mustBe "Enter the premises address"
        config.labels.en.editPageLabels.value.line1Label.get mustBe "Address line 1"
        config.labels.en.editPageLabels.value.line2Label.get mustBe "Address line 2"
        config.labels.en.editPageLabels.value.line3Label.get mustBe "County"
        config.labels.en.editPageLabels.value.townLabel.get mustBe "Town or city"
        config.labels.en.editPageLabels.value.postcodeLabel.get mustBe "Postcode"
        config.options.manualAddressEntryConfig.maxLengthErrorMessages.en.addressLine1 mustBe
          "Address line 1 must be 35 characters or less"
        config.options.manualAddressEntryConfig.maxLengthErrorMessages.en.town mustBe
          "County must be 35 characters or less"

        config.options.manualAddressEntryConfig.mandatoryFields mustBe Map(
          "addressLine1" -> true,
          "addressLine2" -> true,
          "addressLine3" -> false,
          "town"         -> false,
          "postcode"     -> false
        )

      }
    }

    ".retrieveAddress" - {

      "must return an address from the connector" in new Setup {

        val address = Address("1 Test Street", Some("Testtown"), None, None, Some("AA1 1AA"), Some("GB"))

        when(mockConnector.retrieveAddress(any[String])(any[HeaderCarrier], any[ExecutionContext]))
          .thenReturn(Future.successful(address))

        service.retrieveAddress("journey-id").futureValue mustBe address
      }
    }
  }

}
