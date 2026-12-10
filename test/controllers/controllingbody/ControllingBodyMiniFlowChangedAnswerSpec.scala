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
import models.BusinessType.{Corporatebody, LimitedLiabilityPartnership, Soleproprietor}
import models.{BusinessType, NormalMode, SoleProprietorName, UserAnswers}
import navigation.Navigator
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.QuestionPage
import pages.controllingbody.*
import play.api.inject.bind
import play.api.libs.json.Writes
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository

import java.time.LocalDate
import scala.concurrent.Future

// The screens of the mini-flows tell the navigator whether the user changed the answer, since an unchanged answer
// leads back to CB-CYA once no mandatory detail is missing
class ControllingBodyMiniFlowChangedAnswerSpec extends SpecBase with MockitoSugar {

  private val onwardRoute = Call("GET", "/foo")

  // A screen with the answer stored before the submit, the form fields that give the same answer and the fields
  // that give another one
  private case class Screen(
    code: String,
    page: QuestionPage[?],
    businessType: BusinessType,
    answers: UserAnswers => UserAnswers,
    submit: () => Call,
    sameAnswer: Seq[(String, String)],
    otherAnswer: Seq[(String, String)]
  )

  private def stored[A: Writes](page: QuestionPage[A], value: A): UserAnswers => UserAnswers =
    _.set(page, value).success.value

  private def date(value: LocalDate): Seq[(String, String)] =
    Seq("value.day" -> value.getDayOfMonth.toString, "value.month" -> value.getMonthValue.toString, "value.year" -> value.getYear.toString)

  private val screens: Seq[Screen] = Seq(
    Screen(
      "CB-BN",
      ControllingBodyBusinessNamePage,
      LimitedLiabilityPartnership,
      stored(ControllingBodyBusinessNamePage, "Name"),
      () => routes.ChangeControllingBodyNameController.onSubmit(LimitedLiabilityPartnership),
      Seq("value" -> "Name"),
      Seq("value" -> "Other Name")
    ),
    Screen(
      "CB-SP",
      ControllingBodySoleProprietorPage,
      Soleproprietor,
      stored(ControllingBodySoleProprietorPage, SoleProprietorName("Mr", "Tom", None, "Smith")),
      () => routes.ChangeControllingBodyNameController.onSubmit(Soleproprietor),
      Seq("title" -> "Mr", "firstName" -> "Tom", "middleName" -> "", "lastName" -> "Smith"),
      Seq("title" -> "Mr", "firstName" -> "Tom", "middleName" -> "", "lastName" -> "Jones")
    ),
    Screen(
      "CB-DOB",
      ControllingBodyDateOfBirthPage,
      Soleproprietor,
      stored(ControllingBodyDateOfBirthPage, LocalDate.of(1980, 4, 1)),
      () => routes.ControllingBodySoleProprietorDobController.onSubmit(),
      date(LocalDate.of(1980, 4, 1)),
      date(LocalDate.of(1981, 4, 1))
    ),
    Screen(
      "CB-NI-SC",
      ControllingBodyAddNINumberYesNoPage,
      Soleproprietor,
      stored(ControllingBodyAddNINumberYesNoPage, true),
      () => routes.ControllingBodyAddNINumberYesNoController.onSubmit(),
      Seq("value" -> "true"),
      Seq("value" -> "false")
    ),
    Screen(
      "CB-NI",
      ControllingBodyNinoPage,
      Soleproprietor,
      stored(ControllingBodyNinoPage, "QQ123456C"),
      () => routes.ControllingBodyNINumberController.onSubmit(),
      Seq("value" -> "QQ123456C"),
      Seq("value" -> "QQ123456D")
    ),
    Screen(
      "CB-UTR",
      ControllingBodyUtrPage,
      Soleproprietor,
      stored(ControllingBodyUtrPage, "1121766916"),
      () => routes.ControllingBodyUTRController.onSubmit(),
      Seq("value" -> "1121766916"),
      Seq("value" -> "5202020208")
    ),
    Screen(
      "CB-IN",
      ControllingBodyIsUkIncorporatedPage,
      Corporatebody,
      stored(ControllingBodyIsUkIncorporatedPage, true),
      () => routes.ControllingBodyBusinessUKIncorporatedController.onSubmit(),
      Seq("value" -> "true"),
      Seq("value" -> "false")
    ),
    Screen(
      "CB-DIN",
      ControllingBodyDateOfIncorporationPage,
      Corporatebody,
      stored(ControllingBodyDateOfIncorporationPage, LocalDate.of(2000, 1, 1)),
      () => routes.DateOfIncorporationController.onSubmit(),
      date(LocalDate.of(2000, 1, 1)),
      date(LocalDate.of(2001, 1, 1))
    ),
    Screen(
      "CB-CR",
      ControllingBodyCrnPage,
      Corporatebody,
      stored(ControllingBodyCrnPage, "12345678"),
      () => routes.ControllingBodyCompanyRegistrationNumberController.onSubmit(),
      Seq("value" -> "12345678"),
      Seq("value" -> "87654321")
    ),
    Screen(
      "CB-COU",
      ControllingBodyCountryOfIncorporationPage,
      Corporatebody,
      stored(ControllingBodyCountryOfIncorporationPage, "France"),
      () => routes.ControllingBodyCountryOfIncorporationController.onSubmit(),
      Seq("controllingBodyCountryOfIncorporation" -> "France"),
      Seq("controllingBodyCountryOfIncorporation" -> "Spain")
    ),
    Screen(
      "CB-FOR",
      ControllingBodyForeignCorpRefPage,
      Corporatebody,
      stored(ControllingBodyForeignCorpRefPage, "12345678"),
      () => routes.ControllingBodyForeignCorpRefController.onSubmit(),
      Seq("value" -> "12345678"),
      Seq("value" -> "87654321")
    )
  )

  private def submit(screen: Screen, fields: Seq[(String, String)]): Navigator = {
    val navigator = mock[Navigator]
    val repository = mock[SessionRepository]
    when(navigator.nextPage(any(), any(), any(), any())) thenReturn onwardRoute
    when(repository.set(any())) thenReturn Future.successful(true)

    val answers = screen.answers(LoadedControllingBody(userAnswersId).set(ControllingBodyBusinessTypePage, screen.businessType).success.value)
    val application = applicationBuilder(userAnswers = Some(answers))
      .overrides(bind[SessionRepository].toInstance(repository), bind[Navigator].toInstance(navigator))
      .build()

    running(application) {
      val result = route(application, FakeRequest(POST, screen.submit().url).withFormUrlEncodedBody(fields*)).value

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual onwardRoute.url
    }
    navigator
  }

  "The screens of the controlling body mini-flows" - {

    screens.foreach { screen =>
      s"${screen.code}" - {

        "must tell the navigator that the answer is unchanged when the same answer is submitted" in {
          val navigator = submit(screen, screen.sameAnswer)

          verify(navigator).nextPage(eqTo(screen.page), eqTo(NormalMode), any(), eqTo(false))
        }

        "must tell the navigator that the answer is changed when another answer is submitted" in {
          val navigator = submit(screen, screen.otherAnswer)

          verify(navigator).nextPage(eqTo(screen.page), eqTo(NormalMode), any(), eqTo(true))
        }
      }
    }
  }
}
