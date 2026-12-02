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
import models.{Address, ContactNumber, SoleProprietorName, UserAnswers}
import models.controllingbody.ControllingBodyDetails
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
          details        <- gamblingConnector.getControllingBodyDetails(request.mgdRegNum)
          updatedAnswers <- Future.fromTry(setControllingBodyDetails(details, answers))
          saved          <- sessionRepository.set(updatedAnswers)
        } yield saved match {
          case true  => Right(DataRequest(request.request, request.mgdRegNum, updatedAnswers))
          case false => Left(Redirect(routes.SystemErrorController.onPageLoad()))
        }).recover { case NonFatal(e) =>
          logger.warn("Unable to load controlling body details", e)
          Left(Redirect(routes.SystemErrorController.onPageLoad()))
        }
    }
  }

  private def setControllingBodyDetails(details: ControllingBodyDetails, answers: UserAnswers): Try[UserAnswers] = {

    val address = details.address1.map { address1 =>
      Address(
        address1 = address1,
        address2 = details.address2,
        address3 = details.address3,
        address4 = details.address4,
        postcode = details.postcode,
        country  = details.country
      )
    }

    val contactNumberDetails: Option[ContactNumber] =
      (details.phoneNumber, details.mobilePhoneNumber) match {
        case (None, None) => None
        case (phoneNumber, mobilePhoneNumber) =>
          Some(ContactNumber(phoneNumber, mobilePhoneNumber))
      }

    val loadedAnswers = answers.withSectionLoaded(ControllingBodySection, Instant.now(clock))

    for {
      updatedAnswers <- loadedAnswers.setOriginalIfDefined(ControllingBodyBusinessPartnerNumberPage, details.businessPartnerNumber)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyDateOfJoiningPage, details.dateOfJoining)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyDateOfLeavingPage, details.dateOfLeaving)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyAddressPage, address)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyAdditionalInfoPage, details.adi)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyIomOrCiFlagPage, details.isIomOrCiFlag.flatMap(parseIomOrCiFlag))
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyContactDetailsPage, contactNumberDetails)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyFaxNumberPage, details.faxNumber)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyEmailPage, details.emailAddr)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyDateOfIncorporationPage, details.dateOfIncorporation)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyCountryOfIncorporationPage, details.countryOfIncorporation)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyForeignCorpRefPage, details.foreignCorporateRef)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyDateOfBirthPage, details.dateOfBirth)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyNinoPage, details.nino)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyUtrPage, details.utr.map(_.toString))
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyVrnPage, details.vrn.map(_.toString))
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyCrnPage, details.crn)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyBusinessNamePage, details.businessName)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyTradingNamePage, details.tradingName)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyBusinessTypePage, details.typeOfControllingBody)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyIsRepMemSameAsCbPage, details.isRepMemSameAsCb)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodyIsUkIncorporatedPage, details.isUkIncorporated)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(ControllingBodySoleProprietorPage, buildSoleProprietorName(details))
    } yield updatedAnswers
  }

  private def buildSoleProprietorName(details: ControllingBodyDetails): Option[SoleProprietorName] =
    Option.when(Seq(details.solePropTitle, details.solePropFirstName, details.solePropMiddleName, details.solePropLastName).exists(_.isDefined))(
      SoleProprietorName(
        details.solePropTitle.getOrElse(""),
        details.solePropFirstName.getOrElse(""),
        details.solePropMiddleName,
        details.solePropLastName.getOrElse("")
      )
    )

  private def parseIomOrCiFlag(isIomOrCiFlagString: String): Option[Boolean] = isIomOrCiFlagString.trim.toLowerCase match {
    case "y"     => Some(true)
    case "n"     => Some(false)
    case "1"     => Some(true)
    case "0"     => Some(false)
    case "true"  => Some(true)
    case "false" => Some(false)
    case _       => None
  }

}

trait ControllingBodyDetailsDataRequiredAction extends ActionRefiner[OptionalDataRequest, DataRequest]
