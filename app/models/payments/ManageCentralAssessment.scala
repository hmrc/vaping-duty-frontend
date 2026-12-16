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

import models.{Enumerable, WithName}
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.Aliases.Text
import uk.gov.hmrc.govukfrontend.views.viewmodels.radios.RadioItem

sealed trait ManageCentralAssessment

object ManageCentralAssessment extends Enumerable.Implicits {

  private val MESSAGE_KEY_PREFIX = "payments.manageCentralAssessment"
  private val RADIO_ID_PREFIX = "value_"

  case object SubmitReturn extends WithName("submitReturn") with ManageCentralAssessment
  case object PayCharge extends WithName("payCharge") with ManageCentralAssessment

  val values: Seq[ManageCentralAssessment] = Seq(
    SubmitReturn, PayCharge
  )

  def options(using messages: Messages): Seq[RadioItem] = values.zipWithIndex.map {
    case (value, index) =>
      RadioItem(
        content = Text(messages(s"$MESSAGE_KEY_PREFIX.${value.toString}")),
        value   = Some(value.toString),
        id      = Some(s"$RADIO_ID_PREFIX$index")
      )
  }

  given enumerable: Enumerable[ManageCentralAssessment] =
    Enumerable(values.map(v => v.toString -> v)*)
}
