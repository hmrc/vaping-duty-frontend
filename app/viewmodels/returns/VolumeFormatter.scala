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

package viewmodels.returns

import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

object VolumeFormatter {

  def formatNumber(volume: BigDecimal): String = {
    val formatter = NumberFormat.getInstance(Locale.UK)
    formatter.setMinimumFractionDigits(0)
    formatter.setMaximumFractionDigits(1)
    formatter.setRoundingMode(RoundingMode.DOWN)
    formatter.format(volume.bigDecimal)
  }

  def formatVolume(volume: BigDecimal): String = s"${formatNumber(volume)} ml"
}
