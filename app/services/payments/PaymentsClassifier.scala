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

@Singleton
class PaymentsClassifier @Inject()(clock: Clock) extends Logging {

  private val VPD_CONTRACT_OBJECT_TYPE = "ZVPD"

  def classify(response: FinancialTransactionsResponse): ViewPaymentsResponse = {
    val paymentsOnAccount = response.transactions.collect { case t: PaymentOnAccountTransaction => t }
    val charges           = response.transactions.collect { case t: ChargeTransaction => t }

    ViewPaymentsResponse(
      outstanding         = charges.filter(_.outstandingAmount != 0).flatMap(toOutstandingCharge),
      paymentOnAccount    = paymentsOnAccount.filter(isVpdPaymentOnAccount).map(toPaymentOnAccount),
      cleared             = charges.filter(_.clearedAmount > 0).filter(hasChargeReference),
      totalAccountBalance = response.totalAccountBalance
    )
  }

  // Finance only requests VPD data, so a payment on account on another contract object is not expected
  private def isVpdPaymentOnAccount(transaction: PaymentOnAccountTransaction): Boolean =
    transaction.contractObjectType.contains(VPD_CONTRACT_OBJECT_TYPE) || {
      logger.warn("[PaymentsClassifier][isVpdPaymentOnAccount] Dropping payment on account that is not on the VPD contract object")
      false
    }

  private def toPaymentOnAccount(transaction: PaymentOnAccountTransaction): PaymentOnAccount =
    PaymentOnAccount(amount = transaction.totalAmount.abs, paymentDate = transaction.postingDate)

  private def toOutstandingCharge(transaction: ChargeTransaction): Option[OutstandingCharge] =
    (transaction.chargeReference, transaction.dueDate) match {
      case (Some(chargeReference), Some(dueDate)) =>
        toCharge(transaction, chargeReference, dueDate)
      case _ =>
        logger.warn(s"[PaymentsClassifier][toOutstandingCharge] Dropping outstanding ${transaction.getClass.getSimpleName} with no charge reference or due date")
        None
    }

  private def toCharge(transaction: ChargeTransaction, chargeReference: ChargeReference, dueDate: LocalDate): Option[OutstandingCharge] = {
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
    }
  }

  private def statusOf(dueDate: LocalDate): PaymentStatus =
    if (dueDate.isBefore(LocalDate.now(clock))) PaymentStatus.Overdue else PaymentStatus.Due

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

  // A cleared row shows its charge reference, so a cleared transaction without one cannot be shown
  private def hasChargeReference(transaction: ChargeTransaction): Boolean =
    transaction.chargeReference.isDefined || {
      logger.warn(s"[PaymentsClassifier][hasChargeReference] Dropping cleared ${transaction.getClass.getSimpleName} with no charge reference")
      false
    }
}
