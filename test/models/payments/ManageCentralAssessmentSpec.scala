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

class ManageCentralAssessmentSpec extends SpecBase {

  private val SUBMIT_RETURN_VALUE = "submitReturn"
  private val PAY_CHARGE_VALUE = "payCharge"
  "ManageCentralAssessment" - {

    "must contain SubmitReturn then PayCharge" in {
      ManageCentralAssessment.values mustBe Seq(ManageCentralAssessment.SubmitReturn, ManageCentralAssessment.PayCharge)
    }

    "must use the expected form values" in {
      ManageCentralAssessment.SubmitReturn.toString mustBe SUBMIT_RETURN_VALUE
      ManageCentralAssessment.PayCharge.toString mustBe PAY_CHARGE_VALUE
    }

    "must look up each option by its form value" in {
      ManageCentralAssessment.values.foreach { value =>
        ManageCentralAssessment.enumerable.withName(value.toString) mustBe Some(value)
      }
    }

    "must not find an unknown form value" in {
      ManageCentralAssessment.enumerable.withName("unknown") mustBe None
    }
  }
}
