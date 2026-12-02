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
import forms.controllingbody.ControllingBodyNotProvidedYesNoFormProvider
import models.{BusinessType, NormalMode, SoleProprietorName, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import controllers.actions.ControllingBodyDetailsDataRequiredActionSpec.correspondenceSection
import pages.BusinessTypePage
import pages.businessname.{BusinessNamePage, BusinessNameSection, SoleProprietorPage}
import pages.controllingbody.{ControllingBodyDetailsPages, ControllingBodyIsRepMemSameAsCbPage, ControllingBodyNotProvidedYesNoPage, ControllingBodySection}
import play.api.inject.bind
import play.api.libs.json.{JsNull, JsValue, Json}
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.controllingbody.ControllingBodyNotProvidedYesNoView

import java.time.Instant
import scala.concurrent.Future

class ControllingBodyNotProvidedYesNoControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute = Call("GET", "/foo")

  val formProvider = new ControllingBodyNotProvidedYesNoFormProvider()
  val form = formProvider()

  lazy val controllingBodyNotProvidedYesNoRoute =
    controllers.controllingbody.routes.ControllingBodyNotProvidedYesNoController.onPageLoad().url

  private val representativeMemberName = "Representative Member Ltd"

  // The question names the representative member, whose name is loaded by the Business Name section
  private def withRepresentativeMember(answers: UserAnswers, businessType: BusinessType = BusinessType.Corporatebody): UserAnswers =
    (for {
      answers <- answers.withSectionLoaded(BusinessNameSection, Instant.EPOCH).setOriginal(BusinessTypePage, businessType)
      answers <- businessType match {
                   case BusinessType.Soleproprietor =>
                     answers.setOriginal(SoleProprietorPage, SoleProprietorName("Mrs", "Jane", Some("Mary"), "Smith"))
                   case _ => answers.setOriginal(BusinessNamePage, representativeMemberName)
                 }
    } yield answers).success.value

  private val controllingBody =
    LoadedControllingBody(userAnswersId,
                          Json.obj(
                            "controllingBodyDetails" -> Json.obj(
                              "businessName" -> "abc"
                            )
                          )
                         )

  private val baseAnswers = withRepresentativeMember(controllingBody)

  "ControllingBodyNotProvidedYesNoController Controller" - {

    "must return OK and the correct view for a GET" in {

      val application =
        applicationBuilder(userAnswers = Some(baseAnswers)).build()

      running(application) {
        val request =
          FakeRequest(GET, controllingBodyNotProvidedYesNoRoute)

        val result =
          route(application, request).value

        val view =
          application.injector.instanceOf[ControllingBodyNotProvidedYesNoView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(
            form,
            NormalMode,
            representativeMemberName
          )(request, messages(application)).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers =
        baseAnswers.set(ControllingBodyNotProvidedYesNoPage, true).success.value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request =
          FakeRequest(GET, controllingBodyNotProvidedYesNoRoute)

        val view =
          application.injector.instanceOf[ControllingBodyNotProvidedYesNoView]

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

    "must name a representative member that is a sole proprietor by its full name" in {

      val application =
        applicationBuilder(userAnswers = Some(withRepresentativeMember(controllingBody, BusinessType.Soleproprietor))).build()

      running(application) {
        val request = FakeRequest(GET, controllingBodyNotProvidedYesNoRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[ControllingBodyNotProvidedYesNoView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, NormalMode, "Mrs Jane Mary Smith")(request, messages(application)).toString
      }
    }

    Seq(GET, POST).foreach { method =>
      s"must redirect to the system error page for a $method when the representative member has no name" in {

        val noRepresentativeMemberName = controllingBody.withSectionLoaded(BusinessNameSection, Instant.EPOCH)
        val mockSessionRepository = mock[SessionRepository]

        val application =
          applicationBuilder(userAnswers = Some(noRepresentativeMemberName))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request = FakeRequest(method, controllingBodyNotProvidedYesNoRoute).withFormUrlEncodedBody(("value", "true"))

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.SystemErrorController.onPageLoad().url
          verify(mockSessionRepository, never()).set(any())
        }
      }
    }

    "must redirect to the next page when true is submitted" in {

      val mockSessionRepository =
        mock[SessionRepository]

      when(mockSessionRepository.set(any()))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(baseAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, controllingBodyNotProvidedYesNoRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must redirect to the next page when false is submitted" in {

      val mockSessionRepository =
        mock[SessionRepository]

      when(mockSessionRepository.set(any()))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(baseAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, controllingBodyNotProvidedYesNoRoute)
            .withFormUrlEncodedBody(("value", "false"))

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "when the representative member is chosen as the controlling body" - {

      // A controlling body of its own with every detail the section holds, as loaded from the backend
      val loadedAnswers = withRepresentativeMember(
        LoadedControllingBody(
          userAnswersId,
          Json.obj(
            "controllingBodyDetails" -> (Json.obj(
              "isRepMemSameAsCb"       -> false,
              "typeOfControllingBody"  -> 1,
              "businessPartnerNumber"  -> "0100053091",
              "dateOfJoining"          -> "2013-02-01",
              "dateOfLeaving"          -> "2023-03-01",
              "soleProprietor"         -> Json.obj("title" -> "Mx", "firstName" -> "First", "lastName" -> "Last"),
              "businessName"           -> "abc",
              "tradingName"            -> "Trading name",
              "dateOfBirth"            -> "1998-06-24",
              "nino"                   -> "AB123456C",
              "isUkIncorporated"       -> false,
              "dateOfIncorporation"    -> "2020-02-15",
              "crn"                    -> "12345678",
              "countryOfIncorporation" -> "Spain",
              "foreignCorporateRef"    -> "foreignCorporateRef",
              "utr"                    -> "5202020208",
              "vrn"                    -> "127207785"
            ) ++ correspondenceSection)
          )
        )
      )

      def submit(value: Boolean): UserAnswers = {
        val mockSessionRepository = mock[SessionRepository]
        when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

        val application =
          applicationBuilder(userAnswers = Some(loadedAnswers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {
          val result =
            route(application, FakeRequest(POST, controllingBodyNotProvidedYesNoRoute).withFormUrlEncodedBody(("value", value.toString))).value

          status(result) mustEqual SEE_OTHER
          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSessionRepository).set(captor.capture())
          captor.getValue
        }
      }

      "must have every page of the details loaded in the fixture" in {
        ControllingBodyDetailsPages.all.filterNot(page => loadedAnswers.original.get[JsValue](page.path).isDefined) mustBe empty
      }

      "must record the representative member as the controlling body and remove the details of the current one on yes" in {
        val savedAnswers = submit(true)

        savedAnswers.get(ControllingBodyIsRepMemSameAsCbPage).value mustBe true
        ControllingBodyDetailsPages.all.filter(page => page.path.asSingleJson(savedAnswers.data).isDefined) mustBe empty

        // The details loaded from the backend stay in the original answers, and each removal is asserted over them
        val changes = savedAnswers.changes(ControllingBodySection)
        ControllingBodyDetailsPages.all.foreach { page =>
          savedAnswers.original.get[JsValue](page.path) mustBe defined
          page.path.asSingleJson(changes).toOption.value mustBe JsNull
        }
      }

      "must keep the current controlling body and its details on no" in {
        val savedAnswers = submit(false)

        savedAnswers.get(ControllingBodyIsRepMemSameAsCbPage).value mustBe false
        savedAnswers.changes(ControllingBodySection) mustBe Json.obj()
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application =
        applicationBuilder(userAnswers = Some(baseAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, controllingBodyNotProvidedYesNoRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm =
          form.bind(Map("value" -> ""))

        val view =
          application.injector.instanceOf[ControllingBodyNotProvidedYesNoView]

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
