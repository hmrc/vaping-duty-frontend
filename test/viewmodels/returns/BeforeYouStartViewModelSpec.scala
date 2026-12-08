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

package viewmodels.returns

import base.{SpecBase, UnitSpec}
import models.identifiers.PeriodKey
import models.returns.AdjustmentsEligibility
import viewmodels.returns.submit.BeforeYouStartViewModel

class BeforeYouStartViewModelSpec extends SpecBase with UnitSpec {

  "BeforeYouStartViewModel" - {

    "when user has fulfilled returns" - {
      val obligationsWithFulfilled = Seq(
        openObligation(december2027),
        openObligation(november2027),
        fulfilledObligation(october2027)
      )

      "return the obligation for the period key, eligible for adjustments" in {
        BeforeYouStartViewModel(obligationsWithFulfilled, november2027) mustBe
          Some(BeforeYouStartViewModel(openObligation(november2027), AdjustmentsEligibility.Eligible))
      }
    }

    "when user has no fulfilled returns" - {
      val obligationsWithoutFulfilled = Seq(openObligation(december2027))

      "return the obligation for the period key, not eligible for adjustments" in {
        BeforeYouStartViewModel(obligationsWithoutFulfilled, december2027) mustBe
          Some(BeforeYouStartViewModel(openObligation(december2027), AdjustmentsEligibility.NotEligible))
      }
    }

    "when obligation for period key is not found" - {
      "return None" in {
        BeforeYouStartViewModel(Seq(openObligation(december2027)), PeriodKey("99ZZ")) mustBe None
      }
    }
  }
}
