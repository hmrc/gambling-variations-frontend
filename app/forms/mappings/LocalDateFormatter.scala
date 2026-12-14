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

import play.api.data.{FieldMapping, Form, FormError}
import play.api.data.format.Formatter
import play.api.i18n.Messages

import java.time.format.TextStyle
import java.time.{LocalDate, Month}
import java.util.Locale
import java.util.regex.Pattern
import scala.util.{Failure, Success, Try}

private[mappings] class LocalDateFormatter(
  invalidKey: String,
  allRequiredKey: String,
  twoRequiredKey: String,
  requiredKey: String,
  args: Seq[String] = Seq.empty,
  requireNumericDateFormat: Boolean = true,
  acceptMonthNames: Boolean = false
)(implicit messages: Messages)
    extends Formatter[LocalDate]
    with Formatters {

  private val fieldKeys: List[String] = List("day", "month", "year")

  // With acceptMonthNames, the numeric format still applies to the day and the year, but the month may also be
  // given by one of the names in MonthNames, in any case. MonthFormatter converts the name to the month number.
  private val monthPattern: String = {
    val numeric = "0?[1-9]|1[0-2]"
    if (acceptMonthNames) {
      s"$numeric|(?iu:${MonthNames.all.map(Pattern.quote).mkString("|")})"
    } else {
      numeric
    }
  }

  private def toDate(key: String, day: Int, month: Int, year: Int): Either[Seq[FormError], LocalDate] =
    Try(LocalDate.of(year, month, day)) match {
      case Success(date) =>
        Right(date)
      case Failure(_) =>
        Left(Seq(FormError(key, invalidKey, args)))
    }

  private def formatDate(
    key: String,
    data: Map[String, String]
  ): Either[Seq[FormError], LocalDate] = {

    val int = intFormatter(
      requiredKey    = invalidKey,
      wholeNumberKey = invalidKey,
      nonNumericKey  = invalidKey,
      args
    )

    val month = new MonthFormatter(invalidKey, args)

    val invalidFields =
      if (requireNumericDateFormat) {
        Seq(
          "day"   -> "0?[1-9]|[12][0-9]|3[01]",
          "month" -> monthPattern,
          "year"  -> "[1-9][0-9]{3}"
        ).collect {
          case (field, pattern) if !data.get(s"$key.$field").exists(_.matches(pattern)) =>
            field
        }
      } else {
        Seq.empty
      }

    if (invalidFields.nonEmpty) {
      Left(
        Seq(
          FormError(
            key,
            invalidKey,
            invalidFields.map(field => messages(s"date.error.$field")) ++ args
          )
        ) ++
          invalidFields.map { field =>
            FormError(
              s"$key.$field",
              invalidKey,
              args
            )
          }
      )
    } else {
      for {
        day   <- int.bind(s"$key.day", data)
        month <- month.bind(s"$key.month", data)
        year  <- int.bind(s"$key.year", data)
        date  <- toDate(key, day, month, year)
      } yield date
    }
  }

  override def bind(key: String, data: Map[String, String]): Either[Seq[FormError], LocalDate] = {

    val cleaned = data ++ fieldKeys.flatMap { field =>
      data
        .get(s"$key.$field")
        .map(value => s"$key.$field" -> value.replaceAll("\\s", ""))
    }

    val fields = fieldKeys.map { field =>
      field -> cleaned.get(s"$key.$field").filter(_.nonEmpty)
    }.toMap

    val invalidFields =
      if (requireNumericDateFormat) {
        Seq(
          "day"   -> "0?[1-9]|[12][0-9]|3[01]",
          "month" -> monthPattern,
          "year"  -> "[1-9][0-9]{3}"
        ).collect {
          case (field, pattern)
              if cleaned
                .get(s"$key.$field")
                .exists(value => value.nonEmpty && !value.matches(pattern)) =>
            field
        }
      } else {
        Seq.empty
      }

    if (invalidFields.nonEmpty) {
      Left(
        Seq(
          FormError(
            key,
            invalidKey,
            invalidFields.map(field => messages(s"date.error.$field")) ++ args
          )
        ) ++
          invalidFields.map { field =>
            FormError(
              s"$key.$field",
              invalidKey,
              args
            )
          }
      )
    } else {

      lazy val missingFields = fields
        .withFilter(_._2.isEmpty)
        .map(_._1)
        .toList
        .map(field => messages(s"date.error.$field"))

      fields.count(_._2.isDefined) match {
        case 3 =>
          formatDate(key, cleaned)

        case 2 =>
          Left(List(FormError(key, requiredKey, missingFields ++ args)))

        case 1 =>
          Left(List(FormError(key, twoRequiredKey, missingFields ++ args)))

        case _ =>
          Left(List(FormError(key, allRequiredKey, args)))
      }
    }
  }

  override def unbind(key: String, value: LocalDate): Map[String, String] =
    Map(
      s"$key.day"   -> value.getDayOfMonth.toString,
      s"$key.month" -> value.getMonthValue.toString,
      s"$key.year"  -> value.getYear.toString
    )
}

// The month names a user may type in a date, in both languages of the service whatever the language of the page,
// since a Welsh speaker may well type "Sep". The names are the full and abbreviated month names of the Unicode
// CLDR, as the JDK provides them, for English (Sep), British English (Sept) and Welsh (Medi, Rhagfyr, Chwef).
// CLDR data is updated with JDK releases, so an abbreviation may change on a JDK upgrade.
private[mappings] object MonthNames {

  private val locales: Seq[Locale] = Seq("en", "en-GB", "cy").map(Locale.forLanguageTag)

  private val numbers: Map[String, Int] =
    (for {
      locale <- locales
      style  <- Seq(TextStyle.FULL, TextStyle.SHORT)
      month  <- Month.values.toSeq
    } yield month.getDisplayName(style, locale).toLowerCase(Locale.ROOT) -> month.getValue).toMap

  val all: Seq[String] = numbers.keys.toSeq.sorted

  def monthNumber(name: String): Option[Int] = numbers.get(name.toLowerCase(Locale.ROOT))
}

private class MonthFormatter(invalidKey: String, args: Seq[String] = Seq.empty) extends Formatter[Int] with Formatters {

  private val baseFormatter = stringFormatter(invalidKey, args)

  override def bind(key: String, data: Map[String, String]): Either[Seq[FormError], Int] = {

    val months = Month.values.toList

    baseFormatter
      .bind(key, data)
      .flatMap { str =>
        months
          .find(m => m.getValue.toString == str.replaceAll("^0+", ""))
          .map(_.getValue)
          .orElse(MonthNames.monthNumber(str))
          .map(Right(_))
          .getOrElse(Left(List(FormError(key, invalidKey, args))))
      }
  }

  override def unbind(key: String, value: Int): Map[String, String] =
    Map(key -> value.toString)
}

object LocalDateFormatter {

  /** The keys of the fields of the form that are bound by a LocalDateFormatter, that is, the fields shown as a date input with one input for each
    * part of the date.
    */
  def dateFieldKeys(form: Form[?]): Seq[String] =
    form.mapping.mappings.collect {
      case field: FieldMapping[?] if field.binder.isInstanceOf[LocalDateFormatter] => field.key
    }
}
