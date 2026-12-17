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
import models.payments.{CentralAssessmentForPeriod, ManageCentralAssessment}
import models.returns.ReturnsConstants
import play.api.http.HttpVerbs.POST
import play.api.i18n.Messages
import play.api.mvc.Call
import uk.gov.hmrc.govukfrontend.views.Aliases.Text
import uk.gov.hmrc.govukfrontend.views.viewmodels.radios.RadioItem

import java.time.LocalDate

final case class ManageCentralAssessmentViewModel(
  submitAction: Call,
  periodFromDate: LocalDate,
  amount: BigDecimal
) {

  def radioItems(using messages: Messages): Seq[RadioItem] =
    ManageCentralAssessment.values.zipWithIndex.map { case (value, index) =>
      RadioItem(
        content = Text(messages(s"${ManageCentralAssessmentViewModel.MESSAGE_KEY_PREFIX}.${value.toString}")),
        value   = Some(value.toString),
        id      = Some(s"${ManageCentralAssessmentViewModel.RADIO_ID_PREFIX}$index")
      )
    }
}

object ManageCentralAssessmentViewModel {

  private val MESSAGE_KEY_PREFIX = "payments.manageCentralAssessment"
  private val RADIO_ID_PREFIX    = "value_"

  def apply(centralAssessment: CentralAssessmentForPeriod, periodKey: PeriodKey): ManageCentralAssessmentViewModel =
    ManageCentralAssessmentViewModel(
      submitAction   = Call(
        POST,
        s"${controllers.payments.routes.ManageCentralAssessmentController.onSubmit(centralAssessment.payment.chargeReference).url}?${ReturnsConstants.QUERY_PARAM_PERIOD}=${periodKey.value}"
      ),
      periodFromDate = centralAssessment.periodFromDate,
      amount         = centralAssessment.payment.amountDue
    )
}
