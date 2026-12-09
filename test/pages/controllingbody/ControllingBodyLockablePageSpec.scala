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
import models.BusinessType.{Corporatebody, LimitedLiabilityPartnership, Partnership, Soleproprietor}
import models.{BusinessType, UserAnswers}

import java.time.LocalDate
import scala.util.Try

class ControllingBodyLockablePageSpec extends SpecBase {

  // The table "Restrictions on editing existing data" of CB-CYA
  private val restrictions: Seq[(ControllingBodyLockablePage[?], Set[BusinessType])] = Seq(
    ControllingBodyIsUkIncorporatedPage    -> Set(Corporatebody),
    ControllingBodyDateOfIncorporationPage -> Set(Corporatebody, LimitedLiabilityPartnership),
    ControllingBodyCrnPage                 -> Set(Corporatebody, LimitedLiabilityPartnership),
    ControllingBodyDateOfBirthPage         -> Set(Soleproprietor),
    ControllingBodyNinoPage                -> Set(Soleproprietor),
    ControllingBodyVrnPage                 -> Set(Partnership)
  )

  private val pages = restrictions.map(_._1)

  // A controlling body loaded from the backend, with a value for every detail in the table unless left out
  private def loaded(
    businessType: BusinessType,
    businessPartnerNumber: Option[String] = Some("0123456789"),
    withDetails: Boolean = true
  ): UserAnswers =
    (for {
      answers <- Try(LoadedControllingBody(userAnswersId))
      answers <- answers.setOriginalIfDefined(ControllingBodyBusinessPartnerNumberPage, businessPartnerNumber)
      answers <- answers.setOriginal(ControllingBodyBusinessTypePage, businessType)
      answers <- if (withDetails) withLoadedDetails(answers) else Try(answers)
    } yield answers).success.value

  private def withLoadedDetails(answers: UserAnswers): Try[UserAnswers] =
    for {
      answers <- answers.setOriginal(ControllingBodyIsUkIncorporatedPage, true)
      answers <- answers.setOriginal(ControllingBodyDateOfIncorporationPage, LocalDate.of(2000, 1, 1))
      answers <- answers.setOriginal(ControllingBodyCrnPage, "CR345678")
      answers <- answers.setOriginal(ControllingBodyDateOfBirthPage, LocalDate.of(1980, 4, 1))
      answers <- answers.setOriginal(ControllingBodyNinoPage, "QQ123456C")
      answers <- answers.setOriginal(ControllingBodyVrnPage, "123456789")
    } yield answers

  private def lockedIn(answers: UserAnswers): Seq[ControllingBodyLockablePage[?]] = pages.filter(_.isLocked(answers))

  "A controlling body detail" - {

    "must be locked for an existing controlling body of exactly the types in the table" in {
      for {
        (page, businessTypes) <- restrictions
        businessType          <- BusinessType.values
      } withClue(s"$page for $businessType: ") {
        page.isLocked(loaded(businessType)) mustBe businessTypes.contains(businessType)
      }
    }

    "must not be locked for a controlling body without a business partner number" in {
      BusinessType.values.foreach { businessType =>
        lockedIn(loaded(businessType, businessPartnerNumber = None)) mustBe empty
        lockedIn(loaded(businessType, businessPartnerNumber = Some("  "))) mustBe empty
      }
    }

    "must not be locked when the type of business is not known" in {
      lockedIn(loaded(Corporatebody).remove(ControllingBodyBusinessTypePage).success.value) mustBe empty
    }

    "must not be locked when the backend returned no value or a blank one, so that it can still be provided" in {
      BusinessType.values.foreach { businessType =>
        lockedIn(loaded(businessType, withDetails = false)) mustBe empty
      }

      val withBlankText = (for {
        answers <- Try(loaded(Soleproprietor, withDetails = false))
        answers <- answers.setOriginal(ControllingBodyNinoPage, " ")
      } yield answers).success.value

      ControllingBodyNinoPage.isLocked(withBlankText) mustBe false
    }

    "must not be locked when it was added in this session, so that it can be changed until it is submitted" in {
      val corporateBody = (for {
        answers <- loaded(Corporatebody, withDetails = false).set(ControllingBodyIsUkIncorporatedPage, true)
        answers <- answers.set(ControllingBodyDateOfIncorporationPage, LocalDate.of(2001, 2, 3))
        answers <- answers.set(ControllingBodyCrnPage, "CR345678")
      } yield answers).success.value

      val soleProprietor = (for {
        answers <- loaded(Soleproprietor, withDetails = false).set(ControllingBodyDateOfBirthPage, LocalDate.of(1980, 4, 1))
        answers <- answers.set(ControllingBodyNinoPage, "QQ123456C")
      } yield answers).success.value

      val partnership = loaded(Partnership, withDetails = false).set(ControllingBodyVrnPage, "123456789").success.value

      lockedIn(corporateBody) mustBe empty
      lockedIn(soleProprietor) mustBe empty
      lockedIn(partnership) mustBe empty
    }
  }
}
