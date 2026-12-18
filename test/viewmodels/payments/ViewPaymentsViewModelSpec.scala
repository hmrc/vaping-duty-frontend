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

package viewmodels.payments

import base.SpecBase
import models.ChargeReference
import models.payments.*
import models.payments.transactions.{CentralAssessment, CentralAssessmentInterest, LatePaymentInterest, Return}
import utils.ReturnsDateUtils

import java.time.LocalDate

class ViewPaymentsViewModelSpec extends SpecBase {

  private val returnsDateUtils = new ReturnsDateUtils(clock)
  private val repaymentUrl = "repaymentUrl"

  private val testPaymentDue = ReturnCharge(
    chargeReference = ChargeReference("XA123456789012"),
    amountDue = BigDecimal("330000.00"),
    dueDate = LocalDate.of(2025, 3, 25),
    status = PaymentStatus.Due
  )

  private val testPaymentOverdue = ReturnCharge(
    chargeReference = ChargeReference("XB123456789012"),
    amountDue = BigDecimal("167000.80"),
    dueDate = LocalDate.of(2025, 2, 25),
    status = PaymentStatus.Overdue
  )

  private val testPaymentNothingToPay = ReturnCharge(
    chargeReference = ChargeReference("XC123456789012"),
    amountDue = BigDecimal("0.00"),
    dueDate = LocalDate.of(2025, 4, 25),
    status = PaymentStatus.NothingToPay
  )

  private val testPaymentOverdueInterest = LatePaymentInterestCharge(
    chargeReference = ChargeReference("XE123456789012"),
    amountDue = BigDecimal("123.45"),
    dueDate = LocalDate.of(2025, 2, 25),
    status = PaymentStatus.Overdue
  )

  private val centralAssessmentInterestChargeReference = "XH123456789012"

  private val testPaymentOverdueCentralAssessmentInterest = CentralAssessmentInterestCharge(
    chargeReference = ChargeReference(centralAssessmentInterestChargeReference),
    amountDue = BigDecimal("150.00"),
    dueDate = LocalDate.of(2025, 2, 25),
    status = PaymentStatus.Overdue
  )

  private val centralAssessmentChargeReference = "XG123456789012"
  private val centralAssessmentAmountInTable = "£3,000.00"
  private val centralAssessmentPeriodKey = "25KA"

  private val testPaymentOverdueCentralAssessment = CentralAssessmentCharge(
    chargeReference = ChargeReference(centralAssessmentChargeReference),
    amountDue = BigDecimal("3000.00"),
    dueDate = LocalDate.of(2025, 2, 25),
    status = PaymentStatus.Overdue,
    periodKey = centralAssessmentPeriodKey,
    periodFromDate = LocalDate.of(2025, 1, 1)
  )

  private val testPaymentRefund = RepaymentCharge(
    chargeReference = ChargeReference("XF123456789012"),
    amountDue = BigDecimal("-2577.44"),
    dueDate = LocalDate.of(2025, 2, 25)
  )

  private val testUnallocatedPayment = PaymentOnAccount(
    amount = BigDecimal("5000.00"),
    paymentDate = Some(LocalDate.of(2025, 1, 15))
  )

  private val clearedChargeReference = ChargeReference("XD123456789012")
  private val clearedAmount          = BigDecimal("10000.00")
  private val clearedDate            = Some(LocalDate.of(2025, 1, 10))
  private val clearedDueDate         = LocalDate.of(2024, 12, 25)

  private val testClearedTransaction = Return(
    chargeReference = clearedChargeReference,
    outstandingAmount = BigDecimal("0"),
    clearedAmount = clearedAmount,
    clearedDate = clearedDate,
    dueDate = clearedDueDate,
    periodKey = testReturnPeriodKey,
    periodFromDate = testReturnPeriodFromDate
  )

