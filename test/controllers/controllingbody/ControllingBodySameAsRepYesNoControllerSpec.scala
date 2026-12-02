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
import forms.controllingbody.ControllingBodySameAsRepYesNoFormProvider
import models.{BusinessType, NormalMode, SoleProprietorName, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.BusinessTypePage
import pages.businessname.{BusinessNamePage, BusinessNameSection, SoleProprietorPage}
import pages.controllingbody.{ControllingBodyIsRepMemSameAsCbPage, ControllingBodySameAsRepYesNoPage}
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.controllingbody.ControllingBodySameAsRepYesNoView

import java.time.Instant
import scala.concurrent.Future

class ControllingBodySameAsRepYesNoControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute = Call("GET", "/foo")

  val formProvider = new ControllingBodySameAsRepYesNoFormProvider()
  val form = formProvider()

  lazy val controllingBodySameAsRepYesNoRoute: String = routes.ControllingBodySameAsRepYesNoController.onPageLoad().url

  private val representativeMemberName = "Representative Member Ltd"

  // The representative member holds the registration, so its name is loaded by the Business Name section. A controlling
  // body that is the representative member has no details in the controlling body section.
  private def answersWith(isRepMemSameAsCb: Option[Boolean], businessType: BusinessType = BusinessType.Corporatebody): UserAnswers = {
    val loaded = LoadedControllingBody(userAnswersId).withSectionLoaded(BusinessNameSection, Instant.EPOCH)
    (for {
      answers <- loaded.setOriginal(BusinessTypePage, businessType)
      answers <- businessType match {
                   case BusinessType.Soleproprietor =>
                     answers.setOriginal(SoleProprietorPage, SoleProprietorName("Mrs", "Jane", Some("Mary"), "Smith"))
                   case _ => answers.setOriginal(BusinessNamePage, representativeMemberName)
                 }
      answers <- answers.setOriginalIfDefined(ControllingBodyIsRepMemSameAsCbPage, isRepMemSameAsCb)
    } yield answers).success.value
  }

  private val repMemSameAnswers = answersWith(Some(true))

  private val repMemDifferentAnswers = answersWith(Some(false))

  private val noRepresentativeMemberName =
    LoadedControllingBody(userAnswersId)
      .withSectionLoaded(BusinessNameSection, Instant.EPOCH)
      .setOriginal(ControllingBodyIsRepMemSameAsCbPage, true)
      .success
      .value

  private def submit(answers: UserAnswers, value: String): (SessionRepository, Int, Option[String]) = {
    val mockSessionRepository = mock[SessionRepository]
    when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

    val application =
      applicationBuilder(userAnswers = Some(answers))
        .overrides(
          bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

    running(application) {
      val result = route(application, FakeRequest(POST, controllingBodySameAsRepYesNoRoute).withFormUrlEncodedBody(("value", value))).value
      (mockSessionRepository, status(result), redirectLocation(result))
    }
  }

  "ControllingBodySameAsRepYesNoController Controller" - {

    "must return OK and the correct view for a GET, with the name of the representative member" in {

      val application =
        applicationBuilder(userAnswers = Some(repMemSameAnswers)).build()

      running(application) {
        val request =
          FakeRequest(GET, controllingBodySameAsRepYesNoRoute)

        val result =
          route(application, request).value

        val view =
          application.injector.instanceOf[ControllingBodySameAsRepYesNoView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(
            form,
            NormalMode,
            representativeMemberName
          )(request, messages(application)).toString
      }
    }

    "must show the full name of a representative member that is a sole proprietor" in {

      val application =
        applicationBuilder(userAnswers = Some(answersWith(Some(true), BusinessType.Soleproprietor))).build()

      running(application) {
        val request = FakeRequest(GET, controllingBodySameAsRepYesNoRoute)
        val result = route(application, request).value
        val view = application.injector.instanceOf[ControllingBodySameAsRepYesNoView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, NormalMode, "Mrs Jane Mary Smith")(request, messages(application)).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {
      val userAnswers =
        repMemSameAnswers.set(ControllingBodySameAsRepYesNoPage, true).success.value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request =
          FakeRequest(GET, controllingBodySameAsRepYesNoRoute)

        val view =
          application.injector.instanceOf[ControllingBodySameAsRepYesNoView]

        val result =
          route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(
            form.fill(true),
            NormalMode,
            representativeMemberName
          )(request, messages(application)).toString
      }
    }

    Seq(true, false).foreach { answer =>
      s"must save the answer $answer and redirect to the next page, leaving the representative member as the controlling body" in {
        val (repository, resultStatus, location) = submit(repMemSameAnswers, answer.toString)

        resultStatus mustEqual SEE_OTHER
        location.value mustEqual onwardRoute.url

        val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(repository).set(captor.capture())
        captor.getValue.get(ControllingBodySameAsRepYesNoPage).value mustEqual answer
        // A new controlling body is only recorded when its details are confirmed on the check answers page
        captor.getValue.get(ControllingBodyIsRepMemSameAsCbPage).value mustEqual true
      }
    }

    "must redirect to ControllingBodyChangeScreenerController if the representative member is not the controlling body" in {

      val application =
        applicationBuilder(userAnswers = Some(repMemDifferentAnswers)).build()

      running(application) {
        val request =
          FakeRequest(GET, controllingBodySameAsRepYesNoRoute)

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.controllingbody.routes.ControllingBodyChangeScreenerController.onPageLoad().url
      }
    }

    "must redirect to SystemError for a GET when the controlling body flag is missing" in {

      val application = applicationBuilder(userAnswers = Some(answersWith(None))).build()

      running(application) {
        val result = route(application, FakeRequest(GET, controllingBodySameAsRepYesNoRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to SystemError for a GET when the representative member has no name" in {

      val application = applicationBuilder(userAnswers = Some(noRepresentativeMemberName)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, controllingBodySameAsRepYesNoRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
      }
    }

    "must redirect to SystemError for a POST when the representative member has no name" in {
      val (repository, resultStatus, location) = submit(noRepresentativeMemberName, "true")

      resultStatus mustEqual SEE_OTHER
      location.value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
      verify(repository, never()).set(any())
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application =
        applicationBuilder(userAnswers = Some(repMemSameAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, controllingBodySameAsRepYesNoRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm =
          form.bind(Map("value" -> ""))

        val view =
          application.injector.instanceOf[ControllingBodySameAsRepYesNoView]

        val result =
          route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual
          view(
            boundForm,
            NormalMode,
            representativeMemberName
          )(request, messages(application)).toString
      }
    }

  }
}
