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

import models.identifiers.PeriodKey
import models.payments.{ManageCentralAssessment, OutstandingPayment}
import models.returns.ReturnsConstants
import play.api.http.HttpVerbs.POST
import play.api.i18n.Messages
import play.api.mvc.Call
import uk.gov.hmrc.govukfrontend.views.viewmodels.radios.RadioItem
import utils.{CurrencyFormatter, ReturnsDateUtils}

final case class ManageCentralAssessmentViewModel(
  submitAction: Call,
  periodDisplay: String,
  amount: String,
  radioItems: Seq[RadioItem]
)

object ManageCentralAssessmentViewModel {

  // Returns None when the charge has no period, as the page cannot tell the user which return was missed
  def apply(payment: OutstandingPayment, periodKey: PeriodKey, returnsDateUtils: ReturnsDateUtils)(using messages: Messages): Option[ManageCentralAssessmentViewModel] =
    payment.periodFromDate.map { periodFromDate =>
      ManageCentralAssessmentViewModel(
        submitAction    = Call(
          POST,
          s"${controllers.payments.routes.ManageCentralAssessmentController.onSubmit(payment.chargeReference).url}?${ReturnsConstants.QUERY_PARAM_PERIOD}=${periodKey.value}"
        ),
        periodDisplay   = CentralAssessmentPeriod.display(periodFromDate, returnsDateUtils),
        amount          = CurrencyFormatter.currencyFormat(payment.amountDue),
        radioItems      = ManageCentralAssessment.options
      )
    }
}
