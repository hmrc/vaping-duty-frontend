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

import models.{Mode, NormalMode}
import models.identifiers.PeriodKey
import models.obligations.Obligation
import models.returns.DutyRate
import models.returns.adjustments.{AdjustmentDutyCalculator, AdjustmentEntry, AdjustmentList, AdjustmentType}
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.Text
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.*
import services.returns.ObligationService
import utils.CurrencyFormatter
import viewmodels.returns.submit.PeriodSelectionHelper
import viewmodels.returns.VolumeFormatter.formatMl
import views.formatters.DateDisplay.*

case class AdjustmentCheckYourAnswersViewModel(
                                                declareAdjustment: Option[Boolean],
                                                adjustments: Seq[AdjustmentEntry],
                                                obligations: Seq[Obligation],
                                                periodKey: PeriodKey,
                                                dutyRates: Map[PeriodKey, DutyRate],
                                                totalAdjustment: BigDecimal,
                                                hasAvailablePeriodsToAdd: Boolean,
                                                adjustmentReasonMandatory: Boolean,
                                                mode: Mode
                                              ) {

  def hasAdjustments: Boolean = adjustments.nonEmpty

  def formattedTotalAdjustment: String = CurrencyFormatter.currencyFormatWithLeadingSign(totalAdjustment)

  // Rendered by the view, in the user's language
  def summaryCards(using Messages): Seq[AdjustmentSummaryCard] =
    AdjustmentCheckYourAnswersViewModel.summaryCards(this)
}

object AdjustmentCheckYourAnswersViewModel {

  def apply(
             declareAdjustment: Option[Boolean],
             adjustmentList: Option[AdjustmentList],
             obligations: Seq[Obligation],
             periodKey: PeriodKey,
             dutyRates: Map[PeriodKey, DutyRate],
             mode: Mode = NormalMode
           ): AdjustmentCheckYourAnswersViewModel = {

    val adjustments = adjustmentList.map(_.adjustments).getOrElse(Seq.empty)
    val totals      = AdjustmentDutyCalculator.totals(adjustments, dutyRates)

    AdjustmentCheckYourAnswersViewModel(
      declareAdjustment         = declareAdjustment,
      adjustments               = adjustments,
      obligations               = obligations,
      periodKey                 = periodKey,
      dutyRates                 = dutyRates,
      totalAdjustment           = totals.netAdjustment,
      hasAvailablePeriodsToAdd  = calculateAvailablePeriods(obligations, periodKey, adjustmentList).nonEmpty,
      adjustmentReasonMandatory = totals.reasonMandatory,
      mode                      = mode
    )
  }

  private def summaryCards(vm: AdjustmentCheckYourAnswersViewModel)(using messages: Messages): Seq[AdjustmentSummaryCard] =
    vm.declareAdjustment match {
      case Some(false) =>
        Seq(buildNoAdjustmentCard(vm.periodKey, vm.mode))
      case Some(true) if vm.adjustments.isEmpty =>
        Seq.empty
      case _ =>
        vm.adjustments.reverse.map { adjustment =>
          buildSummaryCard(adjustment, vm.obligations, vm.periodKey, vm.dutyRates, vm.mode)
        }
    }

  private def calculateAvailablePeriods(
                                         obligations: Seq[Obligation],
                                         currentReturnPeriod: PeriodKey,
                                         adjustmentList: Option[AdjustmentList]
                                       ): Seq[Obligation] = {
    val fulfilledObligations = PeriodSelectionHelper.filterFulfilledWithinThreeYears(obligations)
      .filter(_.periodKey != currentReturnPeriod.toString)

    val existingAdjustmentPeriods = adjustmentList
      .map(_.adjustments.map(_.period.toString).toSet)
      .getOrElse(Set.empty)

    fulfilledObligations
      .filterNot(ob => existingAdjustmentPeriods.contains(ob.periodKey))
  }

  private def buildAdjustmentUrl(baseUrl: String, currentPeriod: PeriodKey, adjustmentPeriod: Option[PeriodKey] = None): String = {
    adjustmentPeriod match {
      case Some(adjPeriod) => s"$baseUrl?period=${currentPeriod.value}&adjustmentPeriod=${adjPeriod.value}"
      case None => s"$baseUrl?period=${currentPeriod.value}"
    }
  }

  private def buildSummaryCard(
                                adjustment: AdjustmentEntry,
                                obligations: Seq[Obligation],
                                currentPeriodKey: PeriodKey,
                                dutyRates: Map[PeriodKey, DutyRate],
                                mode: Mode
                              )(implicit messages: Messages): AdjustmentSummaryCard = {

    val periodDisplay = cardTitle(adjustment.period, obligations)
    val dutyAmount = dutyRates.get(adjustment.period).map(_.calculateDuty(adjustment.volumeInMl)).getOrElse(BigDecimal(0))

    val rows = Seq(
      buildDeclareAdjustmentRow(currentPeriodKey, declaredAdjustment = true, mode),
      buildTypeRow(adjustment.adjustmentType),
      buildVolumeRow(adjustment.volumeInMl, adjustment.adjustmentType, adjustment.period, currentPeriodKey, mode),
      buildDutyRow(dutyAmount, adjustment.adjustmentType)
    )

    val cardActions = Seq(
      ActionItem(
        href = buildAdjustmentUrl(
          controllers.returns.submit.adjustments.routes.RemoveAdjustmentController.onPageLoad(mode).url,
          currentPeriodKey,
          Some(adjustment.period)
        ),
        content = Text(messages("site.remove")),
        visuallyHiddenText = Some("")
      )
    )

    AdjustmentSummaryCard(
      rows = rows,
      card = Card(
        title = Some(CardTitle(content = Text(periodDisplay))),
        actions = Some(Actions(items = cardActions))
      )
    )
  }

