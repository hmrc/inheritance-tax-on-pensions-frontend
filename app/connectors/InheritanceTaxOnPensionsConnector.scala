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

package connectors

import config.FrontendAppConfig
import config.Constants._
import uk.gov.hmrc.http._
import models.{IhtpOverviewResponse, IhtpReportSubmissionResponse, UserAnswers}
import uk.gov.hmrc.http.client.HttpClientV2
import play.api.libs.ws.JsonBodyWritables.writeableOf_JsValue
import play.api.libs.json.Json

import scala.concurrent.{ExecutionContext, Future}

import javax.inject.Inject

class InheritanceTaxOnPensionsConnector @Inject() (
  config: FrontendAppConfig,
  implicit val httpClient: HttpClientV2
)(implicit ec: ExecutionContext)
    extends HttpReadsInstances {

  def fetchUserAnswers(
    id: String,
    schemeAdministratorOrPractitionerName: String,
    schemeName: String,
    srnVal: String,
    role: String
  )(implicit
    hc: HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, UserAnswers]] =
    httpClient
      .get(url"${config.getUserAnswersUrl(id)}")
      .transform(
        _.addHttpHeaders(
          SRN_HEADER -> srnVal,
          USERNAME_HEADER -> schemeAdministratorOrPractitionerName,
          SCHEME_NAME_HEADER -> schemeName,
          ROLE_HEADER -> role
        )
      )
      .execute[Either[UpstreamErrorResponse, UserAnswers]]

  def setUserAnswers(
    userAnswers: UserAnswers,
    schemeAdministratorOrPractitionerName: String,
    schemeName: String,
    srnVal: String,
    role: String
  )(implicit hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, UserAnswers]] =
    httpClient
      .put(url"${config.setUserAnswersUrl()}")
      .setHeader("Csrf-Token" -> "nocheck")
      .withBody(Json.toJson(userAnswers))
      .transform(
        _.addHttpHeaders(
          SRN_HEADER -> srnVal,
          USERNAME_HEADER -> schemeAdministratorOrPractitionerName,
          SCHEME_NAME_HEADER -> schemeName,
          ROLE_HEADER -> role
        )
      )
      .execute[Either[UpstreamErrorResponse, UserAnswers]]

  def deleteUserAnswers(
    id: String,
    schemeAdministratorOrPractitionerName: String,
    schemeName: String,
    srnVal: String,
    role: String
  )(implicit hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
    httpClient
      .delete(url"${config.deleteUserAnswersUrl(id)}")
      .transform(
        _.addHttpHeaders(
          SRN_HEADER -> srnVal,
          USERNAME_HEADER -> schemeAdministratorOrPractitionerName,
          SCHEME_NAME_HEADER -> schemeName,
          ROLE_HEADER -> role
        )
      )
      .execute[Either[UpstreamErrorResponse, HttpResponse]]

  def submitReport(
    pstr: String,
    userAnswersId: String,
    schemeAdministratorOrPractitionerName: String,
    schemeName: String,
    srnVal: String,
    role: String
  )(implicit hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, IhtpReportSubmissionResponse]] =
    httpClient
      .post(url"${config.getSubmitReportUrl(pstr, userAnswersId)}")
      .transform(
        _.addHttpHeaders(
          SRN_HEADER -> srnVal,
          USERNAME_HEADER -> schemeAdministratorOrPractitionerName,
          SCHEME_NAME_HEADER -> schemeName,
          ROLE_HEADER -> role
        )
      )
      .execute[Either[UpstreamErrorResponse, IhtpReportSubmissionResponse]]

  def getSubmissionList(
    pstr: String,
    dateFrom: String,
    dateTo: String,
    schemeAdministratorOrPractitionerName: String,
    schemeName: String,
    srnVal: String,
    role: String,
    ihtPaymentReference: Option[String] = None,
    ihtReference: Option[String] = None,
    nino: Option[String] = None
  )(implicit hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, IhtpOverviewResponse]] =
    httpClient
      .get(url"${config.getSubmissionListUrl(pstr, dateFrom, dateTo, ihtPaymentReference, ihtReference, nino)}")
      .transform(
        _.addHttpHeaders(
          SRN_HEADER -> srnVal,
          USERNAME_HEADER -> schemeAdministratorOrPractitionerName,
          SCHEME_NAME_HEADER -> schemeName,
          ROLE_HEADER -> role
        )
      )
      .execute[Either[UpstreamErrorResponse, IhtpOverviewResponse]]

  def getReport(
    pstr: String,
    ihtPaymentReference: String,
    ihtVersion: String,
    schemeAdministratorOrPractitionerName: String,
    schemeName: String,
    srnVal: String,
    role: String
  )(implicit hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
    httpClient
      .get(url"${config.getReportUrl(pstr, ihtPaymentReference, ihtVersion)}")
      .transform(
        _.addHttpHeaders(
          SRN_HEADER -> srnVal,
          USERNAME_HEADER -> schemeAdministratorOrPractitionerName,
          SCHEME_NAME_HEADER -> schemeName,
          ROLE_HEADER -> role
        )
      )
      .execute[Either[UpstreamErrorResponse, HttpResponse]]

  def getReportByFbNumber(
    pstr: String,
    fbNumber: String,
    schemeAdministratorOrPractitionerName: String,
    schemeName: String,
    srnVal: String,
    role: String
  )(implicit hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
    httpClient
      .get(url"${config.getReportByFbNumberUrl(pstr, fbNumber)}")
      .transform(
        _.addHttpHeaders(
          SRN_HEADER -> srnVal,
          USERNAME_HEADER -> schemeAdministratorOrPractitionerName,
          SCHEME_NAME_HEADER -> schemeName,
          ROLE_HEADER -> role
        )
      )
      .execute[Either[UpstreamErrorResponse, HttpResponse]]
}
