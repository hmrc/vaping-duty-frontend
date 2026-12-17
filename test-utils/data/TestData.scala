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

package data

import builders.ObligationsBuilders
import models.contactPreference.{PreferenceUserAnswers, SubscriptionSummary, UserDetails}
import models.emailverification.*
import models.identifiers.*
import models.payments.*
import models.returns.*
import models.returns.adjustments.{AdjustmentEntry, AdjustmentList, AdjustmentType}
import models.returns.submit.{ReturnCreateRequest, ReturnSubmittedResponse}
import models.returns.view.*
import models.{ChargeReference, InsolvencyStatus, SubscriptionInsolvencyStatus}
import pages.returns.EnterDutyAmountPage
import play.api.libs.json.{JsObject, Json}

import java.time.*

trait TestData extends ObligationsBuilders {
  val vpdId: VpdId = VpdId(id = "VPPAID01")
  val vpdRef: Option[String] = Some("VPDREF123")
  val host = "http://localhost:8140"
  val btaLink = "http://localhost:9020/business-account?useServiceNavigation"
  val groupId: GroupId = GroupId(id = "groupid")
  val periodKey = PeriodKey("26KF")
  val ukTimeZoneStringId = "Europe/London"
  val clock: Clock = Clock.fixed(LocalDateTime.parse("2026-02-12T11:13:06").toInstant(ZoneOffset.UTC), ZoneId.of(ukTimeZoneStringId))
  val testDutyRate = DutyRate(315)

  val sampleRegularReturn: models.returns.RegularReturn = models.returns.RegularReturn(
    taxType = "351",
    dutyRate = testDutyRate.dutyRateInPoundsPer10Ml,
    amountProducedLiquid = BigDecimal("1000"),
    dutyDue = BigDecimal("3150")
  )

  val internalId: InternalId = InternalId(id = "user-id")
  val credId: CredentialId = CredentialId(id = "cred-id")

  val userDetails: UserDetails = UserDetails(vpdId.value, internalId.value)

  val emailAddress = "john.doe@example.com"
  val emailAddress2 = "jonjones@example.com"
  val emailAddress3 = "robsmith@example.com"
  val emailAddress4 = "timmytimmy@example.com"

  val verifiedEmailAddresses: Set[String] = Set(emailAddress2, emailAddress3)

  val correspondenceAddress = "Flat 123\n1 Example Road\nLondon\nAB1 2CD"
  val countryCode = "GB"

  val subscriptionSummaryEmail: SubscriptionSummary = SubscriptionSummary(
    paperlessPreference = true,
    emailAddress = Some(emailAddress),
    emailVerification = Some(true),
    bouncedEmail = Some(false),
    correspondenceAddress = correspondenceAddress,
    countryCode = Some(countryCode)
  )

  val testDeclarationDetails: DeclarationDetails = DeclarationDetails(
    fullName = "Test User",
    capacityInWhichSigned = "Director",
    signeesEmailAddress = "test@example.com"
  )

  val adjustmentEntry: AdjustmentEntry = AdjustmentEntry(
    period = PeriodKey("26KE"),
    adjustmentType = AdjustmentType.UnderDeclared,
    volumeInMl = BigDecimal("1000")
  )

  val adjustmentList: AdjustmentList = AdjustmentList(
    adjustments = Seq(adjustmentEntry)
  )

  val subscriptionSummaryPostWithEmail: SubscriptionSummary = subscriptionSummaryEmail.copy(paperlessPreference = false)

  val subscriptionSummaryPostNoEmail: SubscriptionSummary = SubscriptionSummary(
    paperlessPreference = false,
    emailAddress = None,
    emailVerification = None,
    bouncedEmail = None,
    correspondenceAddress = correspondenceAddress,
    countryCode = Some(countryCode)
  )

  val userAnswers: PreferenceUserAnswers = PreferenceUserAnswers(
    vpdId = vpdId.toString,
    internalId = internalId.toString,
    subscriptionSummary = subscriptionSummaryEmail,
    emailAddress = None,
    data = JsObject(Seq("contactPreferenceEmail" -> Json.toJson(false))),
    startedTime = Instant.now(clock),
    lastUpdated = Instant.now(clock)
  )

