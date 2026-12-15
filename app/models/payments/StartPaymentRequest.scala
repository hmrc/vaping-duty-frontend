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
import models.identifiers.VpdId
import play.api.libs.json.*

final case class StartPaymentRequest(
  vapingDutyReference: String,
  amountInPence: Long,
  chargeReferenceNumber: Option[String],
  returnUrl: String,
  backUrl: String
)

object StartPaymentRequest {
  val PENCE_IN_POUND = 100

  implicit val format: OFormat[StartPaymentRequest] = Json.format[StartPaymentRequest]

  def forCharge(
    vpdId: VpdId,
    chargeReference: ChargeReference,
    amountDue: BigDecimal,
    returnUrl: String,
    backUrl: String
  ): StartPaymentRequest =
    StartPaymentRequest(
      vapingDutyReference = vpdId.value,
      amountInPence = (amountDue * PENCE_IN_POUND).toLong,
      chargeReferenceNumber = Some(chargeReference.value),
      returnUrl = returnUrl,
      backUrl = backUrl
    )

  def forBta(
    vpdId: VpdId,
    chargeReference: Option[ChargeReference],
    amountInPence: Long,
    returnUrl: String,
    backUrl: String
  ): StartPaymentRequest =
    StartPaymentRequest(
      vapingDutyReference = vpdId.value,
      amountInPence = amountInPence,
      chargeReferenceNumber = chargeReference.map(_.value),
      returnUrl = returnUrl,
      backUrl = backUrl
    )
}
