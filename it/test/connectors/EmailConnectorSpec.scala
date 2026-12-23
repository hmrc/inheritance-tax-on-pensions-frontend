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

import com.github.tomakehurst.wiremock.client.WireMock._
import models.{MinimalDetails, SchemeDetails, UserAnswers}
import services.LockService
import play.api.Application
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.http.Status
import uk.gov.hmrc.http.HeaderCarrier

class EmailConnectorSpec extends BaseConnectorSpec {

  implicit val hc: HeaderCarrier = HeaderCarrier()

  private val url = "/hmrc/email"
  private val testEmailAddress = "test@test.com"
  private val testTemplate = "testTemplate"

  private val templateParams = Map(
    "userName" -> "Test User",
    "paymentReference" -> "payment-1"
  )

  override protected def applicationBuilder(
                                             userAnswers: Option[UserAnswers] = None,
                                             isPsa: Boolean = true,
                                             schemeDetails: SchemeDetails = defaultSchemeDetails,
                                             minimalDetails: MinimalDetails = defaultMinimalDetails,
                                             usesSession: Boolean = false,
                                             lockService: LockService = stubbedLockService
                                           ): GuiceApplicationBuilder =
    super.applicationBuilder(userAnswers, lockService = lockService)
      .configure("microservice.services.email.port" -> wireMockPort)

  def connector(implicit app: Application): EmailConnector =
    injected[EmailConnector]

  "sendEmail" - {

    "must return EmailSent when the email service returns 202" in runningApplication { implicit app =>
      wireMockServer.stubFor(
        post(urlEqualTo(url)).willReturn(
          aResponse()
            .withStatus(Status.ACCEPTED)
            .withHeader("Content-Type", "application/json")
        )
      )

      connector.sendEmail(testEmailAddress, testTemplate, templateParams).futureValue mustBe EmailSent
    }

    "must return EmailNotSent when the email service is unavailable" in runningApplication { implicit app =>
      wireMockServer.stubFor(
        post(urlEqualTo(url)).willReturn(
          serviceUnavailable()
            .withHeader("Content-Type", "application/json")
        )
      )

      connector.sendEmail(testEmailAddress, testTemplate, templateParams).futureValue mustBe EmailNotSent
    }

    "must return EmailNotSent when the email service returns 204" in runningApplication { implicit app =>
      wireMockServer.stubFor(
        post(urlEqualTo(url)).willReturn(
          noContent()
            .withHeader("Content-Type", "application/json")
        )
      )

      connector.sendEmail(testEmailAddress, testTemplate, templateParams).futureValue mustBe EmailNotSent
    }
  }
}
