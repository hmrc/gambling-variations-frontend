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
import forms.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGBFormProvider
import models.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGBWithIndex
import models.{NormalMode, UserAnswers}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.scalatest.matchers.must.Matchers.*
import play.api.i18n.Messages
import play.api.libs.json.Json
import play.api.test.FakeRequest
import utils.PartnerUtils
import viewmodels.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGBViewModel
import views.html.groupmemberdetails.GroupMemberOtherLicencesAndPermitsGBView
import pages.groupmemberdetails.*

class GroupMemberOtherLicencesAndPermitsGBViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    private val view = app.injector.instanceOf[GroupMemberOtherLicencesAndPermitsGBView]

    implicit private val request: play.api.mvc.Request[?] = FakeRequest()

    implicit val messages: Messages =
      app.injector.instanceOf[play.api.i18n.MessagesApi].preferred(request)

    private val index = "0"
    private val mode = NormalMode
    private val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    private val formProvider = new GroupMemberOtherLicencesAndPermitsGBFormProvider()

    private val ua = UserAnswers(userAnswersId, Json.obj())
      .set(MemberDetailsLicenceClubGamingPage(businessNumberOrIndex), true).get
      .set(MemberDetailsLicenceClubMachinePage(businessNumberOrIndex), false).get
      .set(MemberDetailsLicenceClubPremisesPage(businessNumberOrIndex), true).get
      .set(MemberDetailsLicenceFamilyEntertainmentPage(businessNumberOrIndex), false).get
      .set(MemberDetailsLicenceLocalAuthorityPage(businessNumberOrIndex), true).get
      .set(MemberDetailsLicenceOnPremisesPage(businessNumberOrIndex), false).get
      .set(MemberDetailsLicencePrizeGamingPage(businessNumberOrIndex), true).get
      .set(MemberDetailsNoOtherLicencesAndPermitsGBPage(businessNumberOrIndex), false).get

    private val form = formProvider()

    private val licencesAndPermits = GroupMemberOtherLicencesAndPermitsGBWithIndex(index, mode)

    private val preparedForm = form.fill(licencesAndPermits.getSelectedLicencesAndPermits(ua))

    private val html = view(form, mode, index, GroupMemberOtherLicencesAndPermitsGBViewModel(preparedForm))(request, messages)

    val doc: Document = Jsoup.parse(html.body)
  }

  "GroupMemberOtherLicencesAndPermitsGBView" - {

    "must render page correctly" in new Setup {

      doc.title must include(messages("groupMemberOtherLicencesAndPermitsGB.title"))
      doc.title must include(messages("changeRegistrationDetails.caption"))
      doc.select("h1").text() mustEqual messages("groupMemberOtherLicencesAndPermitsGB.heading")
      doc.select(".govuk-hint").text mustEqual messages("groupMemberOtherLicencesAndPermitsGB.hint")
      doc.select("label[for=permitsGB-clubGaming]").text mustEqual messages("groupMemberOtherLicencesAndPermitsGB.option.clubGaming")
      doc.select("label[for=permitsGB-clubMachine]").text mustEqual messages("groupMemberOtherLicencesAndPermitsGB.option.clubMachine")
      doc.select("label[for=permitsGB-clubPremises]").text mustEqual messages("groupMemberOtherLicencesAndPermitsGB.option.clubPremises")
      doc.select("label[for=permitsGB-familyEntertainment]").text mustEqual messages("groupMemberOtherLicencesAndPermitsGB.option.familyEntertainment")
      doc.select("label[for=permitsGB-localAuthority]").text mustEqual messages("groupMemberOtherLicencesAndPermitsGB.option.localAuthority")
      doc.select("label[for=permitsGB-onPremises]").text mustEqual messages("groupMemberOtherLicencesAndPermitsGB.option.onPremises")
      doc.select("label[for=permitsGB-prizeGaming]").text mustEqual messages("groupMemberOtherLicencesAndPermitsGB.option.prizeGaming")
      doc.select("label[for=permitsGB-noOtherLicencesAndPremisesGBSelected]").text mustEqual messages("groupMemberOtherLicencesAndPermitsGB.option.none")
      doc.select("button.govuk-button").text must include(messages("site.continue"))
    }

    "must pre-populate fields if data already exists" in new Setup {
      doc.select("input[value=clubGaming]").hasAttr("checked") mustBe true
      doc.select("input[value=clubMachine]").hasAttr("checked") mustBe false
      doc.select("input[value=clubPremises]").hasAttr("checked") mustBe true
      doc.select("input[value=familyEntertainment]").hasAttr("checked") mustBe false
      doc.select("input[value=localAuthority]").hasAttr("checked") mustBe true
      doc.select("input[value=onPremises]").hasAttr("checked") mustBe false
      doc.select("input[value=prizeGaming]").hasAttr("checked") mustBe true
      doc.select("input[value=noOtherLicencesAndPremisesGBSelected]").hasAttr("checked") mustBe false
    }

    "must link the error summary to the first checkbox so it lands on the in-page error message" in new ErrorSetup {
      doc.select(".govuk-error-summary a").attr("href") mustEqual "#permitsGB-clubGaming"
      doc.select("#permitsGB-clubGaming").isEmpty mustBe false
    }

  }

  trait ErrorSetup {
    private val app = applicationBuilder().build()

    private val view = app.injector.instanceOf[GroupMemberOtherLicencesAndPermitsGBView]

    implicit private val request: play.api.mvc.Request[?] = FakeRequest()

    implicit val messages: Messages =
      app.injector.instanceOf[play.api.i18n.MessagesApi].preferred(request)

    private val index = "0"
    private val mode = NormalMode

    private val formProvider = new GroupMemberOtherLicencesAndPermitsGBFormProvider()

    private val formWithErrors = formProvider().bind(Map.empty[String, String])

    private val html = view(
      formWithErrors,
      mode,
      index,
      GroupMemberOtherLicencesAndPermitsGBViewModel(formWithErrors)
    )(request, messages)

    val doc: Document = Jsoup.parse(html.body)
  }
}
