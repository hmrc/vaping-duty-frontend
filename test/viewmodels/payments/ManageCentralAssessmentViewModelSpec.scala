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

import base.SpecBase
import models.identifiers.PeriodKey
import play.api.mvc.Call
import uk.gov.hmrc.govukfrontend.views.Aliases.Text
import uk.gov.hmrc.govukfrontend.views.viewmodels.radios.RadioItem

class ManageCentralAssessmentViewModelSpec extends SpecBase {

  private val POST_METHOD = "POST"
  private val periodKey = PeriodKey(testCentralAssessmentPeriodKey)

  private val expectedRadioItems = Seq(
    RadioItem(content = Text("Submit my return"), value = Some("submitReturn"), id = Some("value_0")),
    RadioItem(content = Text("Pay central assessment charge"), value = Some("payCharge"), id = Some("value_1"))
  )

  "ManageCentralAssessmentViewModel" - {

    "must build the view model from a central assessment with a period" in {
      val result = ManageCentralAssessmentViewModel(testCentralAssessmentForPeriod, periodKey)

      result mustBe ManageCentralAssessmentViewModel(
        submitAction    = Call(
          POST_METHOD,
          s"${controllers.payments.routes.ManageCentralAssessmentController.onSubmit(testCentralAssessmentPayment.chargeReference).url}?period=$testCentralAssessmentPeriodKey"
        ),
        periodFromDate  = testCentralAssessmentForPeriod.periodFromDate,
        amount          = testCentralAssessmentPayment.amountDue
      )
    }

    "must render a radio item for each option with its text, value and id" in {
      ManageCentralAssessmentViewModel(testCentralAssessmentForPeriod, periodKey).radioItems mustBe expectedRadioItems
    }
  }
}