  val userAnswersEmailUpdate: PreferenceUserAnswers = PreferenceUserAnswers(
    vpdId = vpdId.toString,
    internalId = internalId.toString,
    subscriptionSummary = subscriptionSummaryEmail,
    emailAddress = None,
    data = JsObject(Seq()),
    startedTime = Instant.now(clock),
    lastUpdated = Instant.now(clock)
  )

  val userAnswersPostWithEmail: PreferenceUserAnswers = PreferenceUserAnswers(
    vpdId = vpdId.toString,
    internalId = internalId.toString,
    subscriptionSummary = subscriptionSummaryPostWithEmail,
    emailAddress = Some(emailAddress),
    data = JsObject(Seq("contactPreferenceEmail" -> Json.toJson(true))),
    startedTime = Instant.now(clock),
    lastUpdated = Instant.now(clock)
  )

  val userAnswersPostWithUnverifiedEmail: PreferenceUserAnswers = userAnswersPostWithEmail.copy(
    subscriptionSummary = subscriptionSummaryPostWithEmail.copy(emailVerification = Some(false))
  )

  val userAnswersPostWithBouncedEmail: PreferenceUserAnswers = userAnswersPostWithEmail.copy(
    subscriptionSummary = subscriptionSummaryPostWithEmail.copy(bouncedEmail = Some(true))
  )

  val userAnswersPostWithBouncedEmailUpdate: PreferenceUserAnswers = userAnswersPostWithEmail.copy(
    subscriptionSummary = subscriptionSummaryPostWithEmail.copy(bouncedEmail = Some(true))
  )

  val userAnswersPostNoEmail: PreferenceUserAnswers = PreferenceUserAnswers(
    vpdId = vpdId.toString,
    internalId = internalId.toString,
    subscriptionSummary = subscriptionSummaryPostNoEmail,
    emailAddress = Some(emailAddress),
    data = JsObject(Seq("contactPreferenceEmail" -> Json.toJson(true))),
    startedTime = Instant.now(clock),
    lastUpdated = Instant.now(clock)
  )

  val emptyUserAnswers: PreferenceUserAnswers = PreferenceUserAnswers(
    vpdId = vpdId.toString,
    internalId = internalId.toString,
    subscriptionSummary = subscriptionSummaryEmail,
    emailAddress = None,
    startedTime = Instant.now(clock),
    lastUpdated = Instant.now(clock)
  )

  val returnsUserAnswers: ReturnsUserAnswers = ReturnsUserAnswers(
    vpdId = vpdId.value,
    periodKey = periodKey.value,
    data = JsObject.empty,
    startedTime = Instant.now(clock),
    lastUpdated = Instant.now(clock)
  )

  val testSummaryList: uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryList =
    uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryList(rows = Seq.empty)

  val testVerificationDetails1: GetVerificationStatusResponseEmailAddressDetails =
    GetVerificationStatusResponseEmailAddressDetails(emailAddress = emailAddress, verified = false, locked = false)
  val testVerificationDetails2: GetVerificationStatusResponseEmailAddressDetails =
    GetVerificationStatusResponseEmailAddressDetails(emailAddress = emailAddress2, verified = true, locked = true)
  val testVerificationDetails3: GetVerificationStatusResponseEmailAddressDetails =
    GetVerificationStatusResponseEmailAddressDetails(emailAddress = emailAddress4, verified = true, locked = false)

  val testGetVerificationStatusResponse: GetVerificationStatusResponse = GetVerificationStatusResponse(
    List(testVerificationDetails1, testVerificationDetails2, testVerificationDetails3)
  )

  val testVerificationDetails: VerificationDetails = VerificationDetails(credId)

