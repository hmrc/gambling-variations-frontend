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
import com.github.tomakehurst.wiremock.client.WireMock
import com.github.tomakehurst.wiremock.client.WireMock.*
import models.{Address, ConfirmedAddressFromLookup}
import models.addresslookup.*
import org.mockito.Mockito
import org.scalactic.Prettifier.default
import org.scalatest.BeforeAndAfterAll
import org.scalatest.concurrent.ScalaFutures.convertScalaFuture
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AsyncWordSpec
import play.api.http.HeaderNames
import play.api.http.Status.*
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.Json
import repositories.SessionRepository
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class AddressLookupConnectorSpec extends AsyncWordSpec with Matchers with BeforeAndAfterAll {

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
        "microservice.services.address-lookup-frontend.protocol" -> "http",
        "microservice.services.address-lookup-frontend.host"     -> "localhost",
        "microservice.services.address-lookup-frontend.port"     -> wireMockServer.port()
      )
      .overrides(bind[SessionRepository].toInstance(Mockito.mock(classOf[SessionRepository])))
      .build()

  private lazy val connector =
    app.injector.instanceOf[AddressLookupConnector]

  val address = Address(
    "add1",
    Some("add2"),
    None,
    None,
    None,
    Some("UK")
  )

  private val addressLookupConfig = AddressLookupConfigSettings(
    options = AddressLookupConfigOptions(
      continueUrl            = "http://localhost:9000/continue",
      homeNavHref            = "http://localhost:9000/home",
      serviceHref            = "http://localhost:9000/home",
      signOutHref            = "http://localhost:9000/sign-out",
      accessibilityFooterUrl = "http://localhost:9000/accessibility",
      deskProServiceName     = "gambling-variations-frontend",
      showBackButtons        = true,
      includeHMRCBranding    = false,
      ukMode                 = true,
      pageHeadingStyle       = "govuk-heading-l",
      selectPageConfig       = SelectPageConfig(100, showSearchAgainLink = true, showNoneOfTheseOption = false),
      confirmPageConfig = ConfirmPageConfig(
        showConfirmChangeText = true
      ),
      manualAddressEntryConfig = ManualAddressEntryConfig(
        line1MaxLength  = 35,
        line2MaxLength  = 35,
        line3MaxLength  = 35,
        townMaxLength   = 35,
        mandatoryFields = Map("addressLine1" -> true),
        maxLengthErrorMessages = MaxLengthErrorMessages(
          en = ManualAddressEntryLineContent("line1", "line2", "line3", "town"),
          cy = ManualAddressEntryLineContent("line1", "line2", "line3", "town")
        )
      ),
      timeoutConfig = TimeoutConfig(900, "/timeout", "/keep-alive")
    ),
    labels = {
      val editPageLabels = EditPageLabels(
        title         = Some("Enter address"),
        heading       = Some("Enter address"),
        line1Label    = Some("Address line 1"),
        line2Label    = Some("Address line 2"),
        line3Label    = Some("Address line 3"),
        townLabel     = Some("Town or city"),
        postcodeLabel = Some("Postcode"),
        countryLabel  = Some("Country"),
        submitLabel   = Some("Continue")
      )

      val labels = AddressLookupLabelContent(
        appLevelLabels = AppLevelLabels("Manage your gambling variation"),
        selectPageLabels = Some(
          SelectPageLabels(
            title               = Some("Select address"),
            heading             = Some("Select address"),
            headingWithPostcode = Some("Select address"),
            proposalListLabel   = Some("Select an address"),
            submitLabel         = Some("Continue"),
            searchAgainLinkText = Some("Search again"),
            editAddressLinkText = Some("Enter address manually")
          )
        ),
        lookupPageLabels = Some(
          LookupPageLabels(
            title                      = Some("Find address"),
            heading                    = Some("Find address"),
            filterLabel                = Some("Property name or number (optional)"),
            postcodeLabel              = Some("Postcode"),
            submitLabel                = Some("Find address"),
            noResultsFoundMessage      = Some("We could not find any results to match that postcode"),
            resultLimitExceededMessage = Some("There were too many results, add additional details to limit the number of results"),
            manualAddressLinkText      = Some("Enter address manually")
          )
        ),
        confirmPageLabels = Some(
          ConfirmPageLabels(
            title               = Some("Confirm address"),
            heading             = Some("Confirm address"),
            submitLabel         = Some("Continue"),
            searchAgainLinkText = Some("Search again"),
            changeLinkText      = Some("Change")
          )
        ),
        editPageLabels = Some(editPageLabels),
        international  = Some(International(editPageLabels))
      )

      AddressLookupLabels(en = labels, cy = labels)
    }
  )

  "AddressLookupConnector" should {

    ".initJourney() method" should {

      "for a successful response" must {
        "return a Location for callback" in {

          stubFor(
            post(urlEqualTo("/api/init"))
              .withRequestBody(
                equalToJson(
                  Json.toJson(addressLookupConfig).toString()
                )
              )
              .willReturn(
                aResponse()
                  .withHeader(HeaderNames.LOCATION, "/foo")
                  .withStatus(ACCEPTED)
              )
          )

          val expectedResult = "/foo"
          val actualResult =
            connector.initJourney(addressLookupConfig).futureValue

          actualResult mustBe expectedResult

        }
      }

      "for an error response" must {

        "return a Left(Invalid) when no location returns" in {

          stubFor(
            post(urlEqualTo("/api/init"))
              .withRequestBody(
                equalToJson(
                  Json.toJson(addressLookupConfig).toString()
                )
              )
              .willReturn(
                aResponse()
                  .withStatus(ACCEPTED)
              )
          )

          recoverToExceptionIf[RuntimeException](connector.initJourney(addressLookupConfig))
            .map(_.getMessage mustBe "[AddressLookup]: No Location Header returned from Address Lookup")
        }

        "return a Left(DefaultedUnexpectedFailure) when unexpected response" in {

          stubFor(
            post(urlEqualTo("/api/init"))
              .withRequestBody(
                equalToJson(
                  Json.toJson(addressLookupConfig).toString()
                )
              )
              .willReturn(
                aResponse()
                  .withHeader(HeaderNames.LOCATION, "/foo")
                  .withStatus(BAD_REQUEST)
              )
          )

          recoverToExceptionIf[RuntimeException](connector.initJourney(addressLookupConfig))
            .map(_.getMessage mustBe "[AddressLookup]: Unexpected response, status 400 returned")
        }

      }

    }

    "retrieveAddress" should {
      "convert the confirmed Address Lookup response to an Address" in {
        val address = ConfirmedAddressFromLookup(
          Some("some organisation"),
          "10 Other Place",
          Some("Some District"),
          Some("Anytown"),
          None,
          Some("ZZ1 1ZZ"),
          Some("GB"),
          Some("United Kingdom")
        )
        val json = Json
          .obj(
            "auditRef" -> "test-audit-ref",
            "id"       -> "GB990091234524",
            "address" -> Json.obj(
              "organisation" -> "some organisation",
              "lines"        -> Json.arr("10 Other Place", "Some District", "Anytown"),
              "postcode"     -> "ZZ1 1ZZ",
              "country" -> Json.obj(
                "code" -> "GB",
                "name" -> "United Kingdom"
              )
            )
          )
          .toString
        val id = "test-id"

        wireMockServer.stubFor(
          get(urlEqualTo(s"/api/v2/confirmed?id=$id"))
            .willReturn(okJson(json))
        )

        connector.retrieveAddress(id).map(_ mustBe address)
      }
    }

  }

}
