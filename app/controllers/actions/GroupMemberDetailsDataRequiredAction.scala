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
import pages.BusinessNumberOrIndex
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
import scala.util.control.NonFatal
import scala.util.{Failure, Success, Try}

// Provides the member details required by the group member journey.
// For existing group members, details are loaded from the backend on first access and cached in UserAnswers to avoid repeated API calls.
// For newly added group members, identified by their numeric index, no backend call is made. The journey uses the answers already stored in the session,
// or creates a new UserAnswers instance if none exists.
class GroupMemberDetailsDataRequiredActionImpl @Inject() (
  val sessionRepository: SessionRepository,
  val gamblingConnector: GamblingConnector,
  clock: Clock
)(implicit val executionContext: ExecutionContext)
    extends GroupMemberDetailsDataRequiredAction
    with Logging {

  override def apply(businessNumberOrIndex: BusinessNumberOrIndex): ActionRefiner[OptionalDataRequest, DataRequest] =
    new ActionRefiner[OptionalDataRequest, DataRequest] {
      override protected def executionContext: ExecutionContext = GroupMemberDetailsDataRequiredActionImpl.this.executionContext

      override protected def refine[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] = {
        businessNumberOrIndex match {
          case _: Int =>
            // New group member: initialise UserAnswers without calling the backend
            loadNewMember(request)

          case businessPartnerNumber: String =>
            // Existing group member: load details from backend
            load(businessPartnerNumber, request)
        }
      }
    }

  private[actions] def load[A](businessPartnerNumber: String, request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] = {
    val loadedSection = ExistingMemberDetailsSection(businessPartnerNumber)
    request.userAnswers match {
      case Some(userAnswers) if userAnswers.isLoaded(loadedSection) =>
        logger.info(s"Member details already loaded for $businessPartnerNumber")
        Future.successful(Right(DataRequest(request.request, request.mgdRegNum, userAnswers)))

      case optionalAnswers =>
        logger.info(s"Loading member details for $businessPartnerNumber")
        given HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)
        val answers = optionalAnswers.getOrElse(UserAnswers(request.mgdRegNum))
        saveUserAnswersToSession(businessPartnerNumber, loadedSection, answers, request)
    }
  }

  private[actions] def loadNewMember[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] =
    request.userAnswers match {
      case Some(userAnswers) =>
        Future.successful(Right(DataRequest(request.request, request.mgdRegNum, userAnswers)))

      case None =>
        val answers = UserAnswers(request.mgdRegNum)

        sessionRepository.set(answers).map {
          case true =>
            logger.info("User Answers saved.")
            Right(DataRequest(request.request, request.mgdRegNum, answers))
          case false =>
            logger.info("User Answers failed.")
            Left(Redirect(routes.SystemErrorController.onPageLoad()))
        }
    }

  private def saveUserAnswersToSession[A](businessPartnerNumber: String,
                                          loadedSection: ExistingMemberDetailsSection,
                                          answers: UserAnswers,
                                          request: OptionalDataRequest[A]
                                         )(using HeaderCarrier): Future[Either[Result, DataRequest[A]]] = {

    gamblingConnector
      .getMemberDetails(answers.id, businessPartnerNumber)
      .flatMap { memberDetails =>

        setMemberDetails(businessPartnerNumber, loadedSection, memberDetails, answers) match {
          case Success(updatedAnswers) =>
            logger.info(s"Saving member details for $businessPartnerNumber")

            sessionRepository.set(updatedAnswers).map {
              case true =>
                logger.info(s"Member details saved for $businessPartnerNumber")
                Right(DataRequest(request.request, request.mgdRegNum, updatedAnswers))

              case false =>
                logger.error(s"Unable to save member details for $businessPartnerNumber")
                Left(Redirect(routes.SystemErrorController.onPageLoad()))
            }

          case Failure(exception) =>
            logger.error(s"Unable to map member details for $businessPartnerNumber", exception)

            Future.successful(
              Left(Redirect(routes.SystemErrorController.onPageLoad()))
            )
        }
      }
      .recover { case NonFatal(e) =>
        logger.warn(s"Unable to populate member details for $businessPartnerNumber", e)
        Left(Redirect(routes.SystemErrorController.onPageLoad()))
      }
  }

  // Every item the backend returns is carried into the original answers, also those no screen shows yet, so that none
  // of them looks removed when the member is submitted. A response with no member data still marks the member loaded.
  private def setMemberDetails(businessPartnerNumber: String,
                               loadedSection: ExistingMemberDetailsSection,
                               memberDetails: MemberDetails,
                               answers: UserAnswers
                              ): Try[UserAnswers] = {
    logger.info(s"Setting member details for $businessPartnerNumber")
    val loadedAnswers = answers.withSectionLoaded(loadedSection, Instant.now(clock))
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

// Loads the details for a group member, whether an existing member identified by their business partner number or a newly added member identified by their index.
trait GroupMemberDetailsDataRequiredAction {
  def apply(businessNumberOrIndex: BusinessNumberOrIndex): ActionRefiner[OptionalDataRequest, DataRequest]
}