  val testEmailVerificationRequest: EmailVerificationRequest = EmailVerificationRequest(
    credId = credId.toString,
    continueUrl = "/test-continue-url",
    origin = "testOrigin",
    deskproServiceName = "test-deskpro-name",
    accessibilityStatementUrl = "/test-accessibility-url",
    backUrl = "/test-back-url",
    email = EmailModel(address = emailAddress, enterUrl = "/test-enter-url"),
    labels = Labels(LanguageInfo("testTitle", "testServiceName"), LanguageInfo("testTitle2", "testServiceName2")),
    lang = "en",
    useNewGovUkServiceNavigation = true
  )

  val testJsonRedirectUriString: String =
    """
          {"redirectUri": "/test-uri"}
        """

  val testRedirectUri: RedirectUri = RedirectUri("/test-uri")

  val contactPreferenceSubmissionPost = PaperlessPreferenceSubmission(
    paperlessPreference = false,
    emailAddress = None,
    emailVerification = None,
    bouncedEmail = None
  )

  val contactPreferenceSubmissionEmail = PaperlessPreferenceSubmission(
    paperlessPreference = true,
    emailAddress = Some(emailAddress),
    emailVerification = Some(true),
    bouncedEmail = Some(false)
  )

  val contactPreferenceSubmissionNewEmail = PaperlessPreferenceSubmission(
    paperlessPreference = true,
    emailAddress = Some(emailAddress2),
    emailVerification = Some(true),
    bouncedEmail = Some(false)
  )

  val testSubmissionResponse = PaperlessPreferenceSubmittedResponse(Instant.now(clock), "910000000000")

  val testReturnSubmissionResponse = ReturnSubmittedResponse(
    processingDate = Instant.now(),
    vpdReferenceNumber = "vpdReferenceNumber",
    submissionId = Option("submissionID"),
    chargeReference = Option(ChargeReference("chargeReference")),
    amount = BigDecimal(0),
    paymentDueDate = Option(LocalDate.now())
  )

  val totalInMl = returnsUserAnswers.get(EnterDutyAmountPage).getOrElse(BigDecimal(0))

  val zeroValue = BigDecimal(0)

  val totalDue = totalInMl - zeroValue

  val testSubmitReturnRequest = ReturnCreateRequest(
    periodKey.toString,
    VapingProductsProduced(vapingProdManufactured = "0", returns = Seq.empty),
    None,
    None,
    None,
    TotalDutyDue(totalInMl, zeroValue, zeroValue, zeroValue, totalDue),
    None,
    testDeclarationDetails
  )

  val testTotalAccountBalance: Option[BigDecimal] = Some(BigDecimal("496850.80"))

