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

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.*
import models.*
import models.BusinessType.Unincorporatedbody
import models.controllingbody.{ControllingBody, ControllingBodyDetails, RepresentativeMemberIsControllingBody, SoleProprietorControllingBodyDetails}
import models.groupmemberdetails.MemberDetailsFixtures
import models.groupmembers.{GroupMember, GroupMembers}
import models.licencespremises.{LicencesAndPremises, PremisesDetails, PremisesDetailsResponse}
import models.submissions.{SubmitVariationsRequest, SubmitVariationsResponse, SubmittedContactDetails, SubmittedContactNumber}
import org.mockito.Mockito
import org.scalatest.BeforeAndAfterAll
import org.scalatest.concurrent.ScalaFutures.convertScalaFuture
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AsyncWordSpec
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import repositories.SessionRepository
import uk.gov.hmrc.http.{HeaderCarrier, JsValidationException, UpstreamErrorResponse}

import java.time.LocalDate
import scala.concurrent.ExecutionContext

class GamblingConnectorISpec extends AsyncWordSpec with Matchers with BeforeAndAfterAll {

  import GamblingConnectorISpec.*

  given ExecutionContext = ExecutionContext.global
  given HeaderCarrier = HeaderCarrier()

  private val wireMockServer = new WireMockServer(0)

  override def beforeAll(): Unit = {
    wireMockServer.start()
    configureFor("localhost", wireMockServer.port())
  }

  override def afterAll(): Unit =
    wireMockServer.stop()

  private lazy val app =
    new GuiceApplicationBuilder()
      .configure(
        "microservice.services.gambling.protocol" -> "http",
        "microservice.services.gambling.host"     -> "localhost",
        "microservice.services.gambling.port"     -> wireMockServer.port()
      )
      .overrides(bind[SessionRepository].toInstance(Mockito.mock(classOf[SessionRepository])))
      .build()

  private lazy val connector =
    app.injector.instanceOf[GamblingConnector]

  "GamblingConnector.startClientListRetrieval" should {
    "POST to the retrieval start endpoint and map the returned status" in {
      wireMockServer.stubFor(
        post(urlEqualTo("/gambling/agent/client-list/mgd/retrieval/start"))
          .willReturn(okJson("""{"result":"succeeded"}"""))
      )
      connector.startClientListRetrieval("mgd").map(_ mustBe ClientListStatus.Succeeded)
    }

    "fail when the status payload is not recognised" in {
      wireMockServer.stubFor(
        post(urlEqualTo("/gambling/agent/client-list/mgd/retrieval/start"))
          .willReturn(okJson("""{"result":"nonsense"}"""))
      )
      recoverToSucceededIf[RuntimeException](connector.startClientListRetrieval("mgd"))
    }
  }

