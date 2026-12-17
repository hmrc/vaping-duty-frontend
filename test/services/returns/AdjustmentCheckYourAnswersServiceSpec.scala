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
import models.obligations.Obligation
import models.returns.DutyRate
import models.returns.adjustments.{AdjustmentEntry, AdjustmentList, AdjustmentType}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar

import viewmodels.returns.submit.adjustments.{AdjustmentCheckYourAnswersViewModel, RemoveAdjustmentViewModel}

import scala.concurrent.Future

class AdjustmentCheckYourAnswersServiceSpec extends SpecBase with MockitoSugar with ObligationsBuilders {

  private val mockObligationService: ObligationService = mock[ObligationService]
  private val mockDutyRateService: DutyRateService = mock[DutyRateService]
  private val mockSessionRepository: ReturnsUserAnswersService = mock[ReturnsUserAnswersService]

  private val service = new AdjustmentCheckYourAnswersService(
    mockObligationService,
    mockDutyRateService,
    mockSessionRepository
  )

  private val vpdId = VpdId("XMVPD0000000123")
  private val adjustmentPeriodKey = PeriodKey("24KB")

  private val TEN_POUNDS_PER_10ML = DutyRate(1000)

  "isReasonMandatory" - {

    "must return true when under-declaration duty exceeds threshold" in {
      val adjustmentList = AdjustmentList(Seq(
        underDeclaredAdjustment(february2024, ml(50000))
      ))
      val userAnswers = returnsUserAnswers.set(pages.returns.adjustments.AdjustmentListPage, adjustmentList).success.value

      stubObligations(Seq(openObligation(february2024)))
      when(mockDutyRateService.getDutyRatesForPeriods(any(), any()))
        .thenReturn(Map(february2024 -> TEN_POUNDS_PER_10ML))

      val result = service.isReasonMandatory(userAnswers, vpdId).futureValue

      result mustBe true
    }

    "must return true when over-declaration duty exceeds threshold" in {
      val adjustmentList = AdjustmentList(Seq(
        overDeclaredAdjustment(february2024, ml(50000))
      ))
      val userAnswers = returnsUserAnswers.set(pages.returns.adjustments.AdjustmentListPage, adjustmentList).success.value

      stubObligations(Seq(openObligation(february2024)))
      when(mockDutyRateService.getDutyRatesForPeriods(any(), any()))
        .thenReturn(Map(february2024 -> TEN_POUNDS_PER_10ML))

      val result = service.isReasonMandatory(userAnswers, vpdId).futureValue

      result mustBe true
    }

    "must return false when duty is below threshold" in {
      val adjustmentList = AdjustmentList(Seq(
        underDeclaredAdjustment(february2024, ml(100))
      ))
      val userAnswers = returnsUserAnswers.set(pages.returns.adjustments.AdjustmentListPage, adjustmentList).success.value

      stubObligations(Seq(openObligation(february2024)))
      when(mockDutyRateService.getDutyRatesForPeriods(any(), any()))
        .thenReturn(Map(february2024 -> TEN_POUNDS_PER_10ML))

      val result = service.isReasonMandatory(userAnswers, vpdId).futureValue

      result mustBe false
    }

    "must return false when no adjustments exist" in {
      val userAnswers = returnsUserAnswers

      val result = service.isReasonMandatory(userAnswers, vpdId).futureValue

      result mustBe false
    }
  }

  "buildViewModel" - {

    "must build the view model from the obligations and the duty rate for each adjustment period" in {
      val adjustmentPeriodKey2 = PeriodKey("24KC")
      val allObligations = Seq(openObligation(adjustmentPeriodKey), openObligation(adjustmentPeriodKey2))
      val dutyRates = Map(adjustmentPeriodKey -> TEN_POUNDS_PER_10ML, adjustmentPeriodKey2 -> TEN_POUNDS_PER_10ML)
      val adjustmentList = AdjustmentList(Seq(
        underDeclaredAdjustment(adjustmentPeriodKey, ml(1000)),
        overDeclaredAdjustment(adjustmentPeriodKey2, ml(500)),
        overDeclaredAdjustment(adjustmentPeriodKey, ml(200))
      ))

      stubObligations(allObligations)
      when(mockDutyRateService.getDutyRatesForPeriods(eqTo(Seq(adjustmentPeriodKey, adjustmentPeriodKey2)), eqTo(allObligations)))
        .thenReturn(dutyRates)

      service.buildViewModel(Some(true), Some(adjustmentList), january2024, vpdId).futureValue mustBe
        AdjustmentCheckYourAnswersViewModel(Some(true), Some(adjustmentList), allObligations, january2024, dutyRates)
    }

    "must ask for no duty rates when there is no adjustment list" in {
      val allObligations = Seq(openObligation(january2024))

      stubObligations(allObligations)
      when(mockDutyRateService.getDutyRatesForPeriods(eqTo(Seq.empty), eqTo(allObligations)))
        .thenReturn(Map.empty[PeriodKey, DutyRate])

      service.buildViewModel(Some(false), None, january2024, vpdId).futureValue mustBe
        AdjustmentCheckYourAnswersViewModel(Some(false), None, allObligations, january2024, Map.empty)
    }
  }

