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

package base

import models.{Section, UserAnswers}
import pages.tradingdetails.TradingDetailsSection
import models.{Section, UserAnswers}

import java.time.Instant

object UserAnswersExtension {
  extension (userAnswers: UserAnswers) {

    def withLoaded(loaded: Map[String, Instant]): UserAnswers =
      userAnswers.copy(
        original = userAnswers.original.copy(userAnswers.original.data, loaded)
      )

    def withLoadedSection(section: Section): UserAnswers =
      userAnswers.copy(
        original = userAnswers.original.copy(userAnswers.original.data, userAnswers.original.loaded ++ Map(section.key -> Instant.EPOCH))
      )

    def withTradingDetailsSectionLoaded: UserAnswers =
      userAnswers.copy(
        original =
          userAnswers.original.copy(userAnswers.original.data, userAnswers.original.loaded ++ Map(TradingDetailsSection.key -> Instant.EPOCH))
      )

  }
}
