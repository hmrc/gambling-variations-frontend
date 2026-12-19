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
import controllers.groupmemberdetails.routes.GroupMemberDetailsListController
import forms.groupmemberdetails.AddAnotherGroupMemberFormProvider
import models.UserAnswers
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify}
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import viewmodels.checkAnswers.groupmemberdetails.GroupMemberDetailsListViewModel
import viewmodels.checkAnswers.groupmemberdetails.GroupMemberDetailsListViewModelSpec.{loaded, member}
import views.html.groupmemberdetails.GroupMemberDetailsListView

import java.time.{Clock, Instant, LocalDate, ZoneOffset}

class GroupMemberDetailsListControllerSpec extends SpecBase with MockitoSugar {

  private val today = LocalDate.of(2026, 12, 18)
  private val clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC)

  private val form = new AddAnotherGroupMemberFormProvider()()

  // The prefix of the routes is set when an application is built, so the URLs are read only after that
  private def pageLoadUrl = GroupMemberDetailsListController.onPageLoad().url
  private def submitUrl = GroupMemberDetailsListController.onSubmit().url

  private val threeMembers: UserAnswers =
    loaded(member("1", "Alpha Ltd", isRep = true), member("2", "Bravo Ltd"), member("3", "Charlie Ltd", left = Some(today.plusDays(1))))

  // The list is already loaded, so the backend must not be asked for it again
  private def application(answers: UserAnswers, maxGroupMembers: Int = 100) = {
    val connector = mock[GamblingConnector]
    val app = applicationBuilder(userAnswers = Some(answers))
      .configure("group-member-details.max-group-members" -> maxGroupMembers)
      .overrides(bind[Clock].toInstance(clock), bind[GamblingConnector].toInstance(connector))
      .build()
    (app, connector)
  }

  "GroupMemberDetailsListController" - {

    "must return OK and the list of members on a GET" in {

      val (app, connector) = application(threeMembers)

      running(app) {
        val request = FakeRequest(GET, pageLoadUrl)
        val result = route(app, request).value
        val view = app.injector.instanceOf[GroupMemberDetailsListView]

        status(result) mustBe OK
        contentAsString(result) mustBe view(form, GroupMemberDetailsListViewModel(threeMembers, today, 100))(request, messages(app)).toString
        verify(connector, never()).getGroupMembers(any())(using any())
      }
    }

    "must return a Bad Request and errors when nothing is selected" in {

      val (app, _) = application(threeMembers)

      running(app) {
        val request = FakeRequest(POST, submitUrl).withFormUrlEncodedBody("value" -> "")
        val result = route(app, request).value
        val view = app.injector.instanceOf[GroupMemberDetailsListView]

        status(result) mustBe BAD_REQUEST
        contentAsString(result) mustBe
          view(form.bind(Map("value" -> "")), GroupMemberDetailsListViewModel(threeMembers, today, 100))(request, messages(app)).toString
      }
    }

    Seq(true, false).foreach { answer =>
      s"must redirect to the placeholder when the answer is $answer" in {

        val (app, _) = application(threeMembers)

        running(app) {
          val request = FakeRequest(POST, submitUrl).withFormUrlEncodedBody("value" -> answer.toString)
          val result = route(app, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe "#"
        }
      }
    }

    "must redirect to the placeholder without an answer when the group cannot take another member" in {

      val (app, _) = application(threeMembers, maxGroupMembers = 2)

      running(app) {
        val request = FakeRequest(POST, submitUrl)
        val result = route(app, request).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe "#"
      }
    }
  }
}