  "GamblingConnector.hasClient" should {
    "GET the has-client endpoint and return the boolean" in {
      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/agent/has-client/mgd/$mgdRegNumber"))
          .willReturn(okJson("""{"hasClient":true}"""))
      )
      connector.hasClient("mgd", mgdRegNumber).map(_ mustBe true)
    }
  }

  "GamblingConnector.getDetails" should {
    "read the I1.36 response from the controlling body endpoint" in {
      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/controlling-body-details/mgd/$mgdRegNumber"))
          .willReturn(
            okJson(s"""{"mgdRegNumber":"$mgdRegNumber","isRepMemSameAsCb":"0","typeOfControllingBody":4,"businessName":"Test Partnership"}""")
          )
      )
      connector.getControllingBodyDetails(mgdRegNumber).map {
        case result: ControllingBodyDetails =>
          result.businessType mustBe models.BusinessType.Partnership
          result.businessName mustBe Some("Test Partnership")
        case other => fail(s"Expected the details of a controlling body, got $other")
      }
    }

    "read a representative member that is the controlling body" in {
      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/controlling-body-details/mgd/$mgdRegNumber"))
          .willReturn(okJson(s"""{"mgdRegNumber":"$mgdRegNumber","isRepMemSameAsCb":"1","typeOfControllingBody":2,"businessName":"Ignored"}"""))
      )
      connector.getControllingBodyDetails(mgdRegNumber).map(_ mustBe RepresentativeMemberIsControllingBody)
    }

    Seq(404, 500).foreach { status =>
      s"fail when the controlling body endpoint returns $status" in {
        wireMockServer.stubFor(
          get(urlEqualTo(s"/gambling/controlling-body-details/mgd/$mgdRegNumber"))
            .willReturn(aResponse().withStatus(status))
        )
        recoverToSucceededIf[UpstreamErrorResponse](connector.getControllingBodyDetails(mgdRegNumber))
      }
    }

    Seq(
      "missing flag"          -> s"""{"mgdRegNumber":"$mgdRegNumber","typeOfControllingBody":4}""",
      "missing business type" -> s"""{"mgdRegNumber":"$mgdRegNumber","isRepMemSameAsCb":"0"}""",
      "invalid business type" -> s"""{"mgdRegNumber":"$mgdRegNumber","isRepMemSameAsCb":"0","typeOfControllingBody":99}"""
    ).foreach { case (scenario, payload) =>
      s"fail when the backend returns a $scenario" in {
        wireMockServer.stubFor(
          get(urlEqualTo(s"/gambling/controlling-body-details/mgd/$mgdRegNumber"))
            .willReturn(okJson(payload))
        )
        recoverToSucceededIf[RuntimeException](connector.getControllingBodyDetails(mgdRegNumber))
      }
    }
  }

  "GamblingConnector.getParterDetails" should {

    "return partnerDetails when backend returns 200" in {

      val jsonAsString: String =
        """
          |{"partners":[{
          |  "mgdRegNumber": "XWM00000001762",
          |  "businessPartnerNumber" : "0100049899",
          |  "dateOfJoining": "2022-01-15",
          |  "dateOfLeaving": "2028-12-31",
          |  "businessName": "XYZ Consulting Ltd",
          |  "tradingName": "XYZ Consulting",
          |  "dateOfBirth": "1985-06-20",
          |  "nino": "AB123456C",
          |  "utr": "1234567890",
          |  "vrn": "GB123456789",
          |  "crn": "09876543",
          |  "dateOfIncorporation": "2020-03-01",
          |  "countryOfIncorporation": "GB",
          |  "foreignCorporateRef": "FCR-987654",
          |  "address1": "123 High Street",
          |  "address2": "Suite 4",
          |  "address3": "Business Park",
          |  "address4": "London",
          |  "postcode": "SW1A 1AA",
          |  "country": "GB",
          |  "adi": "ADI123456",
          |  "iomOrCiFlag": "N",
          |  "phoneNumber": "02071234567",
          |  "mobilePhoneNumber": "07700123456",
          |  "faxNumber": "02071234568",
          |  "emailAddr": "john.doe@example.com",
          |  "isFutureLeaveDate": 0,
          |  "isFutureJoinDate": 0,
          |  "businessType": 2
          |}],
          |"systemDate": "2026-07-30"
          |}
          |""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/partner-details/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getPartnersDetails(mgdRegNumber).map { result =>
        result mustBe partnersDetailsBusinessName
      }
    }

    "return UpstreamErrorResponse when backend returns 404" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/partner-details/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getPartnersDetails(mgdRegNumber)
      }
    }

    "return UpstreamErrorResponse when backend returns 500" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/partner-details/mgd/$mgdRegNumber"))
          .willReturn(serverError())
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getPartnersDetails(mgdRegNumber)
      }
    }

  }

  "GamblingConnector.getBusinessDetails" should {

    "return business details when backend returns 200" ignore {

      val jsonAsString: String =
        s"""{
           |  "mgdRegNumber": "$mgdRegNumber",
           |  "businessType": 3,
           |  "currentlyRegistered": 1,
           |  "groupReg": false,
           |  "dateOfRegistration": "2020-01-01",
           |  "businessPartnerNumber": "XB1234567890",
           |  "systemDate": "2026-01-01"
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-details/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getBusinessDetails(mgdRegNumber).futureValue mustBe businessDetails
    }

    "return UpstreamErrorResponse when backend returns 404" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-details/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getBusinessDetails(mgdRegNumber)
      }
    }

    "return UpstreamErrorResponse when backend returns 500" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-details/mgd/$mgdRegNumber"))
          .willReturn(serverError())
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getBusinessDetails(mgdRegNumber)
      }
    }

    "throw RuntimeException when backend returns invalid JSON" in {

      val invalidJson =
        """{
          |  "invalidField": "invalidValue"
          |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-details/mgd/$mgdRegNumber"))
          .willReturn(okJson(invalidJson))
      )

      recoverToSucceededIf[RuntimeException] {
        connector.getBusinessDetails(mgdRegNumber)
      }
    }

    "throw RuntimeException when business type code is invalid" in {

      val invalidBusinessTypeJson =
        s"""{
           |  "mgdRegNumber": "$mgdRegNumber",
           |  "businessType": 999,
           |  "currentlyRegistered": 1,
           |  "groupReg": false,
           |  "systemDate": "2026-01-01"
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-details/mgd/$mgdRegNumber"))
          .willReturn(okJson(invalidBusinessTypeJson))
      )

      recoverToSucceededIf[RuntimeException] {
        connector.getBusinessDetails(mgdRegNumber)
      }
    }

  }

  "GamblingConnector.getBusinessName" should {

    "return businessName when backend returns 200" in {

      val jsonAsString: String =
        s"""{
           |  "mgdRegNumber": "ABC12345678901",
           |  "businessName": "Test Business Ltd",
           |  "businessType": 3,
           |  "tradingName": "Trading Name",
           |  "systemDate": "${LocalDate.of(1991, 1, 1)}"
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-name/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getBusinessName(mgdRegNumber).futureValue mustBe businessName
    }

    "return NotFound when backend returns UpstreamErrorResponse" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-name/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getBusinessName(mgdRegNumber)
      }
    }

    "return Left(UnexpectedError) when backend returns 500" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-name/mgd/$mgdRegNumber"))
          .willReturn(serverError())
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getBusinessName(mgdRegNumber)
      }
    }

  }

  "GamblingConnector.getCertificate" should {

    "return certificate when backend returns 200" in {

      val jsonAsString: String =
        s"""{
           |  "mgdRegNumber": "$mgdRegNumber",
           |  "businessName": "Test Business Ltd",
           |  "tradingName": "Test Trader Ltd",
           |  "groupReg": "N",
           |  "groupMembers": [],
           |  "partMembers": [],
           |  "returnPeriodEndDates": []
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/certificate/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getCertificate(mgdRegNumber).futureValue mustBe certificate
    }

    "return NotFound when backend returns UpstreamErrorResponse" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/certificate/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getCertificate(mgdRegNumber)
      }
    }

    "return Left(UnexpectedError) when backend returns 500" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/certificate/mgd/$mgdRegNumber"))
          .willReturn(serverError())
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getCertificate(mgdRegNumber)
      }
    }

  }

  "GamblingConnector.getBusinessContactDetails" should {

    "return businessContactDetails when backend returns 200" in {

      val jsonAsString: String =
        s"""{
           |  "mgdRegNumber": "ABC12345678901",
           |  "phoneNumber": "+44 8903928171",
           |  "mobilePhoneNumber": "+44 8903928171",
           |  "faxNumber": "+_+_ hdj39783",
           |  "emailAddr": "a@b.com",
           |  "systemDate": "${LocalDate.of(1991, 1, 1)}"
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-contact-details/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getBusinessContactDetails(mgdRegNumber).futureValue mustBe businessContactDetails
    }

    "return NotFound when backend returns UpstreamErrorResponse" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-contact-details/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getBusinessContactDetails(mgdRegNumber)
      }
    }

  }

  "GamblingConnector.getMgdTradeDetails" should {

    "return mgdTradeDetails when backend returns 200" in {

      val jsonAsString: String =
        s"""{
           |  "mgdRegNumber": "XRM00000000574",
           |  "isBusinessSeasonal": 1,
           |  "businessTradeClass": 6,
           |  "businessActivityDesc": "Description",
           |  "previousMgdRegistrationNumbers": ["XWM00000001774", "XDM00000001309", ""],
           |  "associatedMgdRegistrationNumbers": ["XXM00000000723", "XQM00000001196", ""],
           |  "systemDate": "2026-05-31"
           |
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/mgd-and-trade-details/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getMgdTradeDetails(mgdRegNumber).futureValue mustBe mgdTradeDetails
    }

    "return NotFound when backend returns UpstreamErrorResponse" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/mgd-and-trade-details/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getMgdTradeDetails(mgdRegNumber)
      }
    }

  }

  "GamblingConnector.getGamblingReturnPeriods" should {

    "return gambling return periods when backend returns 200" in {

      val jsonAsString: String =
        s"""{
           |  "mgdRegNumber": "$mgdRegNumber",
           |  "returnPeriodsId": 123,
           |  "nstpEndDate1": "31-MAR-26",
           |  "nstpEndDate2": "30-JUN-26",
           |  "nstpEndDate3": "30-SEP-26",
           |  "nstpEndDate4": "31-DEC-26",
           |  "nstpEndDate5": "31-MAR-27",
           |  "nstpEndDate6": "30-JUN-27",
           |  "nstpEndDate7": "30-SEP-27",
           |  "nstpEndDate8": "31-DEC-27",
           |  "isInLastNstp": "0",
           |  "finalPeriodWarning": "0",
           |  "hasExistingNstpValues": "1"
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/return-periods/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getGamblingReturnPeriods(mgdRegNumber).futureValue mustBe gamblingReturnPeriods
    }

    "return UpstreamErrorResponse when backend returns 404" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/return-periods/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getGamblingReturnPeriods(mgdRegNumber)
      }
    }

    "return UpstreamErrorResponse when backend returns 500" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/return-periods/mgd/$mgdRegNumber"))
          .willReturn(serverError())
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getGamblingReturnPeriods(mgdRegNumber)
      }
    }
  }

  "GamblingConnector.getCorrespondenceDetails" should {

    "return correspondenceDetails when backend returns 200" in {

      val jsonAsString: String =
        s"""{
           |  "mgdRegNumber": "XWM00000001770",
           |  "nameLine1": "ABC ltd",
           |  "nameLine2": "XX" ,
           |  "phoneNumber" : "0123456789",
           |  "mobilePhoneNumber" : "0123456780",
           |  "faxNumber" : "0123456799",
           |  "emailAddr" : "abc@email.com",
           |  "adi": "Upstairs",
           |  "address1" : "add1",
           |  "address2" : "add2",
           |  "address3" : "add3",
           |  "address4" : "add4",
           |  "postcode" : "NE11NE",
           |  "country"   : "UK",
           |  "iomOrCiFlag" : "true",
           |  "systemDate" : "2026-06-26"
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/correspondence-details/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getCorrespondenceDetails(mgdRegNumber).futureValue mustBe contactDetails
    }

    "return NotFound when backend returns UpstreamErrorResponse" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/correspondence-details/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getCorrespondenceDetails(mgdRegNumber)
      }
    }

  }

  "GamblingConnector.getBusinessAddress" should {

    "return businessAddress when backend returns 200" in {

      val jsonAsString: String =
        s"""{
           |  "mgdRegNumber": "XRM00000000574",
           |  "adi": "1st floor",
           |  "address1": "address1",
           |  "address2": "address2",
           |  "address3": "address3",
           |  "address4": "address4",
           |  "postcode": "L1 8YL",
           |  "country": "England",
           |  "iomOrCiFlag": "FALSE",
           |  "systemDate": "2026-05-31"
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-address/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getBusinessAddress(mgdRegNumber).futureValue mustBe businessAddress
    }

    "return UpstreamErrorResponse when backend returns 404" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-address/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getBusinessAddress(mgdRegNumber)
      }
    }

    "return UpstreamErrorResponse when backend returns 500" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/business-address/mgd/$mgdRegNumber"))
          .willReturn(serverError())
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getBusinessAddress(mgdRegNumber)
      }
    }

  }

  "GamblingConnector.getLicencesAndPremises" should {

    "return LicencesAndPremises when backend returns 200" in {

      val jsonAsString: String =
        s"""{
           |  "mgdRegNumber": "XWM00000001762",
           |  "haveGamblingLicenceNo": "1",
           |  "gamblingLicenceNo": "123-456789-A-123456-789",
           |  "heldByLandlord": "1",
           |  "localAuthority": "1",
           |  "familyEntertainment": "1",
           |  "clubGaming": "0",
           |  "clubLicence": "1",
           |  "prizeGaming": "0",
           |  "onPremises": "1",
           |  "clubPremises": "0",
           |  "regCert": "0",
           |  "bookmaking": "0",
           |  "bingo": "0",
           |  "amusement": "0",
           |  "serveAlcohol": "0",
           |  "premisesNotCovered": "0",
           |  "premisesDetails": {
           |    "totalRows": 2,
           |    "premises": [
           |      {
           |        "mgdRegNumber": "XGM00000001762",
           |        "address1": "123 Road",
           |        "address2": "Somewhere",
           |        "address3": "A Place",
           |        "address4": "Earth",
           |        "postcode": "SM12 0NL",
           |        "systemDate": "2023-04-01"
           |      },
           |      {
           |        "mgdRegNumber": "XGM00000001763",
           |        "address1": "345 Road",
           |        "address2": "SomewhereElse",
           |        "address3": "ANOTHERPlace",
           |        "address4": "Earth II",
           |        "postcode": "SM12 1MO",
           |        "systemDate": "2023-04-01"
           |      }
           |    ]
           |  }
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/licences-and-premises-details/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getLicencesAndPremises(mgdRegNumber).futureValue mustBe licencesAndPremisesResponse
    }

    "return UpstreamErrorResponse when backend returns 404" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/licences-and-premises-details/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getLicencesAndPremises(mgdRegNumber)
      }
    }

    "return UpstreamErrorResponse when backend returns 500" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/licences-and-premises-details/mgd/$mgdRegNumber"))
          .willReturn(serverError())
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getLicencesAndPremises(mgdRegNumber)
      }
    }

  }

  "GamblingConnector.getControllingBodyDetails" should {

    "return the controlling body when backend returns 200" in {

      val jsonAsString: String =
        s"""{
           |"mgdRegNumber":"$mgdRegNumber",
           |"businessPartnerNumber":"0100053091",
           |"dateOfJoining":"2013-02-01",
           |"dateOfLeaving":"2023-03-01",
           |"solePropTitle":"Mx",
           |"solePropFirstName":"solePropFirstName",
           |"solePropMiddleName":"solePropMiddleName",
           |"solePropLastName":"solePropLastName",
           |"businessName":"BRUCE HOPKINS LIMITED",
           |"tradingName":"Trading name 1",
           |"dateOfBirth":"1998-06-24",
           |"nino":"AB123456C",
           |"utr":5202020208,
           |"vrn":127207785,
           |"crn":"12345678",
           |"dateOfIncorporation":"2020-02-15",
           |"countryOfIncorporation":"Spain",
           |"foreignCorporateRef":"foreignCorporateRef",
           |"address1":"Address 1",
           |"address2":"Address 2",
           |"address3":"Address 3",
           |"address4":"Address 4",
           |"postcode":"postcode",
           |"country":"Spain",
           |"adi":"adi",
           |"isIomOrCiFlag":"0",
           |"phoneNumber":"phoneNumber",
           |"mobilePhoneNumber":"mobilePhoneNumber",
           |"faxNumber":"faxNumber",
           |"emailAddr":"emailAddr",
           |"typeOfControllingBody":1,
           |"isRepMemSameAsCb":"0",
           |"isUkIncorporated":"0"
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/controlling-body-details/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getControllingBodyDetails(mgdRegNumber).futureValue mustBe controlBodyResponse
    }

    "return UpstreamErrorResponse when backend returns 404" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/controlling-body-details/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getControllingBodyDetails(mgdRegNumber)
      }
    }

    "return UpstreamErrorResponse when backend returns 500" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/controlling-body-details/mgd/$mgdRegNumber"))
          .willReturn(serverError())
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getControllingBodyDetails(mgdRegNumber)
      }
    }
  }

  "GamblingConnector.submitVariations" should {

    "POST the contact details under businessContactDetailsSection and read the acknowledgement" in {
      wireMockServer.stubFor(
        post(urlEqualTo(s"/gambling/submit-variation/mgd/$mgdRegNumber"))
          .withHeader("Content-Type", containing("application/json"))
          .withRequestBody(equalToJson(submitVariationsRequestJson))
          .willReturn(okJson(submitVariationsResponseJson))
      )

      connector.submitVariations(mgdRegNumber, submitVariationsRequest).map(_ mustBe submitVariationsResponse)
    }

    Seq(400, 500).foreach { status =>
      s"fail with UpstreamErrorResponse when the backend returns $status" in {
        wireMockServer.stubFor(
          post(urlEqualTo(s"/gambling/submit-variation/mgd/$mgdRegNumber"))
            .willReturn(aResponse().withStatus(status).withBody("At least one section must have changed"))
        )

        recoverToExceptionIf[UpstreamErrorResponse](connector.submitVariations(mgdRegNumber, submitVariationsRequest))
          .map(_.statusCode mustBe status)
      }
    }

    "fail with JsValidationException when the backend's response has no acknowledgement reference, i.e. schema issue" in {
      wireMockServer.stubFor(
        post(urlEqualTo(s"/gambling/submit-variation/mgd/$mgdRegNumber"))
          .willReturn(okJson("""{"submissionTimestamp": "2026-11-26T16:01:15Z"}"""))
      )

      recoverToSucceededIf[JsValidationException](connector.submitVariations(mgdRegNumber, submitVariationsRequest))
    }
  }

  "GamblingConnector.getGroupMembers" should {

    "return GroupMembers when backend returns 200" in {

      val jsonAsString: String =
        s"""{
           |  "groupMembers": [
           |    {
           |      "mgdRegNumber": "XGM00000001772",
           |      "businessPartnerNumber": "0100001772",
           |      "businessName": "XGM00000001772 0100001772",
           |      "crn": "1",
           |      "foreignCorporateRef": "1",
           |      "isRepMemberOfGroup": "1",
           |      "dateOfJoining": "2025-05-31",
           |      "dateOfLeaving": "2026-05-31",
           |      "emailAddr": "test@example.com",
           |      "systemDate": "2026-11-18"
           |    },
           |    {
           |      "mgdRegNumber": "XGM00000001772",
           |      "businessPartnerNumber": "0200001772"
           |    }
           |  ]
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/group-members/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getGroupMembers(mgdRegNumber).futureValue mustBe groupMembersResponse
    }

    "return no members when backend returns an empty list" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/group-members/mgd/$mgdRegNumber"))
          .willReturn(okJson("""{ "groupMembers": [] }"""))
      )

      connector.getGroupMembers(mgdRegNumber).futureValue mustBe GroupMembers(Nil)
    }

    "return no members when backend returns only the registration number in an item" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/group-members/mgd/$mgdRegNumber"))
          .willReturn(okJson("""{ "groupMembers": [ { "mgdRegNumber": "XGM00000001772" } ] }"""))
      )

      connector.getGroupMembers(mgdRegNumber).futureValue mustBe GroupMembers(Nil)
    }

    "return no members when backend returns only the registration number and no list" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/group-members/mgd/$mgdRegNumber"))
          .willReturn(okJson("""{ "mgdRegNumber": "XGM00000001772" }"""))
      )

      connector.getGroupMembers(mgdRegNumber).futureValue mustBe GroupMembers(Nil)
    }

    "throw RuntimeException when a member has no business partner number" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/group-members/mgd/$mgdRegNumber"))
          .willReturn(okJson("""{ "groupMembers": [ { "mgdRegNumber": "XGM00000001772", "businessName": "Member Ltd" } ] }"""))
      )

      recoverToSucceededIf[RuntimeException] {
        connector.getGroupMembers(mgdRegNumber)
      }
    }

    "read an empty string as a missing value" in {

      val jsonAsString: String =
        s"""{
           |  "groupMembers": [
           |    {
           |      "mgdRegNumber": "XGM00000001772",
           |      "businessPartnerNumber": "0200001772",
           |      "businessName": "",
           |      "crn": "",
           |      "foreignCorporateRef": "",
           |      "isRepMemberOfGroup": "",
           |      "emailAddr": ""
           |    }
           |  ]
           |}""".stripMargin

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/group-members/mgd/$mgdRegNumber"))
          .willReturn(okJson(jsonAsString))
      )

      connector.getGroupMembers(mgdRegNumber).futureValue mustBe GroupMembers(groupMembersResponse.groupMembers.drop(1))
    }

    "throw RuntimeException when a member has a representative member flag other than 0 or 1" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/group-members/mgd/$mgdRegNumber"))
          .willReturn(
            okJson(
              """{ "groupMembers": [ { "mgdRegNumber": "XGM00000001772", "businessPartnerNumber": "0100001772", "isRepMemberOfGroup": "Y" } ] }"""
            )
          )
      )

      recoverToSucceededIf[RuntimeException] {
        connector.getGroupMembers(mgdRegNumber)
      }
    }

    "throw RuntimeException when a member has an empty business partner number" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/group-members/mgd/$mgdRegNumber"))
          .willReturn(
            okJson("""{ "groupMembers": [ { "mgdRegNumber": "XGM00000001772", "businessPartnerNumber": "", "businessName": "Member Ltd" } ] }""")
          )
      )

      recoverToSucceededIf[RuntimeException] {
        connector.getGroupMembers(mgdRegNumber)
      }
    }

    "return UpstreamErrorResponse when backend returns 404" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/group-members/mgd/$mgdRegNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getGroupMembers(mgdRegNumber)
      }
    }

    "return UpstreamErrorResponse when backend returns 500" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/group-members/mgd/$mgdRegNumber"))
          .willReturn(serverError())
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getGroupMembers(mgdRegNumber)
      }
    }
  }

  "GamblingConnector.getMemberDetails" should {

    val businessPartnerNumber = MemberDetailsFixtures.businessPartnerNumber

    "return MemberDetails when backend returns 200" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/member-details/mgd/$mgdRegNumber/$businessPartnerNumber"))
          .willReturn(okJson(MemberDetailsFixtures.payload.toString))
      )

      connector.getMemberDetails(mgdRegNumber, businessPartnerNumber).futureValue mustBe MemberDetailsFixtures.memberDetails
    }

    "throw RuntimeException when backend returns invalid member details" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/member-details/mgd/$mgdRegNumber/$businessPartnerNumber"))
          .willReturn(okJson("""{ "mgdRegNumber": "XWM00000001020", "tradeClass": 10 }"""))
      )

      recoverToSucceededIf[RuntimeException] {
        connector.getMemberDetails(mgdRegNumber, businessPartnerNumber)
      }
    }

    "return UpstreamErrorResponse when backend returns 404" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/member-details/mgd/$mgdRegNumber/$businessPartnerNumber"))
          .willReturn(aResponse().withStatus(404))
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getMemberDetails(mgdRegNumber, businessPartnerNumber)
      }
    }

    "return UpstreamErrorResponse when backend returns 500" in {

      wireMockServer.stubFor(
        get(urlEqualTo(s"/gambling/member-details/mgd/$mgdRegNumber/$businessPartnerNumber"))
          .willReturn(serverError())
      )

      recoverToSucceededIf[UpstreamErrorResponse] {
        connector.getMemberDetails(mgdRegNumber, businessPartnerNumber)
      }
    }
  }
}

