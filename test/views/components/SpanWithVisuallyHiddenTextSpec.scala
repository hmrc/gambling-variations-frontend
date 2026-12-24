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

package views.components

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import views.html.components.SpanWithVisuallyHiddenText

class SpanWithVisuallyHiddenTextSpec extends AnyFreeSpec with Matchers {

  private val component = new SpanWithVisuallyHiddenText()

  private def render(text: String): Element =
    Jsoup.parseBodyFragment(component(text).body).selectFirst("span")

  "SpanWithVisuallyHiddenText" - {

    "must render the text in a visually hidden span" in {

      val span = render("Cannot remove Alpha Ltd")

      span.attr("class") mustBe "govuk-visually-hidden"
      span.text mustBe "Cannot remove Alpha Ltd"
    }

    "must escape the text" in {

      val span = render("<b>Bold</b> & Co")

      span.select("b") mustBe empty
      span.text mustBe "<b>Bold</b> & Co"
    }
  }
}