  "buildRemoveViewModel" - {

    "must return the entry, its obligation and its duty rate when both are found" in {
      val entry = overDeclaredAdjustment(february2024, ml(1000))
      val obligationForEntry = openObligation(february2024)

      stubObligations(Seq(openObligation(january2024), obligationForEntry))
      when(mockDutyRateService.getDutyRateForDate(eqTo(obligationForEntry.iCFromDate)))
        .thenReturn(TEN_POUNDS_PER_10ML)

      service.buildRemoveViewModel(Some(AdjustmentList(Seq(entry))), february2024, vpdId).futureValue mustBe
        Some(RemoveAdjustmentViewModel(entry, obligationForEntry, TEN_POUNDS_PER_10ML))
    }

    "must return None when the entry is not in the adjustment list" in {
      stubObligations(Seq(openObligation(january2024)))

      service.buildRemoveViewModel(Some(AdjustmentList(Seq.empty)), february2024, vpdId).futureValue mustBe None
    }

    "must return None when no obligation exists for the entry's period" in {
      stubObligations(Seq.empty)

      service.buildRemoveViewModel(Some(AdjustmentList(Seq(underDeclaredAdjustment(february2024, ml(1000))))), february2024, vpdId).futureValue mustBe None
    }
  }

  private def stubObligations(allObligations: Seq[Obligation]): Unit =
    when(mockObligationService.getObligations(eqTo(vpdId))(using any()))
      .thenReturn(Future.successful(allObligations))

  private def overDeclaredAdjustment(period: PeriodKey, volumeInMl: BigDecimal): AdjustmentEntry =
    AdjustmentEntry(
      period = period,
      adjustmentType = AdjustmentType.OverDeclared,
      volumeInMl = volumeInMl
    )

  private def underDeclaredAdjustment(period: PeriodKey, volumeInMl: BigDecimal): AdjustmentEntry =
    AdjustmentEntry(
      period = period,
      adjustmentType = AdjustmentType.UnderDeclared,
      volumeInMl = volumeInMl
    )

  private def ml(volume: Int): BigDecimal = BigDecimal(volume)

  "shouldRedirectToReasonPage" - {

    "must return true when adjustmentReasonMandatory is true" in {
      val userAnswers = returnsUserAnswers

      val result = service.shouldRedirectToReasonPage(userAnswers, adjustmentReasonMandatory = true)

      result mustBe true
    }

    "must return true when adjustmentReasonMandatory is true even if reason already exists" in {
      val userAnswers = returnsUserAnswers
        .set(pages.returns.adjustments.AdjustmentReasonPage, "Test reason").success.value

      val result = service.shouldRedirectToReasonPage(userAnswers, adjustmentReasonMandatory = true)

      result mustBe true
    }

    "must return false when adjustmentReasonMandatory is false" in {
      val userAnswers = returnsUserAnswers

      val result = service.shouldRedirectToReasonPage(userAnswers, adjustmentReasonMandatory = false)

      result mustBe false
    }
  }

  "cleanupReasonIfNotRequired" - {

    "must remove reason when not mandatory and present" in {
      val userAnswers = returnsUserAnswers
        .set(pages.returns.adjustments.AdjustmentReasonPage, "Test reason").success.value

      val result = service.cleanupReasonIfNotRequired(userAnswers, adjustmentReasonMandatory = false).success.value

      result.get(pages.returns.adjustments.AdjustmentReasonPage) mustBe None
    }

    "must keep reason when mandatory and present" in {
      val userAnswers = returnsUserAnswers
        .set(pages.returns.adjustments.AdjustmentReasonPage, "Test reason").success.value

      val result = service.cleanupReasonIfNotRequired(userAnswers, adjustmentReasonMandatory = true).success.value

      result.get(pages.returns.adjustments.AdjustmentReasonPage) mustBe Some("Test reason")
    }

    "must not change user answers when reason not present and not mandatory" in {
      val userAnswers = returnsUserAnswers

      val result = service.cleanupReasonIfNotRequired(userAnswers, adjustmentReasonMandatory = false).success.value

      result mustBe userAnswers
    }

    "must not change user answers when reason not present and mandatory" in {
      val userAnswers = returnsUserAnswers

      val result = service.cleanupReasonIfNotRequired(userAnswers, adjustmentReasonMandatory = true).success.value

      result mustBe userAnswers
    }
  }
}
