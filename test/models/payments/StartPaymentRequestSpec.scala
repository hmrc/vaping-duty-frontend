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

import base.SpecBase
import models.ChargeReference

class StartPaymentRequestSpec extends SpecBase {

  private val chargeReference = ChargeReference("VPD38270541977")
  private val amountDue = BigDecimal("123.45")
  private val expectedAmountInPence = 12345L
  private val btaAmountInPence = 457484L
  private val returnUrl = "http://localhost:9000/vaping-duty/view-payments"
  private val backUrl = "http://localhost:9000/vaping-duty/pay-central-assessment"

  "forCharge" - {

    "must build a request for the charge with the amount due converted to pence" in {
      StartPaymentRequest.forCharge(vpdId, chargeReference, amountDue, returnUrl, backUrl) mustBe StartPaymentRequest(
        vapingDutyReference = vpdId.value,
        amountInPence = expectedAmountInPence,
        chargeReferenceNumber = Some(chargeReference.value),
        returnUrl = returnUrl,
        backUrl = backUrl
      )
    }
  }

  "forBta" - {

    "must build a request with the charge reference and the amount in pence unchanged when a charge reference is given" in {
      StartPaymentRequest.forBta(vpdId, Some(chargeReference), btaAmountInPence, returnUrl, backUrl) mustBe StartPaymentRequest(
        vapingDutyReference = vpdId.value,
        amountInPence = btaAmountInPence,
        chargeReferenceNumber = Some(chargeReference.value),
        returnUrl = returnUrl,
        backUrl = backUrl
      )
    }

    "must build a request without a charge reference when none is given" in {
      StartPaymentRequest.forBta(vpdId, None, btaAmountInPence, returnUrl, backUrl) mustBe StartPaymentRequest(
        vapingDutyReference = vpdId.value,
        amountInPence = btaAmountInPence,
        chargeReferenceNumber = None,
        returnUrl = returnUrl,
        backUrl = backUrl
      )
    }
  }
}
