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

package services

import play.api.test.FakeRequest
import org.mockito.Mockito._
import play.api.mvc.AnyContentAsEmpty
import connectors.InheritanceTaxOnPensionsConnector
import base.SpecBase
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import models.{IhtpOverviewResponse, IhtpOverviewSuccess}
import models.requests.AllowedAccessRequest
import org.mockito.ArgumentMatchers.{any, eq => eqTo}

import scala.concurrent.Future

class SubmissionListServiceSpec extends SpecBase {

  implicit val hc: HeaderCarrier = HeaderCarrier()
  implicit val allowedAccessRequest: AllowedAccessRequest[AnyContentAsEmpty.type] =
    allowedAccessRequestNoEstablishersGen(FakeRequest()).sample.value

  private val dateFrom = "1900-01-01"
  private val dateTo = "9999-12-31"

  "getSubmissionList" - {

    "must return success if connector returns success" in new Setup {
      val response = IhtpOverviewResponse(IhtpOverviewSuccess(Seq.empty))

      when(
        mockConnector.getSubmissionList(any(), any(), any(), any(), any(), any(), any(), any(), any(), any())(using
          any()
        )
      )
        .thenReturn(Future.successful(Right(response)))

      whenReady(testService.getSubmissionList(dateFrom, dateTo)) {
        _ mustBe Right(response)
      }

      verify(mockConnector).getSubmissionList(
        eqTo(allowedAccessRequest.schemeDetails.pstr),
        eqTo(dateFrom),
        eqTo(dateTo),
        any(),
        any(),
        any(),
        any(),
        any(),
        any(),
        any()
      )(using any())
    }

    "must return error if connector returns error" in new Setup {
      val errorResponse = UpstreamErrorResponse("Retrieval failed", 500)

      when(
        mockConnector.getSubmissionList(any(), any(), any(), any(), any(), any(), any(), any(), any(), any())(using
          any()
        )
      )
        .thenReturn(Future.successful(Left(errorResponse)))

      whenReady(testService.getSubmissionList(dateFrom, dateTo)) {
        _ mustBe Left(errorResponse)
      }
    }

    "must pass ihtPaymentReference when the search field value matches a payment reference" in new Setup {
      val paymentReference = "A123456/78B123456"
      val response = IhtpOverviewResponse(IhtpOverviewSuccess(Seq.empty))

      when(
        mockConnector.getSubmissionList(any(), any(), any(), any(), any(), any(), any(), any(), any(), any())(using
          any()
        )
      )
        .thenReturn(Future.successful(Right(response)))

      whenReady(testService.getSubmissionList(dateFrom, dateTo, Some(paymentReference))) {
        _ mustBe Right(response)
      }

      verify(mockConnector).getSubmissionList(
        eqTo(allowedAccessRequest.schemeDetails.pstr),
        eqTo(dateFrom),
        eqTo(dateTo),
        any(),
        any(),
        any(),
        any(),
        eqTo(Some(paymentReference)),
        eqTo(None),
        eqTo(None)
      )(using any())
    }

    "must pass ihtReference when the search field value matches an iht reference" in new Setup {
      val ihtReference = "A123456/78B"
      val response = IhtpOverviewResponse(IhtpOverviewSuccess(Seq.empty))

      when(
        mockConnector.getSubmissionList(any(), any(), any(), any(), any(), any(), any(), any(), any(), any())(using
          any()
        )
      )
        .thenReturn(Future.successful(Right(response)))

      whenReady(testService.getSubmissionList(dateFrom, dateTo, Some(ihtReference))) {
        _ mustBe Right(response)
      }

      verify(mockConnector).getSubmissionList(
        eqTo(allowedAccessRequest.schemeDetails.pstr),
        eqTo(dateFrom),
        eqTo(dateTo),
        any(),
        any(),
        any(),
        any(),
        eqTo(None),
        eqTo(Some(ihtReference)),
        eqTo(None)
      )(using any())
    }

    "must pass nino when the search field value matches a nino" in new Setup {
      val response = IhtpOverviewResponse(IhtpOverviewSuccess(Seq.empty))

      when(
        mockConnector.getSubmissionList(any(), any(), any(), any(), any(), any(), any(), any(), any(), any())(using
          any()
        )
      )
        .thenReturn(Future.successful(Right(response)))

      whenReady(testService.getSubmissionList(dateFrom, dateTo, Some(testNino))) {
        _ mustBe Right(response)
      }

      verify(mockConnector).getSubmissionList(
        eqTo(allowedAccessRequest.schemeDetails.pstr),
        eqTo(dateFrom),
        eqTo(dateTo),
        any(),
        any(),
        any(),
        any(),
        eqTo(None),
        eqTo(None),
        eqTo(Some(testNino))
      )(using any())
    }

    "must not pass a filter when the search field value matches no format" in new Setup {
      val searchValue = "not a reference"
      val response = IhtpOverviewResponse(IhtpOverviewSuccess(Seq.empty))

      when(
        mockConnector.getSubmissionList(any(), any(), any(), any(), any(), any(), any(), any(), any(), any())(using
          any()
        )
      )
        .thenReturn(Future.successful(Right(response)))

      whenReady(testService.getSubmissionList(dateFrom, dateTo, Some(searchValue))) {
        _ mustBe Right(response)
      }

      verify(mockConnector).getSubmissionList(
        eqTo(allowedAccessRequest.schemeDetails.pstr),
        eqTo(dateFrom),
        eqTo(dateTo),
        any(),
        any(),
        any(),
        any(),
        eqTo(None),
        eqTo(None),
        eqTo(None)
      )(using any())
    }
  }

  class Setup {
    val mockConnector: InheritanceTaxOnPensionsConnector = mock[InheritanceTaxOnPensionsConnector]

    val testService: SubmissionListService = new SubmissionListService(mockConnector)
  }
}