object GamblingConnectorISpec {

  private val mgdRegNumber = "XWM00000001762"

  val submitVariationsRequest: SubmitVariationsRequest = SubmitVariationsRequest(
    contactDetails = Some(
      SubmittedContactDetails(
        businessContactNumber = Some(SubmittedContactNumber(phoneNumber = Some("1111 1111 1111"), mobilePhoneNumber = Some("2222 2222 2222"))),
        businessFaxNumber     = None,
        businessEmailAddress  = Some("wild-horses@rollingstones.co.uk")
      )
    )
  )

  // The body backend reads
  val submitVariationsRequestJson: String =
    """{
      |   "businessContactDetailsSection": {
      |     "businessContactNumber": {
      |       "phoneNumber": "1111 1111 1111",
      |       "mobilePhoneNumber": "2222 2222 2222"
      |     },
      |     "businessEmailAddress": "wild-horses@rollingstones.co.uk"
      |   }
      |}
      |""".stripMargin

  val submitVariationsResponse: SubmitVariationsResponse =
    SubmitVariationsResponse(acknowledgementReference = "nullnullSiebenHomerSimpson", submissionTimestamp = "2026-11-26T16:01:16Z")

  val submitVariationsResponseJson: String =
    """{
      |"acknowledgementReference": "nullnullSiebenHomerSimpson",
      |"submissionTimestamp": "2026-11-26T16:01:16Z"
      |}
      |""".stripMargin

