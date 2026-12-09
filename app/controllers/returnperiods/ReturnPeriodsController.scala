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

package controllers.returnperiods

import config.FrontendAppConfig
import controllers.actions.*
import controllers.routes
import forms.returnperiods.{NoReturnPeriodsSetFormProvider, NonStandardLastReturnPeriodsFormProvider, NonStandardNotLastReturnPeriodsFormProvider, NonStandardNotSubmittedReturnPeriodsFormProvider, StandardReturnPeriodsFormProvider}
import models.requests.DataRequest
import models.{CheckMode, Mode, NoReturnPeriodsSet, NonStandardNotSubmittedReturnPeriodsOptions, NonStandardReturnPeriodsOptions, NormalMode, StandardReturnPeriodsOptions, UserAnswers}
import navigation.Navigator
import pages.QuestionPage
import pages.returnperiods.*
import play.api.data.Form
import play.api.i18n.{I18nSupport, Messages, MessagesApi}
import play.api.libs.json.{Reads, Writes}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import play.twirl.api.HtmlFormat
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.returnperiods.{NonStandardNotSubmittedReturnPeriodsViewModel, NonStandardReturnPeriodsViewModel}
import views.html.returnperiods.*

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ReturnPeriodsController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  authorise: AuthorisedAction,
  getData: DataRetrievalAction,
  appConfig: FrontendAppConfig,
  requireData: GamblingReturnPeriodsDataRequiredAction,
  nonStandardNonSubmittedPeriodFormProvider: NonStandardNotSubmittedReturnPeriodsFormProvider,
  nonStandardNotLastPeriodFormProvider: NonStandardLastReturnPeriodsFormProvider,
  standardPeriodFormProvider: StandardReturnPeriodsFormProvider,
  noReturnPeriodsSetFormProvider: NoReturnPeriodsSetFormProvider,
  nonStandardNotLastReturnPeriodsFormProvider: NonStandardNotLastReturnPeriodsFormProvider,
  val controllerComponents: MessagesControllerComponents,
  nonStandardReturnPeriodsView: NonStandardReturnPeriodsView,
  nonStandardNotSubmittedReturnPeriodsView: NonStandardNotSubmittedReturnPeriodsView,
  standardReturnPeriodsView: StandardReturnPeriodsView,
  noReturnPeriodsSetView: NoReturnPeriodsSetView,
  lockedReturnPeriodsSetView: LockedReturnPeriodsView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  import ReturnPeriodsController.*

  private val standardForm: Form[StandardReturnPeriodsOptions] = standardPeriodFormProvider()
  private val nonStandardLastForm: Form[NonStandardReturnPeriodsOptions] = nonStandardNotLastPeriodFormProvider()
  private val nonStandardNotLastForm: Form[Boolean] = nonStandardNotLastReturnPeriodsFormProvider()
  private val nonStandardNotSubmittedForm: Form[NonStandardNotSubmittedReturnPeriodsOptions] = nonStandardNonSubmittedPeriodFormProvider()
  private val noPeriodsSetForm: Form[NoReturnPeriodsSet] = noReturnPeriodsSetFormProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData) { implicit request =>
    screenFor(request.userAnswers) match {
      case Some(NoPeriodsSet) =>
        Ok(noReturnPeriodsSetView(prepare(noPeriodsSetForm, ReturnPeriodsChoicePage), mode))

      case Some(LockedPeriods) =>
        Ok(lockedReturnPeriodsSetView())

      case Some(Standard(returnPeriodsId)) =>
        val preparedForm =
          if (mode == CheckMode) {
            standardForm.fill(
              StandardReturnPeriodsOptions.KeepStandardReturnPeriod
            )
          } else {
            prepare(
              standardForm,
              StandardReturnPeriodsPage
            )
          }

        Ok(
          standardReturnPeriodsView(
            preparedForm,
            mode,
            returnPeriodsId
          )
        )

      case Some(NonStandard(viewModel)) =>
        Ok(
          nonStandardReturnPeriodsView(prepare(nonStandardLastForm, NonStandardReturnPeriodsPage), viewModel, mode, appConfig.gamblingDutiesEnquiries)
        )

      case Some(NonStandardNotLast(viewModel)) =>
        Ok(
          nonStandardReturnPeriodsView(prepare(nonStandardNotLastForm, NonStandardNotLastReturnPeriodsYesNoPage),
                                       viewModel,
                                       mode,
                                       appConfig.gamblingDutiesEnquiries
                                      )
        )

      case Some(NonStandardNotSubmitted(viewModel)) =>
        Ok(nonStandardNotSubmittedReturnPeriodsView(prepare(nonStandardNotSubmittedForm, NonStandardNotSubmittedReturnPeriodsPage), viewModel, mode))

      case None =>
        Redirect(routes.SystemErrorController.onPageLoad())
    }
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (authorise andThen getData andThen requireData).async { implicit request =>
    screenFor(request.userAnswers) match {
      case Some(NoPeriodsSet) =>
        noPeriodsSetForm
          .bindFromRequest()
          .fold(
            formWithErrors =>
              Future.successful(
                BadRequest(
                  noReturnPeriodsSetView(formWithErrors, mode)
                )
              ),
            value => {
              val previousChoice =
                request.userAnswers.get(ReturnPeriodsChoicePage)

              val hasChangedType =
                previousChoice.exists(_ != value)

              val returnPeriodsChanged =
                hasChangedType ||
                  request.userAnswers
                    .get(ReturnPeriodsChangesPage)
                    .contains(true)

              val answersToUpdate =
                if (hasChangedType) {
                  clearReturnPeriodAnswers(request.userAnswers)
                } else {
                  scala.util.Success(request.userAnswers)
                }

              for {
                answersAfterClear <- Future.fromTry(answersToUpdate)

                updatedAnswers <- Future.fromTry(
                                    answersAfterClear
                                      .set(
                                        ReturnPeriodsChoicePage,
                                        value
                                      )
                                      .flatMap(
                                        _.set(
                                          ReturnPeriodsSubmittedPage,
                                          true
                                        )
                                      )
                                      .flatMap(
                                        _.set(
                                          ReturnPeriodsChangesPage,
                                          returnPeriodsChanged
                                        )
                                      )
                                  )

                _ <- sessionRepository.set(updatedAnswers)

              } yield {
                if (mode == CheckMode && !hasChangedType) {
                  Redirect(
                    controllers.returnperiods.routes.CheckReturnPeriodsController
                      .onPageLoad()
                  )
                } else if (mode == CheckMode && hasChangedType) {
                  Redirect(
                    controllers.returnperiods.routes.ChooseReturnPeriodsController
                      .onPageLoad(NormalMode)
                  )
                } else {
                  Redirect(
                    navigator.nextPage(
                      ReturnPeriodsChoicePage,
                      mode,
                      updatedAnswers
                    )
                  )
                }
              }
            }
          )
      case Some(LockedPeriods) =>
        Future.successful(Redirect(controllers.routes.ChangeRegistrationDetailsController.onPageLoad()))

      case Some(Standard(returnPeriodsId)) =>
        submitStandard(
          returnPeriodsId,
          mode
        )

      case Some(NonStandard(viewModel)) =>
        submitNonStandard(
          viewModel,
          mode
        )

      case Some(NonStandardNotLast(viewModel)) =>
        submitNonStandardNotLast(
          viewModel,
          mode
        )

      case Some(NonStandardNotSubmitted(viewModel)) =>
        submit(nonStandardNotSubmittedForm, NonStandardNotSubmittedReturnPeriodsPage, mode)(errors =>
          nonStandardNotSubmittedReturnPeriodsView(errors, viewModel, mode)
        )

      case None =>
        Future.successful(Redirect(routes.SystemErrorController.onPageLoad()))

    }
  }

  private def screenFor(
    userAnswers: UserAnswers
  )(implicit messages: Messages): Option[ReturnPeriodsScreen] =
    userAnswers.get(GamblingReturnPeriodsPage).flatMap { periods =>

      val displayPeriods =
        periodsForDisplay(userAnswers, periods)

      val hasSwitchedToNonStandard =
        userAnswers
          .get(HasSwitchedToNonStandardValuesPage)
          .contains(true)

      val hasSubmittedNonStandard =
        userAnswers
          .get(HasSubmittedNonStandardPeriodsPage)
          .contains(true)

      val switchedToNonStandardButNonSubmitted =
        hasSwitchedToNonStandard &&
          !hasSubmittedNonStandard

      val switchedToStandardFromNotLast =
        userAnswers
          .get(NonStandardNotLastReturnPeriodsYesNoPage)
          .contains(true)

      val switchedToStandardFromLast =
        userAnswers
          .get(NonStandardReturnPeriodsPage)
          .contains(
            NonStandardReturnPeriodsOptions.SwitchToStandard
          )

      val hasSwitchedToStandard =
        switchedToStandardFromNotLast ||
          switchedToStandardFromLast

      val hasSubmittedReturnPeriods =
        userAnswers
          .get(ReturnPeriodsSubmittedPage)
          .contains(true)

      val hasStandardReturnPeriods =
        userAnswers
          .get(HasExistingNstpValuesPage)
          .contains(false)

      val switchedToStandardAndSubmitted =
        hasSwitchedToStandard &&
          hasSubmittedReturnPeriods &&
          hasStandardReturnPeriods

      val isInLastNstp =
        periods.isInLastNstp.contains(true)

      val hasCompletedNoPeriodsToNonStandard =
        userAnswers
          .get(ReturnPeriodsChoicePage)
          .contains(NoReturnPeriodsSet.Nonstandard) &&
          hasSubmittedReturnPeriods &&
          userAnswers
            .get(ReturnPeriodsChangesPage)
            .contains(true) &&
          userAnswers
            .get(HasExistingNstpValuesPage)
            .contains(true) &&
          userAnswers
            .get(ChooseReturnPeriodsPage)
            .isDefined &&
          userAnswers
            .get(NonStandardPeriodDate8Page)
            .isDefined

      val hasCompletedNoPeriodsToStandard =
        periods.returnPeriodsId.isEmpty &&
          userAnswers
            .get(ReturnPeriodsChoicePage)
            .contains(NoReturnPeriodsSet.Standard) &&
          hasSubmittedReturnPeriods &&
          userAnswers
            .get(HasExistingNstpValuesPage)
            .contains(false) &&
          userAnswers
            .get(ChooseReturnPeriodsPage)
            .isDefined

      if (hasCompletedNoPeriodsToNonStandard) {

        val nonStandardPeriods =
          displayPeriods.copy(
            hasExistingNstpValues = Some(true),
            isInLastNstp          = Some(true),
            returnPeriodsId       = userAnswers.get(ChooseReturnPeriodsPage)
          )

        NonStandardReturnPeriodsViewModel
          .from(nonStandardPeriods)
          .map { viewModel =>
            NonStandard(
              viewModel.copy(
                isCompletedSwitchToNonStandard = true
              )
            )
          }

      } else if (hasCompletedNoPeriodsToStandard) {

        Some(
          Standard(
            userAnswers
              .get(ChooseReturnPeriodsPage)
              .map(_.toString)
          )
        )

      } else if periods.returnPeriodsId.isEmpty then {
        Some(NoPeriodsSet)

      } else if switchedToStandardAndSubmitted then {
        Some(LockedPeriods)

      } else {
        periods.hasExistingNstpValues.flatMap {

          // Standard to non-standard, completed journey
          case false
              if userAnswers
                .get(StandardReturnPeriodsPage)
                .contains(StandardReturnPeriodsOptions.SwitchToNonStandard) &&
                hasSubmittedReturnPeriods &&
                userAnswers
                  .get(ReturnPeriodsChangesPage)
                  .contains(true) &&
                userAnswers
                  .get(HasExistingNstpValuesPage)
                  .contains(true) =>
            val nonStandardPeriods =
              displayPeriods.copy(
                hasExistingNstpValues = Some(true),
                isInLastNstp          = Some(true),
                returnPeriodsId = userAnswers
                  .get(ChooseReturnPeriodsPage)
                  .orElse(periods.returnPeriodsId)
              )

            NonStandardReturnPeriodsViewModel
              .from(nonStandardPeriods)
              .map { viewModel =>
                NonStandard(
                  viewModel.copy(
                    isCompletedSwitchToNonStandard = true
                  )
                )
              }

          // Existing standard journeys
          case false =>
            val returnPeriodsIdForDisplay =
              if (
                hasSubmittedReturnPeriods &&
                userAnswers
                  .get(ReturnPeriodsChangesPage)
                  .contains(true)
              ) {
                userAnswers
                  .get(ChooseReturnPeriodsPage)
                  .orElse(periods.returnPeriodsId)
              } else {
                periods.returnPeriodsId
              }

            Some(
              Standard(
                returnPeriodsIdForDisplay.map(_.toString)
              )
            )

          // Existing non-standard, not submitted
          case true if switchedToNonStandardButNonSubmitted =>
            NonStandardNotSubmittedReturnPeriodsViewModel
              .from(periods)
              .map(NonStandardNotSubmitted(_))

          // Existing non-standard, last period
          case true if isInLastNstp =>
            val hasCompletedNonStandardDateChanges =
              userAnswers
                .get(NonStandardReturnPeriodsPage)
                .contains(
                  NonStandardReturnPeriodsOptions.KeepNonStandardAndChangeDates
                ) &&
                hasSubmittedReturnPeriods &&
                userAnswers
                  .get(ReturnPeriodsChangesPage)
                  .contains(true) &&
                userAnswers
                  .get(NonStandardPeriodDate8Page)
                  .isDefined

            NonStandardReturnPeriodsViewModel
              .from(displayPeriods)
              .map { viewModel =>
                NonStandard(
                  viewModel.copy(
                    isCompletedSwitchToNonStandard = hasCompletedNonStandardDateChanges
                  )
                )
              }

          // Existing non-standard, not last period
          case true =>
            NonStandardReturnPeriodsViewModel
              .from(displayPeriods)
              .map(NonStandardNotLast(_))
        }
      }
    }

  private def prepare[A: Reads](form: Form[A], page: QuestionPage[A])(implicit request: DataRequest[?]): Form[A] =
    request.userAnswers.get(page).fold(form)(form.fill)

  private def periodsForDisplay(
    userAnswers: UserAnswers,
    periods: models.GamblingReturnPeriods
  ): models.GamblingReturnPeriods = {

    val hasChangedNonStandardDates =
      userAnswers
        .get(ReturnPeriodsChangesPage)
        .contains(true) &&
        userAnswers
          .get(NonStandardPeriodDate1Page)
          .isDefined

    val hasSubmitted =
      userAnswers
        .get(ReturnPeriodsSubmittedPage)
        .contains(true)

    if (hasChangedNonStandardDates && hasSubmitted) {
      periods.copy(
        nstpEndDate1 = userAnswers.get(NonStandardPeriodDate1Page).orElse(periods.nstpEndDate1),
        nstpEndDate2 = userAnswers.get(NonStandardPeriodDate2Page).orElse(periods.nstpEndDate2),
        nstpEndDate3 = userAnswers.get(NonStandardPeriodDate3Page).orElse(periods.nstpEndDate3),
        nstpEndDate4 = userAnswers.get(NonStandardPeriodDate4Page).orElse(periods.nstpEndDate4),
        nstpEndDate5 = userAnswers.get(NonStandardPeriodDate5Page).orElse(periods.nstpEndDate5),
        nstpEndDate6 = userAnswers.get(NonStandardPeriodDate6Page).orElse(periods.nstpEndDate6),
        nstpEndDate7 = userAnswers.get(NonStandardPeriodDate7Page).orElse(periods.nstpEndDate7),
        nstpEndDate8 = userAnswers.get(NonStandardPeriodDate8Page).orElse(periods.nstpEndDate8)
      )
    } else {
      periods
    }
  }

  private def clearNonStandardDates(
    userAnswers: UserAnswers
  ): scala.util.Try[UserAnswers] =
    userAnswers
      .remove(NonStandardPeriodDate1Page)
      .flatMap(_.remove(NonStandardPeriodDate2Page))
      .flatMap(_.remove(NonStandardPeriodDate3Page))
      .flatMap(_.remove(NonStandardPeriodDate4Page))
      .flatMap(_.remove(NonStandardPeriodDate5Page))
      .flatMap(_.remove(NonStandardPeriodDate6Page))
      .flatMap(_.remove(NonStandardPeriodDate7Page))
      .flatMap(_.remove(NonStandardPeriodDate8Page))

  private def clearReturnPeriodAnswers(
    userAnswers: UserAnswers
  ): scala.util.Try[UserAnswers] =
    userAnswers
      .remove(ChooseReturnPeriodsPage)
      .flatMap(clearNonStandardDates)

  private def submitNonStandard(
    viewModel: NonStandardReturnPeriodsViewModel,
    mode: Mode
  )(implicit request: DataRequest[AnyContent]): Future[Result] =
    nonStandardLastForm
      .bindFromRequest()
      .fold(
        formWithErrors =>
          Future.successful(
            BadRequest(
              nonStandardReturnPeriodsView(
                formWithErrors,
                viewModel,
                mode,
                appConfig.gamblingDutiesEnquiries
              )
            )
          ),
        value => {
          val existingReturnPeriodsId =
            request.userAnswers
              .get(ChooseReturnPeriodsPage)
              .orElse(
                request.userAnswers
                  .get(GamblingReturnPeriodsPage)
                  .flatMap(_.returnPeriodsId)
              )

          val answersWithSelection =
            request.userAnswers.set(
              NonStandardReturnPeriodsPage,
              value
            )

          val updatedAnswers =
            value match {

              case NonStandardReturnPeriodsOptions.SwitchToStandard =>
                existingReturnPeriodsId match {
                  case Some(returnPeriodsId) =>
                    val isNoPeriodsToNonStandard =
                      request.userAnswers
                        .get(ReturnPeriodsChoicePage)
                        .contains(NoReturnPeriodsSet.Nonstandard) &&
                        request.userAnswers
                          .get(GamblingReturnPeriodsPage)
                          .flatMap(_.returnPeriodsId)
                          .isEmpty

                    for {
                      answers <- answersWithSelection

                      answersAfterClear <-
                        clearNonStandardDates(answers)

                      answersAfterChoice <-
                        if (isNoPeriodsToNonStandard) {
                          answersAfterClear.remove(ChooseReturnPeriodsPage)
                        } else {
                          scala.util.Success(answersAfterClear)
                        }

                      answersAfterSubmitted <-
                        answersAfterChoice.set(
                          ReturnPeriodsSubmittedPage,
                          true
                        )

                      answersAfterChanges <-
                        answersAfterSubmitted.set(
                          ReturnPeriodsChangesPage,
                          true
                        )

                      answersAfterNstp <-
                        answersAfterChanges.set(
                          HasExistingNstpValuesPage,
                          false
                        )

                      finalAnswers <-
                        if (isNoPeriodsToNonStandard) {
                          answersAfterNstp.set(
                            ReturnPeriodsChoicePage,
                            NoReturnPeriodsSet.Standard
                          )
                        } else {
                          scala.util.Success(answersAfterNstp)
                        }
                    } yield finalAnswers

                  case None =>
                    scala.util.Failure(
                      new IllegalStateException(
                        "Return periods ID is missing"
                      )
                    )
                }

              case NonStandardReturnPeriodsOptions.KeepNonStandardAndChangeDates =>
                existingReturnPeriodsId match {
                  case Some(returnPeriodsId) =>
                    for {
                      answers <- answersWithSelection

                      answersWithId <-
                        if (answers.get(ChooseReturnPeriodsPage).isDefined) {
                          scala.util.Success(answers)
                        } else {
                          answers.set(
                            ChooseReturnPeriodsPage,
                            returnPeriodsId
                          )
                        }

                      answersWithNstp <-
                        answersWithId.set(
                          HasExistingNstpValuesPage,
                          true
                        )

                      answersWithSubmitted <-
                        answersWithNstp.set(
                          ReturnPeriodsSubmittedPage,
                          true
                        )

                      finalAnswers <-
                        answersWithSubmitted.set(
                          ReturnPeriodsChangesPage,
                          true
                        )
                    } yield finalAnswers

                  case None =>
                    scala.util.Failure(
                      new IllegalStateException(
                        "Return periods ID is required when keeping non-standard return periods and changing dates"
                      )
                    )
                }

              case NonStandardReturnPeriodsOptions.KeepNonStandard =>
                for {
                  answers <- answersWithSelection

                  answersWithNstp <-
                    answers.set(
                      HasExistingNstpValuesPage,
                      true
                    )

                  answersWithSubmitted <-
                    answersWithNstp.set(
                      ReturnPeriodsSubmittedPage,
                      true
                    )

                  finalAnswers <-
                    if (answersWithSubmitted.get(ReturnPeriodsChangesPage).isDefined) {
                      scala.util.Success(answersWithSubmitted)
                    } else {
                      answersWithSubmitted.set(
                        ReturnPeriodsChangesPage,
                        false
                      )
                    }

                } yield finalAnswers
            }

          for {
            answers <- Future.fromTry(updatedAnswers)
            _       <- sessionRepository.set(answers)
          } yield Redirect(
            navigator.nextPage(
              NonStandardReturnPeriodsPage,
              mode,
              answers
            )
          )
        }
      )

  private def submitStandard(
    returnPeriodsId: Option[String],
    mode: Mode
  )(implicit request: DataRequest[AnyContent]): Future[Result] = {

    standardForm
      .bindFromRequest()
      .fold(
        formWithErrors =>
          Future.successful(
            BadRequest(
              standardReturnPeriodsView(
                formWithErrors,
                mode,
                returnPeriodsId
              )
            )
          ),
        value => {

          val isNoPeriodsJourney =
            request.userAnswers
              .get(GamblingReturnPeriodsPage)
              .flatMap(_.returnPeriodsId)
              .isEmpty

          val isSwitchingToNonStandard =
            value == StandardReturnPeriodsOptions.SwitchToNonStandard

          val updatedAnswers =
            for {
              answers <- request.userAnswers.set(
                           StandardReturnPeriodsPage,
                           value
                         )

              finalAnswers <-
                if (isNoPeriodsJourney && isSwitchingToNonStandard) {
                  for {
                    answersWithChoice <- answers.set(
                                           ReturnPeriodsChoicePage,
                                           NoReturnPeriodsSet.Nonstandard
                                         )

                    answersAfterClear <-
                      clearNonStandardDates(answersWithChoice)

                    answersWithoutId <-
                      answersAfterClear.remove(ChooseReturnPeriodsPage)

                    answersWithChanges <-
                      answersWithoutId.set(
                        ReturnPeriodsChangesPage,
                        true
                      )

                    updatedAnswers <-
                      answersWithChanges.set(
                        HasExistingNstpValuesPage,
                        false
                      )
                  } yield updatedAnswers
                } else {
                  scala.util.Success(answers)
                }
            } yield finalAnswers

          for {
            answers <- Future.fromTry(updatedAnswers)
            _       <- sessionRepository.set(answers)
          } yield Redirect(
            navigator.nextPage(
              StandardReturnPeriodsPage,
              mode,
              answers
            )
          )
        }
      )
  }

  private def submitNonStandardNotLast(
    viewModel: NonStandardReturnPeriodsViewModel,
    mode: Mode
  )(implicit request: DataRequest[AnyContent]): Future[Result] =
    nonStandardNotLastForm
      .bindFromRequest()
      .fold(
        formWithErrors =>
          Future.successful(
            BadRequest(
              nonStandardReturnPeriodsView(
                formWithErrors,
                viewModel,
                mode,
                appConfig.gamblingDutiesEnquiries
              )
            )
          ),
        value => {
          val existingReturnPeriodsId =
            request.userAnswers
              .get(GamblingReturnPeriodsPage)
              .flatMap(_.returnPeriodsId)

          val updatedAnswers =
            request.userAnswers
              .set(
                NonStandardNotLastReturnPeriodsYesNoPage,
                value
              )
              .flatMap { answers =>
                if (value) {
                  existingReturnPeriodsId match {

                    case Some(returnPeriodsId) =>
                      answers
                        .set(
                          ChooseReturnPeriodsPage,
                          returnPeriodsId
                        )
                        .flatMap(
                          _.set(
                            NonStandardReturnPeriodsPage,
                            NonStandardReturnPeriodsOptions.SwitchToStandard
                          )
                        )
                        .flatMap(
                          _.set(
                            ReturnPeriodsSubmittedPage,
                            true
                          )
                        )
                        .flatMap(
                          _.set(
                            ReturnPeriodsChangesPage,
                            true
                          )
                        )
                        .flatMap(
                          _.set(
                            HasExistingNstpValuesPage,
                            false
                          )
                        )

                    case None =>
                      scala.util.Failure(
                        new IllegalStateException(
                          "Return periods ID is missing"
                        )
                      )
                  }
                } else {
                  scala.util.Success(answers)
                }
              }

          for {
            answers <- Future.fromTry(updatedAnswers)
            _       <- sessionRepository.set(answers)
          } yield Redirect(
            navigator.nextPage(
              NonStandardNotLastReturnPeriodsYesNoPage,
              mode,
              answers
            )
          )
        }
      )

  private def submit[A: Writes](form: Form[A], page: QuestionPage[A], mode: Mode)(
    errorView: Form[A] => HtmlFormat.Appendable
  )(implicit request: DataRequest[AnyContent]): Future[Result] = form
    .bindFromRequest()
    .fold(
      formWithErrors => Future.successful(BadRequest(errorView(formWithErrors))),
      value =>
        for {
          updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
          _              <- sessionRepository.set(updatedAnswers)
        } yield Redirect(navigator.nextPage(page, mode, updatedAnswers))
    )
}

object ReturnPeriodsController {
  private sealed trait ReturnPeriodsScreen
  private case object NoPeriodsSet                                                                           extends ReturnPeriodsScreen
  private case object LockedPeriods                                                                          extends ReturnPeriodsScreen
  private final case class Standard(returnPeriodsId: Option[String])                                         extends ReturnPeriodsScreen
  private final case class NonStandard(viewModel: NonStandardReturnPeriodsViewModel)                         extends ReturnPeriodsScreen
  private final case class NonStandardNotSubmitted(viewModel: NonStandardNotSubmittedReturnPeriodsViewModel) extends ReturnPeriodsScreen
  private final case class NonStandardNotLast(viewModel: NonStandardReturnPeriodsViewModel)                  extends ReturnPeriodsScreen
}
