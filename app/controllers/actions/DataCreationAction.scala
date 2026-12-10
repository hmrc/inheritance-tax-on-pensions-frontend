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

package controllers.actions

import play.api.mvc.{ActionRefiner, Result}
import models.UserAnswers
import models.requests.{DataRequest, OptionalDataRequest}

import scala.concurrent.{ExecutionContext, Future}

import javax.inject.Inject

class DataCreationActionImpl @Inject() (implicit val executionContext: ExecutionContext)
    extends DataCreationAction {

  override protected def refine[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] =
    request.userAnswers match {
      case Some(userAnswers) =>
        Future.successful(Right(DataRequest(request.request, userAnswers)))
      case None =>
        val srn = request.request.srn.value
        val uuid =
          request.getQueryString("uuid").orElse(request.session.get("uuid")).getOrElse("")
        val cacheKey = s"$srn-$uuid"
        Future.successful(Right(DataRequest(request.request, UserAnswers(cacheKey, srn, uuid))))
    }
}

trait DataCreationAction extends ActionRefiner[OptionalDataRequest, DataRequest]
