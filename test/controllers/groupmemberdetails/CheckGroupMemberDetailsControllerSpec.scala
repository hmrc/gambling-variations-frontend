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

package controllers.groupmemberdetails

import base.SpecBase
import connectors.GamblingConnector
import models.UserAnswers
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify}
import org.scalatestplus.mockito.MockitoSugar
import pages.groupmemberdetails.{MemberDetailsBusinessNamePage, MemberDetailsDateOfJoiningPage}
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import viewmodels.checkAnswers.groupmemberdetails.CheckGroupMemberDetailsViewModel
import views.html.groupmemberdetails.CheckGroupMemberDetailsView

import java.time.LocalDate

class CheckGroupMemberDetailsControllerSpec extends SpecBase with MockitoSugar with GroupMemberDetailsHelper {

  private def checkUrl(index: String): String = routes.CheckGroupMemberDetailsController.onPageLoad(index).url

  private val userAnswers: UserAnswers =
    UserAnswers(mgdRegNumber)
      .set(MemberDetailsBusinessNamePage(newMemberIndex1), newMemberBusinessName1)
      .flatMap(_.set(MemberDetailsDateOfJoiningPage(newMemberIndex1), LocalDate.of(2026, 7, 27)))
      .flatMap(_.set(MemberDetailsBusinessNamePage(newMemberIndex2), newMemberBusinessName2))
      .success
      .value

  "CheckGroupMemberDetailsController" - {

    "must return OK and show the details of the new member with the given index" in {

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, checkUrl(newMemberIndex1.toString))
        val result = route(application, request).value
        val view = application.injector.instanceOf[CheckGroupMemberDetailsView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(CheckGroupMemberDetailsViewModel.from(userAnswers, newMemberIndex1))(request, messages(application)).toString
        contentAsString(result) must include(newMemberBusinessName1)
        contentAsString(result) must not include newMemberBusinessName2
      }
    }

    "must return OK for a new member without calling the backend when there is no session yet" in {

      val mockGamblingConnector = mock[GamblingConnector]
      val application = applicationBuilder(userAnswers = None)
        .overrides(bind[GamblingConnector].toInstance(mockGamblingConnector))
        .build()

      running(application) {
        val request = FakeRequest(GET, checkUrl(newMemberIndex1.toString))
        val result = route(application, request).value

        status(result) mustEqual OK
        verify(mockGamblingConnector, never()).getMemberDetails(any(), any())(any())
      }
    }

    "must redirect to page not found when the index is not a number, without calling the backend" in {

      val mockGamblingConnector = mock[GamblingConnector]
      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[GamblingConnector].toInstance(mockGamblingConnector))
        .build()

      running(application) {
        val request = FakeRequest(GET, checkUrl("abc"))
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.PageNotFoundController.onPageLoad().url
        verify(mockGamblingConnector, never()).getMemberDetails(any(), any())(any())
      }
    }
  }
}
