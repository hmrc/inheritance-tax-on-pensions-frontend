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
import services.{LockService, ReportSubmissionService}
import connectors.{EmailConnector, EmailSent}
import pages.PaymentNoticeDatePage
import views.html.PsaDeclarationView
import base.SpecBase
import uk.gov.hmrc.http.UpstreamErrorResponse
import models.{IhtResponse, IhtpReportSubmissionResponse, SuccessResponse}
import org.scalatestplus.mockito.MockitoSugar
import org.mockito.ArgumentMatchers.{any, eq => eqTo}
import play.api.test.Helpers._
import org.mockito.Mockito._
import play.api.inject.bind
import config.FrontendAppConfig

import scala.concurrent.Future

class PsaDeclarationControllerSpec extends SpecBase with MockitoSugar {

  lazy val psaDeclarationRoute: String = routes.PsaDeclarationController.onPageLoad(srn).url

  "PsaDeclaration Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, psaDeclarationRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[PsaDeclarationView]

        status(result) mustEqual OK

        contentAsString(result) mustEqual view(srn, schemeName)(using
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to ConfirmationController when submission is successful" in {
      val mockReportSubmissionService = mock[ReportSubmissionService]
      val mockEmailConnector = mock[EmailConnector]

      when(mockEmailConnector.sendEmail(any(), any(), any())(using any()))
        .thenReturn(Future.successful(EmailSent))

      val response = IhtpReportSubmissionResponse(
        SuccessResponse(IhtResponse("formBundle", "paymentRef", testProcessingDate))
      )
      when(mockReportSubmissionService.submitReport(any())(using any(), any()))
        .thenReturn(Future.successful(Right(response)))
      val mockLockService = mock[LockService]
      when(mockLockService.releaseLock(any(), any())).thenReturn(Future.successful(()))

      val application = applicationBuilder(
        userAnswers = Some(
          emptyUserAnswers
            .set(PaymentNoticeDatePage, testPaymentNoticeDate)
            .success
            .value
        ),
        lockService = mockLockService
      )
        .overrides(
          bind[ReportSubmissionService].toInstance(mockReportSubmissionService),
          bind[EmailConnector].toInstance(mockEmailConnector)
        )
        .build()

      running(application) {
        val request = FakeRequest(POST, psaDeclarationRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.ConfirmationController.onPageLoad(srn).url
        verify(mockLockService).releaseLock(eqTo(s"${srn.value}-$testUuid"), eqTo("id"))
        verify(mockEmailConnector, times(1))
          .sendEmail(
            eqTo(defaultMinimalDetails.email.decryptedValue),
            eqTo(application.injector.instanceOf[FrontendAppConfig].reportSubmissionTemplateId),
            eqTo(
              Map(
                "userName" -> defaultMinimalDetails.individualDetails.get.fullName,
                "paymentReference" -> "paymentRef"
              )
            )
          )(using any())
      }
    }

    "must redirect to JourneyRecoveryController when submission fails" in {
      val mockReportSubmissionService = mock[ReportSubmissionService]
      val mockEmailConnector = mock[EmailConnector]
      val errorResponse = UpstreamErrorResponse("Submission failed", 500)
      when(mockReportSubmissionService.submitReport(any())(using any(), any()))
        .thenReturn(Future.successful(Left(errorResponse)))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(
          bind[ReportSubmissionService].toInstance(mockReportSubmissionService),
          bind[EmailConnector].toInstance(mockEmailConnector)
        )
        .build()

      running(application) {
        val request = FakeRequest(POST, psaDeclarationRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        verify(mockEmailConnector, never()).sendEmail(any(), any(), any())(using any())
      }
    }

    "must redirect to DuplicateSubmissionErrorController when submission is a duplicate" in {
      val mockReportSubmissionService = mock[ReportSubmissionService]
      val mockEmailConnector = mock[EmailConnector]
      val errorResponse =
        UpstreamErrorResponse("The request was received but could not be processed due to a duplicate submission", 422)
      when(mockReportSubmissionService.submitReport(any())(using any(), any()))
        .thenReturn(Future.successful(Left(errorResponse)))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(
          bind[ReportSubmissionService].toInstance(mockReportSubmissionService),
          bind[EmailConnector].toInstance(mockEmailConnector)
        )
        .build()

      running(application) {
        val request = FakeRequest(POST, psaDeclarationRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.DuplicateSubmissionErrorController.onPageLoad(srn).url
        verify(mockEmailConnector, never()).sendEmail(any(), any(), any())(using any())
      }
    }
  }
}
