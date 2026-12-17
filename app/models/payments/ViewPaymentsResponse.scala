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

// The payments shown on the view-payments page, classified from the finance transactions by PaymentsClassifier
final case class ViewPaymentsResponse(
                                       outstanding: Seq[OutstandingCharge],
                                       paymentOnAccount: Seq[PaymentOnAccount],
                                       cleared: Seq[ClearedPayment],
                                       totalAccountBalance: Option[BigDecimal]
                                     )

object ViewPaymentsResponse {
  val empty: ViewPaymentsResponse = ViewPaymentsResponse(Seq.empty, Seq.empty, Seq.empty, None)
}
