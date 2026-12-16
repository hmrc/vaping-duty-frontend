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

import models.obligations.Obligation
import models.returns.PeriodDisplay
import models.returns.adjustments.AdjustmentEntry
import play.api.i18n.Messages
import utils.ReturnsDateUtils

case class RemoveAdjustmentViewModel(periodDisplay: PeriodDisplay)

object RemoveAdjustmentViewModel {

  def apply(
             entry: AdjustmentEntry,
             obligations: Seq[Obligation],
             returnsDateUtils: ReturnsDateUtils
           )(implicit messages: Messages): RemoveAdjustmentViewModel = {

    val periodDisplay = returnsDateUtils.getPeriodDisplay(entry.period, obligations)

    RemoveAdjustmentViewModel(periodDisplay)
  }
}
