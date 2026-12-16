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

package forms.payments

import forms.mappings.Mappings
import models.payments.ManageCentralAssessment
import play.api.data.Form

import javax.inject.Inject

class ManageCentralAssessmentFormProvider @Inject() extends Mappings {

  val VALUE = "value"
  val FIRST_OPTION_ID = s"${VALUE}_0"

  private val REQUIRED_KEY = "payments.manageCentralAssessment.error.required"

  def apply(): Form[ManageCentralAssessment] =
    Form(
      VALUE -> enumerable[ManageCentralAssessment](REQUIRED_KEY)
    )
}
