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

package models

import base.SpecBase
import play.api.libs.json.{JsError, JsSuccess, Json}

import java.time.{Instant, LocalDate}

class IhtpOverviewResponseSpec extends SpecBase {

  private val validNino: String = ninoGen.sample.value
  private val submissionDate = Instant.parse("2026-04-10T16:12:49Z")
  private val testDateNoticeReceived = LocalDate.of(2026, 2, 2)
  private val testPaymentDueDate = testDateNoticeReceived.plusDays(35)

  private val report = IhtpOverviewReport(
    uuid = None,
    fbNumber = Some(testFormBundleNumber),
    submissionDate = Some(submissionDate),
    dateNoticeReceived = Some(testDateNoticeReceived),
    paymentDueDate = Some(testPaymentDueDate),
    ihtVersion = "001",
    inheritanceTaxReference = inheritanceTaxReference,
    ihtPaymentReference = Some(paymentReference),
    firstForename = Some("Firstname"),
    surname = Some("Surname"),
    nino = Some(validNino),
    ihtStatus = "Submitted",
    allocatedDate = None
  )

  private val ihtNoticeOverviewResponse = IhtpOverviewSuccess(
    ihtNoticeDetails = Seq(report)
  )

  private val response = IhtpOverviewResponse(ihtNoticeOverviewResponse)

