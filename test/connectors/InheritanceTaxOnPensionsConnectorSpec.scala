/*
 * Copyright 2025 HM Revenue & Customs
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

import org.mockito.Mockito._
import config.FrontendAppConfig
import base.SpecBase
import play.api.libs.json.Json
import models._
import uk.gov.hmrc.http.client.{HttpClientV2, RequestBuilder}
import org.mockito.ArgumentMatchers.{any, eq => eqTo}
import play.api.http.Status.INTERNAL_SERVER_ERROR
import uk.gov.hmrc.http._

import scala.concurrent.Future

class InheritanceTaxOnPensionsConnectorSpec extends SpecBase {

  implicit val hc: HeaderCarrier = HeaderCarrier()

  "fetchUserAnswers" - {

    "must successfully fetch user answers" in new SetUp {
      val expectedUserAnswers: UserAnswers = emptyUserAnswers
      val mockUrl = s"http://inheritance-tax-on-pensions/user-answers/$id"

      when(mockConfig.getUserAnswersUrl(any())).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, UserAnswers]](using any(), any()))
        .thenReturn(Future.successful(Right(expectedUserAnswers)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.get(any())(using any())).thenReturn(requestBuilder)

      whenReady(connector.fetchUserAnswers(id, schemeAdministratorOrPractitionerName, schemeName, srnVal, role)) {
        _ mustBe Right(expectedUserAnswers)
      }
    }

    "must return exception when an error is encountered" in new SetUp {
      val errorResponse: UpstreamErrorResponse = UpstreamErrorResponse("Something went wrong", INTERNAL_SERVER_ERROR)
      val mockUrl = s"http://inheritance-tax-on-pensions/user-answers/$id"

      when(mockConfig.getUserAnswersUrl(any())).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, UserAnswers]](using any(), any()))
        .thenReturn(Future.successful(Left(errorResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.get(any())(using any())).thenReturn(requestBuilder)

      whenReady(connector.fetchUserAnswers(id, schemeAdministratorOrPractitionerName, schemeName, srnVal, role)) {
        _ mustBe Left(errorResponse)
      }
    }
  }

  "setUserAnswers" - {

    "must successfully write user answers" in new SetUp {
      val expectedUserAnswers: UserAnswers = emptyUserAnswers

      val putUrl = "http://inheritance-tax-on-pensions/user-answers"

      when(mockConfig.setUserAnswersUrl()).thenReturn(putUrl)

      when(connector.httpClient.put(any())(using any())).thenReturn(requestBuilder)

      when(requestBuilder.withBody(eqTo(Json.toJson(expectedUserAnswers)))(using any(), any(), any()))
        .thenReturn(requestBuilder)

      when(requestBuilder.setHeader("Csrf-Token" -> "nocheck"))
        .thenReturn(requestBuilder)

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, UserAnswers]](using any(), any()))
        .thenReturn(Future.successful(Right(expectedUserAnswers)))

      whenReady(
        connector.setUserAnswers(expectedUserAnswers, schemeAdministratorOrPractitionerName, schemeName, srnVal, role)
      ) {
        _ mustBe Right(expectedUserAnswers)
      }

      verify(connector.httpClient, atLeastOnce).put(eqTo(url"$putUrl"))(using any())
    }
  }

  "deleteUserAnswers" - {

    "must successfully delete user answers" in new SetUp {
      val expectedResponse = HttpResponse(204, "")
      val mockUrl = s"http://inheritance-tax-on-pensions/user-answers/$id"

      when(mockConfig.deleteUserAnswersUrl(any())).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, HttpResponse]](using any(), any()))
        .thenReturn(Future.successful(Right(expectedResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.delete(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.deleteUserAnswers(id, schemeAdministratorOrPractitionerName, schemeName, srnVal, role)
      ) {
        _ mustBe Right(expectedResponse)
      }

      verify(connector.httpClient).delete(eqTo(url"$mockUrl"))(using any())
      verify(requestBuilder).transform(any())
    }

    "must return error when the delete fails" in new SetUp {
      val errorResponse = UpstreamErrorResponse("Delete failed", INTERNAL_SERVER_ERROR)
      val mockUrl = s"http://inheritance-tax-on-pensions/user-answers/$id"

      when(mockConfig.deleteUserAnswersUrl(any())).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, HttpResponse]](using any(), any()))
        .thenReturn(Future.successful(Left(errorResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.delete(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.deleteUserAnswers(id, schemeAdministratorOrPractitionerName, schemeName, srnVal, role)
      ) {
        _ mustBe Left(errorResponse)
      }
    }
  }

  "submitReport" - {

    "must successfully submit report" in new SetUp {
      val pstr = "12345678"
      val userAnswersId = "user-answers-id"
      val expectedResponse = IhtpReportSubmissionResponse(
        SuccessResponse(
          IhtResponse(
            formBundleNo = "bundle-1",
            ihtPaymentReference = "payment-1",
            processingDate = testProcessingDate
          )
        )
      )

      val mockUrl = s"http://inheritance-tax-on-pensions/inheritance-tax-on-pensions/$pstr/submit-report/$userAnswersId"

      when(mockConfig.getSubmitReportUrl(eqTo(pstr), eqTo(userAnswersId))).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, IhtpReportSubmissionResponse]](using any(), any()))
        .thenReturn(Future.successful(Right(expectedResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.post(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.submitReport(pstr, userAnswersId, schemeAdministratorOrPractitionerName, schemeName, srnVal, role)
      ) {
        _ mustBe Right(expectedResponse)
      }

      verify(connector.httpClient).post(eqTo(url"$mockUrl"))(using any())
      verify(requestBuilder).transform(any())
    }

    "must return error when submission fails" in new SetUp {
      val pstr = "12345678"
      val userAnswersId = "user-answers-id"
      val errorResponse = UpstreamErrorResponse("Submission failed", INTERNAL_SERVER_ERROR)
      val mockUrl = s"http://inheritance-tax-on-pensions/inheritance-tax-on-pensions/$pstr/submit-report/$userAnswersId"

      when(mockConfig.getSubmitReportUrl(eqTo(pstr), eqTo(userAnswersId))).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, IhtpReportSubmissionResponse]](using any(), any()))
        .thenReturn(Future.successful(Left(errorResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.post(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.submitReport(pstr, userAnswersId, schemeAdministratorOrPractitionerName, schemeName, srnVal, role)
      ) {
        _ mustBe Left(errorResponse)
      }
    }
  }

  "getSubmissionList" - {

    "must successfully get the submission list" in new SetUp {
      val pstr = "12345678"
      val dateFrom = "1900-01-01"
      val dateTo = "9999-12-31"
      val expectedResponse = IhtpOverviewResponse(IhtpOverviewSuccess(Seq.empty))
      val mockUrl =
        s"http://inheritance-tax-on-pensions/inheritance-tax-on-pensions/$pstr/submission-list?dateFrom=$dateFrom&dateTo=$dateTo"

      when(
        mockConfig.getSubmissionListUrl(eqTo(pstr), eqTo(dateFrom), eqTo(dateTo), eqTo(None), eqTo(None), eqTo(None))
      ).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, IhtpOverviewResponse]](using any(), any()))
        .thenReturn(Future.successful(Right(expectedResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.get(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.getSubmissionList(
          pstr,
          dateFrom,
          dateTo,
          schemeAdministratorOrPractitionerName,
          schemeName,
          srnVal,
          role
        )
      ) {
        _ mustBe Right(expectedResponse)
      }

      verify(connector.httpClient).get(eqTo(url"$mockUrl"))(using any())
      verify(requestBuilder).transform(any())
    }
    "must successfully get the submission list with optional parameters" in new SetUp {
      val pstr = "12345678"
      val dateFrom = "1900-01-01"
      val dateTo = "9999-12-31"
      val expectedResponse = IhtpOverviewResponse(IhtpOverviewSuccess(Seq.empty))
      val mockUrl =
        s"http://inheritance-tax-on-pensions/inheritance-tax-on-pensions/$pstr/submission-list?dateFrom=$dateFrom&dateTo=$dateTo&nino=$testNino"

      when(
        mockConfig.getSubmissionListUrl(
          eqTo(pstr),
          eqTo(dateFrom),
          eqTo(dateTo),
          eqTo(None),
          eqTo(None),
          eqTo(Some(testNino))
        )
      ).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, IhtpOverviewResponse]](using any(), any()))
        .thenReturn(Future.successful(Right(expectedResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.get(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.getSubmissionList(
          pstr,
          dateFrom,
          dateTo,
          schemeAdministratorOrPractitionerName,
          schemeName,
          srnVal,
          role,
          None,
          None,
          Some(testNino)
        )
      ) {
        _ mustBe Right(expectedResponse)
      }

      verify(connector.httpClient).get(eqTo(url"$mockUrl"))(using any())
      verify(requestBuilder).transform(any())
    }

    "must return error when getting the submission list fails" in new SetUp {
      val pstr = "12345678"
      val dateFrom = "1900-01-01"
      val dateTo = "9999-12-31"
      val errorResponse = UpstreamErrorResponse("Retrieval failed", INTERNAL_SERVER_ERROR)
      val mockUrl =
        s"http://inheritance-tax-on-pensions/inheritance-tax-on-pensions/$pstr/submission-list?dateFrom=$dateFrom&dateTo=$dateTo"

      when(
        mockConfig.getSubmissionListUrl(eqTo(pstr), eqTo(dateFrom), eqTo(dateTo), eqTo(None), eqTo(None), eqTo(None))
      ).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, IhtpOverviewResponse]](using any(), any()))
        .thenReturn(Future.successful(Left(errorResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.get(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.getSubmissionList(
          pstr,
          dateFrom,
          dateTo,
          schemeAdministratorOrPractitionerName,
          schemeName,
          srnVal,
          role
        )
      ) {
        _ mustBe Left(errorResponse)
      }
    }
  }

  "getReport" - {

    "must successfully get a report" in new SetUp {
      val pstr = "12345678"
      val ihtPaymentReference = "paymentRef"
      val ihtVersion = "version"
      val expectedResponse = IhtpOverviewResponse(IhtpOverviewSuccess(Seq.empty))
      val mockUrl =
        s"http://inheritance-tax-on-pensions/ihtp/?pstr=$pstr&ihtPaymentReference=$ihtPaymentReference&versionNumber=$ihtVersion"

      when(mockConfig.getReportUrl(eqTo(pstr), eqTo(ihtPaymentReference), eqTo(ihtVersion))).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, IhtpOverviewResponse]](using any(), any()))
        .thenReturn(Future.successful(Right(expectedResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.get(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.getReport(
          pstr,
          ihtPaymentReference,
          ihtVersion,
          schemeAdministratorOrPractitionerName,
          schemeName,
          srnVal,
          role
        )
      ) {
        _ mustBe Right(expectedResponse)
      }

      verify(connector.httpClient).get(eqTo(url"$mockUrl"))(using any())
      verify(requestBuilder).transform(any())
    }

    "must return error when getting the submission list fails" in new SetUp {
      val pstr = "12345678"
      val ihtPaymentReference = "paymentRef"
      val ihtVersion = "version"
      val errorResponse = UpstreamErrorResponse("Retrieval failed", INTERNAL_SERVER_ERROR)
      val mockUrl =
        s"http://inheritance-tax-on-pensions/ihtp/?pstr=$pstr&ihtPaymentReference=$ihtPaymentReference&versionNumber=$ihtVersion"

      when(mockConfig.getReportUrl(eqTo(pstr), eqTo(ihtPaymentReference), eqTo(ihtVersion))).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, IhtpOverviewResponse]](using any(), any()))
        .thenReturn(Future.successful(Left(errorResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.get(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.getReport(
          pstr,
          ihtPaymentReference,
          ihtVersion,
          schemeAdministratorOrPractitionerName,
          schemeName,
          srnVal,
          role
        )
      ) {
        _ mustBe Left(errorResponse)
      }
    }
  }

  "getReportByFbNumber" - {

    "must successfully get a report by fbNumber" in new SetUp {
      val pstr = "12345678"
      val fbNumber = "fbNumber"
      val expectedResponse = HttpResponse(200, "")
      val mockUrl =
        s"http://inheritance-tax-on-pensions/ihtp/?pstr=$pstr&fbNumber=$fbNumber"

      when(mockConfig.getReportByFbNumberUrl(eqTo(pstr), eqTo(fbNumber))).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, HttpResponse]](using any(), any()))
        .thenReturn(Future.successful(Right(expectedResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.get(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.getReportByFbNumber(
          pstr,
          fbNumber,
          schemeAdministratorOrPractitionerName,
          schemeName,
          srnVal,
          role
        )
      ) {
        _ mustBe Right(expectedResponse)
      }

      verify(connector.httpClient).get(eqTo(url"$mockUrl"))(using any())
      verify(requestBuilder).transform(any())
    }

    "must return error when getting the report fails" in new SetUp {
      val pstr = "12345678"
      val fbNumber = "fbNumber"
      val errorResponse = UpstreamErrorResponse("Retrieval failed", INTERNAL_SERVER_ERROR)
      val mockUrl =
        s"http://inheritance-tax-on-pensions/ihtp/?pstr=$pstr&fbNumber=$fbNumber"

      when(mockConfig.getReportByFbNumberUrl(eqTo(pstr), eqTo(fbNumber))).thenReturn(mockUrl)

      when(requestBuilder.execute[Either[UpstreamErrorResponse, HttpResponse]](using any(), any()))
        .thenReturn(Future.successful(Left(errorResponse)))

      when(requestBuilder.transform(any()))
        .thenReturn(requestBuilder)

      when(connector.httpClient.get(any())(using any())).thenReturn(requestBuilder)

      whenReady(
        connector.getReportByFbNumber(
          pstr,
          fbNumber,
          schemeAdministratorOrPractitionerName,
          schemeName,
          srnVal,
          role
        )
      ) {
        _ mustBe Left(errorResponse)
      }
    }
  }

  class SetUp {

    val id = "some_id"
    val mockConfig: FrontendAppConfig = mock[FrontendAppConfig]
    val httpClient: HttpClientV2 = mock[HttpClientV2]
    val requestBuilder: RequestBuilder = mock[RequestBuilder]
    val schemeAdministratorOrPractitionerName: String = "name"
    val schemeName: String = "schemeName"
    val srnVal: String = "testSrn"
    val role: String = "role"

    val connector =
      new InheritanceTaxOnPensionsConnector(config = mockConfig, httpClient = httpClient)
  }
}
