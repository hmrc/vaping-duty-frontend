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

package views.formatters

import base.SpecBase
import play.api.i18n.{Lang, Messages, MessagesApi}
import views.formatters.DateDisplay.*

import java.time.{LocalDate, Month}

class DateDisplaySpec extends SpecBase {

  private lazy val app         = applicationBuilder().build()
  private lazy val messagesApi = app.injector.instanceOf[MessagesApi]

  private val english: Messages = messagesApi.preferred(Seq(Lang("en")))
  private val welsh: Messages   = messagesApi.preferred(Seq(Lang("cy")))

  private val englishMonths = Seq(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
  )

  private val welshMonths = Seq(
    "Ionawr", "Chwefror", "Mawrth", "Ebrill", "Mai", "Mehefin",
    "Gorffennaf", "Awst", "Medi", "Hydref", "Tachwedd", "Rhagfyr"
  )

  private val date = LocalDate.of(2026, 2, 14)

  private val obligation = openObligation(february2026)

  "DateDisplay" - {

    "monthName" - {
      "must render every month in English" in {
        Month.values.toSeq.map(m => monthName(m)(using english)) mustBe englishMonths
      }

      "must render every month in Welsh" in {
        Month.values.toSeq.map(m => monthName(m)(using welsh)) mustBe welshMonths
      }
    }

    "LocalDate extensions" - {
      "must render month and year" in {
        given Messages = english
        date.monthYear mustBe "February 2026"
      }

      "must render day and month" in {
        given Messages = english
        date.dayMonth mustBe "14 February"
      }

      "must render day, month and year" in {
        given Messages = english
        date.dayMonthYear mustBe "14 February 2026"
      }

      "must render in Welsh" in {
        given Messages = welsh
        date.dayMonthYear mustBe "14 Chwefror 2026"
      }
    }

    "Obligation extensions" - {
      "must render the period from the obligation's from date" in {
        given Messages = english
        obligation.periodMonth mustBe "February"
        obligation.periodYear mustBe "2026"
        obligation.periodMonthYear mustBe "February 2026"
      }

      "must render the due date from the obligation's due date" in {
        given Messages = english
        obligation.dueDayMonth mustBe "7 March"
        obligation.dueDayMonthYear mustBe "7 March 2026"
      }

      "must render the period in Welsh" in {
        given Messages = welsh
        obligation.periodMonthYear mustBe "Chwefror 2026"
      }
    }
  }
}
