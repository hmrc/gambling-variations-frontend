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
import forms.groupmemberdetails.AddAnotherGroupMemberFormProvider
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.data.Form
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import viewmodels.checkAnswers.groupmemberdetails.*
import views.html.groupmemberdetails.GroupMemberDetailsListView

import java.time.LocalDate
import scala.jdk.CollectionConverters.*

class GroupMemberDetailsListViewSpec extends SpecBase {

  private val removable =
    GroupMemberListRow("Alpha Ltd",
                       Some("12345678"),
                       Some(GroupMemberStatus("groupMemberDetailsList.status.joined", LocalDate.of(2000, 5, 11))),
                       true,
                       "#",
                       "#"
                      )

  private val representative =
    GroupMemberListRow("Bravo Ltd",
                       Some("FOR123"),
                       Some(GroupMemberStatus("groupMemberDetailsList.status.dueToJoin", LocalDate.of(2027, 9, 1))),
                       false,
                       "#",
                       "#"
                      )

  private val leaving =
    GroupMemberListRow("Charlie Ltd",
                       None,
                       Some(GroupMemberStatus("groupMemberDetailsList.status.dueToLeave", LocalDate.of(2027, 1, 16))),
                       false,
                       "#",
                       "#"
                      )

  private val defaultModel = GroupMemberDetailsListViewModel(
    representativeMember = Some(RepresentativeMemberSummary("Bravo Ltd", Some("FOR123"), "#")),
    members              = Seq(removable, representative, leaving),
    canAddMember         = true,
    hasChanges           = false
  )

  trait Setup {
    private val app = applicationBuilder().build()

    val view: GroupMemberDetailsListView = app.injector.instanceOf[GroupMemberDetailsListView]

    val form: Form[Boolean] = new AddAnotherGroupMemberFormProvider()()

    val request: FakeRequest[AnyContentAsEmpty.type] = FakeRequest()

    val messages: Messages = app.injector.instanceOf[MessagesApi].preferred(request)

    def render(model: GroupMemberDetailsListViewModel = defaultModel, f: Form[Boolean] = form): Document =
      Jsoup.parse(view(f, model)(request, messages).body)

    def cells(doc: Document, column: Int): Seq[String] =
      doc.select(s".govuk-table__body tr td:nth-of-type($column)").asScala.map(_.text).toSeq
  }

