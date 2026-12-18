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

package services.payments

import base.SpecBase
import models.payments.*
import models.payments.transactions.*

import java.time.LocalDate

class PaymentsClassifierSpec extends SpecBase {

  private val classifier = new PaymentsClassifier(clock)

  private val today                = LocalDate.now(clock)
  private val negativeAmount       = BigDecimal("-120.00")
  private val partOutstandingAmount = BigDecimal("200.00")
  private val partClearedAmount    = BigDecimal("300.00")

  private val t = testOutstandingReturnTransaction
  private val chargeReference = testOutstandingPayment.chargeReference
  private val dueDate = testOutstandingPayment.dueDate
  private val status = testOutstandingPayment.status

  private def outstandingFor(transactions: FinancialTransaction*): Seq[OutstandingCharge] =
    classifier.classify(FinancialTransactionsResponse(transactions, None)).outstanding

  private def classified(transactions: FinancialTransaction*): ViewPaymentsResponse =
    classifier.classify(FinancialTransactionsResponse(transactions, testTotalAccountBalance))

  "classify" - {
    "must build the view-payments sections, in order, with the total account balance" in {
      classifier.classify(testTransactionsResponse) mustBe testPaymentsResponse
    }

    "must return empty sections when there are no transactions" in {
      classifier.classify(FinancialTransactionsResponse.empty) mustBe ViewPaymentsResponse.empty
    }

    "for outstanding charges" - {
      "must build a return charge from an outstanding return" in {
        outstandingFor(t) mustBe Seq(testOutstandingPayment)
      }

      "must build a late payment interest charge from outstanding late payment interest" in {
        outstandingFor(LatePaymentInterest(t.chargeReference, t.outstandingAmount, t.clearedAmount, t.clearedDate, t.dueDate)) mustBe
          Seq(LatePaymentInterestCharge(chargeReference, t.outstandingAmount, dueDate, status))
      }

      "must build a central assessment charge, with its period, from an outstanding central assessment" in {
        outstandingFor(testCentralAssessmentTransaction) mustBe Seq(testCentralAssessmentPayment)
      }

      "must build a central assessment interest charge from outstanding central assessment interest" in {
        outstandingFor(CentralAssessmentInterest(t.chargeReference, t.outstandingAmount, t.clearedAmount, t.clearedDate, t.dueDate)) mustBe
          Seq(CentralAssessmentInterestCharge(chargeReference, t.outstandingAmount, dueDate, status))
      }

      "must build a repayment charge from any outstanding charge with a negative amount" in {
        outstandingFor(testCentralAssessmentTransaction.copy(outstandingAmount = negativeAmount)) mustBe
          Seq(RepaymentCharge(testCentralAssessmentPayment.chargeReference, negativeAmount, testCentralAssessmentPayment.dueDate))
      }

      "must mark a charge as overdue when its due date has passed" in {
        val pastDueDate = today.minusDays(1)

        outstandingFor(t.copy(dueDate = pastDueDate)) mustBe
          Seq(testOutstandingPayment.copy(dueDate = pastDueDate, status = PaymentStatus.Overdue))
      }

      "must mark a charge as due when it is due today" in {
        outstandingFor(t.copy(dueDate = today)) mustBe
          Seq(testOutstandingPayment.copy(dueDate = today, status = PaymentStatus.Due))
      }

      "must mark a charge as due when its due date is in the future" in {
        val futureDueDate = today.plusDays(1)

        outstandingFor(t.copy(dueDate = futureDueDate)) mustBe
          Seq(testOutstandingPayment.copy(dueDate = futureDueDate, status = PaymentStatus.Due))
      }

      "must not build a charge from a transaction with nothing outstanding" in {
        outstandingFor(testClearedReturnTransaction) mustBe empty
      }
    }

    "for payments on account" - {
      "must show a payment on account as waiting to be matched, with its total as a positive amount" in {
        val result = classified(testPaymentOnAccountTransaction)

        result.paymentOnAccount mustBe Seq(testPaymentOnAccount)
        result.outstanding mustBe empty
        result.cleared mustBe empty
      }
    }

    "for cleared payments" - {
      "must keep a transaction with a cleared amount as a cleared payment" in {
        classified(testClearedReturnTransaction).cleared mustBe Seq(testClearedReturnTransaction)
      }

      "must show a part paid charge as both outstanding and cleared" in {
        val partPaid = testCentralAssessmentTransaction.copy(
          outstandingAmount = partOutstandingAmount,
          clearedAmount = partClearedAmount,
          clearedDate = Some(LocalDate.parse("2026-12-01"))
        )

        val result = classified(partPaid)

        result.outstanding mustBe Seq(testCentralAssessmentPayment.copy(amountDue = partOutstandingAmount))
        result.cleared mustBe Seq(partPaid)
      }
    }
  }
}
