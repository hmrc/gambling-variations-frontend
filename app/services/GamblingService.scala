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

package services

import connectors.GamblingConnector
import models.UserAnswers
import models.submissions.{SubmitVariationsRequest, SubmitVariationsResponse, SubmittedContactDetails}
import pages.contactdetails.BusinessContactDetailsSection
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class GamblingService @Inject() (
  connector: GamblingConnector
)(using ExecutionContext) {

  // Posts sections the user changed. When nothing's changed, no need for a backend call.
  def submitVariations(mgdRegNumber: String, userAnswers: UserAnswers)(using HeaderCarrier): Future[Option[SubmitVariationsResponse]] = {
    val request = SubmitVariationsRequest(
      contactDetails = contactDetails(userAnswers)
    )

    if (request.isEmpty) Future.successful(None)
    else connector.submitVariations(mgdRegNumber = mgdRegNumber, submission = request).map(Some(_))
  }

  // The whole section since iForms replaces the whole element
  private def contactDetails(userAnswers: UserAnswers): Option[SubmittedContactDetails] =
    if (VariationChanges.contactDetails(userAnswers))
      userAnswers.data.asOpt(BusinessContactDetailsSection.path.read[SubmittedContactDetails])
    else None
}