  val businessContactDetails: BusinessContactDetails = BusinessContactDetails(
    mgdRegNumber      = "ABC12345678901",
    phoneNumber       = Some("+44 8903928171"),
    mobilePhoneNumber = Some("+44 8903928171"),
    faxNumber         = Some("+_+_ hdj39783"),
    emailAddr         = Some("a@b.com"),
    systemDate        = Some(LocalDate.of(1991, 1, 1))
  )

  val businessName: BusinessNameDetails = BusinessNameDetails(
    mgdRegNum    = "ABC12345678901",
    businessName = "Test Business Ltd",
    businessType = Unincorporatedbody,
    tradingName  = Some("Trading Name"),
    systemDate   = Some(LocalDate.of(1991, 1, 1))
  )

  val mgdTradeDetails: MgdTradeDetails = MgdTradeDetails(
    mgdRegNumber         = "XRM00000000574",
    isBusinessSeasonal   = Some(true),
    businessTradeClass   = Some(BusinessTradeClass.Casino),
    businessActivityDesc = Some("Description"),
    previousMgdRegistrationNumbers = Some(
      Seq(
        "XWM00000001774",
        "XDM00000001309",
        ""
      )
    ),
    associatedMgdRegistrationNumbers = Some(
      Seq(
        "XXM00000000723",
        "XQM00000001196",
        ""
      )
    ),
    systemDate = Some(LocalDate.of(2026, 5, 31))
  )

