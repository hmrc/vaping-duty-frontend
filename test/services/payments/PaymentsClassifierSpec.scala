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
import models.ChargeReference
import models.payments.*
import models.payments.transactions.*

import java.time.LocalDate

class PaymentsClassifierSpec extends SpecBase {

  private val classifier = new PaymentsClassifier(clock)

  private val NON_VPD_CONTRACT     = "ZAPD"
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

      "must build a central assessment charge from an outstanding central assessment with a period" in {
        outstandingFor(testCentralAssessmentTransaction) mustBe Seq(testCentralAssessmentPayment)
      }

      Seq(
        "period key"       -> testCentralAssessmentTransaction.copy(periodKey = None),
        "period from date" -> testCentralAssessmentTransaction.copy(periodFromDate = None)
      ).foreach { case (missingField, transaction) =>
        s"must drop a central assessment with no $missingField" in {
          outstandingFor(transaction) mustBe Seq.empty
        }
      }

      "must build a central assessment interest charge from outstanding central assessment interest" in {
        outstandingFor(CentralAssessmentInterest(t.chargeReference, t.outstandingAmount, t.clearedAmount, t.clearedDate, t.dueDate)) mustBe
          Seq(CentralAssessmentInterestCharge(chargeReference, t.outstandingAmount, dueDate, status))
      }

      "must drop a payment on account that is not on the VPD contract object, as finance only sends VPD data" in {
        val transaction = testPaymentOnAccountTransaction.copy(
          chargeReference = t.chargeReference,
          outstandingAmount = t.outstandingAmount,
          clearedAmount = partClearedAmount,
          dueDate = t.dueDate,
          contractObjectType = Some(NON_VPD_CONTRACT)
        )

        val result = classified(transaction)

        result.outstanding mustBe empty
        result.paymentOnAccount mustBe empty
        result.cleared mustBe empty
      }

      "must build a repayment charge from any outstanding charge with a negative amount" in {
        outstandingFor(testCentralAssessmentTransaction.copy(outstandingAmount = negativeAmount)) mustBe
          Seq(RepaymentCharge(testCentralAssessmentPayment.chargeReference, negativeAmount, testCentralAssessmentPayment.dueDate))
      }

      "must mark a charge as overdue when its due date has passed" in {
        val pastDueDate = today.minusDays(1)

        outstandingFor(t.copy(dueDate = Some(pastDueDate))) mustBe
          Seq(testOutstandingPayment.copy(dueDate = pastDueDate, status = PaymentStatus.Overdue))
      }

      "must mark a charge as due when it is due today" in {
        outstandingFor(t.copy(dueDate = Some(today))) mustBe
          Seq(testOutstandingPayment.copy(dueDate = today, status = PaymentStatus.Due))
      }

      "must mark a charge as due when its due date is in the future" in {
        val futureDueDate = today.plusDays(1)

        outstandingFor(t.copy(dueDate = Some(futureDueDate))) mustBe
          Seq(testOutstandingPayment.copy(dueDate = futureDueDate, status = PaymentStatus.Due))
      }

      "must not build a charge from a transaction with nothing outstanding" in {
        outstandingFor(testClearedReturnTransaction) mustBe empty
      }

      "must drop an outstanding charge with no charge reference" in {
        outstandingFor(t.copy(chargeReference = None), testCentralAssessmentTransaction) mustBe Seq(testCentralAssessmentPayment)
      }

      "must drop an outstanding charge with no due date" in {
        outstandingFor(t.copy(dueDate = None), testCentralAssessmentTransaction) mustBe Seq(testCentralAssessmentPayment)
      }
    }

    "for payments on account" - {
      "must show a payment on account on the VPD contract object as waiting to be matched, with its total as a positive amount" in {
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

      "must keep a cleared transaction with no due date, as a cleared row does not show one" in {
        val noDueDate = testClearedReturnTransaction.copy(dueDate = None)

        classified(noDueDate).cleared mustBe Seq(noDueDate)
      }

      "must keep a cleared central assessment with no period, as a cleared row does not show one" in {
        val noPeriod = testCentralAssessmentTransaction.copy(
          outstandingAmount = BigDecimal("0"),
          clearedAmount = partClearedAmount,
          periodKey = None,
          periodFromDate = None
        )

        classified(noPeriod).cleared mustBe Seq(noPeriod)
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

      "must drop a cleared payment with no charge reference" in {
        classified(testClearedReturnTransaction.copy(chargeReference = None)).cleared mustBe empty
      }
    }
  }
}
