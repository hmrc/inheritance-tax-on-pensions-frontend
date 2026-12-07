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

package controllers

import play.api.test.FakeRequest
import services.{LockService, SubmissionListService}
import connectors.InheritanceTaxOnPensionsConnector
import play.api.inject.bind
import views.html.SubmissionListView
import base.SpecBase
import models._
import viewmodels.SubmissionListPagination
import org.mockito.ArgumentMatchers.{any, eq => eqTo}
import play.api.test.Helpers._
import org.mockito.Mockito.{never, verify, when}
import forms.SearchFormProvider
import uk.gov.hmrc.http.{HttpResponse, UpstreamErrorResponse}

import scala.concurrent.Future

import java.time.{Instant, LocalDate}

class SubmissionListControllerSpec extends SpecBase {
  lazy val onPageLoadUrl: String = routes.SubmissionListController.onPageLoad(srn).url
  lazy val onAmendUrl: String = routes.SubmissionListController.onAmend(srn, testUuid).url
  lazy val onChangeUrl: String = routes.SubmissionListController.onChange(srn, "ihtPaymentReference", "ihtVersion").url
  lazy val onSubmitSearch: String = routes.SubmissionListController.onSubmitSearch(srn).url

  private val testDateNoticeReceived = LocalDate.of(2026, 2, 2)
  private val testPaymentDueDate = testDateNoticeReceived.plusDays(35)

  private val overviewReport = IhtpOverviewReport(
    uuid = None,
    fbNumber = Some(testFormBundleNumber),
    submissionDate = Some(Instant.parse("2026-04-10T16:12:49Z")),
    dateNoticeReceived = Some(testDateNoticeReceived),
    paymentDueDate = Some(testPaymentDueDate),
    ihtVersion = "001",
    inheritanceTaxReference = inheritanceTaxReference,
    ihtPaymentReference = Some(paymentReference),
    firstForename = Some("Firstname"),
    surname = Some("Surname"),
    nino = None,
    ihtStatus = "Submitted",
    allocatedDate = None
  )

  private val overviewResponse =
    IhtpOverviewResponse(IhtpOverviewSuccess(Seq(overviewReport)))

  private val firstPagePagination = SubmissionListPagination(currentPage = 1, pageSize = 15, totalReports = 1)
  private val psaSchemeDashboardUrl =
    s"http://localhost:8204/manage-pension-schemes/pension-scheme-summary/${srn.value}"
  private val pspSchemeDashboardUrl =
    s"http://localhost:8204/manage-pension-schemes/${srn.value}/dashboard/pension-scheme-details"

  private val formProvider = new SearchFormProvider()
  private val form = formProvider()

