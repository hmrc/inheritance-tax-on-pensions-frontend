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

package controllers.actions

import services.{LockService, UserAnswersService}
import play.api.mvc.ActionTransformer
import play.api.Logging
import play.api.http.Status.NOT_FOUND
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import models.requests.{AllowedAccessRequest, OptionalDataRequest}

import scala.concurrent.{ExecutionContext, Future}

import javax.inject.Inject

class DataRetrievalActionImpl @Inject() (
  val userAnswersService: UserAnswersService,
  lockService: LockService
)(implicit val executionContext: ExecutionContext)
    extends DataRetrievalAction
    with Logging {

  override protected def transform[A](request: AllowedAccessRequest[A]): Future[OptionalDataRequest[A]] = {

    val headerCarrier: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)

    val uuid = request.getQueryString("uuid").orElse(request.session.get("uuid")).getOrElse("")

    val srn = request.srn.value
    val cacheKey = s"$srn-$uuid"

    if (uuid.nonEmpty) {
      lockService.renewLock(cacheKey, request.getUserId).failed.foreach(_ => ())
    }

    userAnswersService
      .fetch(cacheKey)(using headerCarrier, request)
      .map {
        case Right(ua) if ((ua.data \ "ihtPaid").as[Boolean]) =>
          logger.info("[DataRetrievalActionImpl][transform] - Paid user answers found")
          OptionalDataRequest(request, None)
        case Right(ua) if !(ua.data \ "ihtPaid").as[Boolean] => OptionalDataRequest(request, Some(ua))
        case Left(ex) if ex.statusCode == NOT_FOUND =>
          logger.info("[DataRetrievalActionImpl][transform] - No user answers found")
          OptionalDataRequest(request, None)
        case Left(ex) =>
          logger.warn("[DataRetrievalActionImpl][transform] - Data retrieval failed with upstream error response: ", ex)
          OptionalDataRequest(request, None)
      }
  }
}

trait DataRetrievalAction extends ActionTransformer[AllowedAccessRequest, OptionalDataRequest]