  val businessDetails: BusinessDetails =
    BusinessDetails(
      mgdRegNumber          = mgdRegNumber,
      businessType          = Some(Unincorporatedbody),
      currentlyRegistered   = RegistrationStatus.Cancelled,
      groupReg              = false,
      dateOfRegistration    = Some(LocalDate.of(2020, 1, 1)),
      businessPartnerNumber = Some("XB1234567890"),
      systemDate            = LocalDate.of(2026, 1, 1)
    )

  val certificate: MgdCertificate =
    MgdCertificate(
      mgdRegNumber         = mgdRegNumber,
      registrationDate     = None,
      individualName       = None,
      businessName         = Some("Test Business Ltd"),
      tradingName          = Some("Test Trader Ltd"),
      repMemName           = None,
      busAddrLine1         = None,
      busAddrLine2         = None,
      busAddrLine3         = None,
      busAddrLine4         = None,
      busPostcode          = None,
      busCountry           = None,
      busAdi               = None,
      repMemLine1          = None,
      repMemLine2          = None,
      repMemLine3          = None,
      repMemLine4          = None,
      repMemPostcode       = None,
      repMemAdi            = None,
      typeOfBusiness       = None, // important: matches controller
      businessTradeClass   = None,
      noOfPartners         = None,
      groupReg             = false,
      noOfGroupMems        = None,
      dateCertIssued       = None,
      partMembers          = Seq.empty,
      groupMembers         = Seq.empty,
      returnPeriodEndDates = Seq.empty
    )

