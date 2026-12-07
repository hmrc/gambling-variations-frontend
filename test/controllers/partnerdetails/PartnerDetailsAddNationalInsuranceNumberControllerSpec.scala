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
import controllers.partnerdetails.routes.PartnerDetailsAddNationalInsuranceNumberController
import forms.partnerdetails.PartnerDetailsAddNationalInsuranceNumberFormProvider
import models.BusinessType.Corporatebody
import models.{CheckMode, NormalMode, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.partnerdetails.{PartnerDetailsBusinessTypePage, PartnerDetailsChangedPage, PartnerDetailsNinoPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.partnerdetails.PartnerDetailsAddNationalInsuranceNumberView

import scala.concurrent.Future

class PartnerDetailsAddNationalInsuranceNumberControllerSpec extends SpecBase with MockitoSugar with PartnerDetailsHelper {

  private val formProvider = new PartnerDetailsAddNationalInsuranceNumberFormProvider()
  val form: Form[String] = formProvider()

  lazy val PartnerDetailsAddNationalInsuranceNumberRouteExistingPartners: String =
    PartnerDetailsAddNationalInsuranceNumberController.onPageLoad(businessNumber1, CheckMode).url

  lazy val PartnerDetailsAddNationalInsuranceNumberRouteNewPartners: String =
    PartnerDetailsAddNationalInsuranceNumberController.onPageLoad(newPartnersIndex1.toString, NormalMode).url

  val userAnswersNewPartners: UserAnswers = userAnswersPartnerDetailsNewPartners
  val userAnswersExistingPartners: UserAnswers = userAnswersPartnerDetailsExistingPartners

  val validNino9Chars = "AA123456A"
  val validNino8Chars = "AA123456"

  "newPartners" - {
    "PartnerDetailsAddNationalInsuranceNumber Controller" - {

      "onPageLoad" - {

        "must return OK and the correct view for a GET when no previous data exists" in {

          val application = applicationBuilder(userAnswers = Some(userAnswersNewPartners)).build()

          running(application) {
            val request = FakeRequest(GET, PartnerDetailsAddNationalInsuranceNumberRouteNewPartners)

            val result = route(application, request).value

            val view = application.injector.instanceOf[PartnerDetailsAddNationalInsuranceNumberView]

            status(result) mustBe OK
            contentAsString(result) mustBe view(form, newPartnersIndex1.toString, NormalMode)(request, messages(application)).toString
          }
        }

        "must populate the view correctly on a GET when a 9-character NINO has previously been answered" in {

          val userAnswers = userAnswersNewPartners
            .set(PartnerDetailsNinoPage(newPartnersIndex1), validNino9Chars)
            .success
            .value

          val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, PartnerDetailsAddNationalInsuranceNumberRouteNewPartners)

            val view = application.injector.instanceOf[PartnerDetailsAddNationalInsuranceNumberView]

            val result = route(application, request).value

            status(result) mustBe OK
            contentAsString(result) mustBe view(form.fill(validNino9Chars), newPartnersIndex1.toString, NormalMode)(request,
                                                                                                                    messages(application)
                                                                                                                   ).toString
          }
        }

        "must populate the view with the trailing space for an 8-character NINO" in {

          val storedNinoWithSpace = s"$validNino8Chars "

          val userAnswers = userAnswersNewPartners
            .set(
              PartnerDetailsNinoPage(newPartnersIndex1),
              storedNinoWithSpace
            )
            .success
            .value

          val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request =
              FakeRequest(GET, PartnerDetailsAddNationalInsuranceNumberRouteNewPartners)

            val view =
              application.injector.instanceOf[PartnerDetailsAddNationalInsuranceNumberView]

            val result = route(application, request).value

            status(result) mustBe OK

            contentAsString(result) mustBe view(
              form.fill(storedNinoWithSpace),
              newPartnersIndex1.toString,
              NormalMode
            )(request, messages(application)).toString
          }
        }

        "must redirect to System Error Page for a GET if no existing data is found" in {

          val application = applicationBuilder(userAnswers = None).build()

          running(application) {
            val request = FakeRequest(GET, PartnerDetailsAddNationalInsuranceNumberRouteNewPartners)

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
          }
        }

        "must redirect to System Error Page for a GET if businessType is not Soleproprietor" in {

          val userAnswers = userAnswersNewPartners
            .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Corporatebody)
            .success
            .value

          val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, PartnerDetailsAddNationalInsuranceNumberRouteNewPartners)

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
          }
        }
      }

      "onSubmit" - {

        "must save unmodified 9-character NINO to UserAnswers and redirect when valid 9-char NINO is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(userAnswersNewPartners))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(POST, PartnerDetailsAddNationalInsuranceNumberController.onSubmit(newPartnersIndex1.toString, NormalMode).url)
                .withFormUrlEncodedBody(("value", validNino9Chars))

            val result = route(application, request).value

            val expectedAnswers = userAnswersNewPartners
              .set(PartnerDetailsNinoPage(newPartnersIndex1), validNino9Chars)
              .success
              .value
              .set(PartnerDetailsChangedPage, true)
              .success
              .value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe onwardRoute.url
            verify(mockSessionRepository).set(expectedAnswers)
          }
        }

        "must append an underscore to an 8-character NINO before saving to UserAnswers and redirect" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(userAnswersNewPartners))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(POST, PartnerDetailsAddNationalInsuranceNumberController.onSubmit(newPartnersIndex1.toString, NormalMode).url)
                .withFormUrlEncodedBody(("value", validNino8Chars))

            val result = route(application, request).value

            val expectedAnswers = userAnswersNewPartners
              .set(PartnerDetailsNinoPage(newPartnersIndex1), s"$validNino8Chars ")
              .success
              .value
              .set(PartnerDetailsChangedPage, true)
              .success
              .value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe onwardRoute.url
            verify(mockSessionRepository).set(expectedAnswers)
          }
        }

        "must return a Bad Request and errors when invalid data is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          val application = applicationBuilder(userAnswers = Some(userAnswersNewPartners))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

          running(application) {
            val request =
              FakeRequest(POST, PartnerDetailsAddNationalInsuranceNumberController.onSubmit(newPartnersIndex1.toString, NormalMode).url)
                .withFormUrlEncodedBody(("value", "12QQ3456C"))

            val boundForm = form.bind(Map("value" -> "12QQ3456C"))

            val view = application.injector.instanceOf[PartnerDetailsAddNationalInsuranceNumberView]

            val result = route(application, request).value

            status(result) mustBe BAD_REQUEST
            contentAsString(result) mustBe view(boundForm, newPartnersIndex1.toString, NormalMode)(request, messages(application)).toString
            verify(mockSessionRepository, never()).set(any())
          }
        }

        "must redirect to System Error Page for a POST if no existing data is found" in {

          val application = applicationBuilder(userAnswers = None).build()

          running(application) {
            val request =
              FakeRequest(POST, PartnerDetailsAddNationalInsuranceNumberController.onSubmit(newPartnersIndex1.toString, NormalMode).url)
                .withFormUrlEncodedBody(("value", validNino9Chars))

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
          }
        }
      }
    }
  }

  "partners" - {
    "PartnerDetailsAddNationalInsuranceNumber Controller" - {

      "onPageLoad" - {

        "must return OK and the correct view for a GET when no previous data exists" in {

          val application = applicationBuilder(userAnswers = Some(userAnswersExistingPartners)).build()

          running(application) {
            val request = FakeRequest(GET, PartnerDetailsAddNationalInsuranceNumberRouteExistingPartners)

            val result = route(application, request).value

            val view = application.injector.instanceOf[PartnerDetailsAddNationalInsuranceNumberView]

            status(result) mustBe OK
            contentAsString(result) mustBe view(form, businessNumber1, CheckMode)(request, messages(application)).toString
          }
        }

        "must populate the view correctly on a GET when a 9-character NINO has previously been answered" in {

          val userAnswers = userAnswersExistingPartners
            .set(PartnerDetailsNinoPage(businessNumber1), validNino9Chars)
            .success
            .value

          val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, PartnerDetailsAddNationalInsuranceNumberRouteExistingPartners)

            val view = application.injector.instanceOf[PartnerDetailsAddNationalInsuranceNumberView]

            val result = route(application, request).value

            status(result) mustBe OK
            contentAsString(result) mustBe view(form.fill(validNino9Chars), businessNumber1, CheckMode)(request, messages(application)).toString
          }
        }

        "must populate the view with the trailing space for an 8-character NINO" in {

          val storedNinoWithSpace = s"$validNino8Chars "

          val userAnswers = userAnswersExistingPartners
            .set(
              PartnerDetailsNinoPage(businessNumber1),
              storedNinoWithSpace
            )
            .success
            .value

          val application =
            applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request =
              FakeRequest(
                GET,
                PartnerDetailsAddNationalInsuranceNumberRouteExistingPartners
              )

            val view =
              application.injector.instanceOf[
                PartnerDetailsAddNationalInsuranceNumberView
              ]

            val result = route(application, request).value

            status(result) mustBe OK

            contentAsString(result) mustBe view(
              form.fill(storedNinoWithSpace),
              businessNumber1,
              CheckMode
            )(request, messages(application)).toString
          }
        }

        "must redirect to System Error Page for a GET if no existing data is found" in {

          val application = applicationBuilder(userAnswers = None).build()

          running(application) {
            val request = FakeRequest(GET, PartnerDetailsAddNationalInsuranceNumberRouteExistingPartners)

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
          }
        }

        "must redirect to System Error Page for a GET if businessType is not Soleproprietor" in {

          val userAnswers = userAnswersExistingPartners
            .set(PartnerDetailsBusinessTypePage(businessNumber1), Corporatebody)
            .success
            .value

          val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, PartnerDetailsAddNationalInsuranceNumberRouteExistingPartners)

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
          }
        }
      }

      "onSubmit" - {

        "must save unmodified 9-character NINO to UserAnswers and redirect when valid 9-char NINO is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(userAnswersExistingPartners))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(POST, PartnerDetailsAddNationalInsuranceNumberController.onSubmit(businessNumber1, CheckMode).url)
                .withFormUrlEncodedBody(("value", validNino9Chars))

            val result = route(application, request).value

            val expectedAnswers = userAnswersExistingPartners
              .set(PartnerDetailsNinoPage(businessNumber1), validNino9Chars)
              .success
              .value
              .set(PartnerDetailsChangedPage, true)
              .success
              .value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe onwardRoute.url
            verify(mockSessionRepository).set(expectedAnswers)
          }
        }

        "must append an underscore to an 8-character NINO before saving to UserAnswers and redirect" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

          val application =
            applicationBuilder(userAnswers = Some(userAnswersExistingPartners))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {
            val request =
              FakeRequest(POST, PartnerDetailsAddNationalInsuranceNumberController.onSubmit(businessNumber1, CheckMode).url)
                .withFormUrlEncodedBody(("value", validNino8Chars))

            val result = route(application, request).value

            val expectedAnswers = userAnswersExistingPartners
              .set(PartnerDetailsNinoPage(businessNumber1), s"$validNino8Chars ")
              .success
              .value
              .set(PartnerDetailsChangedPage, true)
              .success
              .value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe onwardRoute.url
            verify(mockSessionRepository).set(expectedAnswers)
          }
        }

        "must return a Bad Request and errors when invalid data is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          val application = applicationBuilder(userAnswers = Some(userAnswersExistingPartners))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

          running(application) {
            val request =
              FakeRequest(POST, PartnerDetailsAddNationalInsuranceNumberController.onSubmit(businessNumber1, CheckMode).url)
                .withFormUrlEncodedBody(("value", "12QQ3456C"))

            val boundForm = form.bind(Map("value" -> "12QQ3456C"))

            val view = application.injector.instanceOf[PartnerDetailsAddNationalInsuranceNumberView]

            val result = route(application, request).value

            status(result) mustBe BAD_REQUEST
            contentAsString(result) mustBe view(boundForm, businessNumber1, CheckMode)(request, messages(application)).toString
            verify(mockSessionRepository, never()).set(any())
          }
        }

        "must redirect to System Error Page for a POST if no existing data is found" in {

          val application = applicationBuilder(userAnswers = None).build()

          running(application) {
            val request =
              FakeRequest(POST, PartnerDetailsAddNationalInsuranceNumberController.onSubmit(businessNumber1, CheckMode).url)
                .withFormUrlEncodedBody(("value", validNino9Chars))

            val result = route(application, request).value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe controllers.routes.SystemErrorController.onPageLoad().url
          }
        }
      }
    }
  }
}
