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

package pages.controllingbody

import base.SpecBase
import controllers.controllingbody.LoadedControllingBody
import models.BusinessType.Corporatebody
import models.UserAnswers
import pages.QuestionPage
import play.api.libs.json.JsPath

class ControllingBodyIsUkIncorporatedPageSpec extends SpecBase {

  private val ukIncorporation = Set[QuestionPage[?]](ControllingBodyDateOfIncorporationPage, ControllingBodyCrnPage)
  private val foreignIncorporation = Set[QuestionPage[?]](ControllingBodyCountryOfIncorporationPage, ControllingBodyForeignCorpRefPage)

  private val loaded = LoadedControllingBody.withEveryDetail(userAnswersId, Corporatebody)

  private def detailsIn(answers: UserAnswers): Set[QuestionPage[?]] =
    ControllingBodyDetailsPages.all.filter(page => page.path.asSingleJson(answers.data).isDefined).toSet

  "ControllingBodyIsUkIncorporatedPage" - {

    "must have the correct path" in {
      ControllingBodyIsUkIncorporatedPage.path mustEqual (JsPath \ "controllingBodyDetails" \ "isUkIncorporated")
    }

    "must remove the country of incorporation and the foreign corporate reference on Yes" in {
      detailsIn(loaded.set(ControllingBodyIsUkIncorporatedPage, true).success.value) mustBe detailsIn(loaded) -- foreignIncorporation
    }

    "must remove the date of incorporation and the company registration number on No" in {
      detailsIn(loaded.set(ControllingBodyIsUkIncorporatedPage, false).success.value) mustBe detailsIn(loaded) -- ukIncorporation
    }

    "must keep the details of either incorporation when the answer is removed" in {
      detailsIn(loaded.remove(ControllingBodyIsUkIncorporatedPage).success.value) mustBe
        detailsIn(loaded) - ControllingBodyIsUkIncorporatedPage
    }
  }
}