  def createReturnDisplayResponse(): ReturnDisplayResponse = {
    ReturnDisplayResponse(
      success = ReturnDisplaySuccess(
        processingDate = Instant.now(clock),
        idDetails = Some(
          IdDetails(
            vpdReferenceNumber = vpdRef.get,
            submissionId = Some("SUB123456789")
          )
        ),
        chargeDetails = Some(
          ChargeDetails(
            periodKey = periodKey.value,
            chargeReference = Some(ChargeReference("XVC123456789012")),
            periodFrom = LocalDate.of(2026, 6, 1),
            periodTo = LocalDate.of(2026, 6, 30),
            receiptDate = Instant.now(clock)
          )
        ),
        vapingProductsProduced = Some(
          VapingProductsProduced(
            vapingProdManufactured = "1",
            returns = Seq(sampleRegularReturn)
          )
        ),
        overDeclaration = Some(
          OverDeclaration(
            overDeclFilled = "true",
            reasonForOverDecl = Some("Correction of previous return"),
            overDeclarationProducts = Some(
              Seq(
                OverDeclarationProduct(
                  returnPeriodAffected = "26KE",
                  taxType = "311",
                  dutyRate = BigDecimal("0.50"),
                  amountOverDeclared = BigDecimal("1000.00"),
                  dutyDue = BigDecimal("500.00")
                )
              )
            )
          )
        ),
        underDeclaration = Some(
          UnderDeclaration(
            underDeclFilled = "true",
            reasonForUnderDecl = Some("Additional products found"),
            underDeclarationProducts = Some(
              Seq(
                UnderDeclarationProduct(
                  returnPeriodAffected = "26KD",
                  taxType = "312",
                  dutyRate = BigDecimal("0.75"),
                  amountUnderDeclared = BigDecimal("500.00"),
                  dutyDue = BigDecimal("375.00")
                )
              )
            )
          )
        ),
        spoiltProduct = Some(
          SpoiltProduct(
            spoiltProductFilled = "1",
            spoiltProducts = Some(
              Seq(
                SpoiltProductItem(
                  returnPeriodAffected = "26KF",
                  taxType = "311",
                  dutyRate = BigDecimal("0.50"),
                  amountSpoilt = BigDecimal("200.00"),
                  dutyDue = BigDecimal("100.00")
                )
              )
            )
          )
        ),
        totalDutyDue = Some(
          TotalDutyDue(
            totalDutyDueVapingProducts = BigDecimal("1000.00"),
            totalDutyOverDeclaration = BigDecimal("500.00"),
            totalDutyUnderDeclaration = BigDecimal("375.00"),
            totalDutySpoiltProduct = BigDecimal("100.00"),
            totalDue = BigDecimal("1825.00")
          )
        ),
        totalDutyDueByTaxType = Some(
          TotalDutyDue(
            totalDutyDueVapingProducts = BigDecimal("1000.00"),
            totalDutyOverDeclaration = BigDecimal("500.00"),
            totalDutyUnderDeclaration = BigDecimal("375.00"),
            totalDutySpoiltProduct = BigDecimal("100.00"),
            totalDue = BigDecimal("1825.00")
          )
        ),
        otherOptions = Some(
          OtherOptions(
            vapingProductUnderDutySuspense = "1",
            volumeMovedFromDutySuspense = Some(BigDecimal("300.00")),
            volumeMovedToDutySuspense = Some(BigDecimal("150.00"))
          )
        ),
        declaration = testDeclarationDetails
      )
    )
  }

  val testOutstandingPayment: ReturnCharge = ReturnCharge(
    chargeReference = ChargeReference("VPD38270541980"),
    amountDue = BigDecimal("500.00"),
    dueDate = LocalDate.parse("2026-10-25"),
    status = PaymentStatus.Due
  )

  val testCentralAssessmentPeriodKey: String = "26KK"
  val testCentralAssessmentPeriodFromDate: LocalDate = LocalDate.parse("2026-11-01")

  val testCentralAssessmentPayment: CentralAssessmentCharge = CentralAssessmentCharge(
    chargeReference = ChargeReference("XCVPD0000000001"),
    amountDue = BigDecimal("10000.98"),
    dueDate = LocalDate.parse("2026-12-15"),
    status = PaymentStatus.Due,
    periodKey = testCentralAssessmentPeriodKey,
    periodFromDate = testCentralAssessmentPeriodFromDate
  )

  val testCentralAssessmentReturnsUserAnswers: ReturnsUserAnswers = ReturnsUserAnswers(
    vpdId = vpdId.value,
    periodKey = testCentralAssessmentPeriodKey,
    data = JsObject.empty,
    startedTime = Instant.now(clock),
    lastUpdated = Instant.now(clock)
  )

  val testCentralAssessmentPaymentsResponse: ViewPaymentsResponse = ViewPaymentsResponse(
    outstanding = Seq(testOutstandingPayment, testCentralAssessmentPayment),
    paymentOnAccount = Seq.empty,
    cleared = Seq.empty,
    totalAccountBalance = testTotalAccountBalance
  )

  val testClearedPayment: ClearedPayment = ClearedPayment(
    chargeReference = ChargeReference("VPD38270541980"),
    amountPaid = BigDecimal("750.00"),
    clearedDate = Some(LocalDate.parse("2026-10-09"))
  )

  val testPaymentOnAccount: PaymentOnAccount = PaymentOnAccount(
    amount = BigDecimal("150.00"),
    paymentDate = Some(LocalDate.parse("2026-10-18"))
  )

