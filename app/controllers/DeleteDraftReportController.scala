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

import services.{LockService, UserAnswersService}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import pages.IndividualNamePage
import controllers.actions._
import models.{JourneyRole, UserAnswers}
import play.api.i18n.MessagesApi
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import views.html.DeleteDraftReportView
import models.SchemeId.Srn
import forms.DeleteDraftReportFormProvider
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

import javax.inject.Inject

class DeleteDraftReportController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  allowAccess: AllowAccessActionProvider,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  formProvider: DeleteDraftReportFormProvider,
  val controllerComponents: MessagesControllerComponents,
  userAnswersService: UserAnswersService,
  lockService: LockService,
  view: DeleteDraftReportView
)(implicit ec: ExecutionContext)
    extends IhtpBaseController {

  private val form = formProvider()

  def onPageLoad(srn: Srn): Action[AnyContent] =
    identify.andThen(allowAccess(srn)).andThen(getData).andThen(requireData) { implicit request =>
      deceasedName(request.userAnswers).fold(
        logAndJourneyRecovery("Deceased name is missing, cannot load the delete draft report page")
      ) { name =>
        Ok(view(form, srn, name))
      }
    }

  def onSubmit(srn: Srn): Action[AnyContent] =
    identify
      .andThen(allowAccess(srn))
      .andThen(getData)
      .andThen(requireData)
      .async { implicit request =>
        deceasedName(request.userAnswers).fold(
          Future.successful(
            logAndJourneyRecovery("Deceased name is missing, cannot submit the delete draft report page")
          )
        ) { name =>
          form
            .bindFromRequest()
            .fold(
              formWithErrors => Future.successful(BadRequest(view(formWithErrors, srn, name))),
              deleteReport =>
                if (deleteReport) {
                  implicit val hc: HeaderCarrier =
                    HeaderCarrierConverter.fromRequestAndSession(request, request.session)
                  userAnswersService.delete(request.userAnswers.id)(using hc, request.request).map {
                    case Right(_) =>
                      lockService
                        .releaseLock(s"${srn.value}-${request.userAnswers.uuid}", request.request.getUserId)
                        .failed
                        .foreach(_ => ())
                      Redirect(routes.SubmissionListController.onPageLoad(srn))
                        .removingFromSession("uuid")
                    case Left(_) => logAndJourneyRecovery("unable to delete the draft report")
                  }
                } else {
                  Future.successful(Redirect(routes.CheckYourAnswersController.onPageLoadContinueMode(srn)))
                }
            )
        }
      }

  private def deceasedName(userAnswers: UserAnswers): Option[String] =
    userAnswers.get(IndividualNamePage(JourneyRole.Deceased)).map(_.displayFullNameAndTitle)
}
