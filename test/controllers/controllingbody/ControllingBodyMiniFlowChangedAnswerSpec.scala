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
import models.{BusinessType, ContactNumber, Mode, SoleProprietorName, UserAnswers}
import navigation.Navigator
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import pages.{ControllingBodyVATScreenerPage, Page, QuestionPage}
import pages.controllingbody.*
import play.api.inject.bind
import play.api.libs.json.Writes
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository

import java.time.LocalDate
import scala.concurrent.Future

// The controlling body screens that the page to check the controlling body details links to give the navigator the answers from
// before the submit, so that it can tell whether the user changed the answer, since an unchanged answer can lead back to the check page
class ControllingBodyMiniFlowChangedAnswerSpec extends SpecBase with MockitoSugar {

  private val onwardRoute = Call("GET", "/foo")

  // A screen with the answer stored before the submit, the form fields that give the same answer and the fields
  // that give another one
  private case class Screen(
    name: String,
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
      "business name",
      ControllingBodyBusinessNamePage,
      LimitedLiabilityPartnership,
      stored(ControllingBodyBusinessNamePage, "Name"),
      () => routes.ChangeControllingBodyNameController.onSubmit(LimitedLiabilityPartnership),
      Seq("value" -> "Name"),
      Seq("value" -> "Other Name")
    ),
    Screen(
      "sole proprietor name",
      ControllingBodySoleProprietorPage,
      Soleproprietor,
      stored(ControllingBodySoleProprietorPage, SoleProprietorName("Mr", "Tom", None, "Smith")),
      () => routes.ChangeControllingBodyNameController.onSubmit(Soleproprietor),
      Seq("title" -> "Mr", "firstName" -> "Tom", "middleName" -> "", "lastName" -> "Smith"),
      Seq("title" -> "Mr", "firstName" -> "Tom", "middleName" -> "", "lastName" -> "Jones")
    ),
    Screen(
      "date of birth",
      ControllingBodyDateOfBirthPage,
      Soleproprietor,
      stored(ControllingBodyDateOfBirthPage, LocalDate.of(1980, 4, 1)),
      () => routes.ControllingBodySoleProprietorDobController.onSubmit(),
      date(LocalDate.of(1980, 4, 1)),
      date(LocalDate.of(1981, 4, 1))
    ),
    Screen(
      "add National Insurance number question",
      ControllingBodyAddNINumberYesNoPage,
      Soleproprietor,
      stored(ControllingBodyAddNINumberYesNoPage, true),
      () => routes.ControllingBodyAddNINumberYesNoController.onSubmit(),
      Seq("value" -> "true"),
      Seq("value" -> "false")
    ),
    Screen(
      "National Insurance number",
      ControllingBodyNinoPage,
      Soleproprietor,
      stored(ControllingBodyNinoPage, "QQ123456C"),
      () => routes.ControllingBodyNINumberController.onSubmit(),
      Seq("value" -> "QQ123456C"),
      Seq("value" -> "QQ123456D")
    ),
    Screen(
      "Unique Taxpayer Reference",
      ControllingBodyUtrPage,
      Soleproprietor,
      stored(ControllingBodyUtrPage, "1121766916"),
      () => routes.ControllingBodyUTRController.onSubmit(),
      Seq("value" -> "1121766916"),
      Seq("value" -> "5202020208")
    ),
    Screen(
      "incorporated in the UK question",
      ControllingBodyIsUkIncorporatedPage,
      Corporatebody,
      stored(ControllingBodyIsUkIncorporatedPage, true),
      () => routes.ControllingBodyBusinessUKIncorporatedController.onSubmit(),
      Seq("value" -> "true"),
      Seq("value" -> "false")
    ),
    Screen(
      "date of incorporation",
      ControllingBodyDateOfIncorporationPage,
      Corporatebody,
      stored(ControllingBodyDateOfIncorporationPage, LocalDate.of(2000, 1, 1)),
      () => routes.DateOfIncorporationController.onSubmit(),
      date(LocalDate.of(2000, 1, 1)),
      date(LocalDate.of(2001, 1, 1))
    ),
    Screen(
      "company registration number",
      ControllingBodyCrnPage,
      Corporatebody,
      stored(ControllingBodyCrnPage, "12345678"),
      () => routes.ControllingBodyCompanyRegistrationNumberController.onSubmit(),
      Seq("value" -> "12345678"),
      Seq("value" -> "87654321")
    ),
    Screen(
      "country of incorporation",
      ControllingBodyCountryOfIncorporationPage,
      Corporatebody,
      stored(ControllingBodyCountryOfIncorporationPage, "France"),
      () => routes.ControllingBodyCountryOfIncorporationController.onSubmit(),
      Seq("controllingBodyCountryOfIncorporation" -> "France"),
      Seq("controllingBodyCountryOfIncorporation" -> "Spain")
    ),
    Screen(
      "foreign corporate reference",
      ControllingBodyForeignCorpRefPage,
      Corporatebody,
      stored(ControllingBodyForeignCorpRefPage, "12345678"),
      () => routes.ControllingBodyForeignCorpRefController.onSubmit(),
      Seq("value" -> "12345678"),
      Seq("value" -> "87654321")
    ),
    Screen(
      "add trading name question",
      ControllingBodyAddTradingNameYesNoPage,
      Corporatebody,
      stored(ControllingBodyAddTradingNameYesNoPage, true),
      () => routes.ControllingBodyAddTradingNameYesNoController.onSubmit(),
      Seq("value" -> "true"),
      Seq("value" -> "false")
    ),
    Screen(
      "trading name",
      ControllingBodyTradingNamePage,
      Corporatebody,
      stored(ControllingBodyTradingNamePage, "Trading Name"),
      () => routes.ControllingBodyTradingNameController.onSubmit(),
      Seq("controllingBodyTradingName" -> "Trading Name"),
      Seq("controllingBodyTradingName" -> "Other Trading Name")
    ),
    Screen(
      "add VAT registration number question",
      ControllingBodyVATScreenerPage,
      Corporatebody,
      stored(ControllingBodyVATScreenerPage, true),
      () => routes.ControllingBodyVATScreenerController.onSubmit(),
      Seq("value" -> "true"),
      Seq("value" -> "false")
    ),
    Screen(
      "VAT registration number",
      ControllingBodyVrnPage,
      Corporatebody,
      stored(ControllingBodyVrnPage, "353868127"),
      () => routes.ControllingBodyVatRegistrationNumberController.onSubmit(),
      Seq("value" -> "353868127"),
      Seq("value" -> "239088635")
    ),
    Screen(
      "contact numbers",
      ControllingBodyContactDetailsPage,
      Corporatebody,
      stored(ControllingBodyContactDetailsPage, ContactNumber(Some("01234567890"), None)),
      () => routes.ControllingBodyContactDetailsController.onSubmit(),
      Seq("phoneNumber" -> "01234567890", "mobileNumber" -> ""),
      Seq("phoneNumber" -> "01234567891", "mobileNumber" -> "")
    ),
    Screen(
      "add fax number question",
      ControllingBodyAddFaxNumberYesNoPage,
      Corporatebody,
      stored(ControllingBodyAddFaxNumberYesNoPage, true),
      () => routes.ControllingBodyAddFaxNumberYesNoController.onSubmit(),
      Seq("value" -> "true"),
      Seq("value" -> "false")
    ),
    Screen(
      "fax number",
      ControllingBodyFaxNumberPage,
      Corporatebody,
      stored(ControllingBodyFaxNumberPage, "01234567890"),
      () => routes.ControllingBodyFaxNumberController.onSubmit(),
      Seq("controllingBodyFaxNumber" -> "01234567890"),
      Seq("controllingBodyFaxNumber" -> "01234567891")
    ),
    Screen(
      "add email address question",
      ControllingBodyAddEmailAddressYesNoPage,
      Corporatebody,
      stored(ControllingBodyAddEmailAddressYesNoPage, true),
      () => routes.ControllingBodyAddEmailAddressYesNoController.onSubmit(),
      Seq("value" -> "true"),
      Seq("value" -> "false")
    ),
    Screen(
      "email address",
      ControllingBodyEmailPage,
      Corporatebody,
      stored(ControllingBodyEmailPage, "name@example.com"),
      () => routes.ControllingBodyEmailAddressController.onSubmit(),
      Seq("value" -> "name@example.com"),
      Seq("value" -> "other@example.com")
    )
  )

  // A navigator that records whether it was told that the answer changed. The overload that compares the answers before and after the submit
  // passes its result on to the overload recorded here.
  private class RecordingNavigator extends Navigator {
    var isPageChanged: Option[(Page, Boolean)] = None

    override def nextPage(page: Page, mode: Mode, userAnswers: UserAnswers, isPageChanged: Boolean): Call = {
      this.isPageChanged = Some(page -> isPageChanged)
      onwardRoute
    }
  }

  private def submit(screen: Screen, fields: Seq[(String, String)]): RecordingNavigator = {
    val navigator = new RecordingNavigator
    val repository = mock[SessionRepository]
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

  "The controlling body screens that the check page links to" - {

    screens.foreach { screen =>
      s"the ${screen.name} screen" - {

        "must tell the navigator that the answer is unchanged when the same answer is submitted" in {
          submit(screen, screen.sameAnswer).isPageChanged.value mustBe (screen.page -> false)
        }

        "must tell the navigator that the answer is changed when another answer is submitted" in {
          submit(screen, screen.otherAnswer).isPageChanged.value mustBe (screen.page -> true)
        }
      }
    }
  }
}
