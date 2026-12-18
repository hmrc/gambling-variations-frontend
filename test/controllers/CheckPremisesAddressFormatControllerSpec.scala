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

import base.{LoadedSectionDetails, SpecBase}
import models.licencespremises.Premises
import models.{Address, UserAnswers}
import models.addresslookup.ConfirmedAddressFromLookup
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.licencespremises.*
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.AddressLookupService
import uk.gov.hmrc.http.HeaderCarrier
import views.html.CheckAddressFormatView

import scala.concurrent.Future

class CheckPremisesAddressFormatControllerSpec extends SpecBase with MockitoSugar {

  private val userAnswers =
    LoadedSectionDetails(userAnswersId, Json.obj(), LicencesPremisesSection)

  private val mockAddressLookupService = mock[AddressLookupService]

  private def premisesAddressInitUrlWithIndex(i: Option[Int]) = controllers.licencespremises.routes.PremisesAddressLookupController.initialise(i).url

  "CheckPremisesAddressFormatController" - {

    "must redirect to CheckAddressFormatView when loaded with Index" in {
      val confirmedAddressFromLookup =
        ConfirmedAddressFromLookup(Some("org"), "18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), Some("GB"), Some("United Kingdom"))
      val address = Address("18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), Some("United Kingdom"))
      when(mockAddressLookupService.retrieveAddress(any[String])(any[HeaderCarrier]))
        .thenReturn(Future.successful(confirmedAddressFromLookup))

      val userAnswersWithIndex =
        userAnswers
          .set(PremisesAddressIndexPage, 0)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithIndex))
          .overrides(bind[AddressLookupService].toInstance(mockAddressLookupService))
          .build()

      val view = application.injector.instanceOf[CheckAddressFormatView]

      running(application) {
        val request = FakeRequest(GET, controllers.licencespremises.routes.CheckPremisesAddressFormatController.onPageLoad("id").url)
        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustBe view("id", address, premisesAddressInitUrlWithIndex(Some(0)))(request, messages(application)).toString
      }
    }

    "must save the address to the correct index" in {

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
        val request = FakeRequest(GET, controllers.licencespremises.routes.CheckPremisesAddressFormatController.callback("journey-id").url)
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

    "must not return error when index is None" in {
      val confirmedAddressFromLookup =
        ConfirmedAddressFromLookup(Some("org"), "18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), Some("GB"), Some("United Kingdom"))
      val address = Address("18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), Some("United Kingdom"))
      when(mockAddressLookupService.retrieveAddress(any[String])(any[HeaderCarrier]))
        .thenReturn(Future.successful(confirmedAddressFromLookup))

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(bind[AddressLookupService].toInstance(mockAddressLookupService))
          .build()

      val view = application.injector.instanceOf[CheckAddressFormatView]

      running(application) {
        val request = FakeRequest(GET, controllers.licencespremises.routes.CheckPremisesAddressFormatController.onPageLoad("id").url)
        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustBe view("id", address, premisesAddressInitUrlWithIndex(None))(request, messages(application)).toString
      }
    }
  }
}