  val contactDetails: ContactDetails = ContactDetails(
    mgdRegNumber = "XWM00000001770",
    nameLine1    = Some("ABC ltd"),
    nameLine2    = Some("XX"),
    correspondenceAddress = Some(
      Address(
        "add1",
        Some("add2"),
        Some("add3"),
        Some("add4"),
        Some("NE11NE"),
        Some("UK")
      )
    ),
    additionalInformation = Some("Upstairs"),
    iomOrCiFlag           = Some(true),
    contactNumber         = Some(ContactNumber(Some("0123456789"), Some("0123456780"))),
    faxNumber             = Some("0123456799"),
    emailAddr             = Some("abc@email.com")
  )

  val businessAddress: BusinessAddress = BusinessAddress(
    mgdRegNumber = "XRM00000000574",
    adi          = Some("1st floor"),
    address = Some(
      Address(
        "address1",
        Some("address2"),
        Some("address3"),
        Some("address4"),
        Some("L1 8YL"),
        Some("England")
      )
    ),
    iomOrCiFlag = Some("FALSE")
  )

  val gamblingReturnPeriods: GamblingReturnPeriods =
    GamblingReturnPeriods(
      mgdRegNumber          = mgdRegNumber,
      returnPeriodsId       = Some(123),
      nstpEndDate1          = Some(LocalDate.of(2026, 3, 31)),
      nstpEndDate2          = Some(LocalDate.of(2026, 6, 30)),
      nstpEndDate3          = Some(LocalDate.of(2026, 9, 30)),
      nstpEndDate4          = Some(LocalDate.of(2026, 12, 31)),
      nstpEndDate5          = Some(LocalDate.of(2027, 3, 31)),
      nstpEndDate6          = Some(LocalDate.of(2027, 6, 30)),
      nstpEndDate7          = Some(LocalDate.of(2027, 9, 30)),
      nstpEndDate8          = Some(LocalDate.of(2027, 12, 31)),
      isInLastNstp          = Some(false),
      finalPeriodWarning    = Some(false),
      hasExistingNstpValues = Some(true)
    )

