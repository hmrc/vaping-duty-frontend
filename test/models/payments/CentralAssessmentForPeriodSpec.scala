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

package models.payments

import base.SpecBase
import models.identifiers.PeriodKey

class CentralAssessmentForPeriodSpec extends SpecBase {

  private val periodKey = PeriodKey(testCentralAssessmentPeriodKey)
  private val otherPeriodKey = PeriodKey("26KJ")

  "CentralAssessmentForPeriod.from" - {

    "must return the central assessment with its period from date when it was raised for the given period" in {
      CentralAssessmentForPeriod.from(testCentralAssessmentPayment, periodKey) mustBe Some(testCentralAssessmentForPeriod)
    }

    "must return None when the central assessment was raised for a different period" in {
      CentralAssessmentForPeriod.from(testCentralAssessmentPayment, otherPeriodKey) mustBe None
    }

    Seq(
      "period key"       -> testCentralAssessmentPayment.copy(periodKey = None),
      "period from date" -> testCentralAssessmentPayment.copy(periodFromDate = None)
    ).foreach { case (missingField, paymentWithoutPeriod) =>
      s"must return None when the central assessment has no $missingField" in {
        CentralAssessmentForPeriod.from(paymentWithoutPeriod, periodKey) mustBe None
      }
    }
  }
}
