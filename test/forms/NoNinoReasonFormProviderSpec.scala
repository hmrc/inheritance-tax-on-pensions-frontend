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

package forms

import forms.mappings.Regex
import forms.behaviours.StringFieldBehaviours
import base.SpecBase
import play.api.data.FormError

class NoNinoReasonFormProviderSpec extends StringFieldBehaviours with Regex with SpecBase {

  val requiredKey = "noNinoReason.error.required"
  val invalidCharactersKey = "noNinoReason.error.invalid"

  val form = new NoNinoReasonFormProvider()()

  ".noNinoReason" - {

    val fieldName = "noNinoReason"

    behave.like(
      fieldThatBindsValidData(
        form,
        fieldName,
        testReasonNoNino
      )
    )

    behave.like(
      mandatoryField(
        form,
        fieldName,
        requiredError = FormError(fieldName, requiredKey)
      )
    )

    "must trim whitespace" in {
      val result = form.bind(Map(fieldName -> " Isn't    an adult "))

      result.errors mustBe empty
      result.value mustBe Some("Isn't an adult")
    }

    "must normalise carriage returns and newlines" in {
      val result = form.bind(Map(fieldName -> "abc\rabc\nabc"))

      result.errors mustBe empty
      result.value mustBe Some("abc abc abc")
    }

    Seq(
      "%" -> "percent sign",
      "$" -> "dollar sign",
      "£" -> "pound sign",
      "\"" -> "quote",
      "&" -> "ampersand"
    ).foreach((invalidCharacter, description) =>
      s"for $description" - {
        behave.like(
          fieldContainsRegexError(
            form,
            fieldName,
            invalidCharacter,
            error = FormError(fieldName, invalidCharactersKey, Seq(reasonNoNinoRegex))
          )
        )
      }
    )
  }
}
