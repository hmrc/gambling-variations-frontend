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

package controllers.controllingbody

import base.SpecBase
import models.BusinessType.{Corporatebody, Partnership, Soleproprietor}
import models.{BusinessType, UserAnswers}
import org.mockito.Mockito.verifyNoInteractions
import org.scalatestplus.mockito.MockitoSugar
import pages.controllingbody.*
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository

import java.time.LocalDate
import scala.util.Try

// DTR-10159 AC5: a screen that changes a locked detail of an existing controlling body is not available, also when its URL
// is entered directly
class ControllingBodyLockedScreensSpec extends SpecBase with MockitoSugar {

  // The routes are read inside the tests, once the application has set the context path
  private lazy val pageNotFound = controllers.routes.PageNotFoundController.onPageLoad().url

  // A controlling body loaded from the backend, with a business partner number when it is an existing one
  private def loaded(businessType: BusinessType, businessPartnerNumber: Option[String], nino: Option[String] = Some("QQ123456C")): UserAnswers =
    (for {
      answers <- Try(LoadedControllingBody(userAnswersId))
      answers <- answers.setOriginalIfDefined(ControllingBodyBusinessPartnerNumberPage, businessPartnerNumber)
      answers <- answers.setOriginal(ControllingBodyBusinessTypePage, businessType)
      answers <- answers.setOriginal(ControllingBodyIsUkIncorporatedPage, true)
      answers <- answers.setOriginal(ControllingBodyDateOfIncorporationPage, LocalDate.of(2000, 1, 1))
      answers <- answers.setOriginal(ControllingBodyCrnPage, "CR345678")
      answers <- answers.setOriginal(ControllingBodyDateOfBirthPage, LocalDate.of(1980, 4, 1))
      answers <- answers.setOriginalIfDefined(ControllingBodyNinoPage, nino)
      answers <- answers.setOriginal(ControllingBodyVrnPage, "123456789")
    } yield answers).success.value

  private val existing: BusinessType => UserAnswers = loaded(_, Some("0123456789"))
  private val added: BusinessType => UserAnswers = loaded(_, None)

  // Each screen that changes a lockable detail, as a GET and a POST, with a type of business for which the detail is locked
  private val lockedScreens: Seq[(String, BusinessType, () => Call, () => Call)] = Seq(
    (
      "CB-IN",
      Corporatebody,
      () => routes.ControllingBodyBusinessUKIncorporatedController.onPageLoad(),
      () => routes.ControllingBodyBusinessUKIncorporatedController.onSubmit()
    ),
    ("CB-DIN", Corporatebody, () => routes.DateOfIncorporationController.onPageLoad(), () => routes.DateOfIncorporationController.onSubmit()),
    (
      "CB-CR",
      Corporatebody,
      () => routes.ControllingBodyCompanyRegistrationNumberController.onPageLoad(),
      () => routes.ControllingBodyCompanyRegistrationNumberController.onSubmit()
    ),
    (
      "CB-DOB",
      Soleproprietor,
      () => routes.ControllingBodySoleProprietorDobController.onPageLoad(),
      () => routes.ControllingBodySoleProprietorDobController.onSubmit()
    ),
    (
      "CB-NI-SC",
      Soleproprietor,
      () => routes.ControllingBodyAddNINumberYesNoController.onPageLoad(),
      () => routes.ControllingBodyAddNINumberYesNoController.onSubmit()
    ),
    ("CB-NI", Soleproprietor, () => routes.ControllingBodyNINumberController.onPageLoad(), () => routes.ControllingBodyNINumberController.onSubmit()),
    (
      "CB-NI-RM",
      Soleproprietor,
      () => routes.RemoveControllingBodyNINumberController.onPageLoad(),
      () => routes.RemoveControllingBodyNINumberController.onSubmit()
    ),
    (
      "CB-VAT-SC",
      Partnership,
      () => routes.ControllingBodyVATScreenerController.onPageLoad(),
      () => routes.ControllingBodyVATScreenerController.onSubmit()
    ),
    (
      "CB-VAT",
      Partnership,
      () => routes.ControllingBodyVatRegistrationNumberController.onPageLoad(),
      () => routes.ControllingBodyVatRegistrationNumberController.onSubmit()
    ),
    (
      "CB-VAT-RM",
      Partnership,
      () => routes.ControllingBodyRemoveVATRegistrationNumberController.onPageLoad(),
      () => routes.ControllingBodyRemoveVATRegistrationNumberController.onSubmit()
    )
  )

  "The screens for the details of an existing controlling body that cannot be changed" - {

    lockedScreens.foreach { case (screen, businessType, get, post) =>
      s"$screen" - {

        "must show the page not found for a GET and a POST, and save nothing" in {
          val mockSessionRepository = mock[SessionRepository]
          val application = applicationBuilder(userAnswers = Some(existing(businessType)))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

          running(application) {
            val getResult = route(application, FakeRequest(GET, get().url)).value
            val postResult = route(application, FakeRequest(POST, post().url).withFormUrlEncodedBody("value" -> "true")).value

            status(getResult) mustEqual SEE_OTHER
            redirectLocation(getResult).value mustEqual pageNotFound
            status(postResult) mustEqual SEE_OTHER
            redirectLocation(postResult).value mustEqual pageNotFound
            verifyNoInteractions(mockSessionRepository)
          }
        }

        "must still be available for a controlling body without a business partner number" in {
          val application = applicationBuilder(userAnswers = Some(added(businessType))).build()

          running(application) {
            val result = route(application, FakeRequest(GET, get().url)).value

            status(result)           must not equal NOT_FOUND
            redirectLocation(result) must not contain pageNotFound
          }
        }
      }
    }

    "must still let a detail added in this session be changed before it is submitted" in {
      // The backend returned no National Insurance number for the existing sole proprietor
      val answers = loaded(Soleproprietor, Some("0123456789"), nino = None).set(ControllingBodyNinoPage, "QQ123456C").success.value

      val application = applicationBuilder(userAnswers = Some(answers)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, routes.ControllingBodyNINumberController.onPageLoad().url)).value

        status(result) mustEqual OK
      }
    }
  }
}
