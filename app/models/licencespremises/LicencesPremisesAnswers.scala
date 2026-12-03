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

package models.licencespremises

import models.UserAnswers
import pages.licencespremises.*

import scala.util.Try

object LicencesPremisesAnswers {

  extension (answers: UserAnswers) {

    def pubTenantAnswer: Boolean = answers.get(LicenceHeldByLandlordPage).contains(true)

    def premisesNotCoveredAnswer: Boolean = answers.get(LicencePremisesNotCoveredPage).contains(true)

    def licenceNumberAnswer: Option[String] =
      answers.get(LicenceNumberPage).map(_.trim).filter(_.nonEmpty)

    def licencesAndPermitsGB: Seq[OtherLicencesAndPermitsGB] =
      OtherLicencesAndPermitsGB.positiveValues.filter(value => answers.get(OtherLicencesAndPermitsGB.mappedValuesWithPages(value)).contains(true))

    def licencesAndPermitsNI: Seq[OtherLicencesAndPermitsNI] =
      OtherLicencesAndPermitsNI.positiveValues.filter(value => answers.get(OtherLicencesAndPermitsNI.mappedValuesWithPages(value)).contains(true))

    // The premises not covered question is only in scope when some kind of licence or permit has been provided
    def hasLicencesOrPermits: Boolean =
      licenceNumberAnswer.isDefined || pubTenantAnswer || licencesAndPermitsGB.nonEmpty || licencesAndPermitsNI.nonEmpty

    // Once the section has been changed, the premises not covered question must be answered when it is in scope
    def isPremisesNotCoveredMissing: Boolean =
      answers.get(LicencesPremisesDetailsChangesPage).contains(true) &&
        hasLicencesOrPermits &&
        answers.get(LicencePremisesNotCoveredPage).isEmpty

    // The premises are counted rather than using totalRows, so that the count agrees with the premises addresses list, also after removals
    def premisesCount: Int =
      answers.get(PremisesDetailsPage).map(_.premises.size).getOrElse(0)

    // The check page and the provide premises addresses question show the same method, derived when it has not been answered
    def provideAddressesAnswer: LicencesAndPremisesRadioOptions =
      answers.get(LicencesPremisesPage).getOrElse(LicencesAndPremisesRadioOptions.derivedFrom(premisesCount))

    // The section is flagged as submitted once a change screen has been continued from, and as changed once any answer differs
    def withLicencesPremisesFlags(isChanged: Boolean): Try[UserAnswers] = {
      val isAlreadyFlagged = answers.get(LicencesPremisesDetailsChangesPage).contains(true)

      for {
        withSubmitted <- answers.set(LicencesPremisesDetailsSubmittedPage, true)
        withChanges   <- withSubmitted.set(LicencesPremisesDetailsChangesPage, isChanged || isAlreadyFlagged)
      } yield withChanges
    }
  }
}
