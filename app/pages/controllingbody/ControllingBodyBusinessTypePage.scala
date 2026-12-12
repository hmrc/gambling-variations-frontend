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

import models.BusinessType.{Corporatebody, LimitedLiabilityPartnership, Partnership, Soleproprietor, Unincorporatedbody}
import models.{BusinessType, UserAnswers}
import pages.QuestionPage
import play.api.libs.json.JsPath

import scala.util.Try

case object ControllingBodyBusinessTypePage extends QuestionPage[BusinessType] {

  override def path: JsPath = ControllingBodySection.path \ toString

  override def toString: String = "typeOfControllingBody"

  // Setting a type removes the details that do not apply to it, as given by the table "Fields availability across
  // different controlling body types" in the specification of the page to check the controlling body details. This
  // also happens when the type is set to the value it already has, so the type should be set only when it changes: the
  // backend may return such details with the type, and they must not be removed while the type stands. For a corporate
  // body, ControllingBodyIsUkIncorporatedPage removes the details of the incorporation that does not apply.
  override def cleanup(value: Option[BusinessType], userAnswers: UserAnswers): Try[UserAnswers] =
    value.fold(Seq.empty)(notApplicable).foldLeft(Try(userAnswers)) { (updatedAnswers, page) =>
      updatedAnswers.flatMap(_.remove(page))
    }

  private val soleProprietorDetails: Seq[QuestionPage[?]] =
    Seq(ControllingBodySoleProprietorPage, ControllingBodyNinoPage, ControllingBodyDateOfBirthPage)

  private val ukIncorporationDetails: Seq[QuestionPage[?]] =
    Seq(ControllingBodyDateOfIncorporationPage, ControllingBodyCrnPage)

  private val foreignIncorporationDetails: Seq[QuestionPage[?]] =
    Seq(ControllingBodyCountryOfIncorporationPage, ControllingBodyForeignCorpRefPage)

  private val incorporationDetails: Seq[QuestionPage[?]] =
    ControllingBodyIsUkIncorporatedPage +: (ukIncorporationDetails ++ foreignIncorporationDetails)

  private def notApplicable(businessType: BusinessType): Seq[QuestionPage[?]] =
    businessType match {
      case Soleproprietor              => ControllingBodyBusinessNamePage +: incorporationDetails
      case Corporatebody               => soleProprietorDetails
      case Unincorporatedbody          => soleProprietorDetails ++ incorporationDetails
      case Partnership                 => soleProprietorDetails ++ (ControllingBodyUtrPage +: incorporationDetails)
      case LimitedLiabilityPartnership => soleProprietorDetails ++ (ControllingBodyIsUkIncorporatedPage +: foreignIncorporationDetails)
    }
}
