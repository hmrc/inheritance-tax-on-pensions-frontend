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

package base

import pages.{AreBeneficiariesKnownPage, DidPrSubmitPage}
import generators.{Generators, TestIdentifiers}
import play.api.libs.json.{JsArray, JsObject, Json}
import models.beneficiary.BeneficiaryType
import models._
import pages.beneficiary._

import java.time.{Instant, LocalDate}

trait TestValues extends Generators {
  val srn: SchemeId.Srn = srnGen.sample.get
  val userAnswersId = "id"
  val schemeName = "testSchemeName"
  val email = "testEmail@test.com"
  val testPsaId: String = TestIdentifiers.psaId
  val testPspId: String = TestIdentifiers.pspId
  val otherPsaId: String = psaIdStringGen.suchThat(_ != testPsaId).sample.get
  val inheritanceTaxReference: String = ihtReferenceGen.sample.get
  val secondInheritanceTaxReference: String = ihtReferenceGen.suchThat(_ != inheritanceTaxReference).sample.get
  val paymentReference: String = inheritanceTaxReference + numericStringLength(6).sample.get
  val secondPaymentReference: String = secondInheritanceTaxReference + numericStringLength(6).sample.get
  val testFormBundleNumber: String = formBundleNumberGen.sample.get
  val testDateOfBirth: LocalDate = LocalDate.of(1950, 1, 1)
  val testDateOfDeath: LocalDate = LocalDate.of(2020, 1, 1)
  val testPaymentNoticeDate: LocalDate = LocalDate.of(2026, 2, 2)
  val testProcessingDate: Instant = Instant.parse("2026-08-31T09:26:17Z")
  val testIndex: Int = 0
  val testInvalidBeneficiaryIndexes: List[Int] = List(-1, 30)
  val testUuid = "test-uuid"
  val testNino: String = ninoGen.sample.get
  val testReasonNoNino = "test reason for no national insurance number"

  val defaultSchemeDetails: SchemeDetails = SchemeDetails(
    schemeName = schemeName,
    pstr = "testPSTR",
    schemeStatus = SchemeStatus.Open,
    schemeType = "testSchemeType",
    authorisingPSAID = Some(testPsaId),
    establishers = List(Establisher(SensitiveString("testFirstName testLastName"), EstablisherKind.Individual))
  )

  val individualDetails: IndividualDetails = IndividualDetails("testFirstName", Some("testMiddleName"), "testLastName")

  val defaultMinimalDetails: MinimalDetails = MinimalDetails(
    SensitiveString(email),
    isPsaSuspended = false,
    None,
    Some(
      SensitiveIndividualDetails(
        SensitiveString(individualDetails.firstName),
        individualDetails.middleName.map(SensitiveString(_)),
        SensitiveString(individualDetails.lastName)
      )
    ),
    rlsFlag = false,
    deceasedFlag = false
  )
  val individualName: IndividualName = IndividualName(
    title = Some("Mr"),
    firstForename = "Firstname",
    secondForename = Some("Middlename"),
    surname = "Lastname"
  )
  val organisationName = "Testdata Company Ltd"
  val trustName = "Testdata Trust"
  val testPrAddress: PrAddress =
    PrAddress("1 ABCDE Street", None, None, "FGHIJ Town", Some("AA1 1AA"), "GB")
  val individualNameFormatted: String = s"${individualName.firstForename} ${individualName.surname}"

  def individualBeneficiaryUserAnswers: UserAnswers =
    (for {
      prSubmit <- UserAnswers(userAnswersId, srn.value, testUuid).set(DidPrSubmitPage, true)
      known <- prSubmit.set(AreBeneficiariesKnownPage, true)
      individual <- known.set(BeneficiaryTypePage(0), BeneficiaryType.Individual)
      named <- individual.set(BeneficiaryNamePage(0, JourneyRole.BeneficiaryIndividual), individualName)
      hasNino <- named.set(BeneficiaryHasNinoPage(0), true)
      withNino <- hasNino.set(BeneficiaryNinoPage(0), testNino)
      withAddress <- withNino.set(BeneficiaryAddressPage(0), testPrAddress)
    } yield withAddress).get

  def deceasedPrUserAnswers: UserAnswers =
    UserAnswers(userAnswersId, srnGen.sample.get.value.toString, testUuid)
      .copy(
        data = Json.obj(
          "inheritanceTaxReference" -> inheritanceTaxReference,
          "nameOfDeceased" -> Json.obj(
            "firstForename" -> "dec",
            "surname" -> "name"
          ),
          "hasNino" -> false,
          "reasonNoNino" -> "no nino",
          "birthDeathDates" -> Json.obj(
            "dateOfBirth" -> "1920-01-01",
            "dateOfDeath" -> "2026-01-01"
          ),
          "estateRepresentative" -> "02",
          "didPrSubmit" -> true,
          "ihtTaxInformation" -> Json.obj(
            "dateThePensionSchemeReceivedNoticeToPay" -> "2026-01-01"
          ),
          "areBeneficiariesKnown" -> true
        )
      )

