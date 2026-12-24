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

package services

import play.api.test.FakeRequest
import connectors.AddressLookupFrontendConnector
import config.FrontendAppConfig
import models.addresslookup.*
import base.SpecBase
import uk.gov.hmrc.http.HeaderCarrier
import models.{JourneyRole, NormalMode}
import play.api.i18n.MessagesApi
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import play.api.test.Helpers.{GET, running}
import org.mockito.Mockito.{verify, when}
import uk.gov.hmrc.hmrcfrontend.config.AccessibilityStatementConfig

import scala.concurrent.Future

class AddressLookupFrontendServiceSpec extends SpecBase {

  implicit val hc: HeaderCarrier = HeaderCarrier()
  private implicit val request: FakeRequest[?] =
    FakeRequest(GET, "/inheritance-tax-on-pensions/S2400000001/check-your-answers")

  private lazy val journeyRoleTestCases = Seq(
    JourneyRole.PrIndividual,
    JourneyRole.PrOrganisation
  )

  "initJourney" - {

    for {
      journeyRole <- journeyRoleTestCases
      shortName <- Seq("PR", "PPR")
    }
      s"must build the ALF journey config and return the connector URL for ${journeyRole.name} journey with $shortName" in {

        val mockConnector = mock[AddressLookupFrontendConnector]

        val application = applicationBuilder().build()

        running(application) {
          val config = application.injector.instanceOf[FrontendAppConfig]
          val messagesApi = application.injector.instanceOf[MessagesApi]
          val countryService = application.injector.instanceOf[CountryService]
          val accessibilityStatementConfig = application.injector.instanceOf[AccessibilityStatementConfig]
          val service = new AddressLookupFrontendService(config, mockConnector, messagesApi, countryService, accessibilityStatementConfig)

          when(mockConnector.initJourney(any[AlfJourneyConfig]())(using any()))
            .thenReturn(Future.successful("/lookup-address"))

          val result = service.initJourney(srn, NormalMode, "Firstname Surname", journeyRole, shortName).futureValue

          result mustBe "/lookup-address"

          val configCaptor: ArgumentCaptor[AlfJourneyConfig] = ArgumentCaptor.forClass(classOf[AlfJourneyConfig])
          verify(mockConnector).initJourney(configCaptor.capture())(using any())

          val journeyConfig = configCaptor.getValue
          journeyConfig.options.continueUrl mustBe config.addressLookupContinueUrl(srn, NormalMode, journeyRole)
          journeyConfig.options.signOutHref mustBe config.signOutSurveyUrl
          journeyConfig.options.accessibilityFooterUrl mustBe accessibilityStatementConfig.url.get
          journeyConfig.options.phaseFeedbackLink mustBe config.feedbackUrl
          journeyConfig.options.allowedCountryCodes mustBe Some(countryService.countries.map(_.code))
          journeyConfig.options.selectPageConfig.showNoneOfTheseOption mustBe false
          journeyConfig.options.manualAddressEntryConfig.mandatoryFields.addressLine1 mustBe true
          journeyConfig.options.manualAddressEntryConfig.mandatoryFields.addressLine2 mustBe false
          journeyConfig.options.manualAddressEntryConfig.showOrganisationName mustBe false
          journeyConfig.labels.en.countryPickerLabels.heading must include("Firstname Surname")
          journeyConfig.labels.en.appLevelLabels.phaseBannerHtml mustBe
            messagesApi.preferred(Seq.empty)("addressLookup.phaseBannerHtml")
          journeyConfig.labels.en.lookupPageLabels.heading must include("Firstname Surname")
          journeyConfig.labels.en.international.editPageLabels.heading must include("Firstname Surname")

          val expectedAddressSubject =
            if (journeyRole == JourneyRole.PrIndividual) shortName
            else "organisation"

          journeyConfig.labels.en.lookupPageLabels.title mustBe
            s"Look up the address of the $expectedAddressSubject"

          journeyConfig.labels.en.editPageLabels.title mustBe
            s"Enter the address of the $expectedAddressSubject"

          journeyConfig.labels.en.international.editPageLabels.title mustBe
            s"Enter the address of the $expectedAddressSubject"
        }
      }
  }

  "initBeneficiaryJourney" - {

    Seq(JourneyRole.BeneficiaryIndividual, JourneyRole.BeneficiaryTrust).foreach { role =>
      s"reuse ALF options with an indexed callback and resolved labels for $role" in {
        val app = applicationBuilder().build()
        running(app) {
          val config = app.injector.instanceOf[FrontendAppConfig]
          val connector = mock[AddressLookupFrontendConnector]
          val countryService = app.injector.instanceOf[CountryService]
          val messagesApi = app.injector.instanceOf[MessagesApi]
          val accessibilityStatementConfig = app.injector.instanceOf[AccessibilityStatementConfig]
          val service = new AddressLookupFrontendService(config, connector, messagesApi, countryService, accessibilityStatementConfig)
          val name = if (role == JourneyRole.BeneficiaryTrust) trustName else individualNameFormatted
          when(connector.initJourney(any[AlfJourneyConfig]())(using any()))
            .thenReturn(Future.successful("/lookup-address"))

          service.initBeneficiaryJourney(srn, 1, models.CheckMode, name, role).futureValue mustBe "/lookup-address"
          val captured = ArgumentCaptor.forClass(classOf[AlfJourneyConfig])
          verify(connector).initJourney(captured.capture())(using any())
          captured.getValue.options.continueUrl mustBe config.beneficiaryAddressLookupContinueUrl(
            srn,
            1,
            models.CheckMode
          )
          captured.getValue.options.manualAddressEntryConfig mustBe AlfManualAddressEntryConfig(AlfMandatoryFields())
          captured.getValue.options.allowedCountryCodes mustBe Some(countryService.countries.map(_.code))
          captured.getValue.labels.en.countryPickerLabels.heading mustBe messages(app)(
            s"addressLookup.countryPicker.${role.key}.heading",
            name
          )
          captured.getValue.labels.en.lookupPageLabels.title mustBe messages(app)(
            s"addressLookup.lookup.${role.key}.title",
            name
          )
        }
      }
    }

  }

  "getAddress" - {
    "must return the address from the connector" in {

      val mockConfig = mock[FrontendAppConfig]
      val mockConnector = mock[AddressLookupFrontendConnector]
      val mockMessagesApi = mock[MessagesApi]
      val expectedAddress = AlfAddressData(
        id = Some("GB123"),
        address = AlfAddress(
          organisation = None,
          lines = Seq("33 Fake Street"),
          town = Some("ABville"),
          postcode = Some("ZZ1 1ZZ"),
          country = AlfCountry("GB", "United Kingdom")
        )
      )

      when(mockConnector.getAddress(eqTo("GB123"))(using any()))
        .thenReturn(Future.successful(expectedAddress))

      val mockCountryService = mock[CountryService]
      val mockAccessibilityStatementConfig = mock[AccessibilityStatementConfig]
      val service = new AddressLookupFrontendService(mockConfig, mockConnector, mockMessagesApi, mockCountryService, mockAccessibilityStatementConfig)

      service.getAddress("GB123").futureValue mustBe expectedAddress
      verify(mockConnector).getAddress(eqTo("GB123"))(using any())
    }
  }
}
