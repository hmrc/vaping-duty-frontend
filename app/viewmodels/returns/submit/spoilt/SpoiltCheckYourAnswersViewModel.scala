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

import models.Mode
import models.identifiers.PeriodKey
import models.obligations.Obligation
import models.returns.{DutyRate, SpoiltVolumeByPeriod}
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.Text
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.*
import services.returns.ObligationService
import utils.CurrencyFormatter
import viewmodels.returns.submit.PeriodSelectionHelper
import views.formatters.DateDisplay.*
import viewmodels.returns.VolumeFormatter.formatMl

case class SpoiltCheckYourAnswersViewModel(
                                            declareSpoiltProducts: Option[Boolean],
                                            spoiltEntries: List[SpoiltVolumeByPeriod],
                                            obligations: Seq[Obligation],
                                            periodKey: PeriodKey,
                                            dutyRates: Map[PeriodKey, DutyRate],
                                            totalSpoiltDuty: BigDecimal,
                                            hasAvailablePeriodsToAdd: Boolean,
                                            mode: Mode
                                          ) {

  def hasSpoiltProducts: Boolean = spoiltEntries.nonEmpty

  def formattedTotalSpoiltDuty: String = CurrencyFormatter.currencyFormatWithLeadingSign(-totalSpoiltDuty)

  def summaryCards(using Messages): Seq[SpoiltSummaryCard] =
    SpoiltCheckYourAnswersViewModel.summaryCards(this)
}

object SpoiltCheckYourAnswersViewModel {

  def apply(
             declareSpoiltProducts: Option[Boolean],
             spoiltList: Option[List[SpoiltVolumeByPeriod]],
             obligations: Seq[Obligation],
             periodKey: PeriodKey,
             dutyRates: Map[PeriodKey, DutyRate],
             mode: Mode
           ): SpoiltCheckYourAnswersViewModel = {

    val spoiltEntries = spoiltList.getOrElse(List.empty)

    val totalSpoiltDuty = spoiltEntries.map { entry =>
      dutyRates.get(entry.periodKey).fold(BigDecimal(0))(_.calculateDuty(entry.volume))
    }.sum

    SpoiltCheckYourAnswersViewModel(
      declareSpoiltProducts    = declareSpoiltProducts,
      spoiltEntries            = spoiltEntries,
      obligations              = obligations,
      periodKey                = periodKey,
      dutyRates                = dutyRates,
      totalSpoiltDuty          = totalSpoiltDuty,
      hasAvailablePeriodsToAdd = hasAvailablePeriodsToAdd(obligations, periodKey, spoiltList),
      mode                     = mode
    )
  }

  private def summaryCards(vm: SpoiltCheckYourAnswersViewModel)(using messages: Messages): Seq[SpoiltSummaryCard] =
    vm.declareSpoiltProducts match {
      case Some(false) =>
        Seq(buildNoSpoiltProductsCard(vm.periodKey, vm.mode))
      case _ =>
        vm.spoiltEntries.reverse.map { entry =>
          buildSummaryCard(entry, vm.obligations, vm.periodKey, vm.dutyRates, vm.mode)
        }
    }

  def hasAvailablePeriodsToAdd(
                                obligations: Seq[Obligation],
                                periodKey: PeriodKey,
                                spoiltList: Option[List[SpoiltVolumeByPeriod]]
                              ): Boolean =
    calculateAvailablePeriods(obligations, periodKey, spoiltList.getOrElse(List.empty)).nonEmpty

  private def calculateAvailablePeriods(
                                         obligations: Seq[Obligation],
                                         currentReturnPeriod: PeriodKey,
                                         spoiltEntries: List[SpoiltVolumeByPeriod]
                                       ): Seq[Obligation] = {
    val fulfilledObligations = PeriodSelectionHelper.filterFulfilledWithinThreeYears(obligations)
      .filter(_.periodKey != currentReturnPeriod.toString)

    val existingSpoiltPeriods = spoiltEntries.map(_.periodKey.toString).toSet

    fulfilledObligations
      .filterNot(ob => existingSpoiltPeriods.contains(ob.periodKey))
  }

