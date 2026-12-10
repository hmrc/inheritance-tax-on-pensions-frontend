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

import play.api.test.FakeRequest
import play.api.mvc.{AnyContentAsEmpty, Result}
import base.SpecBase
import models.UserAnswers
import models.requests.{AllowedAccessRequest, DataRequest, OptionalDataRequest}
import org.scalatestplus.mockito.MockitoSugar

import scala.concurrent.Future

class DataCreationActionSpec extends SpecBase with MockitoSugar {

  class Harness extends DataCreationActionImpl {
    def callRefine[A](request: OptionalDataRequest[A]): Future[Either[Result, DataRequest[A]]] =
      refine(request)
  }

  val action = new Harness()

  "Data Creation Action" - {

    "when user answers are present in the request" - {

      val userAnswers = UserAnswers("id", srn.toString, testUuid)
      val allowedRequest: AllowedAccessRequest[AnyContentAsEmpty.type] =
        allowedAccessRequestGen(FakeRequest().withSession("uuid" -> testUuid)).sample.value
      val request: OptionalDataRequest[AnyContentAsEmpty.type] =
        OptionalDataRequest(allowedRequest, Some(userAnswers))

      "must pass the existing user answers through" in {
        val result = action.callRefine(request).futureValue

        result.toOption.value.userAnswers mustBe userAnswers
      }
    }

    "when user answers are absent from the request" - {

      "must create new user answers using the uuid in session" in {
        val allowedRequest: AllowedAccessRequest[AnyContentAsEmpty.type] =
          allowedAccessRequestGen(FakeRequest().withSession("uuid" -> testUuid)).sample.value
        val request: OptionalDataRequest[AnyContentAsEmpty.type] =
          OptionalDataRequest(allowedRequest, None)

        val result = action.callRefine(request).futureValue

        val created = result.toOption.value.userAnswers
        created.id mustBe s"${allowedRequest.srn.value}-$testUuid"
        created.srn mustBe allowedRequest.srn.value
        created.uuid mustBe testUuid
      }

      "must create new user answers with an empty uuid when none is available" in {
        val allowedRequest: AllowedAccessRequest[AnyContentAsEmpty.type] =
          allowedAccessRequestGen(FakeRequest()).sample.value
        val request: OptionalDataRequest[AnyContentAsEmpty.type] =
          OptionalDataRequest(allowedRequest, None)

        val result = action.callRefine(request).futureValue

        val created = result.toOption.value.userAnswers
        created.id mustBe s"${allowedRequest.srn.value}-"
        created.srn mustBe allowedRequest.srn.value
        created.uuid mustBe ""
      }
    }
  }
}
