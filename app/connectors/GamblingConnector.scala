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

package connectors

import models.controllingbody.ControllingBody
import models.groupmemberdetails.MemberDetails
import models.groupmembers.GroupMembers
import models.licencespremises.LicencesAndPremises
import models.{BusinessAddress, BusinessContactDetails, BusinessDetails, ClientListStatus, ContactDetails, EntityName, GamblingReturnPeriods, MgdCertificate, MgdTradeDetails, PartnersDetails}
import models.submissions.{SubmitVariationsRequest, SubmitVariationsResponse}
import play.api.Logging
import play.api.http.Status.OK
import play.api.libs.json.{JsValue, Json}
import play.api.libs.ws.JsonBodyWritables.writeableOf_JsValue
import uk.gov.hmrc.http.client.HttpClientV2
import uk.gov.hmrc.http.{HeaderCarrier, HttpReadsInstances, HttpResponse, StringContextOps, UpstreamErrorResponse}
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class GamblingConnector @Inject() (config: ServicesConfig, http: HttpClientV2)(implicit ec: ExecutionContext)
    extends HttpReadsInstances
    with Logging {

  private val baseUrl: String = config.baseUrl("gambling") + "/gambling"
//  private val baseUrl: String = config.baseUrl("gambling") + "/rds-datacache-proxy/gambling"

  def startClientListRetrieval(regime: String)(implicit hc: HeaderCarrier): Future[ClientListStatus] =
    http
      .post(url"$baseUrl/agent/client-list/$regime/retrieval/start")
      .execute[JsValue]
      .map(readStatus)

  def hasClient(regime: String, regNumber: String)(implicit hc: HeaderCarrier): Future[Boolean] =
    http
      .get(url"$baseUrl/agent/has-client/$regime/$regNumber")
      .execute[JsValue]
      .map(json => (json \ "hasClient").as[Boolean])

  private def readStatus(json: JsValue): ClientListStatus =
    (json \ "result").asOpt[String].flatMap(ClientListStatus.fromString).getOrElse {
      throw new RuntimeException(s"Invalid client-list status response: ${json.toString}")
    }

  def getCertificate(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[MgdCertificate] = {
    http
      .get(url"$baseUrl/certificate/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>

        response.status match {

          case OK =>
            response.json
              .validate[MgdCertificate]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Get Certificate: $errors"),
                cert => cert
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching MGD certificate: $status",
              status
            )
        }
      }
  }

  def getPartnersDetails(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[PartnersDetails] = {
    http
      .get(url"$baseUrl/partner-details/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[PartnersDetails]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Business Name: $errors"),
                entity => entity
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Business Name: $status",
              status
            )
        }
      }
  }

  def getBusinessName(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[EntityName] = {
    http
      .get(url"$baseUrl/business-name/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[EntityName]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Business Name: $errors"),
                entity => entity
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Business Name: $status",
              status
            )
        }
      }
  }

  def getBusinessDetails(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[BusinessDetails] = {
    http
      .get(url"$baseUrl/business-details/mgd/$mgdRegNumber")
//      .get(url"$baseUrl/business-details/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[BusinessDetails]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Business Details: $errors"),
                details => details
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Business Details: $status",
              status
            )
        }
      }
  }

  def getBusinessContactDetails(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[BusinessContactDetails] = {
    http
      .get(url"$baseUrl/business-contact-details/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[BusinessContactDetails]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Business Contact Details: $errors"),
                details => details
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Business Contact Details: $status",
              status
            )
        }
      }
  }

  def getMgdTradeDetails(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[MgdTradeDetails] = {
    http
      .get(url"$baseUrl/mgd-and-trade-details/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[MgdTradeDetails]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Mgd Trade Details: $errors"),
                details => details
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Mgd Trade Details: $status",
              status
            )
        }
      }
  }

  def getBusinessAddress(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[BusinessAddress] = {
    http
      .get(url"$baseUrl/business-address/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[BusinessAddress]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Business Address: $errors"),
                details => details
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Business Address: $status",
              status
            )
        }
      }
  }

  def getCorrespondenceDetails(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[ContactDetails] = {
    http
      .get(url"$baseUrl/correspondence-details/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[ContactDetails]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Mgd Trade Details: $errors"),
                details => details
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Mgd Trade Details: $status",
              status
            )
        }
      }
  }

  def getLicencesAndPremises(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[LicencesAndPremises] = {
    http
      .get(url"$baseUrl/licences-and-premises-details/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[LicencesAndPremises]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Details: $errors"),
                details => details
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Licences and Premises Details: $status",
              status
            )
        }
      }
  }

  def getControllingBodyDetails(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[ControllingBody] = {
    http
      .get(url"$baseUrl/controlling-body-details/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[ControllingBody]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Details: $errors"),
                details => details
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Controlling Body Details: $status",
              status
            )
        }
      }
  }

  def getGamblingReturnPeriods(
    mgdRegNumber: String
  )(implicit hc: HeaderCarrier): Future[GamblingReturnPeriods] = {
    http
      .get(url"$baseUrl/return-periods/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[GamblingReturnPeriods]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Gambling Return Periods: $errors"),
                returnPeriods => returnPeriods
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Gambling Return Periods: $status",
              status
            )
        }
      }
  }

  def getGroupMembers(mgdRegNumber: String)(implicit hc: HeaderCarrier): Future[GroupMembers] = {
    http
      .get(url"$baseUrl/group-members/mgd/$mgdRegNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[GroupMembers]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Group Members: $errors"),
                groupMembers => groupMembers
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Group Members: $status",
              status
            )
        }
      }
  }

  def getMemberDetails(mgdRegNumber: String, businessPartnerNumber: String)(implicit hc: HeaderCarrier): Future[MemberDetails] = {
    http
      .get(url"$baseUrl/member-details/mgd/$mgdRegNumber/$businessPartnerNumber")
      .execute[HttpResponse]
      .map { response =>
        response.status match {

          case OK =>
            response.json
              .validate[MemberDetails]
              .fold(
                errors => throw new RuntimeException(s"Invalid JSON Member Details: $errors"),
                memberDetails => memberDetails
              )

          case status =>
            throw UpstreamErrorResponse(
              s"Unexpected status while fetching Member Details: $status",
              status
            )
        }
      }
  }

  def submitVariations(mgdRegNumber: String, submission: SubmitVariationsRequest)(using hc: HeaderCarrier): Future[SubmitVariationsResponse] =
    http
      .post(url"$baseUrl/submit-variation/mgd/$mgdRegNumber")
      .withBody(Json.toJson(submission))
      .execute[SubmitVariationsResponse]
}
