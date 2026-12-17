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

import play.api.mvc.Result
import models.SchemeId.Srn
import play.api.Logging
import models.UserAnswers
import models.requests.AllowedAccessRequest
import play.api.i18n.I18nSupport
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController

import java.time.LocalDate
import java.time.format.DateTimeFormatter

abstract class IhtpBaseController extends FrontendBaseController with I18nSupport with Logging {

  def logAndJourneyRecovery(logMessage: String): Result = {
    logger.warn(logMessage)
    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
  }

  def logAndDuplicateSubmissionError(srn: Srn, logMessage: String): Result = {
    logger.warn(logMessage)
    Redirect(controllers.routes.DuplicateSubmissionErrorController.onPageLoad(srn))
  }

  def calculateDueDateDefaultToNow(date: Option[LocalDate]): String =
    date.getOrElse(LocalDate.now).plusDays(35).format(DateTimeFormatter.ofPattern("d MMM yyyy"))

  def calculateNeedToPay(userAnswers: UserAnswers): String =
    "1,000.000.000.21" // TODO calculate from totals after IHTP-665

  def loggedInUserNameOrBlank(implicit request: AllowedAccessRequest[?]): String =
    request.minimalDetails.individualDetails match {
      case Some(individual) => individual.fullName
      case None =>
        request.minimalDetails.organisationName match {
          case Some(orgName) => orgName
          case None => ""
        }
    }
}