  private def buildNoAdjustmentCard(currentPeriodKey: PeriodKey, mode: Mode)(implicit messages: Messages): AdjustmentSummaryCard = {
    val row = buildDeclareAdjustmentRow(currentPeriodKey, declaredAdjustment = false, mode)

    AdjustmentSummaryCard(
      rows = Seq(row),
      card = Card(
        title = Some(CardTitle(content = Text(messages("site.summary"))))
      )
    )
  }

  private def buildDeclareAdjustmentRow(currentPeriodKey: PeriodKey, declaredAdjustment: Boolean, mode: Mode)(implicit messages: Messages): SummaryListRow = {
    SummaryListRow(
      key = Key(content = Text(messages("returns.declareAdjustmentQuestion.checkYourAnswersLabel"))),
      value = Value(content = Text(messages(if (declaredAdjustment) "site.yes" else "site.no"))),
      actions = Some(Actions(items = Seq(
        ActionItem(
          href = buildAdjustmentUrl(
            controllers.returns.submit.adjustments.routes.DeclareAdjustmentQuestionController.onPageLoad(mode).url,
            currentPeriodKey
          ),
          content = Text(messages("site.change")),
          visuallyHiddenText = Some(messages("returns.declareAdjustmentQuestion.change.hidden"))
        )
      )))
    )
  }

  private def buildTypeRow(
                            adjustmentType: AdjustmentType,
                          )(implicit messages: Messages): SummaryListRow = {
    val typeText = adjustmentType match {
      case AdjustmentType.UnderDeclared => messages("returns.adjustmentCheckYourAnswers.type.underDeclared")
      case AdjustmentType.OverDeclared => messages("returns.adjustmentCheckYourAnswers.type.overDeclared")
    }

    SummaryListRow(
      key = Key(content = Text(messages("returns.adjustmentCheckYourAnswers.type"))),
      value = Value(content = Text(typeText)),
      actions = None
    )
  }

  private def buildVolumeRow(
                              volume: BigDecimal,
                              adjustmentType: AdjustmentType,
                              adjustmentPeriod: PeriodKey,
                              currentPeriodKey: PeriodKey,
                              mode: Mode
                            )(implicit messages: Messages): SummaryListRow = {
    val volumeKey = adjustmentType match {
      case AdjustmentType.UnderDeclared => messages("returns.adjustmentCheckYourAnswers.volume.underDeclared")
      case AdjustmentType.OverDeclared => messages("returns.adjustmentCheckYourAnswers.volume.overDeclared")
    }
    val volumeKeyHidden = adjustmentType match {
      case AdjustmentType.UnderDeclared => messages("returns.adjustmentCheckYourAnswers.volume.change.hidden.underDeclared")
      case AdjustmentType.OverDeclared => messages("returns.adjustmentCheckYourAnswers.volume.change.hidden.overDeclared")
    }

    SummaryListRow(
      key = Key(content = Text(volumeKey)),
      value = Value(content = Text(formatMl(volume))),
      actions = Some(Actions(items = Seq(
        ActionItem(
          href = buildAdjustmentUrl(
            controllers.returns.submit.adjustments.routes.AdjustmentVolumeWithTypeController.onPageLoad(mode).url,
            currentPeriodKey,
            Some(adjustmentPeriod)
          ),
          content = Text(messages("site.change")),
          visuallyHiddenText = Some(volumeKeyHidden)
        )
      )))
    )
  }

  private def buildDutyRow(dutyAmount: BigDecimal, adjustmentType: AdjustmentType)(implicit messages: Messages): SummaryListRow = {
    val signedAmount = adjustmentType match {
      case AdjustmentType.OverDeclared => -dutyAmount
      case AdjustmentType.UnderDeclared => dutyAmount
    }

    SummaryListRow(
      key = Key(content = Text(messages("returns.adjustmentCheckYourAnswers.duty"))),
      value = Value(content = Text(CurrencyFormatter.currencyFormatWithLeadingSign(signedAmount))),
      actions = None
    )
  }

  // scalafix:off DisableSyntax.throw
  private def cardTitle(periodKey: PeriodKey, obligations: Seq[Obligation])(implicit messages: Messages): String =
    ObligationService.requireObligation(periodKey, obligations).fold(throw _, _.periodMonthYear)
  // scalafix:on DisableSyntax.throw

}