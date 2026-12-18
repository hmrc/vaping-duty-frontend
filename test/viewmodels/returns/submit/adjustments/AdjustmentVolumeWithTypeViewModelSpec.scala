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

package viewmodels.returns.submit.adjustments

import base.SpecBase
import models.{CheckMode, NormalMode}
import models.identifiers.PeriodKey

class AdjustmentVolumeWithTypeViewModelSpec extends SpecBase {

  "AdjustmentVolumeWithTypeViewModel" - {

    "must hold the obligation for the adjustment period" in {
      val obligations = Seq(fulfilledObligation(september2025), fulfilledObligation(october2027))
      val vm = AdjustmentVolumeWithTypeViewModel(obligations, periodKey, october2027, NormalMode)

      vm.adjustmentObligation mustBe fulfilledObligation(october2027)
    }

    "must build the POST submit action with the period and adjustment period query params" in {
      val obligations = Seq(fulfilledObligation(october2027))
      val vm = AdjustmentVolumeWithTypeViewModel(obligations, periodKey, october2027, NormalMode)

      vm.submitAction.method mustBe "POST"
      vm.submitAction.url mustBe
        controllers.returns.submit.adjustments.routes.AdjustmentVolumeWithTypeController.onSubmit(NormalMode).url +
          s"?period=${periodKey.value}&adjustmentPeriod=${october2027.value}"
    }

    "must build the submit action for CheckMode" in {
      val obligations = Seq(fulfilledObligation(october2027))
      val vm = AdjustmentVolumeWithTypeViewModel(obligations, periodKey, october2027, CheckMode)

      vm.submitAction.url mustBe
        controllers.returns.submit.adjustments.routes.AdjustmentVolumeWithTypeController.onSubmit(CheckMode).url +
          s"?period=${periodKey.value}&adjustmentPeriod=${october2027.value}"
    }

    "must throw IllegalStateException when no matching obligation is found" in {
      val unknownPeriodKey = PeriodKey("99ZZ")
      val obligations = Seq(fulfilledObligation(october2027))

      val exception = intercept[IllegalStateException] {
        AdjustmentVolumeWithTypeViewModel(obligations, periodKey, unknownPeriodKey, NormalMode)
      }

      exception.getMessage must include("Period key '99ZZ' not found in obligations")
      exception.getMessage must include("Available period keys:")
    }

    "must throw IllegalStateException when obligations list is empty" in {
      val exception = intercept[IllegalStateException] {
        AdjustmentVolumeWithTypeViewModel(Seq.empty, periodKey, october2027, NormalMode)
      }

      exception.getMessage must include(s"Period key '${october2027.value}' not found in obligations")
      exception.getMessage must include("Available period keys: none")
    }
  }
}
