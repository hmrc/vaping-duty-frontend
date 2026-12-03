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

package models.payments

import models.ChargeReference
import play.api.libs.json.{Json, OFormat}
import uk.gov.hmrc.vapingdutyfinance.models.{MainTransactionType, PaymentStatus}

import java.time.LocalDate

final case class OutstandingPayment(
  chargeReference: ChargeReference,
  amountDue: BigDecimal,
  dueDate: LocalDate,
  status: PaymentStatus,
  mainTransaction: MainTransactionType,
  periodKey: Option[String] = None,
  periodFromDate: Option[LocalDate] = None
)

object OutstandingPayment {
  implicit val format: OFormat[OutstandingPayment] = Json.format[OutstandingPayment]
}
