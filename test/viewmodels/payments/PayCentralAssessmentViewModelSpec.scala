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
package viewmodels.payments

import base.SpecBase

class PayCentralAssessmentViewModelSpec extends SpecBase {

  private val EXPECTED_PERIOD_DISPLAY = "November 2026"

  "PayCentralAssessmentViewModel" - {

    "must build the view model from a central assessment with a period" in {
      PayCentralAssessmentViewModel(testCentralAssessmentPayment, returnsDateUtils) mustBe Some(PayCentralAssessmentViewModel(
        periodDisplay = EXPECTED_PERIOD_DISPLAY,
        payNowUrl     = controllers.payments.routes.StartPaymentController.startPayment(testCentralAssessmentPayment.chargeReference).url
      ))
    }

    "must return None when the central assessment has no period" in {
      PayCentralAssessmentViewModel(testCentralAssessmentPayment.copy(periodFromDate = None), returnsDateUtils) mustBe None
    }
  }
}
