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

package viewmodels.tradingdetails

import base.SpecBase
import base.UserAnswersExtension.withTradingDetailsSectionLoaded
import models.UserAnswers
import org.scalatest.matchers.must.Matchers
import pages.tradingdetails.MgdTradeDetailsSectionPage
import pages.tradingdetails.previousregnumbers.{PreviousRegNumbersUpdatedPage, PreviousRegistrationNumbersListPage, UnsubmittedPreviousRegNumbersPage}
import play.api.i18n.{Messages, MessagesApi}
import play.api.libs.json.Json
import play.api.test.FakeRequest
import uk.gov.hmrc.govukfrontend.views.Aliases.Text

class UnsubmittedPrevRegNumbersViewModelSpec extends SpecBase with Matchers {

  "UnsubmittedRegNumberViewModel" - {

    "must populate correct view" in {
      val baseUserAnswers =
        UserAnswers(userAnswersId)
          .set(MgdTradeDetailsSectionPage, mgdRegNum)
          .success
          .value
          .set(PreviousRegistrationNumbersListPage, Seq("XHM00000199", "ZIU00001218"))
          .success
          .value
          .set(UnsubmittedPreviousRegNumbersPage, Seq("GTT28881666"))
          .success
          .value
          .set(PreviousRegNumbersUpdatedPage, true)
          .success
          .value
          .withTradingDetailsSectionLoaded

      val unsubmittedPreviousRegNumbers = baseUserAnswers.get(UnsubmittedPreviousRegNumbersPage)

      val application = applicationBuilder(userAnswers = Some(baseUserAnswers)).build()

      val messagesApi = application.injector.instanceOf[MessagesApi]

      implicit val messages: Messages = messagesApi.preferred(FakeRequest())

      val unsubmitted = UnsubmittedPrevRegNumbersViewModel(unsubmittedPreviousRegNumbers).summaryList

      unsubmitted.head.key.content mustEqual Text("GTT28881666")
      unsubmitted.head.actions.get.items(1).href mustEqual controllers.tradingdetails.routes.PreviousRegistrationNumbersListController
        .onRedirect(prevRegNumber = "GTT28881666")
        .url
    }
  }
}
