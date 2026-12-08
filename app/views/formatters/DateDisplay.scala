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

import models.obligations.Obligation
import play.api.i18n.Messages

import java.time.{LocalDate, Month}

// Rendering of dates and obligation periods for views. Business code passes domain values
// (LocalDate, Obligation) to the view, and the view formats them in the user's language.
object DateDisplay {

  def monthName(month: Month)(using messages: Messages): String =
    messages(s"month.${monthKeySuffix(month)}")

  extension (date: LocalDate) {
    def monthYear(using Messages): String    = s"${monthName(date.getMonth)} ${date.getYear}"
    def dayMonth(using Messages): String     = s"${date.getDayOfMonth} ${monthName(date.getMonth)}"
    def dayMonthYear(using Messages): String = s"${date.dayMonth} ${date.getYear}"
  }

  extension (obligation: Obligation) {
    def periodMonth(using Messages): String     = monthName(obligation.iCFromDate.getMonth)
    def periodYear: String                      = obligation.iCFromDate.getYear.toString
    def periodMonthYear(using Messages): String = obligation.iCFromDate.monthYear
    def dueDayMonth(using Messages): String     = obligation.iCDueDate.dayMonth
    def dueDayMonthYear(using Messages): String = obligation.iCDueDate.dayMonthYear
  }

  private def monthKeySuffix(month: Month): String = month match {
    case Month.JANUARY   => "jan"
    case Month.FEBRUARY  => "feb"
    case Month.MARCH     => "mar"
    case Month.APRIL     => "apr"
    case Month.MAY       => "may"
    case Month.JUNE      => "jun"
    case Month.JULY      => "jul"
    case Month.AUGUST    => "aug"
    case Month.SEPTEMBER => "sep"
    case Month.OCTOBER   => "oct"
    case Month.NOVEMBER  => "nov"
    case Month.DECEMBER  => "dec"
  }
}
