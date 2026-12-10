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

package forms.mappings

import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers

import java.time.format.TextStyle
import java.time.Month
import java.util.Locale

class MonthNamesSpec extends AnyFreeSpec with Matchers {

  // The names come from the CLDR data of the JDK. They are listed here, so that a JDK upgrade that changes one
  // of them fails this spec instead of silently changing what users may type.
  private val english = Seq(
    "January"   -> "Jan",
    "February"  -> "Feb",
    "March"     -> "Mar",
    "April"     -> "Apr",
    "May"       -> "May",
    "June"      -> "Jun",
    "July"      -> "Jul",
    "August"    -> "Aug",
    "September" -> "Sep",
    "October"   -> "Oct",
    "November"  -> "Nov",
    "December"  -> "Dec"
  )

  private val welsh = Seq(
    "Ionawr"     -> "Ion",
    "Chwefror"   -> "Chwef",
    "Mawrth"     -> "Maw",
    "Ebrill"     -> "Ebr",
    "Mai"        -> "Mai",
    "Mehefin"    -> "Meh",
    "Gorffennaf" -> "Gorff",
    "Awst"       -> "Awst",
    "Medi"       -> "Medi",
    "Hydref"     -> "Hyd",
    "Tachwedd"   -> "Tach",
    "Rhagfyr"    -> "Rhag"
  )

  "MonthNames" - {

    "must give the month of each English name and abbreviation" in {
      english.zipWithIndex.foreach { case ((full, short), index) =>
        MonthNames.monthNumber(full) mustBe Some(index + 1)
        MonthNames.monthNumber(short) mustBe Some(index + 1)
      }
    }

    "must give the month of the British English abbreviation Sept" in {
      MonthNames.monthNumber("Sept") mustBe Some(9)
    }

    "must give the month of each Welsh name and abbreviation" in {
      welsh.zipWithIndex.foreach { case ((full, short), index) =>
        MonthNames.monthNumber(full) mustBe Some(index + 1)
        MonthNames.monthNumber(short) mustBe Some(index + 1)
      }
    }

    "must hold no other names" in {
      val expected = (english ++ welsh).flatMap { case (full, short) => Seq(full, short) } :+ "Sept"
      MonthNames.all must contain theSameElementsAs expected.map(_.toLowerCase(Locale.ROOT)).distinct
    }

    "must ignore case" in {
      MonthNames.monthNumber("rHAGfyr") mustBe Some(12)
      MonthNames.monthNumber("SEPT") mustBe Some(9)
    }

    "must not give a month for a name it does not know" in {
      MonthNames.monthNumber("Septem") mustBe None
      MonthNames.monthNumber("") mustBe None
    }

    "must not give two months for the same name in different languages" in {
      val pairs = for {
        locale <- Seq("en", "en-GB", "cy").map(Locale.forLanguageTag)
        style  <- Seq(TextStyle.FULL, TextStyle.SHORT)
        month  <- Month.values.toSeq
      } yield month.getDisplayName(style, locale).toLowerCase(Locale.ROOT) -> month

      pairs.groupBy(_._1).filter(_._2.map(_._2).distinct.size > 1) mustBe empty
    }
  }
}
