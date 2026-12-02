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

import models.requests.{DataRequest, OptionalDataRequest}
import play.api.mvc.ActionTransformer

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

// Hands the answers that one section loader has loaded on to the loader of another section, for a screen that shows
// data from both: `requireBusinessName andThen loadedAnswers andThen requireData`
class LoadedAnswersAction @Inject() (implicit val executionContext: ExecutionContext) extends ActionTransformer[DataRequest, OptionalDataRequest] {

  override protected def transform[A](request: DataRequest[A]): Future[OptionalDataRequest[A]] =
    Future.successful(OptionalDataRequest(request.request, request.mgdRegNum, Some(request.userAnswers)))
}
