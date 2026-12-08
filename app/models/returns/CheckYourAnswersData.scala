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

package models.returns

import models.identifiers.PeriodKey
import models.obligations.Obligation

// What a check your answers page needs to build its view: the obligations and the duty rate for each declared period
final case class CheckYourAnswersData(obligations: Seq[Obligation], dutyRates: Map[PeriodKey, DutyRate])

// An entry being removed, with its obligation and the duty rate for that obligation's period
final case class RemovalData[A](entry: A, obligation: Obligation, dutyRate: DutyRate)
