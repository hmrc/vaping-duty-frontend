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

import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers

class VolumeFormatterSpec extends AnyFreeSpec with Matchers {

  "VolumeFormatter.formatVolume" - {

    "must not add a comma to numbers of 999 or less" in {
      VolumeFormatter.formatVolume(BigDecimal("0")) mustBe "0 ml"
      VolumeFormatter.formatVolume(BigDecimal("999")) mustBe "999 ml"
    }

    "must keep a single non-zero decimal place" in {
      VolumeFormatter.formatVolume(BigDecimal("999.9")) mustBe "999.9 ml"
    }

    "must add commas to numbers over 999" in {
      VolumeFormatter.formatVolume(BigDecimal("1000")) mustBe "1,000 ml"
      VolumeFormatter.formatVolume(BigDecimal("12345")) mustBe "12,345 ml"
      VolumeFormatter.formatVolume(BigDecimal("1000000")) mustBe "1,000,000 ml"
    }

    "must drop trailing zero decimals" in {
      VolumeFormatter.formatVolume(BigDecimal("100.0")) mustBe "100 ml"
      VolumeFormatter.formatVolume(BigDecimal("1000.00")) mustBe "1,000 ml"
    }

    "must truncate extra decimal places rather than round" in {
      VolumeFormatter.formatVolume(BigDecimal("1234.56")) mustBe "1,234.5 ml"
      VolumeFormatter.formatVolume(BigDecimal("999.99")) mustBe "999.9 ml"
    }
  }

  "VolumeFormatter.formatNumber" - {

    "must format without the ml suffix" in {
      VolumeFormatter.formatNumber(BigDecimal("1000000")) mustBe "1,000,000"
    }
  }
}
