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

package controllers.licencespremises

import base.{LoadedSectionDetails, SpecBase}
import models.addresslookup.{ConfirmedAddressFromLookup, SectionConfig}
import models.licencespremises.Premises
import models.{Address, ConfirmedAddressFromLookup, UserAnswers}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.licencespremises.*
import play.api.i18n.Messages
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.AddressLookupService
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.Future

class PremisesAddressLookupControllerSpec extends SpecBase with MockitoSugar {

  private val addressLookupUrl = "/change-registration-details/licences-premises/address-lookup/on-ramp"

  private val userAnswers =
    LoadedSectionDetails(userAnswersId, Json.obj(), LicencesPremisesSection)

  private val mockAddressLookupService = mock[AddressLookupService]

  private val application =
    applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(bind[AddressLookupService].toInstance(mockAddressLookupService))
      .build()

  "AddressLookup Controller" - {

    "must redirect to the Address Lookup on-ramp URL when initialising a journey without index (add flow)" in {

      when(mockAddressLookupService.initJourney(any[SectionConfig])(any[HeaderCarrier], any[Messages]))
        .thenReturn(Future.successful(addressLookupUrl))

      running(application) {
        val request = FakeRequest(GET, controllers.licencespremises.routes.PremisesAddressLookupController.initialise(None).url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual addressLookupUrl
      }
    }

    "must save the index when initialising (change flow)" in {
      val mockSessionRepository = mock[SessionRepository]
      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[AddressLookupService].toInstance(mockAddressLookupService),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      when(mockAddressLookupService.initJourney(any[SectionConfig])(any[HeaderCarrier], any[Messages]))
        .thenReturn(Future.successful(addressLookupUrl))
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      running(application) {
        val request = FakeRequest(GET, controllers.licencespremises.routes.PremisesAddressLookupController.initialise(Some(0)).url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual addressLookupUrl
        verify(mockSessionRepository).set(savedAnswersCaptor.capture())

        savedAnswersCaptor.getValue.get(PremisesAddressIndexPage).value mustEqual 0

      }
    }

    "must retrieve and save the confirmed address when Address Lookup returns" in {

      val mockAddressLookupService = mock[AddressLookupService]
      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])
      val address =
        ConfirmedAddressFromLookup(None, "1 Test Street", Some("Testtown"), None, None, Some("JE1 1AA"), Some("GB"), Some("United Kingdom"))

      when(mockAddressLookupService.retrieveAddress(any())(any()))
        .thenReturn(Future.successful(address))
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[AddressLookupService].toInstance(mockAddressLookupService),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, controllers.licencespremises.routes.PremisesAddressLookupController.callback("journey-id").url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.licencespremises.routes.PremisesAddressListController.onPageLoad().url

        verify(mockSessionRepository).set(savedAnswersCaptor.capture())
        savedAnswersCaptor.getValue.get(PremisesPage).get.premises.head mustBe address.mapToUkAddress
        savedAnswersCaptor.getValue.get(PremisesAddressIsleMOrChannelFlagPage).value mustBe true
        savedAnswersCaptor.getValue.get(LicencesPremisesDetailsChangesPage).value mustBe true
        savedAnswersCaptor.getValue.get(LicencesPremisesDetailsSubmittedPage).value mustBe true
        savedAnswersCaptor.getValue.get(PremisesAddressIndexPage) mustBe None

      }
    }

    "must reroute to CheckPremisesAddressFormatController when organisation is present" in {

      val mockAddressLookupService = mock[AddressLookupService]
      val mockSessionRepository = mock[SessionRepository]
      val address =
        ConfirmedAddressFromLookup(Some("ORGANISATION"),
                                   "1 Test Street",
                                   Some("Testtown"),
                                   None,
                                   None,
                                   Some("JE1 1AA"),
                                   Some("GB"),
                                   Some("United Kingdom")
                                  )

      when(mockAddressLookupService.retrieveAddress(any())(any()))
        .thenReturn(Future.successful(address))
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[AddressLookupService].toInstance(mockAddressLookupService),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, controllers.licencespremises.routes.PremisesAddressLookupController.callback("journey-id").url)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.licencespremises.routes.CheckPremisesAddressFormatController
          .onPageLoad("journey-id")
          .url

      }
    }

  }
}
