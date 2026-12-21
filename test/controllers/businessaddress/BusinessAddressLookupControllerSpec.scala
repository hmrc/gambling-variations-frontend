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

package controllers.businessaddress

import base.{LoadedSectionDetails, SpecBase}
import models.addresslookup.SectionConfig
import models.{Address, ConfirmedAddressFromLookup, UserAnswers}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.businessaddress.*
import play.api.i18n.Messages
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.AddressLookupService
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.Future

class BusinessAddressLookupControllerSpec extends SpecBase with MockitoSugar {

  private val addressLookupUrl = "/change-registration-details/business-address/address-lookup/on-ramp"

  private val userAnswers =
    LoadedSectionDetails(userAnswersId, Json.obj(), BusinessAddressSection)

  private val mockAddressLookupService = mock[AddressLookupService]

  private val application =
    applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(bind[AddressLookupService].toInstance(mockAddressLookupService))
      .build()

  "BusinessAddressLookupController" - {

    "must redirect to the Address Lookup on-ramp URL when initialising a journey" in {

      when(mockAddressLookupService.initJourney(any[SectionConfig])(any[HeaderCarrier], any[Messages]))
        .thenReturn(Future.successful(addressLookupUrl))

      running(application) {
        val request = FakeRequest(GET, controllers.businessaddress.routes.BusinessAddressLookupController.initialise(isUkMode = true).url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual addressLookupUrl
      }
    }

    "must retrieve and save the confirmed address when Address Lookup returns in Uk mode" in {

      val mockAddressLookupService = mock[AddressLookupService]
      val mockSessionRepository = savingSessionRepository
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])
      val address =
        ConfirmedAddressFromLookup(None, "1 Test Street", Some("Testtown"), None, None, Some("JE1 1AA"), Some("GB"), Some("United Kingdom"))
      val existingNonUkAddress = Address("1 Old Street", Some("Paris"), None, None, None, Some("FR"))
      val userAnswersWithNonUkAddress = userAnswers
        .set(BusinessAddressNonUkPage, existingNonUkAddress)
        .success
        .value
        .set(IsUkJourneyAddressLookupPage, true)
        .success
        .value

      when(mockAddressLookupService.retrieveAddress(any())(any()))
        .thenReturn(Future.successful(address))

      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithNonUkAddress))
          .overrides(
            bind[AddressLookupService].toInstance(mockAddressLookupService),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, controllers.businessaddress.routes.BusinessAddressLookupController.callback("journey-id").url)
        val result = route(application, request).value
        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.businessaddress.routes.CheckBusinessAddressController.onPageLoad().url

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(BusinessAddressUkPage).value mustBe address.mapToUkAddress
        savedAnswersCaptor.getValue.get(BusinessAddressNonUkPage) mustBe None
        savedAnswersCaptor.getValue.get(BusinessAddressIsleMOrChannelFlagPage).value mustBe true
        savedAnswersCaptor.getValue.get(BusinessAddressSubmittedPage).value mustBe true
        savedAnswersCaptor.getValue.get(BusinessAddressChangesPage).value mustBe true
      }
    }
  }

  "must retrieve and save the confirmed address when Address Lookup returns in NonUk mode" in {

    val mockAddressLookupService = mock[AddressLookupService]
    val mockSessionRepository = savingSessionRepository
    val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])
    val address =
      ConfirmedAddressFromLookup(None, "1 Test Street", Some("Testtown"), None, None, Some("FR 1"), Some("FR"), Some("France"))
    val existingUkAddress = Address("18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), None)

    val userAnswersWithNonUkAddress = userAnswers
      .set(BusinessAddressUkPage, existingUkAddress)
      .success
      .value
      .set(IsUkJourneyAddressLookupPage, false)
      .success
      .value

    when(mockAddressLookupService.retrieveAddress(any())(any()))
      .thenReturn(Future.successful(address))

    val application =
      applicationBuilder(userAnswers = Some(userAnswersWithNonUkAddress))
        .overrides(
          bind[AddressLookupService].toInstance(mockAddressLookupService),
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

    running(application) {
      val request = FakeRequest(GET, controllers.businessaddress.routes.BusinessAddressLookupController.callback("journey-id").url)
      val result = route(application, request).value
      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual controllers.businessaddress.routes.CheckBusinessAddressController.onPageLoad().url

      verify(mockSessionRepository).set(savedAnswersCaptor.capture())
      savedAnswersCaptor.getValue.get(BusinessAddressNonUkPage).value mustBe address.mapToNonUkAddress
      savedAnswersCaptor.getValue.get(BusinessAddressUkPage) mustBe None
      savedAnswersCaptor.getValue.get(BusinessAddressIsleMOrChannelFlagPage).value mustBe false
      savedAnswersCaptor.getValue.get(BusinessAddressSubmittedPage).value mustBe true
      savedAnswersCaptor.getValue.get(BusinessAddressChangesPage).value mustBe true
    }
  }

  "must fail if uk or non uk mode has not been flagged" in {

    val mockAddressLookupService = mock[AddressLookupService]
    val mockSessionRepository = savingSessionRepository
    val address =
      ConfirmedAddressFromLookup(None, "1 Test Street", Some("Testtown"), None, None, Some("FR 1"), Some("FR"), Some("France"))

    when(mockAddressLookupService.retrieveAddress(any())(any()))
      .thenReturn(Future.successful(address))

    val application =
      applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(
          bind[AddressLookupService].toInstance(mockAddressLookupService),
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

    running(application) {
      val request = FakeRequest(GET, controllers.businessaddress.routes.BusinessAddressLookupController.callback("journey-id").url)
      val result = route(application, request).value


      status(result) mustEqual SEE_OTHER

      redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
    }
  }

}
