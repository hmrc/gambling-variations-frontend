package controllers

import base.SpecBase
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import views.html.CheckAddressFormatView

class CheckPremisesAddressFormatControllerSpec extends SpecBase {

  "CheckAddressFormat Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, routes.CheckAddressFormatController.onPageLoad().url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[CheckAddressFormatView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view()(request, messages(application)).toString
      }
    }
  }
}
