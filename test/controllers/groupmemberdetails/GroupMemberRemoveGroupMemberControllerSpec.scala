///*
// * Copyright 2026 HM Revenue & Customs
// *
// * Licensed under the Apache License, Version 2.0 (the "License");
// * you may not use this file except in compliance with the License.
// * You may obtain a copy of the License at
// *
// *     http://www.apache.org/licenses/LICENSE-2.0
// *
// * Unless required by applicable law or agreed to in writing, software
// * distributed under the License is distributed on an "AS IS" BASIS,
// * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// * See the License for the specific language governing permissions and
// * limitations under the License.
// */
//
//package controllers.groupmemberdetails
//
//import org.scalatestplus.mockito.MockitoSugar
//import base.SpecBase
//import controllers.businesscontactdetails.LoadedPartnerDetails
//import controllers.routes
//import forms.groupmemberdetails.GroupMemberRemoveGroupMemberFormProvider
//import models.{CheckMode, NormalMode, UserAnswers}
//import navigation.{FakeNavigator, Navigator}
//import org.mockito.ArgumentCaptor
//import org.mockito.ArgumentMatchers.any
//import org.mockito.Mockito.{never, verify}
//import org.scalatestplus.mockito.MockitoSugar
//import pages.partnerdetails.*
//import play.api.data.Form
//import play.api.inject.bind
//import play.api.libs.json.{JsArray, JsBoolean, JsObject, Json}
//import play.api.test.FakeRequest
//import play.api.test.Helpers.*
//import queries.NewPartnersQueryFlags
//import repositories.SessionRepository
//
//class GroupMemberRemoveGroupMemberControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {
//
//  val formProvider = new GroupMemberRemoveGroupMemberFormProvider()
//  val form: Form[Boolean] = formProvider()
//
//  val testBusinessName = "Partner Company Ltd"
//
//  lazy val removePartnerYesNoRouteExistingPartners: String =
//    controllers.partnerdetails.routes.GroupMemberRemoveGroupMemberController
//      .onPageLoad(businessNumber1, CheckMode)
//      .url
//
//  lazy val removePartnerYesNoRouteNewPartners: String =
//    controllers.partnerdetails.routes.GroupMemberRemoveGroupMemberController
//      .onPageLoad(newPartnersIndex1.toString, NormalMode)
//      .url
//
//  lazy val deleteDateRoute: String =
//    controllers.partnerdetails.routes.PartnerDetailsDeleteDateController.onPageLoad().url
//
//  private def systemErrorUrl: String = routes.SystemErrorController.onPageLoad().url
//
//  lazy val partnerDetailsControllerRoute: String =
//    controllers.partnerdetails.routes.PartnerDetailsController.onPageLoad(None).url
//
//  val userAnswersExistingPartners: UserAnswers = userAnswersPartnerDetailsExistingPartners
//    .set(PartnerDetailsBusinessNamePage(businessNumber1), testBusinessName)
//    .success
//    .value
//
////  val userAnswersNewPartners: UserAnswers = userAnswersPartnerDetailsNewPartners
////    .set(PartnerDetailsBusinessNamePage(newPartnersIndex1), testBusinessName)
////    .success
////    .value
//
//  private def newPartnersIn(userAnswers: UserAnswers): Seq[JsObject] =
//    (userAnswers.data \ "newPartnersSection").asOpt[JsArray].map(_.value.toSeq.map(_.as[JsObject])).getOrElse(Seq.empty)
//
//  "groupMember" - {
//    "GroupMemberRemoveGroupMember Controller" - {
//
//      "must return OK and the correct view for a GET" in {
//
//        val application = applicationBuilder(userAnswers = Some(userAnswersExistingPartners)).build()
//
//        running(application) {
//          val request = FakeRequest(GET, removePartnerYesNoRouteExistingPartners)
//
//          val result = route(application, request).value
//
//          val view = application.injector.instanceOf[PartnerDetailsRemovePartnerYesNoView]
//
//          status(result) mustEqual OK
//          contentAsString(result) mustEqual view(form, businessNumber1, CheckMode, testBusinessName)(request, messages(application)).toString
//        }
//      }
//
//      "must populate the view correctly when the question has previously been answered" in {
//
//        val userAnswersAnswered: UserAnswers =
//          userAnswersExistingPartners
//            .set(PartnerDetailsRemovePartnerYesNoPage(businessNumber1), true)
//            .success
//            .value
//
//        val application = applicationBuilder(userAnswers = Some(userAnswersAnswered)).build()
//
//        running(application) {
//          val request = FakeRequest(GET, removePartnerYesNoRouteExistingPartners)
//
//          val view = application.injector.instanceOf[PartnerDetailsRemovePartnerYesNoView]
//
//          val result = route(application, request).value
//
//          status(result) mustEqual OK
//          contentAsString(result) mustEqual view(form.fill(true), businessNumber1, CheckMode, testBusinessName)(request,
//                                                                                                                messages(application)
//                                                                                                               ).toString
//        }
//      }
//
//      "must use the sole proprietor's name when there is no business name" in {
//
//        val userAnswersSoleProprietor: UserAnswers = {
//          val withoutBusinessName =
//            userAnswersExistingPartners.remove(PartnerDetailsBusinessNamePage(businessNumber1)).success.value
//
//          LoadedPartnerDetails(
//            withoutBusinessName.id,
//            withoutBusinessName.data.deepMerge(
//              Json.obj(
//                "partnersSection" -> Json.obj(
//                  businessNumber1 -> Json.obj(
//                    "partnerDetailsSoleProprietor" -> Json.obj(
//                      "title"     -> "Ms",
//                      "firstName" -> "PartnerFirst1",
//                      "lastName"  -> "PartnerLast1"
//                    )
//                  )
//                )
//              )
//            ),
//            ExistingPartnerDetailsSection
//          )
//        }
//
//        val expectedName =
//          userAnswersSoleProprietor.get(PartnerDetailsSoleProprietorPage(businessNumber1)).value.fullName
//
//        val application = applicationBuilder(userAnswers = Some(userAnswersSoleProprietor)).build()
//
//        running(application) {
//          val request = FakeRequest(GET, removePartnerYesNoRouteExistingPartners)
//
//          val result = route(application, request).value
//
//          val view = application.injector.instanceOf[PartnerDetailsRemovePartnerYesNoView]
//
//          status(result) mustEqual OK
//          contentAsString(result) mustEqual view(form, businessNumber1, CheckMode, expectedName)(request, messages(application)).toString
//        }
//      }
//
//      "must redirect to SystemError for a GET when the partner has no name" in {
//
//        val userAnswersNoName: UserAnswers =
//          userAnswersExistingPartners.remove(PartnerDetailsBusinessNamePage(businessNumber1)).success.value
//
//        val application = applicationBuilder(userAnswers = Some(userAnswersNoName)).build()
//
//        running(application) {
//          val request = FakeRequest(GET, removePartnerYesNoRouteExistingPartners)
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//          redirectLocation(result).value mustEqual systemErrorUrl
//        }
//      }
//
//      "must save the chosen partner and redirect to the delete date page when yes is submitted" in {
//
//        val mockSessionRepository = savingSessionRepository
//
//        val application =
//          applicationBuilder(userAnswers = Some(userAnswersExistingPartners))
//            .overrides(
//              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
//              bind[SessionRepository].toInstance(mockSessionRepository)
//            )
//            .build()
//
//        running(application) {
//
//          val expectedAnswers =
//            userAnswersExistingPartners
//              .set(PartnerDetailsChosenPartnerToRemovePage, businessNumber1)
//              .success
//              .value
//
//          val request =
//            FakeRequest(POST, removePartnerYesNoRouteExistingPartners)
//              .withFormUrlEncodedBody(("value", "true"))
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//          redirectLocation(result).value mustEqual partnerDetailsControllerRoute
//          verify(mockSessionRepository).set(expectedAnswers)
//        }
//      }
//
//      "must redirect to the next page without saving when no is submitted" in {
//
//        val mockSessionRepository = savingSessionRepository
//
//        val application =
//          applicationBuilder(userAnswers = Some(userAnswersExistingPartners))
//            .overrides(
//              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
//              bind[SessionRepository].toInstance(mockSessionRepository)
//            )
//            .build()
//
//        running(application) {
//          val request =
//            FakeRequest(POST, removePartnerYesNoRouteExistingPartners)
//              .withFormUrlEncodedBody(("value", "false"))
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//          redirectLocation(result).value mustEqual partnerDetailsControllerRoute
//          verify(mockSessionRepository, never()).set(any())
//        }
//      }
//
//      "must return a Bad Request and errors when invalid data is submitted" in {
//
//        val application = applicationBuilder(userAnswers = Some(userAnswersExistingPartners)).build()
//
//        running(application) {
//          val request =
//            FakeRequest(POST, removePartnerYesNoRouteExistingPartners)
//              .withFormUrlEncodedBody(("value", ""))
//
//          val boundForm = form.bind(Map("value" -> ""))
//
//          val view = application.injector.instanceOf[PartnerDetailsRemovePartnerYesNoView]
//
//          val result = route(application, request).value
//
//          status(result) mustEqual BAD_REQUEST
//          contentAsString(result) mustEqual view(boundForm, businessNumber1, CheckMode, testBusinessName)(request, messages(application)).toString
//        }
//      }
//
//      "must redirect to SystemError for a POST when the partner has no name" in {
//
//        val userAnswersNoName: UserAnswers =
//          userAnswersExistingPartners.remove(PartnerDetailsBusinessNamePage(businessNumber1)).success.value
//
//        val application = applicationBuilder(userAnswers = Some(userAnswersNoName)).build()
//
//        running(application) {
//          val request =
//            FakeRequest(POST, removePartnerYesNoRouteExistingPartners)
//              .withFormUrlEncodedBody(("value", "true"))
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//          redirectLocation(result).value mustEqual systemErrorUrl
//        }
//      }
//
//      "must redirect to SystemError for a GET if no existing data is found" in {
//
//        val application = applicationBuilder(userAnswers = None).build()
//
//        running(application) {
//          val request = FakeRequest(GET, removePartnerYesNoRouteExistingPartners)
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//          redirectLocation(result).value mustEqual systemErrorUrl
//        }
//      }
//
//      "must redirect to SystemError for a POST if no existing data is found" in {
//
//        val application = applicationBuilder(userAnswers = None).build()
//
//        running(application) {
//          val request =
//            FakeRequest(POST, removePartnerYesNoRouteExistingPartners)
//              .withFormUrlEncodedBody(("value", "true"))
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//          redirectLocation(result).value mustEqual systemErrorUrl
//        }
//      }
//    }
//  }
//
//  "newPartners" - {
//    val twoNewPartners: UserAnswers =
//      LoadedPartnerDetails(
//        mgdRegNumber,
//        cleanedDataNewPartners() ++ Json.obj(
//          "newPartnersSection" -> Json.arr(
//            Json.obj("partnerDetailsBusinessName" -> "First Partner Ltd"),
//            Json.obj("partnerDetailsBusinessName" -> "Second Partner Ltd")
//          )
//        ),
//        ExistingPartnerDetailsSection,
//        NewPartnerDetailsSection
//      )
//
//    "GroupMemeberRemoveGroupMemeber Controller" - {
//
//      "must return OK and the correct view for a GET" in {
//
//        val application = applicationBuilder(userAnswers = Some(userAnswersNewPartners)).build()
//
//        running(application) {
//          val request = FakeRequest(GET, removeGroupMemeberRouteNewPartners)
//
//          val result = route(application, request).value
//
//          val view = application.injector.instanceOf[GroupMemeberRemoveGroupMemeberView]
//
//          status(result) mustEqual OK
//          contentAsString(result) mustEqual view(form, businessPartnerNumber1, NormalMode, testBusinessName)(request, messages(application)).toString
//        }
//      }
//
//      "must delete the new group member and redirect to the next page when yes is submitted" in {
//
//        val mockSessionRepository = savingSessionRepository
//
//        val application =
//          applicationBuilder(userAnswers = Some(userAnswersNewPartners))
//            .overrides(
//              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
//              bind[SessionRepository].toInstance(mockSessionRepository)
//            )
//            .build()
//
//        running(application) {
//          val request =
//            FakeRequest(POST, removePartnerYesNoRouteNewPartners)
//              .withFormUrlEncodedBody(("value", "true"))
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//          redirectLocation(result).value mustEqual partnerDetailsControllerRoute
//
//          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
//          verify(mockSessionRepository).set(captor.capture())
//          val saved = captor.getValue
//
//          newPartnersIn(saved).size mustEqual newPartnersIn(userAnswersNewPartners).size - 1
//          saved.get(PartnerDetailsChosenPartnerToRemovePage) mustBe None
//        }
//      }
//
//      "must shift later new partners down when an earlier one is deleted" in {
//
//        val mockSessionRepository = savingSessionRepository
//
//        val application =
//          applicationBuilder(userAnswers = Some(twoNewPartners))
//            .overrides(
//              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
//              bind[SessionRepository].toInstance(mockSessionRepository)
//            )
//            .build()
//
//        running(application) {
//          val request =
//            FakeRequest(
//              POST,
//              controllers.partnerdetails.routes.PartnerDetailsRemovePartnerYesNoController.onPageLoad("0", NormalMode).url
//            ).withFormUrlEncodedBody(("value", "true"))
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//
//          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
//          verify(mockSessionRepository).set(captor.capture())
//          val saved = captor.getValue
//
//          newPartnersIn(saved).size mustEqual 1
//          saved.get(PartnerDetailsBusinessNamePage(0)).value mustEqual "Second Partner Ltd"
//        }
//      }
//
//      "must redirect to the next page without deleting when no is submitted" in {
//
//        val mockSessionRepository = savingSessionRepository
//
//        val application =
//          applicationBuilder(userAnswers = Some(userAnswersNewPartners))
//            .overrides(
//              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
//              bind[SessionRepository].toInstance(mockSessionRepository)
//            )
//            .build()
//
//        running(application) {
//          val request =
//            FakeRequest(POST, removePartnerYesNoRouteNewPartners)
//              .withFormUrlEncodedBody(("value", "false"))
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//          redirectLocation(result).value mustEqual partnerDetailsControllerRoute
//          verify(mockSessionRepository, never()).set(any())
//        }
//      }
//
//      "must redirect to SystemError when the new partner does not exist" in {
//
//        val application = applicationBuilder(userAnswers = Some(userAnswersNewPartners)).build()
//
//        running(application) {
//          val request =
//            FakeRequest(
//              POST,
//              controllers.partnerdetails.routes.PartnerDetailsRemovePartnerYesNoController.onPageLoad("99", NormalMode).url
//            ).withFormUrlEncodedBody(("value", "true"))
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//          redirectLocation(result).value mustEqual systemErrorUrl
//        }
//      }
//
//      "must populate the view correctly when the question has previously been answered" in {
//
//        val answered =
//          userAnswersNewPartners.set(PartnerDetailsRemovePartnerYesNoPage(newPartnersIndex1), true).success.value
//
//        val application = applicationBuilder(userAnswers = Some(answered)).build()
//
//        running(application) {
//          val request = FakeRequest(GET, removePartnerYesNoRouteNewPartners)
//          val view = application.injector.instanceOf[PartnerDetailsRemovePartnerYesNoView]
//          val result = route(application, request).value
//
//          status(result) mustEqual OK
//          contentAsString(result) mustEqual
//            view(form.fill(true), newPartnersIndex1.toString, NormalMode, testBusinessName)(request, messages(application)).toString
//        }
//      }
//
//      "must use the sole proprietor's name when there is no business name" in {
//
//        val soleProp: UserAnswers =
//          LoadedPartnerDetails(
//            mgdRegNumber,
//            cleanedDataNewPartners() ++ Json.obj(
//              "newPartnersSection" -> Json.arr(
//                Json.obj(
//                  "partnerDetailsSoleProprietor" -> Json.obj(
//                    "title"     -> "Ms",
//                    "firstName" -> "NewFirst",
//                    "lastName"  -> "NewLast"
//                  )
//                )
//              )
//            ),
//            ExistingPartnerDetailsSection,
//            NewPartnerDetailsSection
//          )
//
//        val expectedName = soleProp.get(PartnerDetailsSoleProprietorPage(0)).value.fullName
//        val application = applicationBuilder(userAnswers = Some(soleProp)).build()
//
//        running(application) {
//          val request = FakeRequest(GET, controllers.partnerdetails.routes.PartnerDetailsRemovePartnerYesNoController.onPageLoad("0", NormalMode).url)
//          val view = application.injector.instanceOf[PartnerDetailsRemovePartnerYesNoView]
//          val result = route(application, request).value
//
//          status(result) mustEqual OK
//          contentAsString(result) mustEqual view(form, "0", NormalMode, expectedName)(request, messages(application)).toString
//        }
//      }
//
//      "must redirect to SystemError for a GET when the new partner does not exist" in {
//
//        val application = applicationBuilder(userAnswers = Some(userAnswersNewPartners)).build()
//
//        running(application) {
//          val request = FakeRequest(
//            GET,
//            controllers.partnerdetails.routes.PartnerDetailsRemovePartnerYesNoController.onPageLoad("99", NormalMode).url
//          )
//
//          val result = route(application, request).value
//
//          status(result) mustEqual SEE_OTHER
//          redirectLocation(result).value mustEqual systemErrorUrl
//        }
//      }
//
//      "must return a Bad Request and errors when invalid data is submitted" in {
//
//        val application = applicationBuilder(userAnswers = Some(userAnswersNewPartners)).build()
//
//        running(application) {
//          val request =
//            FakeRequest(POST, removePartnerYesNoRouteNewPartners)
//              .withFormUrlEncodedBody(("value", ""))
//
//          val boundForm = form.bind(Map("value" -> ""))
//          val view = application.injector.instanceOf[PartnerDetailsRemovePartnerYesNoView]
//          val result = route(application, request).value
//
//          status(result) mustEqual BAD_REQUEST
//          contentAsString(result) mustEqual
//            view(boundForm, newPartnersIndex1.toString, NormalMode, testBusinessName)(request, messages(application)).toString
//        }
//      }
//
//      "must remove the matching flag when a new partner is deleted" in {
//
//        val withFlags =
//          twoNewPartners
//            .set(NewPartnersQueryFlags, JsArray(Seq(JsBoolean(true), JsBoolean(false))))
//            .success
//            .value
//
//        val mockSessionRepository = savingSessionRepository
//
//        val application =
//          applicationBuilder(userAnswers = Some(withFlags))
//            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
//            .build()
//
//        running(application) {
//          val request =
//            FakeRequest(
//              POST,
//              controllers.partnerdetails.routes.PartnerDetailsRemovePartnerYesNoController.onPageLoad("0", NormalMode).url
//            ).withFormUrlEncodedBody(("value", "true"))
//
//          status(route(application, request).value) mustEqual SEE_OTHER
//
//          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
//          verify(mockSessionRepository).set(captor.capture())
//
//          captor.getValue.get(NewPartnersQueryFlags).value mustEqual JsArray(Seq(JsBoolean(false)))
//        }
//      }
//
//    }
//  }
//}
