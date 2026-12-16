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

package viewmodels.returns.submit.spoilt

import base.SpecBase
import models.returns.{PeriodDisplay, SpoiltVolumeByPeriod}

class RemoveSpoiltAdjustmentViewModelSpec extends SpecBase {

  private val entry = SpoiltVolumeByPeriod(volume = BigDecimal("1000"), periodKey = october2027)

  "RemoveSpoiltAdjustmentViewModel" - {

    "must display the month and year of the entry's period" in {
      val obligations = Seq(fulfilledObligation(november2027), fulfilledObligation(october2027))

      val vm = RemoveSpoiltAdjustmentViewModel(entry, obligations, returnsDateUtils)

      vm.periodDisplay mustBe PeriodDisplay("October", "2027")
      vm.periodDisplay.formatted mustBe "October 2027"
    }

    "must throw IllegalStateException when the entry's period is not in the obligations" in {
      val obligations = Seq(fulfilledObligation(november2027))

      val exception = intercept[IllegalStateException] {
        RemoveSpoiltAdjustmentViewModel(entry, obligations, returnsDateUtils)
      }

      exception.getMessage must include(s"Period key '${october2027.value}' not found in obligations")
    }
  }
}
