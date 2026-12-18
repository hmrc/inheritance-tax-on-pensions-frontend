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
import models.SendEmailRequest
import uk.gov.hmrc.http.client.HttpClientV2
import play.api.Logger
import play.api.libs.ws.JsonBodyWritables.writeableOf_JsValue
import play.api.libs.json.Json
import play.api.http.Status.ACCEPTED
import uk.gov.hmrc.http._

import scala.concurrent.{ExecutionContext, Future}

import javax.inject.Inject

sealed trait EmailStatus

case object EmailSent extends EmailStatus

case object EmailNotSent extends EmailStatus

class EmailConnector @Inject() (
  appConfig: FrontendAppConfig,
  http: HttpClientV2
)(implicit ec: ExecutionContext)
    extends HttpReadsInstances {

  private val logger = Logger(classOf[EmailConnector])

  def sendEmail(
    emailAddress: String,
    templateId: String,
    templateParams: Map[String, String]
  )(implicit hc: HeaderCarrier): Future[EmailStatus] = {

    val emailServiceUrl = s"${appConfig.emailApiUrl}/hmrc/email"

    val sendEmailReq = SendEmailRequest(
      List(emailAddress),
      templateId,
      templateParams,
      appConfig.emailSendForce
    )

    http
      .post(url"$emailServiceUrl")
      .withBody(Json.toJson(sendEmailReq))
      .execute[HttpResponse]
      .map { response =>
        response.status match {
          case ACCEPTED =>
            logger.debug("Email sent successfully")
            EmailSent
          case status =>
            logger.warn(s"Sending Email failed with response status $status")
            EmailNotSent
        }
      }
      .recoverWith { t =>
        logger.warn("Unable to connect to Email Service", t)
        Future.successful(EmailNotSent)
      }
  }
}
