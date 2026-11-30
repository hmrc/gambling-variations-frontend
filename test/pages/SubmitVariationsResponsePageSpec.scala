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

package pages

import models.UserAnswers
import models.submissions.SubmitVariationsResponse
import org.scalatest.TryValues
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.{JsPath, Json}

class SubmitVariationsResponsePageSpec extends AnyFreeSpec with Matchers with TryValues {

  private val backendResponse = SubmitVariationsResponse(
    acknowledgementReference = "MYREFSTRING1",
    submissionTimestamp      = "2026-11-26T16:01:15Z"
  )

  "SubmitVariationsResponsePage" - {
    "have the correct path" in {
      SubmitVariationsResponsePage.path mustEqual JsPath \ "submitVariationsResponse"
    }

    "have the correct toString value" in {
      SubmitVariationsResponsePage.toString mustBe "submitVariationsResponse"
    }
  }

  "must be stored as a flag" in {
    val answers = UserAnswers("id").set(SubmitVariationsResponsePage, backendResponse).success.value

    answers.get(SubmitVariationsResponsePage) mustBe Some(backendResponse)
    answers.modified.data mustBe Json.obj()
  }
}
