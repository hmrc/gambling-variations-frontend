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

package views.groupmemberdetails

import base.SpecBase
import models.licencespremises.LicencesAndPremisesRadioOptions.ByPost
import models.{Address, BusinessTradeClass}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.Application
import play.api.i18n.Messages
import play.api.test.FakeRequest
import viewmodels.checkAnswers.groupmemberdetails.CheckGroupMemberDetailsViewModel
import views.html.groupmemberdetails.CheckGroupMemberDetailsView

import java.time.LocalDate
import scala.jdk.CollectionConverters.*

class CheckGroupMemberDetailsViewSpec extends SpecBase {

  private lazy val application: Application = applicationBuilder().build()
  private implicit lazy val msgs: Messages = messages(application)

  // A member incorporated outside the UK with every mandatory detail given, and no licences or permits
  private val complete = CheckGroupMemberDetailsViewModel(
    businessName           = Some("Group Member Ltd"),
    dateOfJoining          = Some(LocalDate.of(2026, 7, 27)),
    isUkIncorporated       = Some(false),
    countryOfIncorporation = Some("France"),
    foreignCorporateRef    = Some("FR123"),
    address                = Some(Address("18 Arundel Mews", Some("Worthing"), None, None, Some("BN11 5RG"), None)),
    phoneNumber            = Some("0191 123 4567"),
    tradeClass             = Some(BusinessTradeClass.Casino),
    isPubTenant            = Some(false),
    licencesAndPermitsGB   = Some(Seq.empty),
    licencesAndPermitsNI   = Some(Seq.empty),
    provideAddresses       = Some(ByPost)
  )

  private def render(viewModel: CheckGroupMemberDetailsViewModel): Document = {
    val view = application.injector.instanceOf[CheckGroupMemberDetailsView]
    Jsoup.parse(view(viewModel)(FakeRequest(), msgs).toString)
  }

  "CheckGroupMemberDetailsView" - {

    "must render the title, caption, heading, section headings and default back link" in {
      val document = render(complete.copy(provideAddresses = None))

      document.title() mustEqual
        s"${msgs("checkGroupMemberDetails.title")} - ${msgs("changeRegistrationDetails.caption")} - ${msgs("service.name")} - GOV.UK"
      document.select(".govuk-caption-l").text() mustEqual msgs("changeRegistrationDetails.caption")
      document.select("h1").text() mustEqual msgs("checkGroupMemberDetails.heading")
      document.select("main h2").eachText().asScala.toSeq mustEqual Seq(
        msgs("checkGroupMemberDetails.h2.businessDetails"),
        msgs("checkGroupMemberDetails.h2.address"),
        msgs("checkGroupMemberDetails.h2.contactDetails"),
        msgs("checkGroupMemberDetails.h2.tradingDetails"),
        msgs("checkGroupMemberDetails.h2.licencesAndPremises")
      )
      document.select("a.govuk-back-link").attr("href") mustEqual "#"
    }

    // The rows, their values and their links are covered by CheckGroupMemberDetailsViewModelSpec
    "must render a summary list under each section heading" in {
      val document = render(complete)

      val lists = document.select(".govuk-summary-list")
      lists.size mustEqual 5
      lists.get(0).text() must include("Group Member Ltd")
      lists.get(1).text() must include("18 Arundel Mews")
      lists.get(2).text() must include("0191 123 4567")
      lists.get(3).text() must include(msgs("businessTradeClass.casino"))
      lists.get(4).text() must include(msgs("checkGroupMemberDetails.provideAddresses.byPost"))
    }

    "must render the submit message when no mandatory detail is missing" in {
      val document = render(complete)

      document.select("main p.govuk-body").first().text() mustEqual msgs("checkGroupMemberDetails.submit")
      document.select("main").text() must not include msgs("checkGroupMemberDetails.mandatory")
    }

    "must render the missing details message in place of the submit message when a mandatory detail is missing" in {
      val document = render(complete.copy(businessName = None))

      document.select("main p.govuk-body").first().text() mustEqual msgs("checkGroupMemberDetails.mandatory")
      document.select("main").text() must not include msgs("checkGroupMemberDetails.submit")
    }

    "must render how to send premises addresses by post when they are sent by post" in {
      val document = render(complete)

      document.select("main h2").eachText().asScala.toSeq must contain(msgs("checkLicenceAndPremises.byPost.heading"))
      document.select("main a[target=_blank]").attr("href") mustEqual
        "https://www.tax.service.gov.uk/print-and-post/form/Customs/1.0/MGD5/mgd5.xdp"
      document.select("main").text() must include(msgs("checkLicenceAndPremises.byPost.address.line3"))
    }

    "must not render how to send premises addresses by post otherwise" in {
      val document = render(complete.copy(provideAddresses = None))

      document.select("main").text() must not include msgs("checkLicenceAndPremises.byPost.heading")
    }

    "must render a Continue button that links to #" in {
      val document = render(complete)

      document.select(".govuk-button").text() mustEqual msgs("site.continue")
      document.select(".govuk-button").attr("href") mustEqual "#"
    }
  }
}
