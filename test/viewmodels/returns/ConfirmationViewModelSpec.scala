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

package viewmodels.returns

import base.{SpecBase, UnitSpec}
import viewmodels.returns.submit.ConfirmationViewModel

import java.time.LocalDate

class ConfirmationViewModelSpec extends SpecBase with UnitSpec {

  private val paymentLink = "paymentLink"
  private val repaymentUrl = "repaymentUrl"

  "ConfirmationViewModel" - {

    val returnsResponse = createReturnDisplayResponse()
    val obligation = fulfilledObligation(july2024)
    val paymentDueDate = LocalDate.of(2024, 8, 15)

    "must extract the submission date from the processing date in UK time" in {
      val vm = ConfirmationViewModel(returnsResponse, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.submissionDate mustBe LocalDate.ofInstant(returnsResponse.success.processingDate, java.time.ZoneId.of("Europe/London"))
    }

    "must hold the obligation and the payment due date" in {
      val vm = ConfirmationViewModel(returnsResponse, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.obligation mustBe obligation
      vm.paymentDueDate mustBe Some(paymentDueDate)
    }
    
    "must extract total duty amount correctly" in {
      val vm = ConfirmationViewModel(returnsResponse, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.totalDutyAmount mustBe returnsResponse.success.totalDutyDue.get.totalDue
    }

    "must extract and uppercase charge reference when present" in {
      val vm = ConfirmationViewModel(returnsResponse, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.chargeReference mustBe defined
      vm.chargeReference mustBe returnsResponse.success.chargeDetails.get.chargeReference
    }

    "must handle missing charge reference" in {
      val responseWithoutChargeRef = returnsResponse.copy(
        success = returnsResponse.success.copy(
          chargeDetails = Some(returnsResponse.success.chargeDetails.get.copy(chargeReference = None))
        )
      )

      val vm = ConfirmationViewModel(responseWithoutChargeRef, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.chargeReference mustBe None
    }

    "must generate correct content for negative duty amount (user is owed money)" in {
      val negativeAmount = BigDecimal(-150.50)
      val responseWithNegativeAmount = returnsResponse.copy(
        success = returnsResponse.success.copy(
          totalDutyDue = Some(returnsResponse.success.totalDutyDue.get.copy(totalDue = negativeAmount))
        )
      )

      val vm = ConfirmationViewModel(responseWithNegativeAmount, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.totalDutyAmount mustBe negativeAmount
      vm.content.toString must include("You are owed")
      vm.content.toString must include("£150.50")
      vm.content.toString must include("repayment")
      vm.content.toString must include("This amount will be credited to your next Vaping Duty return")
      vm.content.toString must not include "direct-debit-link"
    }

    "must generate correct content for positive duty amount (user owes money)" in {
      val vm = ConfirmationViewModel(returnsResponse, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.totalDutyAmount must be > BigDecimal(0)
      vm.content.toString must include("You must pay")
      vm.content.toString must include("Pay now by Direct Debit")
      vm.content.toString must include("Pay your duty now or later from your")
      vm.content.toString must include("business tax account")
      vm.content.toString must include("direct-debit-link")
      vm.content.toString must include(controllers.payments.routes.StartDirectDebitController.startDirectDebit().url)
      vm.content.toString must not include "You must pay by CHAPS"
      vm.content.toString must include("15 August 2024")
    }

    "must generate CHAPS content for duty amount of exactly £20 million" in {
      val chapsAmount = BigDecimal(20000000)
      val responseWithChapsAmount = returnsResponse.copy(
        success = returnsResponse.success.copy(
          totalDutyDue = Some(returnsResponse.success.totalDutyDue.get.copy(totalDue = chapsAmount))
        )
      )

      val vm = ConfirmationViewModel(responseWithChapsAmount, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.totalDutyAmount mustBe chapsAmount
      vm.content.toString must include("You must pay")
      vm.content.toString must include("You must pay by CHAPS")
    }

    "must generate CHAPS content for duty amount above £20 million" in {
      val chapsAmount = BigDecimal(25000000)
      val responseWithChapsAmount = returnsResponse.copy(
        success = returnsResponse.success.copy(
          totalDutyDue = Some(returnsResponse.success.totalDutyDue.get.copy(totalDue = chapsAmount))
        )
      )

      val vm = ConfirmationViewModel(responseWithChapsAmount, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.content.toString must include("You must pay by CHAPS")
      vm.content.toString must not include "direct-debit-link"
    }

    "must generate original Direct Debit content for duty amount just below £20 million" in {
      val belowChapsAmount = BigDecimal(19999999.99)
      val responseWithBelowChapsAmount = returnsResponse.copy(
        success = returnsResponse.success.copy(
          totalDutyDue = Some(returnsResponse.success.totalDutyDue.get.copy(totalDue = belowChapsAmount))
        )
      )

      val vm = ConfirmationViewModel(responseWithBelowChapsAmount, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.content.toString must not include "You must pay by CHAPS"
      vm.content.toString must include("direct-debit-link")
      vm.content.toString must include("Pay your duty now or later from your")
    }

    "must generate correct content for zero duty amount" in {
      val zeroAmount = BigDecimal(0)
      val responseWithZeroAmount = returnsResponse.copy(
        success = returnsResponse.success.copy(
          totalDutyDue = Some(returnsResponse.success.totalDutyDue.get.copy(totalDue = zeroAmount))
        )
      )

      val vm = ConfirmationViewModel(responseWithZeroAmount, obligation, btaLink, paymentLink, repaymentUrl, Some(paymentDueDate))

      vm.totalDutyAmount mustBe zeroAmount
      vm.content.toString must include("You have nothing to pay for this return period")
      vm.content.toString must not include "direct-debit-link"
    }
  }
}