  "IhtpOverviewResponse" - {

    "must successfully read from json" in {
      val json = Json.obj(
        "ihtNoticeOverviewResponse" -> Json.obj(
          "ihtNoticeDetails" -> Json.arr(
            Json.obj(
              "fbNumber" -> testFormBundleNumber,
              "submissionDate" -> "2026-04-10T16:12:49Z",
              "dateNoticeReceived" -> "2026-02-02",
              "paymentDueDate" -> "2026-03-09",
              "ihtVersion" -> "001",
              "inheritanceTaxReference" -> inheritanceTaxReference,
              "ihtPaymentReference" -> paymentReference,
              "firstForename" -> "Firstname",
              "surname" -> "Surname",
              "nino" -> validNino,
              "ihtStatus" -> "Submitted"
            )
          )
        )
      )

      json.validate[IhtpOverviewResponse] mustBe JsSuccess(response)
    }

    "must successfully write to json" in {
      val json = Json.toJson(response)

      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "fbNumber").as[String] mustBe testFormBundleNumber
      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "submissionDate")
        .as[String] mustBe "2026-04-10T16:12:49Z"
      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "dateNoticeReceived")
        .as[String] mustBe "2026-02-02"
      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "paymentDueDate").as[String] mustBe "2026-03-09"
      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "ihtVersion").as[String] mustBe "001"
      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "inheritanceTaxReference")
        .as[String] mustBe inheritanceTaxReference
      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "ihtPaymentReference")
        .as[String] mustBe paymentReference
      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "firstForename").as[String] mustBe "Firstname"
      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "surname").as[String] mustBe "Surname"
      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "nino").as[String] mustBe validNino
      (json \ "ihtNoticeOverviewResponse" \ "ihtNoticeDetails" \ 0 \ "ihtStatus").as[String] mustBe "Submitted"
    }

    "must fail to read when success is missing" in {
      Json.obj().validate[IhtpOverviewResponse] mustBe a[JsError]
    }

    "must expose its case class values" in {
      response.ihtNoticeOverviewResponse mustBe ihtNoticeOverviewResponse
      response.copy(ihtNoticeOverviewResponse = ihtNoticeOverviewResponse) mustBe response
      response.productElement(0) mustBe ihtNoticeOverviewResponse
      response.productArity mustBe 1
      response.productPrefix mustBe "IhtpOverviewResponse"
      response.toString must include("IhtpOverviewResponse")
    }
  }

  "IhtpOverviewSuccess" - {

    "must successfully read from json" in {
      val json = Json.obj(
        "ihtNoticeDetails" -> Json.arr(Json.toJson(report))
      )

      json.validate[IhtpOverviewSuccess] mustBe JsSuccess(ihtNoticeOverviewResponse)
    }

    "must successfully write to json" in {
      val json = Json.toJson(ihtNoticeOverviewResponse)

      (json \ "ihtNoticeDetails").as[Seq[IhtpOverviewReport]] mustBe Seq(report)
    }

    "must read and write an empty overview list" in {
      val success = IhtpOverviewSuccess(Seq.empty)
      val json = Json.toJson(success)

      json.validate[IhtpOverviewSuccess] mustBe JsSuccess(success)
      (json \ "ihtNoticeDetails").as[Seq[IhtpOverviewReport]] mustBe Seq.empty
    }

    "must fail to read when required fields are missing" in {
      Json.obj().validate[IhtpOverviewSuccess] mustBe a[JsError]
    }

    "must expose its case class values" in {
      ihtNoticeOverviewResponse.ihtNoticeDetails mustBe Seq(report)
      ihtNoticeOverviewResponse.copy(ihtNoticeDetails = Seq(report)) mustBe ihtNoticeOverviewResponse
      ihtNoticeOverviewResponse.productElement(0) mustBe Seq(report)
      ihtNoticeOverviewResponse.productArity mustBe 1
      ihtNoticeOverviewResponse.productPrefix mustBe "IhtpOverviewSuccess"
      ihtNoticeOverviewResponse.toString must include("IhtpOverviewSuccess")
    }
  }

  "IhtpOverviewReport" - {

    "must successfully read from json" in {
      val json = Json.obj(
        "fbNumber" -> testFormBundleNumber,
        "submissionDate" -> "2026-04-10T16:12:49Z",
        "dateNoticeReceived" -> "2026-02-02",
        "paymentDueDate" -> "2026-03-09",
        "ihtVersion" -> "001",
        "inheritanceTaxReference" -> inheritanceTaxReference,
        "ihtPaymentReference" -> paymentReference,
        "firstForename" -> "Firstname",
        "surname" -> "Surname",
        "nino" -> validNino,
        "ihtStatus" -> "Submitted"
      )

      json.validate[IhtpOverviewReport] mustBe JsSuccess(report)
    }

    "must successfully write to json" in {
      val json = Json.toJson(report)

      json.validate[IhtpOverviewReport] mustBe JsSuccess(report)
    }

    "must handle missing optional fields when reading from json" in {
      val json = Json.obj(
        "ihtVersion" -> "000",
        "inheritanceTaxReference" -> secondInheritanceTaxReference,
        "ihtStatus" -> "In progress"
      )

      json.validate[IhtpOverviewReport] mustBe JsSuccess(
        IhtpOverviewReport(
          uuid = None,
          fbNumber = None,
          submissionDate = None,
          dateNoticeReceived = None,
          paymentDueDate = None,
          ihtVersion = "000",
          inheritanceTaxReference = secondInheritanceTaxReference,
          ihtPaymentReference = None,
          firstForename = None,
          surname = None,
          nino = None,
          ihtStatus = "In progress",
          allocatedDate = None
        )
      )
    }

    "must write optional fields as null when they are not present" in {
      val report = this.report.copy(
        ihtPaymentReference = None,
        nino = None,
        allocatedDate = None
      )

      val json = Json.toJson(report)

      (json \ "paymentReference").asOpt[String] mustBe None
      (json \ "title").asOpt[String] mustBe None
      (json \ "secondForename").asOpt[String] mustBe None
      (json \ "nino").asOpt[String] mustBe None
      (json \ "allocatedDate").asOpt[String] mustBe None
    }

    "must fail to read when required fields are missing" in {
      Json
        .obj(
          "submissionDate" -> "2026-04-10T16:12:49Z",
          "paymentDueDate" -> "2026-02-02",
          "inheritanceTaxReference" -> inheritanceTaxReference,
          "firstForename" -> "Firstname",
          "surname" -> "Surname",
          "ihtStatus" -> "Submitted"
        )
        .validate[IhtpOverviewReport] mustBe a[JsError]
    }

    "must fail to read when date fields have the wrong type" in {
      Json
        .obj(
          "fbNumber" -> testFormBundleNumber,
          "submissionDate" -> "not-a-date",
          "dateNoticeReceived" -> "not-a-date",
          "paymentDueDate" -> "not-a-date",
          "ihtVersion" -> "001",
          "inheritanceTaxReference" -> inheritanceTaxReference,
          "firstForename" -> "Firstname",
          "surname" -> "Surname",
          "ihtStatus" -> "Submitted"
        )
        .validate[IhtpOverviewReport] mustBe a[JsError]
    }

    "must expose all case class values" in {
      report.fbNumber mustBe Some(testFormBundleNumber)
      report.submissionDate mustBe Some(submissionDate)
      report.dateNoticeReceived mustBe Some(testDateNoticeReceived)
      report.paymentDueDate mustBe Some(testPaymentDueDate)
      report.ihtVersion mustBe "001"
      report.inheritanceTaxReference mustBe inheritanceTaxReference
      report.ihtPaymentReference mustBe Some(paymentReference)
      report.firstForename mustBe Some("Firstname")
      report.surname mustBe Some("Surname")
      report.nino mustBe Some(validNino)
      report.ihtStatus mustBe "Submitted"
      report.allocatedDate mustBe None
      report.copy(
        fbNumber = report.fbNumber,
        submissionDate = report.submissionDate,
        paymentDueDate = report.paymentDueDate,
        ihtVersion = report.ihtVersion,
        inheritanceTaxReference = report.inheritanceTaxReference,
        ihtPaymentReference = report.ihtPaymentReference,
        firstForename = report.firstForename,
        surname = report.surname,
        nino = report.nino,
        ihtStatus = report.ihtStatus,
        allocatedDate = report.allocatedDate
      ) mustBe report
      report.productArity mustBe 13
      report.productPrefix mustBe "IhtpOverviewReport"
      (report.productIterator.toSeq must contain).allOf(
        Some(testFormBundleNumber),
        "001",
        Some("Firstname"),
        Some("Surname")
      )
      report.toString must include("IhtpOverviewReport")
    }

    "must format deceasedName" in {
      report.deceasedName mustBe "Firstname Surname"
    }
  }
}
