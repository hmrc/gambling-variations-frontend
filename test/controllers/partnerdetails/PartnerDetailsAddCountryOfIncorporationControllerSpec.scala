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

package controllers.partnerdetails

import base.SpecBase
import controllers.routes
import forms.partnerdetails.PartnerDetailsAddCountryOfIncorporationFormProvider
import models.BusinessType.{Corporatebody, Soleproprietor}
import models.{CheckMode, NormalMode, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.partnerdetails.{PartnerDetailsAddPartnerCompletedPage, PartnerDetailsBusinessTypePage, PartnerDetailsChangedPage, PartnerDetailsCountryOfIncorporationPage, PartnerDetailsIsBusinessIncorporatedUkPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.partnerdetails.PartnerDetailsAddCountryOfIncorporationView

import scala.concurrent.Future

class PartnerDetailsAddCountryOfIncorporationControllerSpec extends SpecBase with MockitoSugar with PartnerDetailsHelper {

  val formProvider = new PartnerDetailsAddCountryOfIncorporationFormProvider()
  val form: Form[String] = formProvider()

  val testCountry = "Spain"

  lazy val partnerDetailsAddCountryOfIncorporationRouteNewPartners: String =
    controllers.partnerdetails.routes.PartnerDetailsAddCountryOfIncorporationController
      .onPageLoad(newPartnersIndex1.toString, NormalMode)
      .url

  lazy val partnerDetailsAddCountryOfIncorporationRouteExistingPartners: String =
    controllers.partnerdetails.routes.PartnerDetailsAddCountryOfIncorporationController
      .onPageLoad(businessNumber1, CheckMode)
      .url

  "partners" - {
    "PartnerDetailsAddCountryOfIncorporation Controller" - {

      "must return OK and the correct view for a GET" in {
        val userAnswersForGet: UserAnswers =
          userAnswersPartnerDetailsExistingPartners
            .set(PartnerDetailsBusinessTypePage(businessNumber1), Corporatebody)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(businessNumber1), false)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteExistingPartners)

          val result = route(application, request).value

          val view = application.injector.instanceOf[PartnerDetailsAddCountryOfIncorporationView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, businessNumber1, CheckMode)(request, messages(application)).toString
        }
      }

      "must populate the view correctly when the question has previously been answered" in {

        val userAnswersWithCountry: UserAnswers =
          userAnswersPartnerDetailsExistingPartners
            .set(PartnerDetailsBusinessTypePage(businessNumber1), Corporatebody)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(businessNumber1), false)
            .success
            .value
            .set(PartnerDetailsCountryOfIncorporationPage(businessNumber1), testCountry)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersWithCountry)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteExistingPartners)

          val view = application.injector.instanceOf[PartnerDetailsAddCountryOfIncorporationView]

          val result = route(application, request).value

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form.fill(testCountry), businessNumber1, CheckMode)(request, messages(application)).toString
        }
      }

      "must redirect to SystemError when business type is not Corporatebody" in {

        val userAnswersForGet: UserAnswers =
          userAnswersPartnerDetailsExistingPartners
            .set(PartnerDetailsBusinessTypePage(businessNumber1), Soleproprietor)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(businessNumber1), false)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteExistingPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError when the business is incorporated in the UK" in {

        val userAnswersForGet: UserAnswers =
          userAnswersPartnerDetailsExistingPartners
            .set(PartnerDetailsBusinessTypePage(businessNumber1), Corporatebody)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(businessNumber1), true)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteExistingPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError for a GET when incorporatedInUK has not been answered" in {

        val userAnswersForGet: UserAnswers =
          userAnswersPartnerDetailsExistingPartners
            .set(PartnerDetailsBusinessTypePage(businessNumber1), Corporatebody)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteExistingPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError when business type has not been answered" in {

        val userAnswersForGet: UserAnswers =
          userAnswersPartnerDetailsExistingPartners
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(businessNumber1), false)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteExistingPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to the next page when valid data is submitted" in {

        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

        val baseUserAnswers = userAnswersPartnerDetailsExistingPartners

        val application =
          applicationBuilder(userAnswers = Some(baseUserAnswers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {

          val expectedAnswers =
            baseUserAnswers
              .set(PartnerDetailsCountryOfIncorporationPage(businessNumber1), testCountry)
              .success
              .value
              .set(PartnerDetailsChangedPage, true)
              .success
              .value

          val request =
            FakeRequest(POST, partnerDetailsAddCountryOfIncorporationRouteExistingPartners)
              .withFormUrlEncodedBody(("value", testCountry))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url
          verify(mockSessionRepository).set(expectedAnswers)
        }
      }

      "must return a Bad Request and errors when invalid data is submitted" in {

        val badData = ""
        val application = applicationBuilder(userAnswers = Some(userAnswersPartnerDetailsExistingPartners)).build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsAddCountryOfIncorporationRouteExistingPartners)
              .withFormUrlEncodedBody(("value", badData))

          val boundForm = form.bind(Map("value" -> badData))

          val view = application.injector.instanceOf[PartnerDetailsAddCountryOfIncorporationView]

          val result = route(application, request).value

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(boundForm, businessNumber1, CheckMode)(request, messages(application)).toString
        }
      }

      "must redirect to SystemError for a GET if no existing data is found" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteExistingPartners)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError for a POST if no existing data is found" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsAddCountryOfIncorporationRouteExistingPartners)
              .withFormUrlEncodedBody(("value", testCountry))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }
    }
  }

  "newPartners" - {
    "PartnerDetailsAddCountryOfIncorporation Controller" - {

      "must return OK and the correct view for a GET" in {
        val userAnswersForGet: UserAnswers =
          userAnswersPartnerDetailsNewPartners
            .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Corporatebody)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), false)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteNewPartners)

          val result = route(application, request).value

          val view = application.injector.instanceOf[PartnerDetailsAddCountryOfIncorporationView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, newPartnersIndex1.toString, NormalMode)(request, messages(application)).toString
        }
      }

      "must populate the view correctly when the question has previously been answered" in {

        val userAnswersWithCountry: UserAnswers =
          userAnswersPartnerDetailsNewPartners
            .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Corporatebody)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsCountryOfIncorporationPage(newPartnersIndex1), testCountry)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersWithCountry)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteNewPartners)

          val view = application.injector.instanceOf[PartnerDetailsAddCountryOfIncorporationView]

          val result = route(application, request).value

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form.fill(testCountry), newPartnersIndex1.toString, NormalMode)(request,
                                                                                                                 messages(application)
                                                                                                                ).toString
        }
      }

      "must redirect to SystemError when business type is not Corporatebody" in {

        val userAnswersForGet: UserAnswers =
          userAnswersPartnerDetailsNewPartners
            .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Soleproprietor)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), false)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteNewPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError when the business is incorporated in the UK" in {

        val userAnswersForGet: UserAnswers =
          userAnswersPartnerDetailsNewPartners
            .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Corporatebody)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), true)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteNewPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError for a GET when incorporatedInUK has not been answered" in {

        val userAnswersForGet: UserAnswers =
          userAnswersPartnerDetailsNewPartners
            .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Corporatebody)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteNewPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError when business type has not been answered" in {

        val userAnswersForGet: UserAnswers =
          userAnswersPartnerDetailsNewPartners
            .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), false)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteNewPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to the next page when valid data is submitted" in {

        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

        val userAnswersForSubmit: UserAnswers =
          userAnswersPartnerDetailsNewPartners.set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false).success.value

        val application =
          applicationBuilder(userAnswers = Some(userAnswersForSubmit))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {

          val expectedAnswers =
            userAnswersForSubmit
              .set(PartnerDetailsCountryOfIncorporationPage(newPartnersIndex1), testCountry)
              .success
              .value
              .set(PartnerDetailsChangedPage, true)
              .success
              .value

          val request =
            FakeRequest(POST, partnerDetailsAddCountryOfIncorporationRouteNewPartners)
              .withFormUrlEncodedBody(("value", testCountry))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url
          verify(mockSessionRepository).set(expectedAnswers)
        }
      }

      "must return a Bad Request and errors when invalid data is submitted" in {

        val badData = ""
        val application = applicationBuilder(userAnswers = Some(userAnswersPartnerDetailsNewPartners)).build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsAddCountryOfIncorporationRouteNewPartners)
              .withFormUrlEncodedBody(("value", badData))

          val boundForm = form.bind(Map("value" -> badData))

          val view = application.injector.instanceOf[PartnerDetailsAddCountryOfIncorporationView]

          val result = route(application, request).value

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(boundForm, newPartnersIndex1.toString, NormalMode)(request, messages(application)).toString
        }
      }

      "must redirect to SystemError for a GET if no existing data is found" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsAddCountryOfIncorporationRouteNewPartners)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError for a POST if no existing data is found" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsAddCountryOfIncorporationRouteNewPartners)
              .withFormUrlEncodedBody(("value", testCountry))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }
    }
  }
}
