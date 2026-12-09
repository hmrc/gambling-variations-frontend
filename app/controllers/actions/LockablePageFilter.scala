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

package controllers.actions

import models.requests.DataRequest
import pages.LockablePage
import play.api.mvc.Results.Redirect
import play.api.mvc.{ActionFilter, Result}

import scala.concurrent.{ExecutionContext, Future}

/** Keeps the user away from a screen that changes a locked value, also when its URL is entered directly. The user is shown the page not found, as for
  * a screen that does not exist.
  */
object LockablePageFilter {

  def apply(page: LockablePage[?])(implicit ec: ExecutionContext): ActionFilter[DataRequest] =
    new ActionFilter[DataRequest] {

      override protected def executionContext: ExecutionContext = ec

      override protected def filter[A](request: DataRequest[A]): Future[Option[Result]] =
        Future.successful(
          Option.when(page.isLocked(request.userAnswers))(Redirect(controllers.routes.PageNotFoundController.onPageLoad()))
        )
    }
}
