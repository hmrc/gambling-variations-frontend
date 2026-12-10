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

package models

import pages.groupmemberdetails.NewMemberDetailsSection
import play.api.libs.json.*

import scala.util.{Success, Try}

// Journey state that is never sent to the backend, such as screener answers and the submitted flags
final case class FlagAnswers(data: JsObject = Json.obj()) extends AnswerStore[FlagAnswers] {

  import FlagAnswers.*

  def get[A](path: JsPath)(implicit rds: Reads[A]): Option[A] =
    AnswerStore.read(data, path)

  private[models] def set(path: JsPath, value: JsValue): Try[FlagAnswers] =
    AnswerStore.write(data, path, value).map(FlagAnswers(_))

  private[models] def setForPage(path: JsPath, value: JsValue, answers: => JsObject): Try[FlagAnswers] =
    path.path match {
      case KeyPathNode(`newMemberSectionKey`) :: IdxPathNode(index) :: _ =>
        val entries = newMemberFlags
        // Members can answer in any order once their detail slots exist.
        if (index > entries.size && index < newMemberCount(answers)) {
          set(newMembersPath, JsArray(entries.padTo(index, Json.obj()))).flatMap(_.set(path, value))
        } else {
          set(path, value)
        }
      case _ => set(path, value)
    }

  private[models] def remove(path: JsPath): Try[FlagAnswers] =
    Success(FlagAnswers(AnswerStore.erase(data, path)))

  private[models] def migrateNewMemberFlags(answers: => JsObject): FlagAnswers = {
    val legacy = Seq(get[JsObject](legacyTradingNameFlagsPath), get[JsObject](newMembersPath)).flatten
    if (legacy.isEmpty) {
      this
    } else {
      val current = newMemberFlags
      val lastValidIndex = math.max(newMemberCount(answers), current.size - 1)
      // Prefer answers already stored in the array, then the newer dedicated trading-name store.
      val migrated = legacy.flatMap(_.fields).foldLeft(current) {
        case (entries, (key, memberFlags: JsObject)) =>
          key.toIntOption.filter(index => index >= 0 && index <= lastValidIndex).fold(entries) { index =>
            val currentFlags = entries.lift(index).flatMap(_.asOpt[JsObject]).getOrElse(Json.obj())
            entries.padTo(index + 1, Json.obj()).updated(index, memberFlags ++ currentFlags)
          }
        case (entries, _) => entries
      }
      FlagAnswers((data - legacyTradingNameFlagsKey) + (newMemberSectionKey -> JsArray(migrated)))
    }
  }

  private def newMemberFlags: IndexedSeq[JsValue] =
    get[JsArray](newMembersPath).fold(Vector.empty[JsValue])(_.value.toIndexedSeq)
}

object FlagAnswers {

  private val newMemberSectionKey = s"${NewMemberDetailsSection.key}Section"
  private val newMembersPath = NewMemberDetailsSection.path
  private val legacyTradingNameFlagsKey = "newGroupMemberTradingNameFlags"
  private val legacyTradingNameFlagsPath = JsPath \ legacyTradingNameFlagsKey

  private def newMemberCount(answers: JsObject): Int =
    AnswerStore.read[JsArray](answers, newMembersPath).fold(0)(_.value.size)

  given format: Format[FlagAnswers] =
    Format.of[JsObject].bimap(FlagAnswers(_), _.data)
}
