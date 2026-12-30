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

package pages

import base.SpecBase
import play.api.libs.json.JsPath
import models.beneficiary.BeneficiaryType
import pages.beneficiary.BeneficiaryTypePage

class AreBeneficiariesKnownPageSpec extends SpecBase {

  "AreBeneficiariesKnownPage" - {

    "must use the expected path" in {
      AreBeneficiariesKnownPage.path mustEqual JsPath \ "areBeneficiariesKnown"
    }

    "must use the expected key" in {
      AreBeneficiariesKnownPage.toString mustEqual "areBeneficiariesKnown"
    }

    "must remove all beneficiaries and totals when Yes changes to No" in {
      val userAnswers = emptyUserAnswers
        .set(AreBeneficiariesKnownPage, true)
        .success
        .value
        .set(DidPrSubmitPage, true)
        .success
        .value
        .set(IhtPayablePage, BigDecimal(100))
        .success
        .value
        .set(InterestPayablePage, BigDecimal(100))
        .success
        .value
        .set(BeneficiaryTypePage(0), BeneficiaryType.Individual)
        .success
        .value
        .set(BeneficiaryTypePage(1), BeneficiaryType.Trust)
        .success
        .value

      val result = userAnswers.set(AreBeneficiariesKnownPage, false).success.value

      result mustEqual userAnswers.copy(
        data = (userAnswers.remove(IhtPayablePage).get.remove(InterestPayablePage).get.data - "beneficiaries") ++
          play.api.libs.json.Json.obj("areBeneficiariesKnown" -> false)
      )
      (result.data \ "beneficiaries").isDefined mustBe false
      result.get(IhtPayablePage).isDefined mustBe false
      result.get(InterestPayablePage).isDefined mustBe false
    }

    "must remove IhtPayablePage and InterestPayablePage when No changes to Yes" in {
      val userAnswers = emptyUserAnswers
        .set(AreBeneficiariesKnownPage, false)
        .success
        .value
        .set(IhtPayablePage, BigDecimal(100))
        .success
        .value
        .set(InterestPayablePage, BigDecimal(100))
        .success
        .value
        .set(DidPrSubmitPage, true)
        .success
        .value
        .set(BeneficiaryTypePage(0), BeneficiaryType.Individual)
        .success
        .value
        .set(BeneficiaryTypePage(1), BeneficiaryType.Trust)
        .success
        .value

      val result = userAnswers.set(AreBeneficiariesKnownPage, true).success.value

      result mustEqual userAnswers.copy(
        data = userAnswers.remove(IhtPayablePage).get.remove(InterestPayablePage).get.data ++
          play.api.libs.json.Json.obj("areBeneficiariesKnown" -> true)
      )
      (result.data \ "beneficiaries").isDefined mustBe true
      result.get(IhtPayablePage).isDefined mustBe false
      result.get(InterestPayablePage).isDefined mustBe false
    }

    "must remove all dependant pages when deleting AreBeneficiariesKnownPage" in {
      val userAnswers = emptyUserAnswers
        .set(AreBeneficiariesKnownPage, false)
        .success
        .value
        .set(IhtPayablePage, BigDecimal(100))
        .success
        .value
        .set(InterestPayablePage, BigDecimal(100))
        .success
        .value
        .set(DidPrSubmitPage, true)
        .success
        .value
        .set(BeneficiaryTypePage(0), BeneficiaryType.Individual)
        .success
        .value
        .set(BeneficiaryTypePage(1), BeneficiaryType.Trust)
        .success
        .value

      val result = userAnswers.remove(AreBeneficiariesKnownPage).success.value

      result mustEqual userAnswers.copy(
        data = userAnswers
          .remove(IhtPayablePage)
          .get
          .remove(InterestPayablePage)
          .get
          .data - "beneficiaries" - "areBeneficiariesKnown"
      )
      (result.data \ "beneficiaries").isDefined mustBe false
      result.get(IhtPayablePage).isDefined mustBe false
      result.get(InterestPayablePage).isDefined mustBe false
    }

    "must allow No to be saved when there are no beneficiaries" in {
      val result = emptyUserAnswers.set(AreBeneficiariesKnownPage, false).success.value

      result.get(AreBeneficiariesKnownPage) mustBe Some(false)
      (result.data \ "beneficiaries").isDefined mustBe false
    }
  }
}