  val testPaymentsResponse: ViewPaymentsResponse = ViewPaymentsResponse(
    outstanding = Seq(testOutstandingPayment),
    paymentOnAccount = Seq(testPaymentOnAccount),
    cleared = Seq(testClearedPayment),
    totalAccountBalance = testTotalAccountBalance
  )

  // Finance transactions that PaymentsClassifier turns into testPaymentsResponse
  val testOutstandingReturnTransaction: ReturnTransaction = ReturnTransaction(
    chargeReference = Some(testOutstandingPayment.chargeReference),
    outstandingAmount = testOutstandingPayment.amountDue,
    clearedAmount = BigDecimal("0"),
    clearedDate = None,
    dueDate = Some(testOutstandingPayment.dueDate),
    periodKey = None,
    periodFromDate = None
  )

  val testClearedReturnTransaction: ReturnTransaction = testOutstandingReturnTransaction.copy(
    chargeReference = Some(testClearedPayment.chargeReference),
    outstandingAmount = BigDecimal("0"),
    clearedAmount = testClearedPayment.amountPaid,
    clearedDate = testClearedPayment.clearedDate
  )

  val testPaymentOnAccountTransaction: PaymentOnAccountTransaction = PaymentOnAccountTransaction(
    chargeReference = None,
    outstandingAmount = BigDecimal("0"),
    clearedAmount = BigDecimal("0"),
    clearedDate = None,
    dueDate = testPaymentOnAccount.paymentDate,
    totalAmount = -testPaymentOnAccount.amount,
    postingDate = testPaymentOnAccount.paymentDate,
    contractObjectType = Some("ZVPD")
  )

  val testCentralAssessmentTransaction: CentralAssessmentTransaction = CentralAssessmentTransaction(
    chargeReference = Some(testCentralAssessmentPayment.chargeReference),
    outstandingAmount = testCentralAssessmentPayment.amountDue,
    clearedAmount = BigDecimal("0"),
    clearedDate = None,
    dueDate = Some(testCentralAssessmentPayment.dueDate),
    periodKey = Some(testCentralAssessmentPayment.periodKey),
    periodFromDate = Some(testCentralAssessmentPayment.periodFromDate)
  )

  val testTransactionsResponse: FinancialTransactionsResponse = FinancialTransactionsResponse(
    transactions = Seq(testOutstandingReturnTransaction, testPaymentOnAccountTransaction, testClearedReturnTransaction),
    totalAccountBalance = testTotalAccountBalance
  )

  // Classifies into testCentralAssessmentPaymentsResponse
  val testCentralAssessmentTransactionsResponse: FinancialTransactionsResponse = FinancialTransactionsResponse(
    transactions = Seq(testOutstandingReturnTransaction, testCentralAssessmentTransaction),
    totalAccountBalance = testTotalAccountBalance
  )

  val testStartPaymentRequest: StartPaymentRequest = StartPaymentRequest(
    vapingDutyReference = vpdId.value,
    amountInPence = 50000L,
    chargeReferenceNumber = Some("XVC123456789012"),
    returnUrl = s"$host/vaping-duty/payments/view-payments",
    backUrl = s"$host/vaping-duty/payments/view-payments"
  )

  val testStartPaymentResponse: StartPaymentResponse = StartPaymentResponse(
    journeyId = "journey-123",
    nextUrl = "http://localhost:9057/pay/journey-123"
  )

  val testStartDirectDebitRequest: StartDirectDebitRequest = StartDirectDebitRequest(
    returnUrl = btaLink,
    backUrl = s"$host/complete-return/return-submitted"
  )

  val testStartDirectDebitResponse: StartDirectDebitResponse = StartDirectDebitResponse(
    nextUrl = "http://localhost:9066/direct-debit/start/journey"
  )

  val subscriptionInsolvencyStatusSolvent: SubscriptionInsolvencyStatus =
    SubscriptionInsolvencyStatus(InsolvencyStatus.Solvent)

  val subscriptionInsolvencyStatusInsolvent: SubscriptionInsolvencyStatus =
    SubscriptionInsolvencyStatus(InsolvencyStatus.Insolvent)
}
