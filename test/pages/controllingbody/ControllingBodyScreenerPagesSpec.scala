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
import pages.{ControllingBodyVATScreenerPage, FlagPage, QuestionPage}

class ControllingBodyScreenerPagesSpec extends SpecBase {

  // Each screener of an optional detail, with the detail it is about
  private val screeners: Seq[(FlagPage[Boolean], QuestionPage[String])] = Seq(
    ControllingBodyAddTradingNameYesNoPage  -> ControllingBodyTradingNamePage,
    ControllingBodyAddEmailAddressYesNoPage -> ControllingBodyEmailPage,
    ControllingBodyAddFaxNumberYesNoPage    -> ControllingBodyFaxNumberPage,
    ControllingBodyAddNINumberYesNoPage     -> ControllingBodyNinoPage,
    ControllingBodyVATScreenerPage          -> ControllingBodyVrnPage
  )

  private val loaded = LoadedControllingBody.withEveryDetail(userAnswersId, Corporatebody)

  "A screener of an optional controlling body detail" - {

    "must remove the detail on No, and assert the removal of a value loaded from the backend" in {
      screeners.foreach { case (screener, detail) =>
        withClue(s"$screener: ") {
          val answers = loaded.set(screener, false).success.value

          answers.get(detail) mustBe None
          answers.original.get[String](detail.path) mustBe loaded.get(detail)
          answers.hasChanges(ControllingBodySection) mustBe true
        }
      }
    }

    "must keep the detail on Yes" in {
      screeners.foreach { case (screener, detail) =>
        withClue(s"$screener: ") {
          loaded.set(screener, true).success.value.get(detail) mustBe loaded.get(detail)
        }
      }
    }

    "must keep the detail when the answer is removed" in {
      screeners.foreach { case (screener, detail) =>
        withClue(s"$screener: ") {
          loaded.remove(screener).success.value.get(detail) mustBe loaded.get(detail)
        }
      }
    }
  }
}