  "onPageLoad" - {

    Seq(false, true).foreach { onlyPaid =>
      s"must exclude paid reports and link to the paid list (onlyPaid=$onlyPaid)" in {
        val service = mock[SubmissionListService]
        val paid = overviewReport.copy(ihtStatus = "Allocated", firstForename = Some("PaidPerson"))
        val reports = if (onlyPaid) Seq(paid) else Seq(paid, overviewReport)
        when(service.getSubmissionList(any(), any(), any())(using any(), any()))
          .thenReturn(Future.successful(Right(IhtpOverviewResponse(IhtpOverviewSuccess(reports)))))
        val application = applicationBuilder(userAnswers = None)
          .overrides(bind[SubmissionListService].toInstance(service))
          .build()
        running(application) {
          val result = route(application, FakeRequest(GET, onPageLoadUrl)).value
          status(result) mustBe OK
          val document = org.jsoup.Jsoup.parse(contentAsString(result))
          document.select("#value").size() mustBe 1
          document.select("fieldset button").text() mustBe "Search"
          document.select("#value").first().closest("form") must not be null
          (document.select("tbody").text() must not).include("PaidPerson")
          document.select("tbody tr").size() mustBe (if (onlyPaid) 0 else 1)
          document.select("#view-reconciled-reports").attr("href") mustBe routes.PaidReportsController
            .onPageLoad(srn)
            .url
          if (onlyPaid) {
            document.select("h2").eachText() must contain("Active reports")
            document.text() must include("This scheme does not currently have any active reports.")
            document.select("table.govuk-table").size() mustBe 0
          }
        }
      }
    }

    "must return OK and the correct view for a GET" in {
      val mockSubmissionListService = mock[SubmissionListService]
      when(mockSubmissionListService.getSubmissionList(any(), any(), any())(using any(), any()))
        .thenReturn(Future.successful(Right(overviewResponse)))

      val application = applicationBuilder(userAnswers = None)
        .overrides(bind[SubmissionListService].toInstance(mockSubmissionListService))
        .build()

      running(application) {
        val request = FakeRequest(GET, onPageLoadUrl)

        val result = route(application, request).value

        val view = application.injector.instanceOf[SubmissionListView]

        status(result) mustEqual OK

        val document = org.jsoup.Jsoup.parse(contentAsString(result))
        val paymentLink = document.select("a[id^=payment-reference-]")

        paymentLink.size() mustBe 1
        paymentLink.text() must include(paymentReference)
        paymentLink.attr("href") mustBe routes.ConfirmationController
          .onViewSubmitted(srn, testFormBundleNumber, paymentReference, "001")
          .url

        contentAsString(result) mustEqual view(
          form,
          srn,
          schemeName,
          Seq(overviewReport),
          firstPagePagination,
          psaSchemeDashboardUrl
        )(using
          request,
          messages(application)
        ).toString
      }
    }

    "must not display a payment reference link for an in-progress report" in {
      val service = mock[SubmissionListService]

      val report = overviewReport.copy(
        uuid = Some(testUuid),
        ihtStatus = "In progress"
      )

      when(service.getSubmissionList(any(), any(), any())(using any(), any()))
        .thenReturn(Future.successful(Right(IhtpOverviewResponse(IhtpOverviewSuccess(Seq(report))))))

      val application = applicationBuilder(userAnswers = None)
        .overrides(bind[SubmissionListService].toInstance(service))
        .build()

      running(application) {
        val result = route(application, FakeRequest(GET, onPageLoadUrl)).value

        status(result) mustEqual OK

        val document = org.jsoup.Jsoup.parse(contentAsString(result))

        document.select("tbody tr").size() mustBe 1
        document.select("a[id^=payment-reference-]").size() mustBe 0
        document.select("tbody").text() must include("Available after submission")
      }
    }

    "must return OK when accessed as PSP" in {
      val mockSubmissionListService = mock[SubmissionListService]
      when(mockSubmissionListService.getSubmissionList(any(), any(), any())(using any(), any()))
        .thenReturn(Future.successful(Right(overviewResponse)))

      val application = applicationBuilder(userAnswers = None, isPsa = false)
        .overrides(bind[SubmissionListService].toInstance(mockSubmissionListService))
        .build()

      running(application) {
        val request = FakeRequest(GET, onPageLoadUrl)

        val result = route(application, request).value

        val view = application.injector.instanceOf[SubmissionListView]

        status(result) mustEqual OK

        contentAsString(result) mustEqual view(
          form,
          srn,
          schemeName,
          Seq(overviewReport),
          firstPagePagination,
          pspSchemeDashboardUrl
        )(using
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to journey recovery when the submission list cannot be retrieved" in {
      val mockSubmissionListService = mock[SubmissionListService]
      when(mockSubmissionListService.getSubmissionList(any(), any(), any())(using any(), any()))
        .thenReturn(Future.successful(Left(UpstreamErrorResponse("failed", INTERNAL_SERVER_ERROR))))

      val application = applicationBuilder(userAnswers = None)
        .overrides(bind[SubmissionListService].toInstance(mockSubmissionListService))
        .build()

      running(application) {
        val request = FakeRequest(GET, onPageLoadUrl)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must return OK with no reports when no submission list records are returned" in {
      val mockSubmissionListService = mock[SubmissionListService]
      when(mockSubmissionListService.getSubmissionList(any(), any(), any())(using any(), any()))
        .thenReturn(Future.successful(Right(IhtpOverviewResponse(IhtpOverviewSuccess(Seq.empty)))))

      val application = applicationBuilder(userAnswers = None)
        .overrides(bind[SubmissionListService].toInstance(mockSubmissionListService))
        .build()

      running(application) {
        val request = FakeRequest(GET, onPageLoadUrl)

        val result = route(application, request).value

        val view = application.injector.instanceOf[SubmissionListView]

        status(result) mustEqual OK

        val document = org.jsoup.Jsoup.parse(contentAsString(result))
        document.select("h2").eachText() must contain("Active reports")
        document.text() must include("This scheme does not currently have any active reports.")
        document.select("table.govuk-table").size() mustBe 0

        contentAsString(result) mustEqual view(
          form,
          srn,
          schemeName,
          Seq.empty,
          SubmissionListPagination(currentPage = 1, pageSize = 15, totalReports = 0),
          psaSchemeDashboardUrl
        )(using
          request,
          messages(application)
        ).toString
      }
    }

    "must paginate reports and return the requested page" in {
      val mockSubmissionListService = mock[SubmissionListService]
      val reports = (1 to 16).map { index =>
        overviewReport.copy(
          fbNumber = Some(f"1190000043$index%02d"),
          firstForename = Some(if (index % 2 == 0) "Firstnametwo" else "Firstname"),
          ihtPaymentReference = Some(f"PR$index%09d")
        )
      }
      when(mockSubmissionListService.getSubmissionList(any(), any(), any())(using any(), any()))
        .thenReturn(
          Future.successful(Right(IhtpOverviewResponse(IhtpOverviewSuccess(reports))))
        )

      val application = applicationBuilder(userAnswers = None)
        .overrides(bind[SubmissionListService].toInstance(mockSubmissionListService))
        .build()

      running(application) {
        val request = FakeRequest(GET, s"$onPageLoadUrl?page=2")

        val result = route(application, request).value

        val view = application.injector.instanceOf[SubmissionListView]

        status(result) mustEqual OK

        val document = org.jsoup.Jsoup.parse(contentAsString(result))
        document.title() mustBe "Report Inheritance Tax on a pension (page 2 of 2) - Report Inheritance Tax on a pension - GOV.UK"

        contentAsString(result) mustEqual view(
          form,
          srn,
          schemeName,
          Seq(reports(15)),
          SubmissionListPagination(currentPage = 2, pageSize = 15, totalReports = 16),
          psaSchemeDashboardUrl
        )(using
          request,
          messages(application)
        ).toString
      }
    }

    "must release the lock and remove uuid from session when a uuid is present" in {
      val mockSubmissionListService = mock[SubmissionListService]
      when(mockSubmissionListService.getSubmissionList(any(), any(), any())(using any(), any()))
        .thenReturn(Future.successful(Right(overviewResponse)))
      val mockLockService = mock[LockService]
      when(mockLockService.releaseLock(any(), any())).thenReturn(Future.successful(()))

      val application = applicationBuilder(userAnswers = None, lockService = mockLockService)
        .overrides(bind[SubmissionListService].toInstance(mockSubmissionListService))
        .build()

      running(application) {
        val request = FakeRequest(GET, onPageLoadUrl).withSession("uuid" -> testUuid)

        val result = route(application, request).value

        status(result) mustEqual OK
        verify(mockLockService).releaseLock(eqTo(s"${srn.value}-$testUuid"), eqTo("id"))
        session(result).get("uuid") mustBe None
      }
    }

    "must not release a lock when no uuid is in session" in {
      val mockSubmissionListService = mock[SubmissionListService]
      when(mockSubmissionListService.getSubmissionList(any(), any(), any())(using any(), any()))
        .thenReturn(Future.successful(Right(overviewResponse)))
      val mockLockService = mock[LockService]

      val application = applicationBuilder(userAnswers = None, lockService = mockLockService)
        .overrides(bind[SubmissionListService].toInstance(mockSubmissionListService))
        .build()

      running(application) {
        val request = FakeRequest(GET, onPageLoadUrl)

        val result = route(application, request).value

        status(result) mustEqual OK
        verify(mockLockService, never()).releaseLock(any(), any())
      }
    }
  }

  "onAmend" - {
    "must redirect to the right page" in {
      val mockInheritanceTaxOnPensionsConnector = mock[InheritanceTaxOnPensionsConnector]
      when(mockInheritanceTaxOnPensionsConnector.setUserAnswers(any(), any(), any(), any(), any())(using any()))
        .thenReturn(Future.successful(Right(emptyUserAnswers)))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(
          bind[InheritanceTaxOnPensionsConnector].toInstance(mockInheritanceTaxOnPensionsConnector)
        )
        .build()

      running(application) {
        val postRequest = FakeRequest(GET, onAmendUrl)
          .withFormUrlEncodedBody()

        val result = route(application, postRequest).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.CheckYourAnswersController
          .onPageLoad(srn)
          .url
      }
    }

    "must redirect to locked screen when the lock is held by another user" in {
      val mockLockService = mock[LockService]
      when(mockLockService.acquireOrRenew(any(), any())).thenReturn(Future.successful(false))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers), lockService = mockLockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, onAmendUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.LockedController.onPageLoad().url
      }
    }
  }

  "onChange" - {
    "must redirect to the right page on change" in {
      val mockInheritanceTaxOnPensionsConnector = mock[InheritanceTaxOnPensionsConnector]
      when(
        mockInheritanceTaxOnPensionsConnector.getReport(any(), any(), any(), any(), any(), any(), any())(using any())
      )
        .thenReturn(Future.successful(Right(HttpResponse(OK, headers = Map("uuid" -> Seq(testUuid))))))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(
          bind[InheritanceTaxOnPensionsConnector].toInstance(mockInheritanceTaxOnPensionsConnector)
        )
        .build()

      running(application) {
        val postRequest = FakeRequest(GET, onChangeUrl)
          .withFormUrlEncodedBody()

        val result = route(application, postRequest).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.CheckYourAnswersController
          .onPageLoad(srn)
          .url
      }
    }

    "must redirect to locked screen when the lock is held by another user" in {
      val mockInheritanceTaxOnPensionsConnector = mock[InheritanceTaxOnPensionsConnector]
      when(
        mockInheritanceTaxOnPensionsConnector.getReport(any(), any(), any(), any(), any(), any(), any())(using any())
      )
        .thenReturn(Future.successful(Right(HttpResponse(OK, headers = Map("uuid" -> Seq(testUuid))))))
      val mockLockService = mock[LockService]
      when(mockLockService.acquireOrRenew(any(), any())).thenReturn(Future.successful(false))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers), lockService = mockLockService)
        .overrides(
          bind[InheritanceTaxOnPensionsConnector].toInstance(mockInheritanceTaxOnPensionsConnector)
        )
        .build()

      running(application) {
        val result = route(application, FakeRequest(GET, onChangeUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.LockedController.onPageLoad().url
      }
    }
  }

  "onSubmitSearch" - {
    "must render the page ok" in {
      val service = mock[SubmissionListService]
      val reports = Seq(overviewReport)
      when(service.getSubmissionList(any(), any(), any())(using any(), any()))
        .thenReturn(Future.successful(Right(IhtpOverviewResponse(IhtpOverviewSuccess(reports)))))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(bind[SubmissionListService].toInstance(service))
        .build()

      running(application) {
        val postRequest = FakeRequest(POST, onSubmitSearch)
          .withFormUrlEncodedBody(("value", testNino))

        val result = route(application, postRequest).value

        status(result) mustBe OK
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {
      val service = mock[SubmissionListService]
      val reports = Seq(overviewReport)
      when(service.getSubmissionList(any(), any(), any())(using any(), any()))
        .thenReturn(Future.successful(Right(IhtpOverviewResponse(IhtpOverviewSuccess(reports)))))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(bind[SubmissionListService].toInstance(service))
        .build()

      running(application) {
        val postRequest = FakeRequest(POST, onSubmitSearch)
          .withFormUrlEncodedBody(("value", ""))

        val result = route(application, postRequest).value

        status(result) mustBe BAD_REQUEST
      }
    }
  }
}
