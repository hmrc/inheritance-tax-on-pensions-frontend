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

package base

import play.api.test.FakeRequest
import services.LockService
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.apache.pekko.stream.Materializer
import play.api.inject.bind
import generators.Generators
import controllers.actions.{FakeAllowAccessActionProvider, FakeAllowAccessActionWithSessionCacheProvider, _}
import org.apache.pekko.actor.ActorSystem
import models.{MinimalDetails, SchemeDetails, UserAnswers}
import play.api.i18n.{Messages, MessagesApi}
import org.scalatestplus.mockito.MockitoSugar
import org.mockito.ArgumentMatchers.any
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.Helpers.running
import org.scalatest.freespec.AnyFreeSpec
import org.mockito.Mockito.when
import org.scalatest._
import play.api.Application

import scala.reflect.ClassTag
import scala.concurrent.{ExecutionContext, Future}

import java.net.URLEncoder

trait SpecBase
    extends AnyFreeSpec
    with Matchers
    with TryValues
    with OptionValues
    with ScalaFutures
    with MockitoSugar
    with BeforeAndAfterEach
    with BeforeAndAfterAll
    with Generators
    with IntegrationPatience
    with TestValues {

  implicit val actorSystem: ActorSystem = ActorSystem("unit-tests")
  implicit val mat: Materializer = Materializer.createMaterializer(actorSystem)

  def emptyUserAnswers: UserAnswers = UserAnswers(userAnswersId, srnGen.sample.value.toString, testUuid)

  def messages(app: Application): Messages = app.injector.instanceOf[MessagesApi].preferred(FakeRequest())

  protected def applicationBuilder(
    userAnswers: Option[UserAnswers] = None,
    isPsa: Boolean = true,
    schemeDetails: SchemeDetails = defaultSchemeDetails,
    minimalDetails: MinimalDetails = defaultMinimalDetails,
    usesSession: Boolean = false,
    lockService: LockService = stubbedLockService
  ): GuiceApplicationBuilder = {
    val identifierActionBind = if (isPsa) {
      bind[IdentifierAction].to[FakePsaIdentifierAction]
    } else {
      bind[IdentifierAction].to[FakePspIdentifierAction]
    }

    val allowAccessBind = if (usesSession) {
      bind[AllowAccessActionWithSessionCacheProvider].toInstance(
        new FakeAllowAccessActionWithSessionCacheProvider(schemeDetails, minimalDetails)
      )
    } else {
      bind[AllowAccessActionProvider].toInstance(new FakeAllowAccessActionProvider(schemeDetails, minimalDetails))
    }

    new GuiceApplicationBuilder()
      .overrides(
        bind[DataRequiredAction].to[DataRequiredActionImpl],
        identifierActionBind,
        bind[DataRetrievalAction].toInstance(new FakeDataRetrievalAction(userAnswers)),
        bind[PaidDataRetrievalAction].toInstance(new FakePaidDataRetrievalAction(userAnswers)),
        bind[DataCreationAction].toInstance(new FakeDataCreationAction(userAnswers)),
        bind[LockService].toInstance(lockService),
        allowAccessBind
      )
      .configure(
        "auditing.enabled" -> false,
        "metric.enabled" -> false
      )
  }

  protected def stubbedLockService: LockService = {
    val service = mock[LockService]
    when(service.takeLock(any(), any())).thenReturn(Future.successful(true))
    when(service.acquireOrRenew(any(), any())).thenReturn(Future.successful(true))
    when(service.renewLock(any(), any())).thenReturn(Future.successful(true))
    when(service.isLocked(any(), any())).thenReturn(Future.successful(false))
    when(service.releaseLock(any(), any())).thenReturn(Future.successful(()))
    service
  }

  protected def injected[A: ClassTag](implicit app: Application): A = app.injector.instanceOf[A]

  def runningApplication(block: Application => Unit): Unit =
    running(_ => applicationBuilder())(block)

  def urlEncode(input: String): String = URLEncoder.encode(input, "utf-8")

  implicit val ec: ExecutionContext = scala.concurrent.ExecutionContext.Implicits.global

}