  val partnersDetailsBusinessName = PartnersDetails(
    partners = Seq(
      BusinessPartnerDetails(
        mgdRegNumber           = "XWM00000001762",
        businessPartnerNumber  = "0100049899",
        dateOfJoining          = Some(LocalDate.parse("2022-01-15")),
        dateOfLeaving          = Some(LocalDate.parse("2028-12-31")),
        businessName           = "XYZ Consulting Ltd",
        tradingName            = Some("XYZ Consulting"),
        dateOfBirth            = Some(LocalDate.parse("1985-06-20")),
        nino                   = Some("AB123456C"),
        utr                    = Some("1234567890"),
        vrn                    = Some("GB123456789"),
        crn                    = Some("09876543"),
        dateOfIncorporation    = Some(LocalDate.parse("2020-03-01")),
        countryOfIncorporation = Some("GB"),
        foreignCorporateRef    = Some("FCR-987654"),
        contactDetails = Some(
          ContactDetails(
            mgdRegNumber = "XWM00000001762",
            nameLine1    = None,
            nameLine2    = None,
            correspondenceAddress = Some(
              Address(
                address1 = "123 High Street",
                address2 = Some("Suite 4"),
                address3 = Some("Business Park"),
                address4 = Some("London"),
                postcode = Some("SW1A 1AA"),
                country  = Some("GB")
              )
            ),
            additionalInformation = Some("ADI123456"),
            iomOrCiFlag           = Some(false),
            contactNumber = Some(
              ContactNumber(
                phoneNumber       = Some("02071234567"),
                mobilePhoneNumber = Some("07700123456")
              )
            ),
            faxNumber = Some("02071234568"),
            emailAddr = Some("john.doe@example.com")
          )
        ),
        isFutureLeaveDate = Some(false),
        isFutureJoinDate  = Some(false),
        businessType      = BusinessType.Corporatebody
      )
    ) // ,
//    systemDate = Some(LocalDate.of(2026, 7, 30))
  )

