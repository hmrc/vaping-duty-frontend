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

package services.returns

import base.SpecBase
import builders.ObligationsBuilders
import models.identifiers.{PeriodKey, VpdId}
import models.NormalMode
import models.returns.{DutyRate, SpoiltVolumeByPeriod}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar

import viewmodels.returns.submit.spoilt.{RemoveSpoiltAdjustmentViewModel, SpoiltCheckYourAnswersViewModel}

import scala.concurrent.Future

class SpoiltCheckYourAnswersServiceSpec extends SpecBase with MockitoSugar with ObligationsBuilders {

  private val mockObligationService: ObligationService = mock[ObligationService]
  private val mockDutyRateService: DutyRateService = mock[DutyRateService]
  private val mockSessionRepository: ReturnsUserAnswersService = mock[ReturnsUserAnswersService]

  private val service = new SpoiltCheckYourAnswersService(
    mockObligationService,
    mockDutyRateService,
    mockSessionRepository
  )

  private val vpdId = VpdId("XMVPD0000000123")
  private val periodKey = PeriodKey("24KA")
  private val spoiltPeriodKey = PeriodKey("24KB")

  private val obligations = Seq(
    openObligation(periodKey)
  )

  private val TEN_POUNDS_PER_10ML = DutyRate(1000)

  "buildViewModel" - {

    "must build the view model from the obligations and the duty rate for each spoilt period" in {
      val spoiltPeriodKey2 = PeriodKey("24KC")
      val spoiltList = List(
        SpoiltVolumeByPeriod(volume = BigDecimal(1000), periodKey = spoiltPeriodKey),
        SpoiltVolumeByPeriod(volume = BigDecimal(500), periodKey = spoiltPeriodKey2),
        SpoiltVolumeByPeriod(volume = BigDecimal(200), periodKey = spoiltPeriodKey)
      )
      val allObligations = Seq(openObligation(spoiltPeriodKey), openObligation(spoiltPeriodKey2))
      val dutyRates = Map(spoiltPeriodKey -> TEN_POUNDS_PER_10ML, spoiltPeriodKey2 -> TEN_POUNDS_PER_10ML)

      when(mockObligationService.getObligations(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(allObligations))
      when(mockDutyRateService.getDutyRatesForPeriods(eqTo(List(spoiltPeriodKey, spoiltPeriodKey2)), eqTo(allObligations)))
        .thenReturn(dutyRates)

      service.buildViewModel(Some(true), Some(spoiltList), periodKey, vpdId, NormalMode).futureValue mustBe
        SpoiltCheckYourAnswersViewModel(Some(true), Some(spoiltList), allObligations, periodKey, dutyRates, NormalMode)
    }

    "must ask for no duty rates when there is no spoilt list" in {
      when(mockObligationService.getObligations(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(obligations))
      when(mockDutyRateService.getDutyRatesForPeriods(eqTo(List.empty), eqTo(obligations)))
        .thenReturn(Map.empty[PeriodKey, DutyRate])

      service.buildViewModel(Some(false), None, periodKey, vpdId, NormalMode).futureValue mustBe
        SpoiltCheckYourAnswersViewModel(Some(false), None, obligations, periodKey, Map.empty, NormalMode)
    }
  }

  "buildRemoveViewModel" - {

    "must return the entry, its obligation and its duty rate when both are found" in {
      val spoiltEntry = SpoiltVolumeByPeriod(volume = BigDecimal(1000), periodKey = spoiltPeriodKey)
      val obligationForSpoilt = openObligation(spoiltPeriodKey)

      when(mockObligationService.getObligations(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(Seq(openObligation(periodKey), obligationForSpoilt)))
      when(mockDutyRateService.getDutyRateForDate(eqTo(obligationForSpoilt.iCFromDate)))
        .thenReturn(TEN_POUNDS_PER_10ML)

      service.buildRemoveViewModel(Some(List(spoiltEntry)), spoiltPeriodKey, vpdId).futureValue mustBe
        Some(RemoveSpoiltAdjustmentViewModel(spoiltEntry, obligationForSpoilt, TEN_POUNDS_PER_10ML))
    }

    "must return None when the entry is not in the spoilt list" in {
      when(mockObligationService.getObligations(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(obligations))

      service.buildRemoveViewModel(Some(List.empty), spoiltPeriodKey, vpdId).futureValue mustBe None
    }

    "must return None when no obligation exists for the entry's period" in {
      val spoiltEntry = SpoiltVolumeByPeriod(volume = BigDecimal(1000), periodKey = spoiltPeriodKey)

      when(mockObligationService.getObligations(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(Seq.empty))

      service.buildRemoveViewModel(Some(List(spoiltEntry)), spoiltPeriodKey, vpdId).futureValue mustBe None
    }
  }

  "hasAvailablePeriodsToAdd" - {

    "must return true when a fulfilled period has not yet been declared as spoilt" in {
      when(mockObligationService.getObligations(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(Seq(fulfilledObligation(spoiltPeriodKey))))

      val result = service.hasAvailablePeriodsToAdd(
        spoiltList = None,
        periodKey = periodKey,
        vpdId = vpdId
      ).futureValue

      result mustBe true
    }

    "must return false when every fulfilled period has already been declared as spoilt" in {
      when(mockObligationService.getObligations(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(Seq(fulfilledObligation(spoiltPeriodKey))))

      val result = service.hasAvailablePeriodsToAdd(
        spoiltList = Some(List(SpoiltVolumeByPeriod(volume = BigDecimal(1000), periodKey = spoiltPeriodKey))),
        periodKey = periodKey,
        vpdId = vpdId
      ).futureValue

      result mustBe false
    }
  }
}
