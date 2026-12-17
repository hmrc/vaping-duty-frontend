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

import models.ChargeReference
import models.payments.*
import play.api.Logging

import java.time.{Clock, LocalDate}
import javax.inject.{Inject, Singleton}

// Turns the generic finance transactions into the payments the view-payments page shows
@Singleton
class PaymentsClassifier @Inject()(clock: Clock) extends Logging {

  // Payments on account on the VPD contract object are waiting to be matched rather than outstanding
  private val VPD_CONTRACT_OBJECT_TYPE = "ZVPD"

  def classify(response: FinancialTransactionsResponse): ViewPaymentsResponse = {
    val (paymentsOnAccount, charges) = response.transactions.partition(isVpdPaymentOnAccount)

    ViewPaymentsResponse(
      outstanding         = charges.filter(_.outstandingAmount != 0).flatMap(toOutstandingCharge),
      paymentOnAccount    = paymentsOnAccount.collect { case t: PaymentOnAccountTransaction => toPaymentOnAccount(t) },
      cleared             = charges.filter(_.clearedAmount > 0).flatMap(toClearedPayment),
      totalAccountBalance = response.totalAccountBalance
    )
  }

  private def isVpdPaymentOnAccount(transaction: FinancialTransaction): Boolean = transaction match {
    case t: PaymentOnAccountTransaction => t.contractObjectType.contains(VPD_CONTRACT_OBJECT_TYPE)
    case _                              => false
  }

  private def toPaymentOnAccount(transaction: PaymentOnAccountTransaction): PaymentOnAccount =
    PaymentOnAccount(amount = transaction.totalAmount.abs, paymentDate = transaction.postingDate)

  private def toOutstandingCharge(transaction: FinancialTransaction): Option[OutstandingCharge] =
    (transaction.chargeReference, transaction.dueDate) match {
      case (Some(chargeReference), Some(dueDate)) =>
        toCharge(transaction, chargeReference, dueDate)
      case _ =>
        logger.warn(s"[PaymentsClassifier][toOutstandingCharge] Dropping outstanding ${transaction.getClass.getSimpleName} with no charge reference or due date")
        None
    }

  private def toCharge(transaction: FinancialTransaction, chargeReference: ChargeReference, dueDate: LocalDate): Option[OutstandingCharge] = {
    val amountDue = transaction.outstandingAmount
    val status    = statusOf(dueDate)

    transaction match {
      case _ if amountDue < 0 =>
        Some(RepaymentCharge(chargeReference, amountDue, dueDate))
      case _: ReturnTransaction =>
        Some(ReturnCharge(chargeReference, amountDue, dueDate, status))
      case _: LatePaymentInterestTransaction =>
        Some(LatePaymentInterestCharge(chargeReference, amountDue, dueDate, status))
      case t: CentralAssessmentTransaction =>
        toCentralAssessmentCharge(t, chargeReference, dueDate, status)
      case _: CentralAssessmentInterestTransaction =>
        Some(CentralAssessmentInterestCharge(chargeReference, amountDue, dueDate, status))
      case _: PaymentOnAccountTransaction =>
        Some(PaymentOnAccountCharge(chargeReference, amountDue, dueDate, status))
    }
  }

  // A charge is overdue once its due date has passed; on the due date itself it is still due
  private def statusOf(dueDate: LocalDate): PaymentStatus =
    if (dueDate.isBefore(LocalDate.now(clock))) PaymentStatus.Overdue else PaymentStatus.Due

  // Finance always sends a central assessment with the period of the missed return, so one without it is dropped
  private def toCentralAssessmentCharge(
                                         transaction: CentralAssessmentTransaction,
                                         chargeReference: ChargeReference,
                                         dueDate: LocalDate,
                                         status: PaymentStatus
                                       ): Option[CentralAssessmentCharge] =
    (transaction.periodKey, transaction.periodFromDate) match {
      case (Some(periodKey), Some(periodFromDate)) =>
        Some(CentralAssessmentCharge(chargeReference, transaction.outstandingAmount, dueDate, status, periodKey, periodFromDate))
      case _ =>
        logger.warn(s"[PaymentsClassifier][toCentralAssessmentCharge] Dropping central assessment ${chargeReference.value} with no period key or period from date")
        None
    }

  private def toClearedPayment(transaction: FinancialTransaction): Option[ClearedPayment] =
    transaction.chargeReference.map(ClearedPayment(_, transaction.clearedAmount, transaction.clearedDate)).orElse {
      logger.warn(s"[PaymentsClassifier][toClearedPayment] Dropping cleared ${transaction.getClass.getSimpleName} with no charge reference")
      None
    }
}
