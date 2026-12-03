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

package viewmodels.CheckAnswers

import play.api.test.Helpers.{running, stubMessages}
import pages.{IndividualNamePage, WhoRepresentsEstatePage}
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.HtmlContent
import models._
import play.api.i18n.{Messages, MessagesApi}
import uk.gov.hmrc.govukfrontend.views.Aliases.Text
import base.SpecBase

class PrOrganisationPrNameSummarySpec extends org.scalatest.freespec.AnyFreeSpec with SpecBase {

  "PrOrganisationPrNameSummary" - {
    implicit val messages: Messages = stubMessages()

    "must return None when data is not present" in {

      val result = PrOrganisationPrNameSummary.row(srn, emptyUserAnswers)

      result mustBe None
    }

    "must return a row when data is present" in {

      val userAnswers = emptyUserAnswers
        .set(
          IndividualNamePage(JourneyRole.PrOrganisation),
          IndividualName(
            title = Some("Ms"),
            firstForename = "Firstnametwo",
            secondForename = Some("Middlenametwo"),
            surname = "Surname"
          )
        )
        .success
        .value

      val result = PrOrganisationPrNameSummary.row(srn, userAnswers)

      result mustBe defined
      result.get.key.content mustBe Text(messages("prOrganisationName.checkYourAnswersLabel"))
      result.get.value.content mustBe HtmlContent("Ms Firstnametwo Middlenametwo Surname")
      result.get.actions.get.items.head.href mustBe
        controllers.routes.IndividualNameController.onPageLoad(srn, CheckMode, JourneyRole.PrOrganisation).url
    }

    "must display the correct organisation representative label for PR and PPR" in {

      val application = applicationBuilder().build()

      running(application) {
        val realMessages =
          application.injector.instanceOf[MessagesApi].preferred(Seq.empty)

        Seq(
          RepresentativeType.PR -> "Full name of PR at the organisation",
          RepresentativeType.PPR -> "Full name of PPR at the organisation"
        ).foreach { case (representativeType, expectedLabel) =>
          val userAnswers = emptyUserAnswers
            .set(WhoRepresentsEstatePage, representativeType)
            .success
            .value
            .set(
              IndividualNamePage(JourneyRole.PrOrganisation),
              IndividualName(
                title = Some("Ms"),
                firstForename = "Firstnametwo",
                secondForename = Some("Middlenametwo"),
                surname = "Surname"
              )
            )
            .success
            .value

          val result = PrOrganisationPrNameSummary.row(srn, userAnswers)(using
            realMessages
          )

          result.get.key.content.mustBe(Text(expectedLabel))
        }
      }
    }
  }
}