  private val testPaymentsResponse = ViewPaymentsResponse(
    Seq(testPaymentDue),
    Seq(testUnallocatedPayment),
    Seq(testClearedTransaction),
    None
  )
  "ViewPaymentsViewModel" - {
    "when payments exist" - {
      "must format total owed correctly from outstanding payments only" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentDue), Seq.empty, Seq.empty, Some(BigDecimal("330000.00"))), returnsDateUtils, repaymentUrl)
        vm.totalOwed mustBe "£330,000"
      }

      "must build a table row for each outstanding payment status" in {
        outstandingRows(testPaymentDue) must have size 1
        outstandingRows(testPaymentOverdue) must have size 1
        outstandingRows(testPaymentNothingToPay) must have size 1
      }

      "must sum multiple outstanding payments correctly" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentDue, testPaymentOverdue), Seq.empty, Seq.empty, Some(BigDecimal("497000.80"))), returnsDateUtils, repaymentUrl)
        vm.totalOwed mustBe "£497,000.80"
        vm.outstandingRows must have size 2
      }

      "must build a table row for each payment on account" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse(Seq.empty, Seq(testUnallocatedPayment), Seq.empty, None), returnsDateUtils, repaymentUrl)
        vm.paymentOnAccountRows must have size 1
      }

      "must build a table row for each cleared payment" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse(Seq.empty, Seq.empty, Seq(testClearedTransaction), None), returnsDateUtils, repaymentUrl)
        vm.clearedRows must have size 1
      }

      "must build rows for all three sections independently when all are populated" in {
        val vm = ViewPaymentsViewModel(testPaymentsResponse, returnsDateUtils, repaymentUrl)
        vm.outstandingRows must have size 1
        vm.paymentOnAccountRows must have size 1
        vm.clearedRows must have size 1
      }

      "must build unallocated payment rows with 4 columns (date, description, amount, action)" in {
        val vm = ViewPaymentsViewModel(testPaymentsResponse, returnsDateUtils, repaymentUrl)
        vm.paymentOnAccountRows.head must have size 4
      }

      "must build cleared payment rows with 3 columns (period, description, amount)" in {
        val vm = ViewPaymentsViewModel(testPaymentsResponse, returnsDateUtils, repaymentUrl)
        vm.clearedRows.head must have size 3
      }

      "must display the full date for cleared payment period" in {
        val vm = ViewPaymentsViewModel(testPaymentsResponse, returnsDateUtils, repaymentUrl)
        val periodCell = vm.clearedRows.head.head
        periodCell.content.asHtml.body mustBe "10 January 2025"
      }

      Seq(
        "Return" -> testClearedTransaction,
        "Late payment interest" ->
          LatePaymentInterest(clearedChargeReference, BigDecimal("0"), clearedAmount, clearedDate, clearedDueDate),
        "Central assessment" ->
          CentralAssessment(clearedChargeReference, BigDecimal("0"), clearedAmount, clearedDate, clearedDueDate, testCentralAssessmentPeriodKey, testCentralAssessmentPeriodFromDate),
        "Central assessment late payment interest" ->
          CentralAssessmentInterest(clearedChargeReference, BigDecimal("0"), clearedAmount, clearedDate, clearedDueDate)
      ).foreach { case (heading, transaction) =>
        s"must show the same bold '$heading' heading as the outstanding table for a cleared ${transaction.getClass.getSimpleName}" in {
          val vm = ViewPaymentsViewModel(ViewPaymentsResponse(Seq.empty, Seq.empty, Seq(transaction), None), returnsDateUtils, repaymentUrl)
          val descriptionCell = vm.clearedRows.head(1).content.asHtml.body

          descriptionCell must include(s"<strong>$heading</strong>")
          descriptionCell must include("XD123456789012")
        }
      }

      "must indicate an outstanding balance when totalAccountBalance is positive" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentDue), Seq.empty, Seq.empty, Some(BigDecimal("330000.00"))), returnsDateUtils, repaymentUrl)
        vm.hasOutstandingBalance mustBe true
      }

      "must show a bold 'Late payment interest' heading for an outstanding payment that is a late payment interest charge" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentOverdueInterest), Seq.empty, Seq.empty, None), returnsDateUtils, repaymentUrl)
        val descriptionCell = vm.outstandingRows.head(1)
        descriptionCell.content.asHtml.body must include("<strong>Late payment interest</strong>")
      }

      "must show a bold 'Return' heading for an outstanding payment that is a return charge" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentOverdue), Seq.empty, Seq.empty, None), returnsDateUtils, repaymentUrl)
        val descriptionCell = vm.outstandingRows.head(1)
        descriptionCell.content.asHtml.body must include("<strong>Return</strong>")
        descriptionCell.content.asHtml.body must not include "Late payment interest"
      }

      "must build a row with a bold 'Central assessment' heading for an outstanding payment that is a central assessment charge" in {
        val vm  = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentOverdueCentralAssessment), Seq.empty, Seq.empty, None), returnsDateUtils, repaymentUrl)

        vm.outstandingRows must have size 1

        val descriptionCell = vm.outstandingRows.head(1)
        descriptionCell.content.asHtml.body must include("<strong>Central assessment</strong>")
        descriptionCell.content.asHtml.body must include(centralAssessmentChargeReference)
        descriptionCell.content.asHtml.body must not include "Late payment interest"
        vm.outstandingRows.head(2).content.asHtml.body mustBe centralAssessmentAmountInTable
      }

      "must show a bold 'Central assessment late payment interest' heading for an outstanding payment that is a central assessment interest charge" in {
        val vm  = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentOverdueCentralAssessmentInterest), Seq.empty, Seq.empty, None), returnsDateUtils, repaymentUrl)

        vm.outstandingRows must have size 1

        val descriptionCell = vm.outstandingRows.head(1).content.asHtml.body
        descriptionCell must include("<strong>Central assessment late payment interest</strong>")
        descriptionCell must include(centralAssessmentInterestChargeReference)
        descriptionCell must not include "<strong>Late payment interest</strong>"
        vm.outstandingRows.head(4).content.asHtml.body must include("Pay now")
      }

      "must show a manage link instead of a pay now link for an outstanding payment that is a central assessment charge" in {
        val vm  = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentOverdueCentralAssessment), Seq.empty, Seq.empty, None), returnsDateUtils, repaymentUrl)
        val actionCell = vm.outstandingRows.head(4).content.asHtml.body
        val manageUrl =
          s"${controllers.payments.routes.ManageCentralAssessmentController.onPageLoad(ChargeReference(centralAssessmentChargeReference)).url}?period=$centralAssessmentPeriodKey"

        actionCell must include(s"""href="$manageUrl"""")
        actionCell must include("Manage")
        actionCell must include("central assessment charge of £3,000")
        actionCell must not include "Pay now"
        actionCell must not include "Claim repayment"
      }



      "must build a refund row for a repayment charge" in {
        val vm  = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentRefund), Seq.empty, Seq.empty, None), returnsDateUtils, repaymentUrl)
        val row = vm.outstandingRows.head

        row.head.content.asHtml.body mustBe "Not applicable"
        row(1).content.asHtml.body must include("<strong>Repayment</strong>")
        row(1).content.asHtml.body must include("XF123456789012")
        row(2).content.asHtml.body mustBe "-£2,577.44"
        row(2).classes must include("app-table__cell--nowrap")
        row(3).content.asHtml.body must include("Nothing to pay")
        row(3).content.asHtml.body must include("govuk-tag--grey")
        row(4).content.asHtml.body must include("Claim repayment")
        row(4).content.asHtml.body must include(s"""href="$repaymentUrl"""")
        row(4).content.asHtml.body must not include "Pay now"
      }

      "must keep the return description and pay now link for an outstanding payment with a positive amount" in {
        val vm  = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentOverdue), Seq.empty, Seq.empty, None), returnsDateUtils, repaymentUrl)
        val row = vm.outstandingRows.head

        row.head.content.asHtml.body mustBe "25 February 2025"
        row(1).content.asHtml.body must include("<strong>Return</strong>")
        row(2).content.asHtml.body mustBe "£167,000.80"
        row(3).content.asHtml.body must include("Overdue")
        row(4).content.asHtml.body must include("Pay now")
        row(4).content.asHtml.body must not include "Claim refund"
      }
    }

    "when no payments exist" - {
      "must show £0 as total owed" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse.empty, returnsDateUtils, repaymentUrl)
        vm.totalOwed mustBe "£0"
      }

      "must indicate no outstanding balance" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse.empty, returnsDateUtils, repaymentUrl)
        vm.hasOutstandingBalance mustBe false
      }

      "must have no rows in any section" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse.empty, returnsDateUtils, repaymentUrl)
        vm.outstandingRows mustBe Seq.empty
        vm.paymentOnAccountRows mustBe Seq.empty
        vm.clearedRows mustBe Seq.empty
      }
    }

    "when only some sections have data" - {
      "must independently reflect emptiness per section" in {
        val vm = ViewPaymentsViewModel(ViewPaymentsResponse(Seq(testPaymentDue), Seq.empty, Seq(testClearedTransaction), None), returnsDateUtils, repaymentUrl)
        vm.outstandingRows must have size 1
        vm.paymentOnAccountRows mustBe Seq.empty
        vm.clearedRows must have size 1
      }
    }
  }

  private def outstandingRows(payment: OutstandingCharge) =
    ViewPaymentsViewModel(ViewPaymentsResponse(Seq(payment), Seq.empty, Seq.empty, None), returnsDateUtils, repaymentUrl).outstandingRows

}
