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

package viewmodels.returns.view

import models.ChargeReference
import models.obligations.Obligation
import models.returns.ConvertToMl
import models.returns.view.*
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.*
<<<<<<< HEAD
import utils.{CurrencyFormatter, ReturnsDateUtils}
import viewmodels.returns.VolumeFormatter.formatMl
=======
import utils.CurrencyFormatter
>>>>>>> 691ff3b1 ([VPD-2191] tidy up of return date utils)

import java.time.{Instant, LocalDate, ZoneId}

case class ViewIndividualReturnViewModel(
                                          chargeReference: Option[ChargeReference],
                                          hasVapingProductsDeclaration: Boolean,
                                          amountProducedLiquid: Option[String],
                                          dutyDue: Option[String],
                                          totalDutySpoiltProducts: String,
                                          periodFrom: LocalDate,
                                          submittedOn: LocalDate,
                                          dutyRate: Option[String],
                                          personalDetailsSummaryList: SummaryList,
                                          dutyDeclarationSummaryList: Option[SummaryList],
                                          spoiltSummaryLists: Seq[SummaryList],
                                          adjustmentsSummaryLists: Seq[SummaryList],
                                          totalDutySummaryList: SummaryList,
                                          dutySuspenseSummaryList: Option[SummaryList]
                                         )

object ViewIndividualReturnViewModel extends CurrencyFormatter {

  def apply(
             returnsData: ReturnDisplayResponse,
             obligations: Seq[Obligation]
           )(using messages: Messages): ViewIndividualReturnViewModel = {

    val zeroValue = BigDecimal("0")
    val success = returnsData.success

    val dutyRateValue = returnsData.success.vapingProductsProduced
      .flatMap(_.returns.headOption)
      .map(_.dutyRate)

    val dutyRateFormatted = dutyRateValue
      .map(currencyFormatInTable)

    val chargeRef = success.chargeDetails
      .flatMap(_.chargeReference)

    val vapingProducts = success.vapingProductsProduced

    val hasDeclaration = vapingProducts
      .exists(vp => vp.returns.nonEmpty)

    val (amountProduced, dutyDueAmount) = vapingProducts match {
      case Some(vp) if vp.returns.nonEmpty =>
        val regularReturn = vp.returns.head
        (Some(formatMl(ConvertToMl(regularReturn.amountProducedLiquid).toMl)), Some(currencyFormatInTable(regularReturn.dutyDue)))
      case _ =>
        (None, None)
    }

    val totalDutySpoiltProducts = success.totalDutyDue
      .fold(currencyFormatInTable(zeroValue)) { td =>
        val formatted = currencyFormatInTable(td.totalDutySpoiltProduct)
        if (td.totalDutySpoiltProduct == zeroValue) formatted
        else formatted.replace("£", "-£")
      }

    val periodFrom = success.chargeDetails.fold(LocalDate.now())(_.periodFrom)

    val receiptDate = success.chargeDetails.fold(Instant.now())(_.receiptDate)
    val submittedOn = LocalDate.ofInstant(receiptDate, ZoneId.systemDefault())

    val personalDetails = PersonalDetailsSectionBuilder(success.declaration).build()
    val dutyDeclaration = DutyDeclarationSectionBuilder(hasDeclaration, amountProduced, dutyDueAmount).build()
    val spoiltLists = SpoiltProductSectionBuilder(success.spoiltProduct, totalDutySpoiltProducts, obligations).build()
    val adjustmentsLists = AdjustmentsSectionBuilder(success.overDeclaration, success.underDeclaration, obligations).build()
    val dutySuspenseSummary = DutySuspenseSectionBuilder(success.otherOptions).build()
    val totalDutySummary = TotalDutySectionBuilder(success.totalDutyDue).build()

    ViewIndividualReturnViewModel(
      chargeReference = chargeRef,
      hasVapingProductsDeclaration = hasDeclaration,
      amountProducedLiquid = amountProduced,
      dutyDue = dutyDueAmount,
      totalDutySpoiltProducts = totalDutySpoiltProducts,
      periodFrom = periodFrom,
      submittedOn = submittedOn,
      dutyRate = dutyRateFormatted,
      personalDetailsSummaryList = personalDetails,
      dutyDeclarationSummaryList = dutyDeclaration,
      spoiltSummaryLists = spoiltLists,
      adjustmentsSummaryLists = adjustmentsLists,
      totalDutySummaryList = totalDutySummary,
      dutySuspenseSummaryList = dutySuspenseSummary
    )
  }
}
