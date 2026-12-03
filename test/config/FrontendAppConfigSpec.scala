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

package config

import base.SpecBase
import play.api.Application

class FrontendAppConfigSpec extends SpecBase {

  private val application: Application = applicationBuilder().build()
  private val appConfig: FrontendAppConfig = application.injector.instanceOf[FrontendAppConfig]

  private val host = "http://localhost:10710"
  private val pstr = "testPSTR"
  private val dateFrom = "1900-01-01"
  private val dateTo = "9999-12-31"
  private val baseSubmissionListUrl =
    s"$host/inheritance-tax-on-pensions/$pstr/submission-list?dateFrom=$dateFrom&dateTo=$dateTo"

  "getSubmissionListUrl" - {

    "must build the submission list URL" in {
      appConfig.getSubmissionListUrl(pstr, dateFrom, dateTo) mustBe baseSubmissionListUrl
    }

    "must append ihtPaymentReference when only ihtPaymentReference is provided" in {
      appConfig.getSubmissionListUrl(pstr, dateFrom, dateTo, Some("paymentRef"), None, None) mustBe
        s"$baseSubmissionListUrl&ihtPaymentReference=paymentRef"
    }

    "must append ihtReference when only ihtReference is provided" in {
      appConfig.getSubmissionListUrl(pstr, dateFrom, dateTo, None, Some("ihtRef"), None) mustBe
        s"$baseSubmissionListUrl&ihtReference=ihtRef"
    }

    "must append nino when only nino is provided" in {
      appConfig.getSubmissionListUrl(pstr, dateFrom, dateTo, None, None, Some("nino")) mustBe
        s"$baseSubmissionListUrl&nino=nino"
    }

    "must not append any filter when no optional parameters are provided" in {
      appConfig.getSubmissionListUrl(pstr, dateFrom, dateTo, None, None, None) mustBe baseSubmissionListUrl
    }
  }

  "getReportUrl" - {

    "must build the report URL" in {
      appConfig.getReportUrl(pstr, "paymentRef", "1") mustBe
        s"$host/inheritance-tax-on-pensions/ihtp/?pstr=$pstr&ihtPaymentReference=paymentRef&versionNumber=1"
    }
  }

  "getReportByFbNumberUrl" - {

    "must build the report by fbNumber URL" in {
      appConfig.getReportByFbNumberUrl(pstr, "fb123") mustBe
        s"$host/inheritance-tax-on-pensions/ihtp/?pstr=$pstr&fbNumber=fb123"
    }
  }
}
