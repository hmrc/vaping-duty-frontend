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

import models.ChargeReference
import models.identifiers.PeriodKey
import models.payments.{ManageCentralAssessment, OutstandingPayment}
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.radios.RadioItem
import utils.{CurrencyFormatter, ReturnsDateUtils}

final case class ManageCentralAssessmentViewModel(
  chargeReference: ChargeReference,
  periodKey: PeriodKey,
  periodDisplay: String,
  amount: String,
  radioItems: Seq[RadioItem]
)

object ManageCentralAssessmentViewModel {

  // Returns None when the charge has no period, as the page cannot tell the user which return was missed
  def apply(payment: OutstandingPayment, periodKey: PeriodKey, returnsDateUtils: ReturnsDateUtils)(using messages: Messages): Option[ManageCentralAssessmentViewModel] =
    payment.periodFromDate.map { periodFromDate =>
      ManageCentralAssessmentViewModel(
        chargeReference = payment.chargeReference,
        periodKey       = periodKey,
        periodDisplay   = s"${returnsDateUtils.getMonthMessage(periodFromDate.getMonth)} ${periodFromDate.getYear}",
        amount          = CurrencyFormatter.currencyFormat(payment.amountDue),
        radioItems      = ManageCentralAssessment.options
      )
    }
}
