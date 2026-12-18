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
import models.NormalMode
import models.identifiers.PeriodKey
import models.returns.{DutyRate, SpoiltVolumeByPeriod}
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.Text

class SpoiltCheckYourAnswersViewModelSpec extends SpecBase {

  val dutyRate = DutyRate(3000)
  val dutyRatesMap: Map[PeriodKey, DutyRate] = Map(october2027 -> dutyRate)

  "SpoiltCheckYourAnswersViewModel" - {

    "must create view model with correct summary cards for a declared spoilt entry" in {
      val entry = SpoiltVolumeByPeriod(volume = BigDecimal("100.0"), periodKey = october2027)
      val obligations = Seq(fulfilledObligation(october2027))

      val vm = SpoiltCheckYourAnswersViewModel(
        Some(true),
        Some(List(entry)),
        obligations,
        periodKey,
        dutyRatesMap,
        returnsDateUtils,
        mode = NormalMode
      )

      vm.hasSpoiltProducts mustBe true
      vm.summaryCards.size mustBe 1
      vm.summaryCards.head.rows.size mustBe 3
    }

    "must calculate correct total spoilt duty" in {
      val entry = SpoiltVolumeByPeriod(volume = BigDecimal("1000.0"), periodKey = october2027)
      val obligations = Seq(fulfilledObligation(october2027))

      val vm = SpoiltCheckYourAnswersViewModel(
        Some(true),
        Some(List(entry)),
        obligations,
        periodKey,
        dutyRatesMap,
        returnsDateUtils,
        mode = NormalMode
      )

      vm.totalSpoiltDuty mustBe BigDecimal("3000.00")
      vm.formattedTotalSpoiltDuty mustBe "-£3,000"
    }

    "must always show the per-card Duty row as a negative amount" in {
      val entry = SpoiltVolumeByPeriod(volume = BigDecimal("1000.0"), periodKey = october2027)
      val obligations = Seq(fulfilledObligation(october2027))

      val vm = SpoiltCheckYourAnswersViewModel(
        Some(true),
        Some(List(entry)),
        obligations,
        periodKey,
        dutyRatesMap,
        returnsDateUtils,
        mode = NormalMode
      )

      val dutyRow = vm.summaryCards.head.rows.find(_.key.content == Text("Duty due")).value
      dutyRow.value.content mustBe Text("-£3,000")
    }

    "must format the volume with commas" in {
      val entry = SpoiltVolumeByPeriod(volume = BigDecimal("1000000"), periodKey = october2027)
      val obligations = Seq(fulfilledObligation(october2027))

      val vm = SpoiltCheckYourAnswersViewModel(
        Some(true),
        Some(List(entry)),
        obligations,
        periodKey,
        dutyRatesMap,
        returnsDateUtils,
        mode = NormalMode
      )

      val volumeRow = vm.summaryCards.head.rows.find(_.key.content == Text("Total millilitres of declared vaping products")).value
      volumeRow.value.content mustBe Text("1,000,000 ml")
    }

    "must handle no spoilt products declared" in {
      val obligations = Seq(fulfilledObligation(october2027))

      val vm = SpoiltCheckYourAnswersViewModel(
        Some(false),
        None,
        obligations,
        periodKey,
        dutyRatesMap,
        returnsDateUtils,
        mode = NormalMode
      )

      vm.hasSpoiltProducts mustBe false
      vm.summaryCards.size mustBe 1
      vm.summaryCards.head.rows.size mustBe 1
      vm.totalSpoiltDuty mustBe BigDecimal("0")
    }

    "must handle an empty spoilt list" in {
      val obligations = Seq(fulfilledObligation(october2027))

      val vm = SpoiltCheckYourAnswersViewModel(
        Some(true),
        Some(List.empty),
        obligations,
        periodKey,
        dutyRatesMap,
        returnsDateUtils,
        mode = NormalMode
      )

      vm.hasSpoiltProducts mustBe false
      vm.summaryCards.size mustBe 0
      vm.totalSpoiltDuty mustBe BigDecimal("0")
    }
  }

  "hasAvailablePeriodsToAdd" - {

    "must return true when a fulfilled period is not in the spoilt list" in {
      val obligations = Seq(fulfilledObligation(october2027), fulfilledObligation(december2027))
      val spoiltList = Some(List(SpoiltVolumeByPeriod(volume = BigDecimal("100.0"), periodKey = october2027)))

      SpoiltCheckYourAnswersViewModel.hasAvailablePeriodsToAdd(obligations, periodKey, spoiltList) mustBe true
    }

    "must return false when every fulfilled period is already in the spoilt list" in {
      val obligations = Seq(fulfilledObligation(october2027))
      val spoiltList = Some(List(SpoiltVolumeByPeriod(volume = BigDecimal("100.0"), periodKey = october2027)))

      SpoiltCheckYourAnswersViewModel.hasAvailablePeriodsToAdd(obligations, periodKey, spoiltList) mustBe false
    }
  }
}
