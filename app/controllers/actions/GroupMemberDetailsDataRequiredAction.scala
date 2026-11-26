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
import models.groupmemberdetails.MemberDetails
import models.licencespremises.PremisesDetailsResponse
import models.requests.{DataRequest, OptionalDataRequest}
import models.{Address, ContactNumber, UserAnswers}
import pages.groupmemberdetails.*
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

// Loads the details of one member of the group, the first time a screen of the member is opened. The backend returns
// one member per call, so the loader is built for the member's business partner number, which the screen has from its
// route.
class GroupMemberDetailsDataRequiredActionImpl @Inject() (
  val sessionRepository: SessionRepository,
  val gamblingConnector: GamblingConnector,
  clock: Clock
)(implicit val executionContext: ExecutionContext)
    extends GroupMemberDetailsDataRequiredAction
    with Logging {

  override def apply(businessPartnerNumber: String): ActionRefiner[OptionalDataRequest, DataRequest] =
    new ActionRefiner[OptionalDataRequest, DataRequest] {
      override protected def executionContext: ExecutionContext = GroupMemberDetailsDataRequiredActionImpl.this.executionContext

      override protected def refine[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] =
        load(businessPartnerNumber, request)
    }

  private[actions] def load[A](businessPartnerNumber: String, request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] = {
    val section = GroupMemberDetailsSection(businessPartnerNumber)
    request.userAnswers match {
      case Some(userAnswers) if userAnswers.isLoaded(section) =>
        logger.info(s"Member Details already loaded for id ${userAnswers.id}")
        Future.successful(Right(DataRequest(request.request, request.mgdRegNum, userAnswers)))

      case optionalAnswers =>
        logger.info(s"Loading Member Details for id ${request.mgdRegNum}")
        given HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)
        val answers = optionalAnswers.getOrElse(UserAnswers(request.mgdRegNum))
        saveUserAnswersToSession(section, answers, request)
    }
  }

  private def saveUserAnswersToSession[A](section: GroupMemberDetailsSection, answers: UserAnswers, request: OptionalDataRequest[A])(using
    HeaderCarrier
  ): Future[Either[Result, DataRequest[A]]] =
    gamblingConnector.getMemberDetails(answers.id, section.businessPartnerNumber) flatMap { memberDetails =>

      setMemberDetails(section, memberDetails, answers) map { updatedAnswers =>
        logger.info("User Answers updated with Member Details. Saving User Answers")
        sessionRepository.set(updatedAnswers) map {
          case true =>
            logger.info("User Answers saved.")
            Right(DataRequest(request.request, request.mgdRegNum, updatedAnswers))
          case false =>
            logger.info("User Answers failed.")
            Left(Redirect(routes.SystemErrorController.onPageLoad()))
        }
      } getOrElse Future.successful(Left(Redirect(routes.SystemErrorController.onPageLoad())))

    } recover { case NonFatal(e) =>
      logger.warn(s"Unable to populate User Answers with Member Details for id ${request.mgdRegNum}", e)
      Left(Redirect(routes.SystemErrorController.onPageLoad()))
    }

  // Every item the backend returns is carried into the original answers, also those no screen shows yet, so that none
  // of them looks removed when the member is submitted. A response with no member data still marks the member loaded.
  private def setMemberDetails(section: GroupMemberDetailsSection, memberDetails: MemberDetails, answers: UserAnswers): Try[UserAnswers] = {
    logger.info("Setting User Answers for Member Details")
    val loadedAnswers = answers.withSectionLoaded(section, Instant.now(clock))
    val businessPartnerNumber = section.businessPartnerNumber
    for {
      updatedAnswers <- setEntity(businessPartnerNumber, memberDetails, loadedAnswers)
      updatedAnswers <- setContact(businessPartnerNumber, memberDetails, updatedAnswers)
      updatedAnswers <- setTrading(businessPartnerNumber, memberDetails, updatedAnswers)
      updatedAnswers <- setLicences(businessPartnerNumber, memberDetails, updatedAnswers)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(
                          MemberDetailsPremisesPage(businessPartnerNumber),
                          Option.when(memberDetails.premises.nonEmpty)(PremisesDetailsResponse(totalRows = None, premises = memberDetails.premises))
                        )
    } yield updatedAnswers
  }

  private def setEntity(businessPartnerNumber: String, memberDetails: MemberDetails, answers: UserAnswers): Try[UserAnswers] = {
    val entity = memberDetails.entity
    for {
      updatedAnswers <- answers.setOriginalIfDefined(MemberDetailsBusinessNamePage(businessPartnerNumber), entity.businessName)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsTradingNamePage(businessPartnerNumber), entity.tradingName)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsCrnPage(businessPartnerNumber), entity.crn)
      updatedAnswers <-
        updatedAnswers.setOriginalIfDefined(MemberDetailsDateOfIncorporationPage(businessPartnerNumber), entity.dateOfIncorporation)
      updatedAnswers <-
        updatedAnswers.setOriginalIfDefined(MemberDetailsCountryOfIncorporationPage(businessPartnerNumber), entity.countryOfIncorporation)
      updatedAnswers <-
        updatedAnswers.setOriginalIfDefined(MemberDetailsForeignCorporateRefPage(businessPartnerNumber), entity.foreignCorporateRef)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsUtrPage(businessPartnerNumber), entity.utr)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsVrnPage(businessPartnerNumber), entity.vrn)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsIsUkIncorporatedPage(businessPartnerNumber), entity.isUkIncorporated)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsIsRepMemSameAsCbPage(businessPartnerNumber), entity.isRepMemSameAsCb)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsDateOfJoiningPage(businessPartnerNumber), entity.dateOfJoining)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsDateOfLeavingPage(businessPartnerNumber), entity.dateOfLeaving)
      updatedAnswers <-
        updatedAnswers.setOriginalIfDefined(MemberDetailsIsRepMemberOfGroupPage(businessPartnerNumber), entity.isRepMemberOfGroup)
    } yield updatedAnswers
  }

  // The address is held as one value, as for the controlling body, and only when its first line is given
  private def setContact(businessPartnerNumber: String, memberDetails: MemberDetails, answers: UserAnswers): Try[UserAnswers] = {
    val contact = memberDetails.contact
    val address = contact.address1.map { address1 =>
      Address(address1, contact.address2, contact.address3, contact.address4, contact.postcode, country = None)
    }
    val contactNumber = Option.when(contact.phoneNumber.isDefined || contact.mobilePhoneNumber.isDefined) {
      ContactNumber(contact.phoneNumber, contact.mobilePhoneNumber)
    }
    for {
      updatedAnswers <- answers.setOriginalIfDefined(MemberDetailsAddressPage(businessPartnerNumber), address)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsAdditionalInfoPage(businessPartnerNumber), contact.additionalInformation)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsIomOrCiFlagPage(businessPartnerNumber), contact.iomOrCiFlag)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsContactNumberPage(businessPartnerNumber), contactNumber)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsFaxNumberPage(businessPartnerNumber), contact.faxNumber)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsEmailAddressPage(businessPartnerNumber), contact.emailAddr)
    } yield updatedAnswers
  }

  private def setTrading(businessPartnerNumber: String, memberDetails: MemberDetails, answers: UserAnswers): Try[UserAnswers] = {
    val trading = memberDetails.trading
    for {
      updatedAnswers <- answers.setOriginalIfDefined(MemberDetailsTradeClassPage(businessPartnerNumber), trading.tradeClass)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsOtherTradeClassPage(businessPartnerNumber), trading.businessActivityDesc)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(
                          MemberDetailsPreviousRegistrationNumbersPage(businessPartnerNumber),
                          Option.when(trading.previousRegistrationNumbers.nonEmpty)(trading.previousRegistrationNumbers)
                        )
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(
                          MemberDetailsAssociatedRegistrationNumbersPage(businessPartnerNumber),
                          Option.when(trading.associatedRegistrationNumbers.nonEmpty)(trading.associatedRegistrationNumbers)
                        )
    } yield updatedAnswers
  }

  private def setLicences(businessPartnerNumber: String, memberDetails: MemberDetails, answers: UserAnswers): Try[UserAnswers] = {
    val licences = memberDetails.licences
    for {
      updatedAnswers <- answers.setOriginalIfDefined(MemberDetailsHaveGamblingLicenceNoPage(businessPartnerNumber), licences.haveGamblingLicenceNo)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceNumberPage(businessPartnerNumber), licences.gamblingLicenceNo)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceHeldByLandlordPage(businessPartnerNumber), licences.heldByLandlord)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceLocalAuthorityPage(businessPartnerNumber), licences.localAuthority)
      updatedAnswers <-
        updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceFamilyEntertainmentPage(businessPartnerNumber), licences.familyEntertainment)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceClubGamingPage(businessPartnerNumber), licences.clubGaming)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsClubLicencePage(businessPartnerNumber), licences.clubLicence)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicencePrizeGamingPage(businessPartnerNumber), licences.prizeGaming)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceOnPremisesPage(businessPartnerNumber), licences.onPremises)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceClubPremisesPage(businessPartnerNumber), licences.clubPremises)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceRegCertPage(businessPartnerNumber), licences.regCert)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceBookmakingPage(businessPartnerNumber), licences.bookmaking)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceBingoPage(businessPartnerNumber), licences.bingo)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceAmusementPage(businessPartnerNumber), licences.amusement)
      updatedAnswers <- updatedAnswers.setOriginalIfDefined(MemberDetailsLicenceServeAlcoholPage(businessPartnerNumber), licences.serveAlcohol)
      updatedAnswers <-
        updatedAnswers.setOriginalIfDefined(MemberDetailsLicencePremisesNotCoveredPage(businessPartnerNumber), licences.premisesNotCovered)
    } yield updatedAnswers
  }
}

// The loader of one member's details, built for the member's business partner number
trait GroupMemberDetailsDataRequiredAction {
  def apply(businessPartnerNumber: String): ActionRefiner[OptionalDataRequest, DataRequest]
}
