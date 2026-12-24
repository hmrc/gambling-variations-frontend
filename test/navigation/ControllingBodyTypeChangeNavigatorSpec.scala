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

package navigation

import base.SpecBase
import controllers.controllingbody.routes as controllingBodyRoutes
import controllers.routes
import models.BusinessType.{Corporatebody, LimitedLiabilityPartnership, Partnership, Soleproprietor, Unincorporatedbody}
import models.{Address, BusinessType, CheckMode, ContactNumber, NormalMode, SoleProprietorName, UserAnswers}
import pages.{ControllingBodyVATScreenerPage, Page}
import pages.contactdetails.BusinessFaxNumberPage
import pages.controllingbody.*

import java.time.{Instant, LocalDate}
import scala.util.Try

class ControllingBodyTypeChangeNavigatorSpec extends SpecBase {

  private val navigator = new Navigator

  private def answers(current: BusinessType, previous: Option[BusinessType]): UserAnswers =
    UserAnswers("id")
      .set(ControllingBodyBusinessPartnerNumberPage, "1234567890")
      .success
      .value
      .set(ControllingBodyBusinessTypePage, current)
      .success
      .value
      .setIfDefined(ControllingBodyPreviousBusinessTypePage, previous)
      .success
      .value

  "Navigator, when an existing controlling body is changed to a limited liability partnership" - {

    Seq(Soleproprietor, Unincorporatedbody, Corporatebody, Partnership).foreach { previous =>
      s"from $previous" - {

        val changed = answers(LimitedLiabilityPartnership, Some(previous))

        "must route CB-BN-LLP to CB-DIN" in {
          navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, changed) mustBe
            controllingBodyRoutes.DateOfIncorporationController.onPageLoad()
        }

        "must route CB-DIN to CB-CR" in {
          navigator.nextPage(ControllingBodyDateOfIncorporationPage, NormalMode, changed) mustBe
            controllingBodyRoutes.ControllingBodyCompanyRegistrationNumberController.onPageLoad()
        }
      }
    }

    "from Partnership" - {

      val changed = answers(LimitedLiabilityPartnership, Some(Partnership))

      "must route CB-CR to CB-UTR" in {
        navigator.nextPage(ControllingBodyCrnPage, NormalMode, changed) mustBe
          controllingBodyRoutes.ControllingBodyUTRController.onPageLoad()
      }

      "must route CB-UTR to CB-CYA" in {
        navigator.nextPage(ControllingBodyUtrPage, NormalMode, changed) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }
    }

    Seq(Soleproprietor, Unincorporatedbody, Corporatebody).foreach { previous =>
      s"from $previous" - {

        val changed = answers(LimitedLiabilityPartnership, Some(previous))

        "must route CB-CR to CB-CYA" in {
          navigator.nextPage(ControllingBodyCrnPage, NormalMode, changed) mustBe
            controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
        }

        "must keep the normal route from CB-UTR" in {
          navigator.nextPage(ControllingBodyUtrPage, NormalMode, changed) mustBe
            controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
        }
      }
    }

    "must keep the normal routes of the pages outside the mini-flow" in {
      val changed = answers(LimitedLiabilityPartnership, Some(Partnership))

      navigator.nextPage(ControllingBodyEmailPage, NormalMode, changed) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      navigator.nextPage(ControllingBodyBusinessTypePage, NormalMode, changed) mustBe
        controllingBodyRoutes.ChangeControllingBodyNameController.onPageLoad(LimitedLiabilityPartnership)
    }

    "must not change the routes in check mode" in {
      val changed = answers(LimitedLiabilityPartnership, Some(Partnership))

      navigator.nextPage(ControllingBodyBusinessNamePage, CheckMode, changed) mustBe
        routes.ChangeRegistrationDetailsController.onPageLoad()
    }

