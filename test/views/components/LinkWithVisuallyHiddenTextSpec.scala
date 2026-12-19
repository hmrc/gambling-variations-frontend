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
import views.html.components.LinkWithVisuallyHiddenText

import scala.jdk.CollectionConverters.*

class LinkWithVisuallyHiddenTextSpec extends AnyFreeSpec with Matchers {

  private val component = new LinkWithVisuallyHiddenText()

  private def render(text: String, hiddenBefore: Option[String] = None, hiddenAfter: Option[String] = None): Element =
    Jsoup.parseBodyFragment(component(text, "/somewhere", hiddenBefore, hiddenAfter).body).selectFirst("a")

  private def hiddenTexts(link: Element): Seq[String] =
    link.select(".govuk-visually-hidden").asScala.map(_.text).toSeq

  "LinkWithVisuallyHiddenText" - {

    "must render a link with the text and no hidden text" in {

      val link = render("Remove")

      link.attr("class") mustBe "govuk-link"
      link.attr("href") mustBe "/somewhere"
      link.text mustBe "Remove"
      hiddenTexts(link) mustBe empty
    }

    "must put the hidden text before the visible text, separated by a space" in {

      val link = render("Alpha Ltd", hiddenBefore = Some("View or change"))

      link.text mustBe "View or change Alpha Ltd"
      hiddenTexts(link) mustBe Seq("View or change")
    }

    "must put the hidden text after the visible text, separated by a space" in {

      val link = render("Remove", hiddenAfter = Some("Alpha Ltd"))

      link.text mustBe "Remove Alpha Ltd"
      hiddenTexts(link) mustBe Seq("Alpha Ltd")
    }

    "must escape every text" in {

      val link = render("<b>visible</b>", Some("<i>before</i>"), Some("<u>after</u>"))

      link.select("b, i, u") mustBe empty
      link.text mustBe "<i>before</i> <b>visible</b> <u>after</u>"
    }
  }
}