  val prOrganisationUserAnswers: UserAnswers =
    deceasedPrUserAnswers
      .copy(
        data = deceasedPrUserAnswers.data ++ Json.obj(
          "prType" -> "organisation",
          "prDetails" -> Json.obj(
            "organisation" -> Json.obj(
              "organisationName" -> "AB Org",
              "title" -> "Mr",
              "firstForename" -> "Firstname",
              "secondForename" -> "Middlename",
              "surname" -> "Surname",
              "addressLine1" -> "33 AB Street",
              "addressLine2" -> "AB Area",
              "addressLine3" -> "Some District",
              "addressLine4" -> "Anytown",
              "postCode" -> "ZZ1 1ZZ",
              "country" -> "GB"
            )
          )
        )
      )

  val prOrganisationUserAnswersNoAddress: UserAnswers =
    deceasedPrUserAnswers
      .copy(
        data = deceasedPrUserAnswers.data ++ Json.obj(
          "prType" -> "organisation",
          "prDetails" -> Json.obj(
            "organisation" -> Json.obj(
              "organisationName" -> "AB Org",
              "title" -> "Mr",
              "firstForename" -> "Firstname",
              "secondForename" -> "Middlename",
              "surname" -> "Surname"
            )
          )
        )
      )

  val prDetails: JsObject = Json.obj(
    "prType" -> "individual",
    "prDetails" -> Json.obj(
      "individual" -> Json.obj(
        "title" -> "Ms",
        "firstForename" -> "Firstnametwo",
        "secondForename" -> "Middlenametwo",
        "surname" -> "Surname",
        "addressLine1" -> "33 Fake Street",
        "addressLine2" -> "AB Area",
        "addressLine3" -> "Some District",
        "addressLine4" -> "Anytown",
        "postCode" -> "ZZ1 1ZZ",
        "country" -> "GB"
      )
    )
  )
  val prIndividualUserAnswers: UserAnswers =
    deceasedPrUserAnswers
      .copy(
        data = deceasedPrUserAnswers.data ++ prDetails
      )

  val prIndividualUserAnswersNoAddress: UserAnswers =
    deceasedPrUserAnswers
      .copy(
        data = deceasedPrUserAnswers.data ++ Json.obj(
          "prType" -> "individual",
          "prDetails" -> Json.obj(
            "individual" -> Json.obj(
              "title" -> "Ms",
              "firstForename" -> "Firstnametwo",
              "secondForename" -> "Middlenametwo",
              "surname" -> "Surname"
            )
          )
        )
      )

  val userAnswersWithMultipleBeneficiaries: UserAnswers =
    deceasedPrUserAnswers
      .copy(
        data = deceasedPrUserAnswers.data ++
          prDetails ++
          Json.obj(
            "beneficiaries" -> JsArray(
              Seq(
                Json.obj(
                  "beneficiaryType" -> "individual",
                  "beneficiaryDetails" -> Json.obj(
                    "individual" -> Json.obj(
                      "firstForename" -> "ben",
                      "surname" -> "ben"
                    )
                  ),
                  "hasNino" -> false,
                  "reasonNoNino" -> "r",
                  "beneficiaryAddress" -> Json.obj(
                    "addressLine1" -> "line1",
                    "addressLine4" -> "line4",
                    "postCode" -> "ZZ1 1ZZ",
                    "country" -> "GB"
                  ),
                  "beneficiaryIhtPayable" -> 60.0,
                  "beneficiaryInterestPayable" -> 6.0
                ),
                Json.obj(
                  "beneficiaryType" -> "trust",
                  "beneficiaryDetails" -> Json.obj(
                    "trust" -> Json.obj(
                      "beneficiaryTrustName" -> "trust",
                      "firstForename" -> "rep",
                      "surname" -> "rep"
                    )
                  ),
                  "beneficiaryAddress" -> Json.obj(
                    "addressLine1" -> "line1",
                    "addressLine4" -> "line4",
                    "postCode" -> "ZZ1 1ZZ",
                    "country" -> "GB"
                  ),
                  "beneficiaryIhtPayable" -> 60.0,
                  "beneficiaryInterestPayable" -> 6.0
                )
              )
            )
          )
      )

}
