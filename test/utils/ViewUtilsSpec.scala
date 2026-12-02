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

package utils

import forms.mappings.Mappings
import base.SpecBase
import views.ViewUtils
import play.api.data.Form
import play.api.i18n.Messages
import viewmodels.SubmissionListPagination

class ViewUtilsSpec extends SpecBase with Mappings {
  val validTestForm: Form[String] =
    Form(
      "value" -> text()
    )

  val validErrorForm: Form[String] =
    Form(
      "value" -> text()
    ).bind(Map("value" -> ""))

  private val app = applicationBuilder().build()
  implicit val messages: Messages = messages(app)

  ".title" - {

    "valid form must not start with space" in {
      val result = ViewUtils.title(validTestForm, "testTitle", None)(using messages)
      (result must not).startWith(" testTitle")
    }
    "form with error should be prefixed and space delimited" in {
      val result = ViewUtils.title(validErrorForm, "testTitle", None)(using messages)
      result mustEqual "Error: testTitle - Report Inheritance Tax on a pension - GOV.UK"
    }
  }

  ".paginatedTitle" - {

    "must append the page postfix when there is more than one page" in {
      ViewUtils
        .paginatedTitle(SubmissionListPagination(2, 15, 40), validTestForm, "testTitle", None)(using messages) mustEqual
        "testTitle (page 2 of 3) - Report Inheritance Tax on a pension - GOV.UK"
    }

    "must not append a postfix on the first page of multiple pages" in {
      ViewUtils
        .paginatedTitle(SubmissionListPagination(1, 15, 40), validTestForm, "testTitle", None)(using messages) mustEqual
        "testTitle - Report Inheritance Tax on a pension - GOV.UK"
    }

    "must not append a postfix for a single page" in {
      ViewUtils
        .paginatedTitle(SubmissionListPagination(1, 15, 15), validTestForm, "testTitle", None)(using messages) mustEqual
        "testTitle - Report Inheritance Tax on a pension - GOV.UK"
    }

    "must keep the error prefix" in {
      ViewUtils
        .paginatedTitle(SubmissionListPagination(2, 15, 40), validErrorForm, "testTitle", None)(using
          messages
        ) mustEqual
        "Error: testTitle (page 2 of 3) - Report Inheritance Tax on a pension - GOV.UK"
    }
  }
}
