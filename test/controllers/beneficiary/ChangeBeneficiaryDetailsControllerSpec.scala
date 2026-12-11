package controllers.beneficiary

import base.SpecBase
import pages.beneficiary.*
import models.beneficiary.BeneficiaryType
import models.{JourneyRole, UserAnswers}
import play.api.test.FakeRequest
import play.api.test.Helpers._

class ChangeBeneficiaryDetailsControllerSpec extends SpecBase {
  private val answersWithBeneficiary = emptyUserAnswers
    .set(BeneficiaryTypePage(testIndex), BeneficiaryType.Individual)
    .success
    .value
    .set(BeneficiaryNamePage(testIndex, JourneyRole.BeneficiaryIndividual), individualName)
    .success
    .value

  private def onPageLoadFakeRequest =
    FakeRequest(GET, controllers.beneficiary.routes.ChangeBeneficiaryDetailsController.onPageLoad(srn, testIndex).url)

  private def onPageLoadContinueFakeRequest =
    FakeRequest(GET, controllers.beneficiary.routes.ChangeBeneficiaryDetailsController.onPageLoadContinue(srn, testIndex).url)

  "ChangeBeneficiaryDetails Controller" - {
    "onPageLoad redirects to onPageLoadContinue when data is incomplete" in {
      val application = applicationBuilder(userAnswers = Some(answersWithBeneficiary)).build()

      running(application) {
        val request =
          onPageLoadFakeRequest

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.beneficiary.routes.ChangeBeneficiaryDetailsController.onPageLoadContinue(srn, testIndex).url
      }
    }

    "onPageLoad must return OK when data is complete" in {
      val userAnswers = answersWithBeneficiary
        .set(pages.beneficiary.BeneficiaryHasNinoPage(0), true)
        .get
        .set(pages.beneficiary.BeneficiaryNinoPage(0), testNino)
        .get
        .set(pages.beneficiary.BeneficiaryIhtPayablePage(0), BigDecimal("12.34"))
        .get
        .set(pages.beneficiary.BeneficiaryInterestPayablePage(0), BigDecimal("1.23"))
        .get
        .set(pages.beneficiary.BeneficiaryAddressPage(0), testPrAddress)
        .get

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request =
          onPageLoadFakeRequest

        val result = route(application, request).value

        status(result) mustEqual OK
      }
    }
  }

}