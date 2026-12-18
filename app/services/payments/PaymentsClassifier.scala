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

import models.payments.*
import models.payments.transactions.{PaymentOnAccount as PaymentOnAccountTransaction, *}

import java.time.{Clock, LocalDate}
import javax.inject.{Inject, Singleton}

@Singleton
class PaymentsClassifier @Inject()(clock: Clock) {

  def classify(response: FinancialTransactionsResponse): ViewPaymentsResponse = {
    val paymentsOnAccount = response.transactions.collect { case t: PaymentOnAccountTransaction => t }
    val charges           = response.transactions.collect { case t: Charge => t }

    ViewPaymentsResponse(
      outstanding         = charges.filter(_.outstandingAmount != 0).map(toOutstandingCharge),
      paymentOnAccount    = paymentsOnAccount.map(toPaymentOnAccount),
      cleared             = charges.filter(_.clearedAmount > 0),
      totalAccountBalance = response.totalAccountBalance
    )
  }

  private def toPaymentOnAccount(transaction: PaymentOnAccountTransaction): PaymentOnAccount =
    PaymentOnAccount(amount = transaction.totalAmount.abs, paymentDate = Some(transaction.postingDate))

  private def toOutstandingCharge(transaction: Charge): OutstandingCharge = {
    val chargeReference = transaction.chargeReference
    val amountDue       = transaction.outstandingAmount
    val dueDate         = transaction.dueDate
    val status          = statusOf(dueDate)

    transaction match {
      case _ if amountDue < 0 =>
        RepaymentCharge(chargeReference, amountDue, dueDate)
      case _: Return =>
        ReturnCharge(chargeReference, amountDue, dueDate, status)
      case _: LatePaymentInterest =>
        LatePaymentInterestCharge(chargeReference, amountDue, dueDate, status)
      case t: CentralAssessment =>
        CentralAssessmentCharge(chargeReference, amountDue, dueDate, status, t.periodKey, t.periodFromDate)
      case _: CentralAssessmentInterest =>
        CentralAssessmentInterestCharge(chargeReference, amountDue, dueDate, status)
    }
  }

  private def statusOf(dueDate: LocalDate): PaymentStatus =
    if (dueDate.isBefore(LocalDate.now(clock))) PaymentStatus.Overdue else PaymentStatus.Due
}
