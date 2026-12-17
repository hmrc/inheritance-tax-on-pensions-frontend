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

package controllers

import play.api.test.FakeRequest
import services.UserAnswersService
import pages.IndividualNamePage
import play.api.inject.bind
import views.html.DeleteDraftReportView
import base.SpecBase
import models.{JourneyRole, UserAnswers}
import org.mockito.ArgumentMatchers.any
import play.api.test.Helpers._
import org.mockito.Mockito._
import forms.DeleteDraftReportFormProvider
import uk.gov.hmrc.http.{HttpResponse, UpstreamErrorResponse}

import scala.concurrent.Future

class DeleteDraftReportControllerSpec extends SpecBase {

  private val formProvider = new DeleteDraftReportFormProvider()
  private val form = formProvider()

  private lazy val deleteDraftReportRoute = routes.DeleteDraftReportController.onPageLoad(srn).url

  private val userAnswersWithDeceasedName: UserAnswers =
    UserAnswers(userAnswersId, srn.value, testUuid)
      .set(IndividualNamePage(JourneyRole.Deceased), individualName)
      .success
      .value

  private def mockUserAnswersService(
    deleteResult: Either[UpstreamErrorResponse, HttpResponse]
  ): UserAnswersService = {
    val service = mock[UserAnswersService]
    when(service.delete(any())(using any(), any())).thenReturn(Future.successful(deleteResult))
    service
  }

  "DeleteDraftReport Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(userAnswersWithDeceasedName)).build()

      running(application) {
        val request = FakeRequest(GET, deleteDraftReportRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[DeleteDraftReportView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form, srn, individualName.displayFullNameAndTitle)(using request, messages(application)).toString
      }
    }

    "must redirect to Journey Recovery for a GET when the deceased name is missing" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, deleteDraftReportRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, deleteDraftReportRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must delete the draft report and redirect to the submission list when Yes is submitted" in {

      val service = mockUserAnswersService(Right(HttpResponse(204, "")))

      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithDeceasedName))
          .overrides(bind[UserAnswersService].toInstance(service))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, deleteDraftReportRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.SubmissionListController.onPageLoad(srn).url
        verify(service, times(1)).delete(any())(using any(), any())
      }
    }

    "must redirect to Journey Recovery when Yes is submitted but the delete fails" in {

      val service = mockUserAnswersService(Left(UpstreamErrorResponse("unable to delete", 500)))

      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithDeceasedName))
          .overrides(bind[UserAnswersService].toInstance(service))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, deleteDraftReportRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        verify(service, times(1)).delete(any())(using any(), any())
      }
    }

    "must redirect to the continue adding report details page when No is submitted" in {

      val service = mockUserAnswersService(Right(HttpResponse(204, "")))

      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithDeceasedName))
          .overrides(bind[UserAnswersService].toInstance(service))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, deleteDraftReportRoute)
            .withFormUrlEncodedBody(("value", "false"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.CheckYourAnswersController.onPageLoadContinueMode(srn).url
        verify(service, never()).delete(any())(using any(), any())
      }
    }

    "must return a Bad Request and errors when no option is selected" in {

      val application = applicationBuilder(userAnswers = Some(userAnswersWithDeceasedName)).build()

      running(application) {
        val request =
          FakeRequest(POST, deleteDraftReportRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[DeleteDraftReportView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual
          view(boundForm, srn, individualName.displayFullNameAndTitle)(using request, messages(application)).toString
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, deleteDraftReportRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }
  }
}
