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
import controllers.businesscontactdetails.LoadedPartnerDetails
import controllers.routes
import forms.partnerdetails.PartnerDetailsCompanyRegistrationNumberFormProvider
import models.BusinessType.{Corporatebody, LimitedLiabilityPartnership, Soleproprietor}
import models.{CheckMode, NormalMode, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.partnerdetails.{ExistingPartnerDetailsSection, NewPartnerDetailsSection, PartnerDetailsAddPartnerCompletedPage, PartnerDetailsBusinessTypePage, PartnerDetailsChangedPage, PartnerDetailsCrnPage, PartnerDetailsIsBusinessIncorporatedUkPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.partnerdetails.PartnerDetailsCompanyRegistrationNumberView

import scala.concurrent.Future

class PartnerDetailsCompanyRegistrationNumberControllerSpec extends SpecBase with MockitoSugar with PartnerDetailsHelper {
  val form: Form[String] = (new PartnerDetailsCompanyRegistrationNumberFormProvider())()

  lazy val partnerDetailsCompanyRegistrationNumberRouteNewPartners: String =
    controllers.partnerdetails.routes.PartnerDetailsCompanyRegistrationNumberController
      .onPageLoad(newPartnersIndex1.toString, NormalMode)
      .url

  lazy val partnerDetailsCompanyRegistrationNumberRouteExistingPartners: String =
    controllers.partnerdetails.routes.PartnerDetailsCompanyRegistrationNumberController
      .onPageLoad(businessNumber1, CheckMode)
      .url

  def validUserAnswersNewPartners(crn: Option[String] = None): UserAnswers =
    LoadedPartnerDetails.apply(mgdRegNumber, cleanedDataNewPartners(crn = crn), NewPartnerDetailsSection, ExistingPartnerDetailsSection)

  def validUserAnswersExistingPartners(crn: Option[String] = None): UserAnswers =
    LoadedPartnerDetails.apply(mgdRegNumber, cleanedDataExistingPartners(crn = crn), ExistingPartnerDetailsSection, NewPartnerDetailsSection)

  val userAnswersWithNoCrnNewPartners: UserAnswers =
    LoadedPartnerDetails.apply(mgdRegNumber, cleanedDataNewPartners(), NewPartnerDetailsSection, ExistingPartnerDetailsSection)
  val userAnswersWithNoCrnExistingPartners: UserAnswers =
    LoadedPartnerDetails.apply(mgdRegNumber, cleanedDataExistingPartners(), ExistingPartnerDetailsSection, NewPartnerDetailsSection)

  private def crnApplicableExisting(base: UserAnswers = userAnswersWithNoCrnExistingPartners): UserAnswers =
    base
      .set(PartnerDetailsBusinessTypePage(businessNumber1), Corporatebody)
      .success
      .value
      .set(PartnerDetailsIsBusinessIncorporatedUkPage(businessNumber1), true)
      .success
      .value

  private def crnApplicableNew(base: UserAnswers = userAnswersWithNoCrnNewPartners): UserAnswers =
    base
      .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
      .success
      .value
      .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Corporatebody)
      .success
      .value
      .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), true)
      .success
      .value

  "partners" - {
    "PartnerDetailsCompanyRegistrationNumber Controller" - {

      "must return OK and the correct view for a GET for a corporate body incorporated in the UK" in {
        val application = applicationBuilder(userAnswers = Some(crnApplicableExisting())).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)

          val result = route(application, request).value

          val view = application.injector.instanceOf[PartnerDetailsCompanyRegistrationNumberView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, businessNumber1, CheckMode)(request, messages(application)).toString
        }
      }

      "must return OK and the correct view for a GET for an LLP" in {
        val userAnswersForGet: UserAnswers =
          userAnswersWithNoCrnExistingPartners
            .set(PartnerDetailsBusinessTypePage(businessNumber1), LimitedLiabilityPartnership)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)

          val result = route(application, request).value

          val view = application.injector.instanceOf[PartnerDetailsCompanyRegistrationNumberView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, businessNumber1, CheckMode)(request, messages(application)).toString
        }
      }

      "must populate the view correctly when the question has previously been answered" in {
        val application = applicationBuilder(userAnswers = Some(crnApplicableExisting(validUserAnswersExistingPartners(Some(testCRN))))).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)

          val result = route(application, request).value

          val view = application.injector.instanceOf[PartnerDetailsCompanyRegistrationNumberView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form.fill(testCRN), businessNumber1, CheckMode)(request, messages(application)).toString
        }
      }

      "must redirect to SystemError when business type is not Corporatebody or LLP" in {

        val userAnswersForGet: UserAnswers =
          userAnswersWithNoCrnExistingPartners
            .set(PartnerDetailsBusinessTypePage(businessNumber1), Soleproprietor)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(businessNumber1), true)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError when the corporate body is not incorporated in the UK" in {

        val userAnswersForGet: UserAnswers =
          userAnswersWithNoCrnExistingPartners
            .set(PartnerDetailsBusinessTypePage(businessNumber1), Corporatebody)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(businessNumber1), false)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError for a GET when incorporatedInUK has not been answered" in {

        val userAnswersForGet: UserAnswers =
          userAnswersWithNoCrnExistingPartners
            .set(PartnerDetailsBusinessTypePage(businessNumber1), Corporatebody)
            .success
            .value
            .remove(PartnerDetailsIsBusinessIncorporatedUkPage(businessNumber1))
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError when business type has not been answered" in {

        val userAnswersForGet: UserAnswers =
          userAnswersWithNoCrnExistingPartners
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(businessNumber1), true)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to the next page when valid data is submitted" in {

        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

        val answers = crnApplicableExisting()

        val application =
          applicationBuilder(userAnswers = Some(answers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {

          val expectedAnswers = answers
            .set(PartnerDetailsCrnPage(businessNumber1), testCRN)
            .success
            .value
            .set(PartnerDetailsChangedPage, true)
            .success
            .value

          val request =
            FakeRequest(POST, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)
              .withFormUrlEncodedBody(("value", testCRN))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url
          verify(mockSessionRepository).set(expectedAnswers)
        }
      }

      "must return a Bad Request and errors when invalid data is submitted" in {

        val badData = "£$%^"
        val application = applicationBuilder(userAnswers = Some(crnApplicableExisting())).build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)
              .withFormUrlEncodedBody(("value", badData))

          val boundForm = form.bind(Map("value" -> badData))

          val view = application.injector.instanceOf[PartnerDetailsCompanyRegistrationNumberView]

          val result = route(application, request).value

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(boundForm, businessNumber1, CheckMode)(request, messages(application)).toString
        }
      }

      "must redirect to SystemError without saving when CRN does not apply to an existing partner's business type" in {

        val mockSessionRepository = mock[SessionRepository]

        val answers =
          userAnswersWithNoCrnExistingPartners.set(PartnerDetailsBusinessTypePage(businessNumber1), Soleproprietor).success.value

        val application =
          applicationBuilder(userAnswers = Some(answers))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)
              .withFormUrlEncodedBody(("value", testCRN))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
          verify(mockSessionRepository, never()).set(any())
        }
      }

      "must redirect to SystemError for a GET if no existing data is found" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError for a POST if no existing data is found" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsCompanyRegistrationNumberRouteExistingPartners)
              .withFormUrlEncodedBody(("value", testCRN))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }
    }
  }

  "newPartners" - {
    "PartnerDetailsCompanyRegistrationNumber Controller" - {

      "must return OK and the correct view for a GET for a corporate body incorporated in the UK" in {
        val application = applicationBuilder(userAnswers = Some(crnApplicableNew())).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteNewPartners)

          val result = route(application, request).value

          val view = application.injector.instanceOf[PartnerDetailsCompanyRegistrationNumberView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, newPartnersIndex1.toString, NormalMode)(request, messages(application)).toString
        }
      }

      "must return OK and the correct view for a GET for an LLP" in {
        val userAnswersForGet: UserAnswers =
          userAnswersWithNoCrnNewPartners
            .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), LimitedLiabilityPartnership)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteNewPartners)

          val result = route(application, request).value

          val view = application.injector.instanceOf[PartnerDetailsCompanyRegistrationNumberView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, newPartnersIndex1.toString, NormalMode)(request, messages(application)).toString
        }
      }

      "must populate the view correctly when the question has previously been answered" in {
        val application = applicationBuilder(userAnswers = Some(crnApplicableNew(validUserAnswersNewPartners(Some(testCRN))))).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteNewPartners)

          val result = route(application, request).value

          val view = application.injector.instanceOf[PartnerDetailsCompanyRegistrationNumberView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form.fill(testCRN), newPartnersIndex1.toString, NormalMode)(request, messages(application)).toString
        }
      }

      "must redirect to SystemError when business type is not Corporatebody or LLP" in {

        val userAnswersForGet: UserAnswers =
          userAnswersWithNoCrnNewPartners
            .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Soleproprietor)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), true)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteNewPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError when the corporate body is not incorporated in the UK" in {

        val userAnswersForGet: UserAnswers =
          userAnswersWithNoCrnNewPartners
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
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteNewPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError for a GET when incorporatedInUK has not been answered" in {

        val userAnswersForGet: UserAnswers =
          userAnswersWithNoCrnNewPartners
            .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Corporatebody)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteNewPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError when business type has not been answered" in {

        val userAnswersForGet: UserAnswers =
          userAnswersWithNoCrnNewPartners
            .set(PartnerDetailsAddPartnerCompletedPage(newPartnersIndex1), false)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), true)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswersForGet)).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteNewPartners)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to the next page when valid data is submitted" in {

        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

        val answers = crnApplicableNew()

        val application =
          applicationBuilder(userAnswers = Some(answers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {

          val expectedAnswers = answers
            .set(PartnerDetailsCrnPage(newPartnersIndex1), testCRN)
            .success
            .value
            .set(PartnerDetailsChangedPage, true)
            .success
            .value

          val request =
            FakeRequest(POST, partnerDetailsCompanyRegistrationNumberRouteNewPartners)
              .withFormUrlEncodedBody(("value", testCRN))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url
          verify(mockSessionRepository).set(expectedAnswers)
        }
      }

      "must redirect to SystemError without saving when CRN does not apply to the business type" in {

        val mockSessionRepository = mock[SessionRepository]

        val answers =
          userAnswersWithNoCrnNewPartners.set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Soleproprietor).success.value

        val application =
          applicationBuilder(userAnswers = Some(answers))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsCompanyRegistrationNumberRouteNewPartners)
              .withFormUrlEncodedBody(("value", testCRN))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
          verify(mockSessionRepository, never()).set(any())
        }
      }

      "must redirect to SystemError without saving for a corporate body not incorporated in the UK" in {

        val mockSessionRepository = mock[SessionRepository]

        val answers =
          userAnswersWithNoCrnNewPartners
            .set(PartnerDetailsBusinessTypePage(newPartnersIndex1), Corporatebody)
            .success
            .value
            .set(PartnerDetailsIsBusinessIncorporatedUkPage(newPartnersIndex1), false)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(answers))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsCompanyRegistrationNumberRouteNewPartners)
              .withFormUrlEncodedBody(("value", testCRN))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
          verify(mockSessionRepository, never()).set(any())
        }
      }

      "must return a Bad Request for invalid data submitted for an LLP" in {

        val badData = "£$%^"

        val answers =
          userAnswersWithNoCrnNewPartners.set(PartnerDetailsBusinessTypePage(newPartnersIndex1), LimitedLiabilityPartnership).success.value

        val application = applicationBuilder(userAnswers = Some(answers)).build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsCompanyRegistrationNumberRouteNewPartners)
              .withFormUrlEncodedBody(("value", badData))

          val boundForm = form.bind(Map("value" -> badData))
          val view = application.injector.instanceOf[PartnerDetailsCompanyRegistrationNumberView]

          val result = route(application, request).value

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(boundForm, newPartnersIndex1.toString, NormalMode)(request, messages(application)).toString
        }
      }

      "must redirect to SystemError for a GET if no existing data is found" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request = FakeRequest(GET, partnerDetailsCompanyRegistrationNumberRouteNewPartners)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }

      "must redirect to SystemError for a POST if no existing data is found" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request =
            FakeRequest(POST, partnerDetailsCompanyRegistrationNumberRouteNewPartners)
              .withFormUrlEncodedBody(("value", testCRN))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.SystemErrorController.onPageLoad().url
        }
      }
    }
  }
}