  val premisesDetails: Seq[PremisesDetails] = Seq(
    PremisesDetails(
      mgdRegNumber = "XGM00000001762",
      address1     = Some("123 Road"),
      address2     = Some("Somewhere"),
      address3     = Some("A Place"),
      address4     = Some("Earth"),
      postcode     = Some("SM12 0NL"),
      systemDate   = Some(LocalDate.of(2023, 4, 1))
    ),
    PremisesDetails(
      mgdRegNumber = "XGM00000001763",
      address1     = Some("345 Road"),
      address2     = Some("SomewhereElse"),
      address3     = Some("ANOTHERPlace"),
      address4     = Some("Earth II"),
      postcode     = Some("SM12 1MO"),
      systemDate   = Some(LocalDate.of(2023, 4, 1))
    )
  )

  val premisesDetailsResponse: PremisesDetailsResponse = PremisesDetailsResponse(
    totalRows = Some(2),
    premises  = premisesDetails
  )

  val licencesAndPremisesResponse: LicencesAndPremises = LicencesAndPremises(
    mgdRegNumber          = mgdRegNumber,
    haveGamblingLicenceNo = Some(true),
    gamblingLicenceNo     = Some("123-456789-A-123456-789"),
    heldByLandlord        = Some(true),
    localAuthority        = Some(true),
    familyEntertainment   = Some(true),
    clubGaming            = Some(false),
    clubLicence           = Some(true),
    prizeGaming           = Some(false),
    onPremises            = Some(true),
    clubPremises          = Some(false),
    regCert               = Some(false),
    bookmaking            = Some(false),
    bingo                 = Some(false),
    amusement             = Some(false),
    serveAlcohol          = Some(false),
    premisesNotCovered    = Some(false),
    premisesDetails       = Some(premisesDetailsResponse)
  )

  val controlBodyResponse: ControllingBody =
    SoleProprietorControllingBodyDetails(
      businessPartnerNumber = Some("0100053091"),
      dateOfJoining         = Some(LocalDate.of(2013, 2, 1)),
      dateOfLeaving         = Some(LocalDate.of(2023, 3, 1)),
      soleProprietorName    = Some(SoleProprietorName("Mx", "solePropFirstName", Some("solePropMiddleName"), "solePropLastName")),
      businessName          = Some("BRUCE HOPKINS LIMITED"),
      tradingName           = Some("Trading name 1"),
      dateOfBirth           = Some(LocalDate.of(1998, 6, 24)),
      nino                  = Some("AB123456C"),
      utr                   = Some("5202020208"),
      vrn                   = Some("127207785"),
      contactDetails = ContactDetails(
        mgdRegNumber          = mgdRegNumber,
        nameLine1             = None,
        nameLine2             = None,
        correspondenceAddress = Some(Address("Address 1", Some("Address 2"), Some("Address 3"), Some("Address 4"), Some("postcode"), Some("Spain"))),
        additionalInformation = Some("adi"),
        iomOrCiFlag           = Some(false),
        contactNumber         = Some(ContactNumber(Some("phoneNumber"), Some("mobilePhoneNumber"))),
        faxNumber             = Some("faxNumber"),
        emailAddr             = Some("emailAddr")
      )
    )

  val groupMembersResponse: GroupMembers = GroupMembers(
    Seq(
      GroupMember(
        mgdRegNumber          = "XGM00000001772",
        businessPartnerNumber = "0100001772",
        businessName          = Some("XGM00000001772 0100001772"),
        crn                   = Some("1"),
        foreignCorporateRef   = Some("1"),
        isRepMemberOfGroup    = Some(true),
        dateOfJoining         = Some(LocalDate.of(2025, 5, 31)),
        dateOfLeaving         = Some(LocalDate.of(2026, 5, 31)),
        emailAddr             = Some("test@example.com"),
        systemDate            = Some(LocalDate.of(2026, 11, 18))
      ),
      GroupMember(
        mgdRegNumber          = "XGM00000001772",
        businessPartnerNumber = "0200001772",
        businessName          = None,
        crn                   = None,
        foreignCorporateRef   = None,
        isRepMemberOfGroup    = None,
        dateOfJoining         = None,
        dateOfLeaving         = None,
        emailAddr             = None,
        systemDate            = None
      )
    )
  )
}