  "GroupMemberDetailsListView" - {

    "must render the page correctly" in new Setup {

      val doc: Document = render()

      doc.title mustEqual
        s"${messages("groupMemberDetailsList.title")} - ${messages("changeRegistrationDetails.caption")} - ${messages("service.name")} - GOV.UK"

      doc.select(".govuk-back-link").text mustEqual messages("site.back")
      doc.select(".govuk-caption-l").text mustEqual messages("changeRegistrationDetails.caption")
      doc.select("h1").text mustEqual messages("groupMemberDetailsList.heading")
      doc.select("p.govuk-body").text must include(messages("groupMemberDetailsList.alreadyRegistered"))
      doc.select("form").attr("action") mustEqual controllers.groupmemberdetails.routes.GroupMemberDetailsListController.onSubmit().url
      doc.select("button.govuk-button").text mustEqual messages("site.continue")
      doc.select(".govuk-error-summary").size() mustEqual 0
    }

    "must name the representative member with its company reference" in new Setup {

      val paragraph = render().select("p.govuk-body").first()

      paragraph.text mustEqual "Your group’s representative member is Bravo Ltd (company reference: FOR123)."
      paragraph.select("a.govuk-link").text mustEqual "Bravo Ltd"
      paragraph.select("a.govuk-link").attr("href") mustEqual "#"
    }

    "must name the representative member without a company reference when it has none" in new Setup {

      val doc: Document = render(defaultModel.copy(representativeMember = Some(RepresentativeMemberSummary("Bravo Ltd", None, "#"))))

      doc.select("p.govuk-body").first().text mustEqual "Your group’s representative member is Bravo Ltd."
    }

    "must escape the name of the representative member" in new Setup {

      val doc: Document =
        render(defaultModel.copy(representativeMember = Some(RepresentativeMemberSummary("<b>Bold</b> & Co", Some("<i>1</i>"), "#"))))

      doc.select("p.govuk-body b, p.govuk-body i").size() mustEqual 0
      doc.select("p.govuk-body").first().text mustEqual "Your group’s representative member is <b>Bold</b> & Co (company reference: <i>1</i>)."
    }

    "must leave out the representative member when there is none" in new Setup {

      render(defaultModel.copy(representativeMember = None)).text must not include "representative member is"
    }

    "must list the members with their company reference and status" in new Setup {

      val doc: Document = render()

      doc.select(".govuk-table__head th").asScala.map(_.text).toSeq mustEqual Seq("Business name", "Company reference", "Status", "Action")
      cells(doc, 1) mustEqual Seq("View or change Alpha Ltd", "View or change Bravo Ltd", "View or change Charlie Ltd")
      cells(doc, 2) mustEqual Seq("12345678", "FOR123", "")
      cells(doc, 3) mustEqual Seq("Joined 11 May 2000", "Due to join 1 Sep 2027", "Due to leave 16 Jan 2027")
      doc.select(".govuk-table__body td:nth-of-type(1) a").asScala.map(_.attr("href")).toSeq mustEqual Seq("#", "#", "#")
      doc.select(".govuk-table__body td:nth-of-type(1) .govuk-visually-hidden").asScala.map(_.text).toSeq mustEqual
        Seq("View or change", "View or change", "View or change")
    }

    "must show Remove for a member that can be removed, and Cannot remove as hidden text otherwise" in new Setup {

      val doc: Document = render()

      cells(doc, 4) mustEqual Seq("Remove Alpha Ltd", "Cannot remove Bravo Ltd", "Cannot remove Charlie Ltd")
      doc.select(".govuk-table__body td:nth-of-type(4) a").asScala.map(_.attr("href")).toSeq mustEqual Seq("#")
      doc.select(".govuk-table__body td:nth-of-type(4) a .govuk-visually-hidden").text mustEqual "Alpha Ltd"
      doc.select(".govuk-table__body td:nth-of-type(4) > .govuk-visually-hidden").asScala.map(_.text).toSeq mustEqual
        Seq("Cannot remove Bravo Ltd", "Cannot remove Charlie Ltd")
      doc.select(".govuk-inset-text").size() mustEqual 0
    }

    "must leave out the action column and explain why when no member can be removed" in new Setup {

      val doc: Document = render(defaultModel.copy(members = Seq(removable.copy(canRemove = false), representative, leaving)))

      doc.select(".govuk-table__head th").asScala.map(_.text).toSeq mustEqual Seq("Business name", "Company reference", "Status")
      doc.select(".govuk-table__body td:nth-of-type(4)").size() mustEqual 0
      doc.select(".govuk-inset-text").text mustEqual messages("groupMemberDetailsList.cannotRemoveAny")
    }

    "must ask whether to add another member while the group can take one" in new Setup {

      val doc: Document = render()

      doc.select("legend").text mustEqual messages("groupMemberDetailsList.addAnother")
      doc.select(".govuk-radios__item .govuk-label").asScala.map(_.text).toSeq mustEqual
        Seq(messages("groupMemberDetailsList.addAnother.yes"), messages("groupMemberDetailsList.addAnother.no"))
      doc.select(".govuk-radios__input[checked]") mustBe empty
      doc.text must not include messages("groupMemberDetailsList.maximumReached")
    }

    "must explain that no member can be added at the maximum" in new Setup {

      val doc: Document = render(defaultModel.copy(canAddMember = false))

      doc.select(".govuk-radios").size() mustEqual 0
      doc.select("p.govuk-body").text must include(messages("groupMemberDetailsList.maximumReached"))
      doc.select("button.govuk-button").text mustEqual messages("site.continue")
    }

    "must say that changes are submitted from the change registration details page only when there are changes" in new Setup {

      render().text                                                            must not include messages("groupMemberDetailsList.continueToSubmit")
      render(defaultModel.copy(hasChanges = true)).select("p.govuk-body").text must include(messages("groupMemberDetailsList.continueToSubmit"))
    }

    "must render the error summary and field error when nothing is selected" in new Setup {

      val doc: Document = render(f = form.bind(Map("value" -> "")))

      doc.title must startWith(messages("error.title.prefix"))
      doc.select(".govuk-error-summary__list a").attr("href") mustEqual "#value"
      doc.select(".govuk-error-summary__list a").text mustEqual messages("groupMemberDetailsList.addAnother.error.required")
      doc.select(".govuk-error-message").text must include(messages("groupMemberDetailsList.addAnother.error.required"))
    }
  }
}
