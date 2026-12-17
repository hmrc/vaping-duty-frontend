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

package models.payments

import models.ChargeReference

import java.time.LocalDate

// An outstanding charge on the view-payments page, classified from the finance transactions by PaymentsClassifier.
// The subtypes are kept in this file because Scala requires every child of a sealed trait to share its file,
// which gives an exhaustive match over the kinds of charge.
sealed trait OutstandingCharge {
  def chargeReference: ChargeReference
  def amountDue: BigDecimal
  def dueDate: LocalDate
}

final case class ReturnCharge(
                               chargeReference: ChargeReference,
                               amountDue: BigDecimal,
                               dueDate: LocalDate,
                               status: PaymentStatus
                             ) extends OutstandingCharge

final case class LatePaymentInterestCharge(
                                            chargeReference: ChargeReference,
                                            amountDue: BigDecimal,
                                            dueDate: LocalDate,
                                            status: PaymentStatus
                                          ) extends OutstandingCharge

// A central assessment always carries the period of the missed return, so it can always be managed
final case class CentralAssessmentCharge(
                                          chargeReference: ChargeReference,
                                          amountDue: BigDecimal,
                                          dueDate: LocalDate,
                                          status: PaymentStatus,
                                          periodKey: String,
                                          periodFromDate: LocalDate
                                        ) extends OutstandingCharge

final case class CentralAssessmentInterestCharge(
                                                  chargeReference: ChargeReference,
                                                  amountDue: BigDecimal,
                                                  dueDate: LocalDate,
                                                  status: PaymentStatus
                                                ) extends OutstandingCharge

final case class PaymentOnAccountCharge(
                                         chargeReference: ChargeReference,
                                         amountDue: BigDecimal,
                                         dueDate: LocalDate,
                                         status: PaymentStatus
                                       ) extends OutstandingCharge

final case class RepaymentCharge(
                                  chargeReference: ChargeReference,
                                  amountDue: BigDecimal,
                                  dueDate: LocalDate
                                ) extends OutstandingCharge

// A central assessment without the period of the missed return, which cannot be managed so is paid like any other charge
final case class CentralAssessmentWithoutPeriodCharge(
                                                       chargeReference: ChargeReference,
                                                       amountDue: BigDecimal,
                                                       dueDate: LocalDate,
                                                       status: PaymentStatus
                                                     ) extends OutstandingCharge

object ReturnCharge
object LatePaymentInterestCharge
object CentralAssessmentCharge
object CentralAssessmentInterestCharge
object PaymentOnAccountCharge
object RepaymentCharge
object CentralAssessmentWithoutPeriodCharge