    "when UTR already exists" - {

      val changed = answers(LimitedLiabilityPartnership, Some(Partnership))
        .set(ControllingBodyUtrPage, "1234567890")
        .success
        .value

      "must route CB-CR directly to CB-CYA" in {
        navigator.nextPage(ControllingBodyCrnPage, NormalMode, changed) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }

    }
  }

  "Navigator, when an existing controlling body is changed to an unincorporated body" - {

    "from Partnership" - {

      val changed = answers(Unincorporatedbody, Some(Partnership))

      "must route CB-BN-UB to CB-UTR" in {
        navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, changed) mustBe
          controllingBodyRoutes.ControllingBodyUTRController.onPageLoad()
      }

      "must route CB-UTR to CB-CYA" in {
        navigator.nextPage(ControllingBodyUtrPage, NormalMode, changed) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }
    }

    Seq(Soleproprietor, LimitedLiabilityPartnership, Corporatebody).foreach { previous =>
      s"from $previous" - {

        val changed = answers(Unincorporatedbody, Some(previous))

        "must route CB-BN-UB to CB-CYA" in {
          navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, changed) mustBe
            controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
        }

        "must keep the normal route from CB-UTR" in {
          navigator.nextPage(ControllingBodyUtrPage, NormalMode, changed) mustBe
            controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
        }
      }
    }

    "must keep the normal routes of the pages outside the mini-flow" in {
      val changed = answers(Unincorporatedbody, Some(Partnership))

      navigator.nextPage(ControllingBodyEmailPage, NormalMode, changed) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      navigator.nextPage(ControllingBodyBusinessTypePage, NormalMode, changed) mustBe
        controllingBodyRoutes.ChangeControllingBodyNameController.onPageLoad(Unincorporatedbody)
    }

    "must not change the routes in check mode" in {
      val changed = answers(Unincorporatedbody, Some(Partnership))

      navigator.nextPage(ControllingBodyBusinessNamePage, CheckMode, changed) mustBe
        routes.ChangeRegistrationDetailsController.onPageLoad()
    }

    "when UTR already exists" - {

      val changed = answers(Unincorporatedbody, Some(Partnership))
        .set(ControllingBodyUtrPage, "1234567890")
        .success
        .value

      "must route CB-BN-UB directly to CB-CYA" in {
        navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, changed) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }

    }
  }

  "Navigator, when an existing controlling body is changed to a corporate body" - {

    def changedTo(previous: BusinessType, isUkIncorporated: Boolean): UserAnswers =
      answers(Corporatebody, Some(previous)).set(ControllingBodyIsUkIncorporatedPage, isUkIncorporated).success.value

    Seq(Soleproprietor, Unincorporatedbody, LimitedLiabilityPartnership, Partnership).foreach { previous =>
      s"from $previous" - {

        "must route CB-BN-CB to CB-IN" in {
          navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, answers(Corporatebody, Some(previous))) mustBe
            controllingBodyRoutes.ControllingBodyBusinessUKIncorporatedController.onPageLoad()
        }

        "must route CB-IN Yes to CB-DIN" in {
          navigator.nextPage(ControllingBodyIsUkIncorporatedPage, NormalMode, changedTo(previous, true)) mustBe
            controllingBodyRoutes.DateOfIncorporationController.onPageLoad()
        }

        "must route CB-IN No to CB-COU" in {
          navigator.nextPage(ControllingBodyIsUkIncorporatedPage, NormalMode, changedTo(previous, false)) mustBe
            controllingBodyRoutes.ControllingBodyCountryOfIncorporationController.onPageLoad()
        }

        "must route CB-DIN to CB-CR" in {
          navigator.nextPage(ControllingBodyDateOfIncorporationPage, NormalMode, changedTo(previous, true)) mustBe
            controllingBodyRoutes.ControllingBodyCompanyRegistrationNumberController.onPageLoad()
        }

        "must route CB-COU to CB-FOR" in {
          navigator.nextPage(ControllingBodyCountryOfIncorporationPage, NormalMode, changedTo(previous, false)) mustBe
            controllingBodyRoutes.ControllingBodyForeignCorpRefController.onPageLoad()
        }
      }
    }

    "from Partnership" - {

      "must route CB-CR to CB-UTR" in {
        navigator.nextPage(ControllingBodyCrnPage, NormalMode, changedTo(Partnership, true)) mustBe
          controllingBodyRoutes.ControllingBodyUTRController.onPageLoad()
      }

      "must route CB-FOR to CB-UTR" in {
        navigator.nextPage(ControllingBodyForeignCorpRefPage, NormalMode, changedTo(Partnership, false)) mustBe
          controllingBodyRoutes.ControllingBodyUTRController.onPageLoad()
      }

      "must route CB-UTR to CB-CYA" in {
        navigator.nextPage(ControllingBodyUtrPage, NormalMode, changedTo(Partnership, true)) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }
    }

    Seq(Soleproprietor, Unincorporatedbody, LimitedLiabilityPartnership).foreach { previous =>
      s"from $previous" - {

        "must route CB-CR to CB-CYA" in {
          navigator.nextPage(ControllingBodyCrnPage, NormalMode, changedTo(previous, true)) mustBe
            controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
        }

        "must route CB-FOR to CB-CYA" in {
          navigator.nextPage(ControllingBodyForeignCorpRefPage, NormalMode, changedTo(previous, false)) mustBe
            controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
        }

        "must keep the normal route from CB-UTR" in {
          navigator.nextPage(ControllingBodyUtrPage, NormalMode, changedTo(previous, true)) mustBe
            controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
        }
      }
    }

    "must keep the normal route from CB-IN when it has no answer" in {
      navigator.nextPage(ControllingBodyIsUkIncorporatedPage, NormalMode, answers(Corporatebody, Some(Partnership))) mustBe
        routes.SystemErrorController.onPageLoad()
    }

    "must keep the normal routes of the pages outside the mini-flow" in {
      val changed = changedTo(Partnership, true)

      navigator.nextPage(ControllingBodyEmailPage, NormalMode, changed) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      navigator.nextPage(ControllingBodyBusinessTypePage, NormalMode, changed) mustBe
        controllingBodyRoutes.ChangeControllingBodyNameController.onPageLoad(Corporatebody)
    }

    "must not change the routes in check mode" in {
      navigator.nextPage(ControllingBodyBusinessNamePage, CheckMode, changedTo(Partnership, true)) mustBe
        routes.ChangeRegistrationDetailsController.onPageLoad()
    }

    "when UTR already exists" - {

      def changedTo(isUkIncorporated: Boolean): UserAnswers =
        answers(Corporatebody, Some(Partnership))
          .set(ControllingBodyUtrPage, "1234567890")
          .success
          .value
          .set(ControllingBodyIsUkIncorporatedPage, isUkIncorporated)
          .success
          .value

      "must route CB-CR directly to CB-CYA" in {
        navigator.nextPage(ControllingBodyCrnPage, NormalMode, changedTo(true)) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }

      "must route CB-FOR directly to CB-CYA" in {
        navigator.nextPage(ControllingBodyForeignCorpRefPage, NormalMode, changedTo(false)) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }

    }
  }

  "Navigator, when the controlling body has not been changed to a corporate body" - {

    "must keep the normal routes for an existing corporate body" in {
      val unchanged = answers(Corporatebody, None).set(ControllingBodyIsUkIncorporatedPage, true).success.value

      navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, unchanged) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      navigator.nextPage(ControllingBodyUtrPage, NormalMode, unchanged) mustBe
        controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
    }
  }

  "Navigator, when the controlling body has not been changed to an unincorporated body" - {

    "must keep the normal routes for an existing unincorporated body" in {
      val unchanged = answers(Unincorporatedbody, None)

      navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, unchanged) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      navigator.nextPage(ControllingBodyUtrPage, NormalMode, unchanged) mustBe
        controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
    }
  }

  "Navigator, when the controlling body has not been changed to a limited liability partnership" - {

    "must keep the normal routes for an existing limited liability partnership" in {
      val unchanged = answers(LimitedLiabilityPartnership, None)

      navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, unchanged) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      navigator.nextPage(ControllingBodyDateOfIncorporationPage, NormalMode, unchanged) mustBe
        controllingBodyRoutes.ControllingBodyCompanyRegistrationNumberController.onPageLoad()
      navigator.nextPage(ControllingBodyUtrPage, NormalMode, unchanged) mustBe
        controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
    }

    "must keep the normal routes when the type was changed back to the previous one" in {
      val changedBack = answers(Partnership, Some(Partnership))

      navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, changedBack) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      navigator.nextPage(ControllingBodyUtrPage, NormalMode, changedBack) mustBe
        controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
    }

    "must keep the normal routes when the type was changed to another type" in {
      val changedToSoleProprietor = answers(Soleproprietor, Some(Partnership))

      navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, changedToSoleProprietor) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      navigator.nextPage(ControllingBodyDateOfIncorporationPage, NormalMode, changedToSoleProprietor) mustBe
        routes.SystemErrorController.onPageLoad()
    }
  }

  "Navigator, when an existing controlling body is changed to a sole proprietor" - {

    "from Partnership" - {

      val changed = answers(Soleproprietor, Some(Partnership))

      "must route CB-DOB to CB-NI-SC" in {
        navigator.nextPage(ControllingBodyDateOfBirthPage, NormalMode, changed) mustBe
          controllingBodyRoutes.ControllingBodyAddNINumberYesNoController.onPageLoad()
      }

      "must route CB-NI-SC to CB-NI when Yes is selected" in {
        val answersWithYes = changed
          .set(ControllingBodyAddNINumberYesNoPage, true)
          .success
          .value

        navigator.nextPage(ControllingBodyAddNINumberYesNoPage, NormalMode, answersWithYes) mustBe
          controllingBodyRoutes.ControllingBodyNINumberController.onPageLoad()
      }

      "must route CB-NI-SC to CB-UTR when No is selected" in {
        val answersWithNo = changed
          .set(ControllingBodyAddNINumberYesNoPage, false)
          .success
          .value

        navigator.nextPage(ControllingBodyAddNINumberYesNoPage, NormalMode, answersWithNo) mustBe
          controllingBodyRoutes.ControllingBodyUTRController.onPageLoad()
      }

      "must route CB-NI to CB-UTR" in {
        navigator.nextPage(ControllingBodyNinoPage, NormalMode, changed) mustBe
          controllingBodyRoutes.ControllingBodyUTRController.onPageLoad()
      }

      "must route CB-UTR to CB-CYA" in {
        navigator.nextPage(ControllingBodyUtrPage, NormalMode, changed) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }
    }

    Seq(Unincorporatedbody, Corporatebody, LimitedLiabilityPartnership).foreach { previous =>
      s"from $previous" - {

        val changed = answers(Soleproprietor, Some(previous))

        "must route CB-DOB to CB-NI-SC" in {
          navigator.nextPage(ControllingBodyDateOfBirthPage, NormalMode, changed) mustBe
            controllingBodyRoutes.ControllingBodyAddNINumberYesNoController.onPageLoad()
        }

        "must route CB-NI-SC to CB-NI when Yes is selected" in {
          val answersWithYes = changed
            .set(ControllingBodyAddNINumberYesNoPage, true)
            .success
            .value

          navigator.nextPage(ControllingBodyAddNINumberYesNoPage, NormalMode, answersWithYes) mustBe
            controllingBodyRoutes.ControllingBodyNINumberController.onPageLoad()
        }

        "must route CB-NI-SC to CB-CYA when No is selected" in {
          val answersWithNo = changed
            .set(ControllingBodyAddNINumberYesNoPage, false)
            .success
            .value

          navigator.nextPage(ControllingBodyAddNINumberYesNoPage, NormalMode, answersWithNo) mustBe
            controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
        }

        "must route CB-NI to CB-CYA" in {
          navigator.nextPage(ControllingBodyNinoPage, NormalMode, changed) mustBe
            controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
        }
      }
    }

    "must keep the normal routes of pages outside the mini-flow" in {
      val changed = answers(Soleproprietor, Some(Partnership))

      navigator.nextPage(ControllingBodyEmailPage, NormalMode, changed) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()

      navigator.nextPage(ControllingBodyBusinessTypePage, NormalMode, changed) mustBe
        controllingBodyRoutes.ChangeControllingBodyNameController.onPageLoad(Soleproprietor)
    }

    "must not change the routes in check mode" in {
      val changed = answers(Soleproprietor, Some(Partnership))

      navigator.nextPage(ControllingBodyBusinessNamePage, CheckMode, changed) mustBe
        routes.ChangeRegistrationDetailsController.onPageLoad()
    }

    "must keep the normal route from CB-UTR when previous type was not Partnership" in {
      val changed = answers(Soleproprietor, Some(Corporatebody))

      navigator.nextPage(ControllingBodyUtrPage, NormalMode, changed) mustBe
        controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
    }

    "when UTR already exists" - {

      val changed = answers(Soleproprietor, Some(Partnership))
        .set(ControllingBodyUtrPage, "1234567890")
        .success
        .value

      "must route CB-NI-SC to CB-NI when Yes is selected" in {
        val answersWithYes = changed
          .set(ControllingBodyAddNINumberYesNoPage, true)
          .success
          .value

        navigator.nextPage(ControllingBodyAddNINumberYesNoPage, NormalMode, answersWithYes) mustBe
          controllingBodyRoutes.ControllingBodyNINumberController.onPageLoad()
      }

      "must route CB-NI-SC directly to CB-CYA when No is selected" in {
        val answersWithNo = changed
          .set(ControllingBodyAddNINumberYesNoPage, false)
          .success
          .value

        navigator.nextPage(ControllingBodyAddNINumberYesNoPage, NormalMode, answersWithNo) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }

      "must route CB-NI directly to CB-CYA" in {
        navigator.nextPage(ControllingBodyNinoPage, NormalMode, changed) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }

    }
  }

  // Answers in which no detail that CB-CYA asks for is missing, whatever the type of the controlling body
  private def complete(current: BusinessType, previous: Option[BusinessType], isUkIncorporated: Boolean = true): UserAnswers =
    (for {
      answers <- Try(answers(current, previous))
      answers <- answers.set(ControllingBodyBusinessNamePage, "Name")
      answers <- answers.set(ControllingBodySoleProprietorPage, SoleProprietorName("Mr", "Tom", None, "Smith"))
      answers <- answers.set(ControllingBodyDateOfBirthPage, LocalDate.of(1980, 4, 1))
      answers <- answers.set(ControllingBodyAddNINumberYesNoPage, true)
      answers <- answers.set(ControllingBodyNinoPage, "QQ123456C")
      answers <- answers.set(ControllingBodyIsUkIncorporatedPage, isUkIncorporated)
      answers <- answers.set(ControllingBodyDateOfIncorporationPage, LocalDate.of(2000, 1, 1))
      answers <- answers.set(ControllingBodyCrnPage, "CR345678")
      answers <- answers.set(ControllingBodyCountryOfIncorporationPage, "FR")
      answers <- answers.set(ControllingBodyForeignCorpRefPage, "FCR123")
      answers <- answers.set(ControllingBodyUtrPage, "1234567890")
      answers <- answers.set(ControllingBodyAddressPage, Address("1 High Street", None, None, None, Some("AA1 1AA"), None))
      answers <- answers.set(ControllingBodyContactDetailsPage, ContactNumber(Some("01234567890"), None))
    } yield answers).success.value

  // The pages of each mini-flow, with the type changed to and from, and whether the body is incorporated in the UK
  private val miniFlowPages: Seq[(BusinessType, BusinessType, Boolean, Page)] =
    Seq(ControllingBodySoleProprietorPage, ControllingBodyDateOfBirthPage, ControllingBodyAddNINumberYesNoPage, ControllingBodyNinoPage)
      .map((Soleproprietor, Corporatebody, true, _)) ++
      Seq((Soleproprietor, Partnership, true, ControllingBodyUtrPage)) ++
      Seq(ControllingBodyBusinessNamePage, ControllingBodyDateOfIncorporationPage, ControllingBodyCrnPage)
        .map((LimitedLiabilityPartnership, Corporatebody, true, _)) ++
      Seq((LimitedLiabilityPartnership, Partnership, true, ControllingBodyUtrPage)) ++
      Seq(ControllingBodyBusinessNamePage, ControllingBodyIsUkIncorporatedPage, ControllingBodyDateOfIncorporationPage, ControllingBodyCrnPage)
        .map((Corporatebody, Soleproprietor, true, _)) ++
      Seq(ControllingBodyCountryOfIncorporationPage, ControllingBodyForeignCorpRefPage).map((Corporatebody, Soleproprietor, false, _)) ++
      Seq(ControllingBodyBusinessNamePage, ControllingBodyUtrPage).map((Unincorporatedbody, Partnership, true, _))

  "Navigator, when a page of a mini-flow is continued from without a change" - {

    miniFlowPages.foreach { case (current, previous, isUkIncorporated, page) =>
      s"$page, changing from $previous to $current" - {

        val completed = complete(current, Some(previous), isUkIncorporated)

        "must route to CB-CYA when no mandatory detail is missing" in {
          navigator.nextPage(page, NormalMode, completed, isPageChanged = false) mustBe
            controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
        }

        // The name of an unincorporated body belongs to the mini-flow only while the UTR is missing
        if (!(current == Unincorporatedbody && page == ControllingBodyBusinessNamePage))
          "must route to CB-CYA for a new controlling body without an address or contact numbers" in {
            val added = withoutBusinessPartnerNumber(completed)
              .remove(ControllingBodyAddressPage)
              .flatMap(_.remove(ControllingBodyContactDetailsPage))
              .success
              .value

            navigator.nextPage(page, NormalMode, added, isPageChanged = false) mustBe
              controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
          }

        "must keep the route of the mini-flow when a mandatory detail of the business is missing" in {
          val name = if (current == Soleproprietor) ControllingBodySoleProprietorPage else ControllingBodyBusinessNamePage
          val incomplete = completed.remove(name).success.value

          navigator.nextPage(page, NormalMode, incomplete, isPageChanged = false) mustBe
            navigator.nextPage(page, NormalMode, incomplete, isPageChanged = true)
        }

        if (previous != Partnership)
          "must route to the check page when only the UTR is missing, since the mini-flow does not ask for it" in {
            val withoutUtr = withoutBusinessPartnerNumber(completed).remove(ControllingBodyUtrPage).success.value

            navigator.nextPage(page, NormalMode, withoutUtr, isPageChanged = false) mustBe
              controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
          }
        else if (page != ControllingBodyUtrPage)
          "must keep the route of the mini-flow when the UTR is missing, since the mini-flow asks for it" in {
            val withoutUtr = withoutBusinessPartnerNumber(completed).remove(ControllingBodyUtrPage).success.value

            navigator.nextPage(page, NormalMode, withoutUtr, isPageChanged = false) mustBe
              navigator.nextPage(page, NormalMode, withoutUtr, isPageChanged = true)
            navigator.nextPage(page, NormalMode, withoutUtr, isPageChanged = false) must not be
              controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
          }
      }
    }

    "must keep the route of the mini-flow when the answer was changed" in {
      val completed = complete(LimitedLiabilityPartnership, Some(Corporatebody))

      navigator.nextPage(ControllingBodyBusinessNamePage, NormalMode, completed, isPageChanged = true) mustBe
        controllingBodyRoutes.DateOfIncorporationController.onPageLoad()
    }

    "must route a page outside the mini-flow to the check page when the check page is in its change flow" in {
      val completed = complete(Soleproprietor, Some(Corporatebody))

      navigator.nextPage(ControllingBodyUtrPage, NormalMode, completed, isPageChanged = false) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
    }

    "must route a page outside the mini-flow of a new controlling body to the check page once the check page has been shown" in {
      val shown = withoutBusinessPartnerNumber(complete(LimitedLiabilityPartnership, Some(Soleproprietor)))
        .set(ControllingBodyVATScreenerPage, false)
        .flatMap(_.set(ControllingBodyCheckDetailsShownPage, true))
        .success
        .value

      Seq(ControllingBodyUtrPage, ControllingBodyVATScreenerPage).foreach { page =>
        navigator.nextPage(page, NormalMode, shown, isPageChanged = false) mustBe
          controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
      }
    }

    "must keep the normal route of a page outside the mini-flow when the check page is not in its change flow and has not been shown" in {
      val completed = withoutBusinessPartnerNumber(complete(Soleproprietor, Some(Corporatebody)))

      navigator.nextPage(ControllingBodyUtrPage, NormalMode, completed, isPageChanged = false) mustBe
        controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
    }

    "must keep the normal routes when the type of the controlling body is not changed and the check page is not in its change flow" in {
      Seq(None, Some(Soleproprietor)).foreach { previous =>
        val completed = withoutBusinessPartnerNumber(complete(Soleproprietor, previous))

        navigator.nextPage(ControllingBodySoleProprietorPage, NormalMode, completed, isPageChanged = false) mustBe
          controllingBodyRoutes.ControllingBodySoleProprietorDobController.onPageLoad()
      }
    }
  }

  private def withoutBusinessPartnerNumber(answers: UserAnswers): UserAnswers =
    answers.remove(ControllingBodyBusinessPartnerNumberPage).success.value

  // The pages that the page to check the controlling body details links to, with the type of controlling body that shows them and
  // whether it is incorporated in the UK
  private val changeFlowPages: Seq[(BusinessType, Boolean, Page)] =
    Seq(ControllingBodySoleProprietorPage, ControllingBodyDateOfBirthPage, ControllingBodyAddNINumberYesNoPage, ControllingBodyNinoPage)
      .map((Soleproprietor, true, _)) ++
      Seq(ControllingBodyBusinessNamePage, ControllingBodyIsUkIncorporatedPage, ControllingBodyDateOfIncorporationPage, ControllingBodyCrnPage)
        .map((Corporatebody, true, _)) ++
      Seq(ControllingBodyCountryOfIncorporationPage, ControllingBodyForeignCorpRefPage).map((Corporatebody, false, _)) ++
      Seq(
        ControllingBodyAddTradingNameYesNoPage,
        ControllingBodyTradingNamePage,
        ControllingBodyUtrPage,
        ControllingBodyVATScreenerPage,
        ControllingBodyVrnPage,
        ControllingBodyContactDetailsPage,
        ControllingBodyAddFaxNumberYesNoPage,
        ControllingBodyFaxNumberPage,
        ControllingBodyAddEmailAddressYesNoPage,
        ControllingBodyEmailPage
      ).map((Unincorporatedbody, true, _))

  "Navigator, when a controlling body page is continued from without a change and the type is not changed" - {

    changeFlowPages.foreach { case (current, isUkIncorporated, page) =>
      s"$page of a $current" - {

        val loaded = complete(current, None, isUkIncorporated)

        "must route to the check page for an existing controlling body" in {
          navigator.nextPage(page, NormalMode, loaded, isPageChanged = false) mustBe
            controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
        }

        "must route to the check page for a new controlling body once the user has continued from the check page" in {
          val continued = withoutBusinessPartnerNumber(loaded).set(ControllingBodyChangeFlowPage, true).success.value

          navigator.nextPage(page, NormalMode, continued, isPageChanged = false) mustBe
            controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
        }

        "must route to the check page for a new controlling body once the check page has been shown" in {
          val shown = withoutBusinessPartnerNumber(loaded).set(ControllingBodyCheckDetailsShownPage, true).success.value

          navigator.nextPage(page, NormalMode, shown, isPageChanged = false) mustBe
            controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
        }

        "must keep the normal route for a new controlling body before the check page has been shown" in {
          val added = withoutBusinessPartnerNumber(loaded)

          navigator.nextPage(page, NormalMode, added, isPageChanged = false) mustBe
            navigator.nextPage(page, NormalMode, added, isPageChanged = true)
        }
      }
    }

    "must route to the check page also when a mandatory detail is missing" in {
      val incomplete = complete(Corporatebody, None).remove(ControllingBodyAddressPage).success.value

      navigator.nextPage(ControllingBodyUtrPage, NormalMode, incomplete, isPageChanged = false) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
    }

    "must keep the normal route when the answer was changed" in {
      navigator.nextPage(ControllingBodyUtrPage, NormalMode, complete(Corporatebody, None), isPageChanged = true) mustBe
        controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
    }

    "must keep the normal route of a page of another section" in {
      navigator.nextPage(BusinessFaxNumberPage, NormalMode, complete(Corporatebody, None), isPageChanged = false) mustBe
        controllers.businesscontactdetails.routes.CheckBusinessContactDetailsController.onPageLoad()
    }
  }

  "Navigator, given the answers from before the submit" - {

    val utr = "1234567890"
    val before = complete(Corporatebody, None)

    "must treat the same answer as unchanged" in {
      val after = before.set(ControllingBodyUtrPage, utr).success.value

      navigator.nextPage(ControllingBodyUtrPage, NormalMode, after, previousAnswers = before) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
    }

    "must treat another answer as changed" in {
      val after = before.set(ControllingBodyUtrPage, "5202020208").success.value

      navigator.nextPage(ControllingBodyUtrPage, NormalMode, after, previousAnswers = before) mustBe
        controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
    }

    "must treat a first answer as changed" in {
      val withoutUtr = before.remove(ControllingBodyUtrPage).success.value
      val after = withoutUtr.set(ControllingBodyUtrPage, utr).success.value

      navigator.nextPage(ControllingBodyUtrPage, NormalMode, after, previousAnswers = withoutUtr) mustBe
        controllingBodyRoutes.ControllingBodyVATScreenerController.onPageLoad()
    }

    "must treat a loaded answer submitted again as unchanged" in {
      val loaded = UserAnswers("id")
        .withSectionLoaded(ControllingBodySection, Instant.EPOCH)
        .setOriginal(ControllingBodyBusinessPartnerNumberPage, "1234567890")
        .flatMap(_.setOriginal(ControllingBodyUtrPage, utr))
        .success
        .value
      val after = loaded.set(ControllingBodyUtrPage, utr).success.value

      navigator.nextPage(ControllingBodyUtrPage, NormalMode, after, previousAnswers = loaded) mustBe
        controllingBodyRoutes.CheckControllingBodyDetailsController.onPageLoad()
    }
  }
}
