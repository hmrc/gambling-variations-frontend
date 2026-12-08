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

import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import pages.PagePathsSpec

class ControllingBodyDetailsPagesSpec extends AnyFreeSpec with Matchers {

  "The details pages of the controlling body" - {

    // Every data page under the section, apart from the flag that the representative member is the controlling body
    "must be every data page of the section but the representative member flag" in {
      val sectionPath = ControllingBodySection.path.path
      val dataPages = PagePathsSpec
        .discover()
        .collect { case page: PagePathsSpec.Found.Page if !page.isFlag && page.nodes.startsWith(sectionPath) => page.nodes }
        .toSet

      ControllingBodyDetailsPages.all.map(_.path.path).toSet mustBe dataPages - ControllingBodyIsRepMemSameAsCbPage.path.path
    }

    "must not hold a page twice" in {
      ControllingBodyDetailsPages.all.distinct mustBe ControllingBodyDetailsPages.all
    }
  }
}
