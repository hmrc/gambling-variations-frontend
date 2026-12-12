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
import models.{BusinessType, UserAnswers}
import models.BusinessType.{Corporatebody, LimitedLiabilityPartnership, Partnership, Soleproprietor, Unincorporatedbody}
import pages.QuestionPage
import play.api.libs.json.{JsNull, JsPath}

class ControllingBodyBusinessTypePageSpec extends SpecBase {

  private val soleProprietorDetails = Seq(ControllingBodySoleProprietorPage, ControllingBodyNinoPage, ControllingBodyDateOfBirthPage)

  // The details that do not apply to each type, as in the table "Fields availability across different controlling body
  // types" in the specification of the page to check the controlling body details. For a corporate body, the answer to
  // whether it is incorporated in the UK decides about the rest.
  private val notApplicable: Map[BusinessType, Seq[QuestionPage[?]]] = Map(
    Soleproprietor -> Seq(
      ControllingBodyBusinessNamePage,
      ControllingBodyIsUkIncorporatedPage,
      ControllingBodyDateOfIncorporationPage,
      ControllingBodyCrnPage,
      ControllingBodyCountryOfIncorporationPage,
      ControllingBodyForeignCorpRefPage
    ),
    Corporatebody -> soleProprietorDetails,
    Unincorporatedbody -> (soleProprietorDetails ++ Seq(
      ControllingBodyIsUkIncorporatedPage,
      ControllingBodyDateOfIncorporationPage,
      ControllingBodyCrnPage,
      ControllingBodyCountryOfIncorporationPage,
      ControllingBodyForeignCorpRefPage
    )),
    Partnership -> (soleProprietorDetails ++ Seq(
      ControllingBodyUtrPage,
      ControllingBodyIsUkIncorporatedPage,
      ControllingBodyDateOfIncorporationPage,
      ControllingBodyCrnPage,
      ControllingBodyCountryOfIncorporationPage,
      ControllingBodyForeignCorpRefPage
    )),
    LimitedLiabilityPartnership -> (soleProprietorDetails ++ Seq(
      ControllingBodyIsUkIncorporatedPage,
      ControllingBodyCountryOfIncorporationPage,
      ControllingBodyForeignCorpRefPage
    ))
  )

  private def detailsIn(answers: UserAnswers): Set[QuestionPage[?]] =
    ControllingBodyDetailsPages.all.filter(page => page.path.asSingleJson(answers.data).isDefined).toSet

  "ControllingBodyBusinessTypePage" - {

    "must have the correct path" in {
      ControllingBodyBusinessTypePage.path mustEqual (JsPath \ "controllingBodyDetails" \ "typeOfControllingBody")
    }

    "must have the correct toString value" in {
      ControllingBodyBusinessTypePage.toString mustEqual "typeOfControllingBody"
    }

    "must remove the details that do not apply to the type that is set, and keep every other detail" in {
      for {
        businessType <- BusinessType.values
        previousType = BusinessType.values.filterNot(_ == businessType).head
      } withClue(s"from $previousType to $businessType: ") {
        val loaded = LoadedControllingBody.withEveryDetail(userAnswersId, previousType)
        val answers = loaded.set(ControllingBodyBusinessTypePage, businessType).success.value

        detailsIn(answers) mustBe detailsIn(loaded) -- notApplicable(businessType)
      }
    }

    "must assert the removal of a detail loaded from the backend, so that it does not show again" in {
      val loaded = LoadedControllingBody.withEveryDetail(userAnswersId, Soleproprietor)
      val answers = loaded.set(ControllingBodyBusinessTypePage, Corporatebody).success.value

      answers.get(ControllingBodyNinoPage) mustBe None
      answers.original.get[String](ControllingBodyNinoPage.path).value mustBe "QQ123456C"
      ControllingBodyNinoPage.path.asSingleJson(answers.changes(ControllingBodySection)).toOption.value mustBe JsNull
    }

    "must keep every detail when the type is removed" in {
      val loaded = LoadedControllingBody.withEveryDetail(userAnswersId, Soleproprietor)

      detailsIn(loaded.remove(ControllingBodyBusinessTypePage).success.value) mustBe
        detailsIn(loaded) - ControllingBodyBusinessTypePage
    }
  }
}
