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

import services.{LockService, ReportRetrievalService, SubmissionListService}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import config.Constants
import controllers.actions.{AllowAccessActionProvider, IdentifierAction}
import uk.gov.hmrc.http.HeaderCarrier
import models.requests.AllowedAccessRequest
import views.html.ReportViewVersionView
import models.SchemeId.Srn

import scala.concurrent.{ExecutionContext, Future}

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class ReportViewVersionController @Inject() (
  val controllerComponents: MessagesControllerComponents,
  identify: IdentifierAction,
  allowAccess: AllowAccessActionProvider,
  reportRetrievalService: ReportRetrievalService,
  lockService: LockService,
  submissionListService: SubmissionListService,
  view: ReportViewVersionView
)(implicit ec: ExecutionContext)
    extends IhtpBaseController {

  def onPageLoad(srn: Srn, ihtPaymentReference: String): Action[AnyContent] =
    identify.andThen(allowAccess(srn)).async { implicit request =>
      buildVersionList(srn, ihtPaymentReference)
    }

  def onChange(srn: Srn, ihtPaymentReference: String, ihtVersion: String): Action[AnyContent] =
    identify.andThen(allowAccess(srn)).async { implicit request =>
      reportRetrievalService
        .getReport(ihtPaymentReference, ihtVersion)
        .flatMap {
          case Right(response) =>
            val uuid = response.header("uuid").get
            lockService.acquireOrRenew(s"${srn.value}-$uuid", request.getUserId).map {
              case true =>
                val updatedSession = if (request.session.get("uuid").contains(uuid)) {
                  request.session
                } else {
                  request.session + ("uuid" -> uuid)
                }
                Redirect(controllers.routes.CheckYourAnswersController.onPageLoad(srn))
                  .withSession(updatedSession)
                  .removingFromSession(Constants.SUBMITTED_PAGE_SESSION_VARIABLES*)
              case false =>
                Redirect(controllers.routes.LockedController.onPageLoad())
                  .removingFromSession(Constants.SUBMITTED_PAGE_SESSION_VARIABLES*)
            }
          case Left(_) =>
            Future.successful(Redirect(routes.JourneyRecoveryController.onPageLoad()))
        }
    }

  def onViewPaid(srn: Srn, fbNumber: String): Action[AnyContent] =
    identify.andThen(allowAccess(srn)).async { implicit request =>
      reportRetrievalService
        .getReportByFbNumber(fbNumber)
        .map {
          case Right(response) =>
            response.header("uuid") match {
              case Some(uuid) =>
                Redirect(routes.ViewPaidSubmissionReportController.onPageLoad(srn))
                  .withSession(request.session + ("uuid" -> uuid))
              case None => Redirect(routes.JourneyRecoveryController.onPageLoad())
            }
          case Left(_) => Redirect(routes.JourneyRecoveryController.onPageLoad())
        }
    }

  private def buildVersionList(srn: Srn, ihtPaymentReference: String)
  (implicit
    request: AllowedAccessRequest[?],
    hc: HeaderCarrier
  ) =
    submissionListService
      .getSubmissionList(
        dateFrom = LocalDate.now().minusMonths(2).format(DateTimeFormatter.ISO_LOCAL_DATE),
        dateTo = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
        searchFieldValue = Some(ihtPaymentReference)
      )(using hc, request)
      .map {
        case Right(response) =>
          Ok(
            view(
              srn,
              request.schemeDetails.schemeName,
              response.ihtNoticeOverviewResponse.ihtNoticeDetails,
              true
            )
          )
        case Left(_) => Redirect(routes.JourneyRecoveryController.onPageLoad())
      }
}
