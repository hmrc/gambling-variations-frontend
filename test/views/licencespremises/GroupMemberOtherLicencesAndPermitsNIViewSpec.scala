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
import forms.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIFormProvider
import models.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIWithIndex
import models.{NormalMode, UserAnswers}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.scalatest.matchers.must.Matchers.*
import pages.groupmemberdetails.*
import play.api.i18n.Messages
import play.api.libs.json.Json
import play.api.test.FakeRequest
import utils.PartnerUtils
import viewmodels.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIViewModel
import views.html.groupmemberdetails.GroupMemberOtherLicencesAndPermitsNIView

class GroupMemberOtherLicencesAndPermitsNIViewSpec extends SpecBase {

  trait Setup {
    private val app = applicationBuilder().build()

    private val view = app.injector.instanceOf[GroupMemberOtherLicencesAndPermitsNIView]

    implicit private val request: play.api.mvc.Request[?] = FakeRequest()

    implicit val messages: Messages =
      app.injector.instanceOf[play.api.i18n.MessagesApi].preferred(request)

    private val index = "0"
    private val mode = NormalMode
    private val businessNumberOrIndex = PartnerUtils.parseIndex(index, mode)

    private val formProvider = new GroupMemberOtherLicencesAndPermitsNIFormProvider()

    private val ua = UserAnswers(userAnswersId, Json.obj())
      .set(MemberDetailsLicenceAmusementPage(businessNumberOrIndex), true).get
      .set(MemberDetailsLicenceBingoPage(businessNumberOrIndex), false).get
      .set(MemberDetailsLicenceBookmakingPage(businessNumberOrIndex), true).get
      .set(MemberDetailsLicenceServeAlcoholPage(businessNumberOrIndex), false).get
      .set(MemberDetailsLicenceRegCertPage(businessNumberOrIndex), true).get
      .set(MemberDetailsNoOtherLicencesAndPermitsNIPage(businessNumberOrIndex), false).get

    private val form = formProvider()
    private val licencesAndPermits = GroupMemberOtherLicencesAndPermitsNIWithIndex(index, mode)
    private val preparedForm = form.fill(licencesAndPermits.getSelectedLicencesAndPermits(ua))

    private val html = view(
      preparedForm,
      mode,
      index,
      GroupMemberOtherLicencesAndPermitsNIViewModel(preparedForm)
    )(request, messages)

    val doc: Document = Jsoup.parse(html.body)
  }

  "GroupMemberOtherLicencesAndPermitsNIView" - {

    "must render page correctly" in new Setup {

      doc.title must include(messages("groupMemberOtherLicencesAndPermitsNI.title"))
      doc.title must include(messages("changeRegistrationDetails.caption"))
      doc.select("h1").text() mustEqual messages("groupMemberOtherLicencesAndPermitsNI.heading")
      doc.select(".govuk-hint").text mustEqual messages("groupMemberOtherLicencesAndPermitsNI.hint")
      doc.select("label[for=permitsNI-amusement]").text mustEqual messages("groupMemberOtherLicencesAndPermitsNI.option.amusement")
      doc.select("label[for=permitsNI-bingo]").text mustEqual messages("groupMemberOtherLicencesAndPermitsNI.option.bingo")
      doc.select("label[for=permitsNI-bookmaking]").text mustEqual messages("groupMemberOtherLicencesAndPermitsNI.option.bookmaking")
      doc.select("label[for=permitsNI-serveAlcohol]").text mustEqual messages("groupMemberOtherLicencesAndPermitsNI.option.serveAlcohol")
      doc.select("label[for=permitsNI-regCert]").text mustEqual messages("groupMemberOtherLicencesAndPermitsNI.option.regCert")
      doc.select("label[for=permitsNI-noOtherLicencesAndPremisesNISelected]").text mustEqual messages("groupMemberOtherLicencesAndPermitsNI.option.none")
      doc.select("button.govuk-button").text must include(messages("site.continue"))
    }

    "must pre-populate fields if data already exists" in new Setup {
      doc.select("input[value=amusement]").hasAttr("checked") mustBe true
      doc.select("input[value=bingo]").hasAttr("checked") mustBe false
      doc.select("input[value=bookmaking]").hasAttr("checked") mustBe true
      doc.select("input[value=serveAlcohol]").hasAttr("checked") mustBe false
      doc.select("input[value=regCert]").hasAttr("checked") mustBe true
      doc.select("input[value=noOtherLicencesAndPremisesNISelected]").hasAttr("checked") mustBe false
    }

    "must display the error message both in the error summary and next to the fieldset heading when no option is selected" in new ErrorSetup {
      doc.select(".govuk-error-summary").text must include(messages("groupMemberOtherLicencesAndPermitsNI.error.required"))
      doc.select(".govuk-fieldset .govuk-error-message").text must include(messages("groupMemberOtherLicencesAndPermitsNI.error.required"))
    }

    "must link the error summary to the first checkbox so it lands on the in-page error message" in new ErrorSetup {
      doc.select(".govuk-error-summary a").attr("href") mustEqual "#permitsNI-amusement"
      doc.select("#permitsNI-amusement").isEmpty mustBe false
    }

  }

  trait ErrorSetup {
    private val app = applicationBuilder().build()

    private val view = app.injector.instanceOf[GroupMemberOtherLicencesAndPermitsNIView]

    implicit private val request: play.api.mvc.Request[?] = FakeRequest()

    implicit val messages: Messages =
      app.injector.instanceOf[play.api.i18n.MessagesApi].preferred(request)

    private val index = "0"
    private val mode = NormalMode

    private val formProvider = new GroupMemberOtherLicencesAndPermitsNIFormProvider()

    private val formWithErrors = formProvider().bind(Map.empty[String, String])

    private val html = view(
      formWithErrors,
      mode,
      index,
      GroupMemberOtherLicencesAndPermitsNIViewModel(formWithErrors)
    )(request, messages)

    val doc: Document = Jsoup.parse(html.body)
  }
}
