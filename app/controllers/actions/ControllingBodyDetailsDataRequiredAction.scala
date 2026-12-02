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

package controllers.actions

import connectors.GamblingConnector
import controllers.routes
import models.UserAnswers
import models.controllingbody.*
import models.requests.{DataRequest, OptionalDataRequest}
import pages.controllingbody.*
import play.api.Logging
import play.api.mvc.Results.Redirect
import play.api.mvc.{ActionRefiner, Result}
import repositories.SessionRepository
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter

import java.time.{Clock, Instant}
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.Try
import scala.util.control.NonFatal

class ControllingBodyDetailsDataRequiredActionImpl @Inject() (
  val sessionRepository: SessionRepository,
  val gamblingConnector: GamblingConnector,
  clock: Clock
)(implicit val executionContext: ExecutionContext)
    extends ControllingBodyDetailsDataRequiredAction
    with Logging {

  override protected def refine[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] = {
    val answers = request.userAnswers.getOrElse(UserAnswers(request.mgdRegNum))
    answers.isLoaded(ControllingBodySection) match {
      case true => Future.successful(Right(DataRequest(request.request, request.mgdRegNum, answers)))
      case false =>
        given HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)
        (for {
          controllingBody <- gamblingConnector.getControllingBodyDetails(request.mgdRegNum)
          updatedAnswers  <- Future.fromTry(setControllingBody(controllingBody, answers))
          saved           <- sessionRepository.set(updatedAnswers)
        } yield saved match {
          case true  => Right(DataRequest(request.request, request.mgdRegNum, updatedAnswers))
          case false => Left(Redirect(routes.SystemErrorController.onPageLoad()))
        }).recover { case NonFatal(e) =>
          logger.warn("Unable to load controlling body details", e)
          Left(Redirect(routes.SystemErrorController.onPageLoad()))
        }
    }
  }

  private def setControllingBody(controllingBody: ControllingBody, answers: UserAnswers): Try[UserAnswers] = {

    val loadedAnswers = answers.withSectionLoaded(ControllingBodySection, Instant.now(clock))

    controllingBody match {
      case RepresentativeMemberIsControllingBody =>
        loadedAnswers.setOriginal(ControllingBodyIsRepMemSameAsCbPage, true)
      case details: ControllingBodyDetails =>
        for {
          updatedAnswers <- loadedAnswers.setOriginal(ControllingBodyIsRepMemSameAsCbPage, false)
          updatedAnswers <- setCommonDetails(details, updatedAnswers)
          updatedAnswers <- setTypeDetails(details, updatedAnswers)
        } yield updatedAnswers
    }
  }

  private def setCommonDetails(details: ControllingBodyDetails, answers: UserAnswers): Try[UserAnswers] = {
    val contactDetails = details.contactDetails
    for {
      updatedAnswers <- answers.setOriginal(ControllingBodyBusinessTypePage, details.businessType)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyBusinessPartnerNumberPage, details.businessPartnerNumber)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyDateOfJoiningPage, details.dateOfJoining)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyDateOfLeavingPage, details.dateOfLeaving)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyBusinessNamePage, details.businessName)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyTradingNamePage, details.tradingName)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyUtrPage, details.utr)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyVrnPage, details.vrn)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyAddressPage, contactDetails.correspondenceAddress)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyAdditionalInfoPage, contactDetails.additionalInformation)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyIomOrCiFlagPage, contactDetails.iomOrCiFlag)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyContactDetailsPage, contactDetails.contactNumber)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyFaxNumberPage, contactDetails.faxNumber)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyEmailPage, contactDetails.emailAddr)
    } yield updatedAnswers
  }

  private def setTypeDetails(details: ControllingBodyDetails, answers: UserAnswers): Try[UserAnswers] =
    details match {
      case soleProprietor: SoleProprietorControllingBodyDetails =>
        for {
          updatedAnswers <- answers.setOriginalIfDefined(ControllingBodySoleProprietorPage, soleProprietor.soleProprietorName)
          updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyDateOfBirthPage, soleProprietor.dateOfBirth)
          updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyNinoPage, soleProprietor.nino)
        } yield updatedAnswers
      case business: BusinessControllingBodyDetails =>
        for {
          updatedAnswers <- answers.setOriginalIfDefined(ControllingBodyIsUkIncorporatedPage, business.isUkIncorporated)
          updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyDateOfIncorporationPage, business.dateOfIncorporation)
          updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyCrnPage, business.crn)
          updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyCountryOfIncorporationPage, business.countryOfIncorporation)
          updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyForeignCorpRefPage, business.foreignCorporateRef)
        } yield updatedAnswers
    }
}

trait ControllingBodyDetailsDataRequiredAction extends ActionRefiner[OptionalDataRequest, DataRequest]