  private def buildSpoiltUrl(baseUrl: String, currentPeriod: PeriodKey, spoiltPeriod: Option[PeriodKey] = None): String = {
    spoiltPeriod match {
      case Some(period) => s"$baseUrl?period=${currentPeriod.value}&spoiltPeriod=${period.value}"
      case None         => s"$baseUrl?period=${currentPeriod.value}"
    }
  }

  private def buildSummaryCard(
                                entry: SpoiltVolumeByPeriod,
                                obligations: Seq[Obligation],
                                currentPeriodKey: PeriodKey,
                                dutyRates: Map[PeriodKey, DutyRate],
                                mode: Mode
                              )(implicit messages: Messages): SpoiltSummaryCard = {

    // scalafix:off DisableSyntax.throw
    val periodDisplay = ObligationService.requireObligation(entry.periodKey, obligations).fold(throw _, _.periodMonthYear)
    // scalafix:on DisableSyntax.throw
    val dutyAmount = dutyRates.get(entry.periodKey).fold(BigDecimal(0))(_.calculateDuty(entry.volume))

    val rows = Seq(
      buildDeclareSpoiltProductsRow(currentPeriodKey, declared = true, mode),
      buildVolumeRow(entry.volume, entry.periodKey, currentPeriodKey, mode),
      buildDutyRow(dutyAmount)
    )

    val cardActions = Seq(
      ActionItem(
        href = buildSpoiltUrl(
          controllers.returns.submit.spoilt.routes.RemoveSpoiltAdjustmentController.onPageLoad(mode).url,
          currentPeriodKey,
          Some(entry.periodKey)
        ),
        content = Text(messages("site.remove")),
        visuallyHiddenText = Some("")
      )
    )

    SpoiltSummaryCard(
      rows = rows,
      card = Card(
        title = Some(CardTitle(content = Text(periodDisplay))),
        actions = Some(Actions(items = cardActions))
      )
    )
  }

  private def buildNoSpoiltProductsCard(currentPeriodKey: PeriodKey, mode: Mode)(implicit messages: Messages): SpoiltSummaryCard = {
    val row = buildDeclareSpoiltProductsRow(currentPeriodKey, declared = false, mode)

    SpoiltSummaryCard(
      rows = Seq(row),
      card = Card(
        title = Some(CardTitle(content = Text(messages("site.summary"))))
      )
    )
  }

  private def buildDeclareSpoiltProductsRow(currentPeriodKey: PeriodKey, declared: Boolean, mode: Mode)(implicit messages: Messages): SummaryListRow = {
    
    SummaryListRow(
      key = Key(content = Text(messages("returns.declareSpoiltProducts.question"))),
      value = Value(content = Text(messages(if (declared) "site.yes" else "site.no"))),
      actions = Some(Actions(items = Seq(
        ActionItem(
          href = buildSpoiltUrl(
            controllers.returns.submit.spoilt.routes.DeclareSpoiltProductsController.onPageLoad(mode).url,
            currentPeriodKey
          ),
          content = Text(messages("site.change")),
          visuallyHiddenText = Some(messages("returns.declareSpoiltProducts.change.hidden"))
        )
      )))
    )
  }

  private def buildVolumeRow(
                              volume: BigDecimal,
                              spoiltPeriod: PeriodKey,
                              currentPeriodKey: PeriodKey,
                              mode: Mode
                            )(implicit messages: Messages): SummaryListRow = {
    SummaryListRow(
      key = Key(content = Text(messages("returns.spoiltCheckYourAnswers.volume"))),
      value = Value(content = Text(formatMl(volume))),
      actions = Some(Actions(items = Seq(
        ActionItem(
          href = buildSpoiltUrl(
            controllers.returns.submit.spoilt.routes.SpoiltVolumeByPeriodController.onPageLoad(mode).url,
            currentPeriodKey,
            Some(spoiltPeriod)
          ),
          content = Text(messages("site.change")),
          visuallyHiddenText = Some(messages("returns.spoiltCheckYourAnswers.volume.change.hidden"))
        )
      )))
    )
  }

  private def buildDutyRow(dutyAmount: BigDecimal)(implicit messages: Messages): SummaryListRow = {
    SummaryListRow(
      key = Key(content = Text(messages("returns.spoiltCheckYourAnswers.duty"))),
      value = Value(content = Text(CurrencyFormatter.currencyFormatWithLeadingSign(-dutyAmount))),
      actions = None
    )
  }
}