/*
 * Copyright 2025 HM Revenue & Customs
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

import controllers.payments.routes
import models.payments.{ClearedPayment, MainTransactionType, OutstandingPayment, PaymentOnAccount, PaymentStatus, PaymentsResponse}
import models.returns.ReturnsConstants
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.Aliases.{HtmlContent, TableRow, Tag, Text}
import uk.gov.hmrc.govukfrontend.views.html.components.GovukTag
import utils.{CssConstants, CurrencyFormatter, ReturnsDateUtils}

import java.time.LocalDate

final case class ViewPaymentsViewModel(
                                        totalOwed: String,
                                        hasOutstandingBalance: Boolean,
                                        outstandingRows: Seq[Seq[TableRow]],
                                        paymentOnAccountRows: Seq[Seq[TableRow]],
                                        clearedRows: Seq[Seq[TableRow]]
                                      )

object ViewPaymentsViewModel {
  private val govukTag = GovukTag()

  def apply(payments: PaymentsResponse, returnsDateUtils: ReturnsDateUtils, repaymentUrl: String)(implicit messages: Messages): ViewPaymentsViewModel = {
    val totalOwed = payments.totalAccountBalance.getOrElse(BigDecimal(0))

    ViewPaymentsViewModel(
      totalOwed = CurrencyFormatter.currencyFormat(totalOwed),
      hasOutstandingBalance = totalOwed > 0,
      outstandingRows = payments.outstanding.map(buildOutstandingRow(_, returnsDateUtils, repaymentUrl)),
      paymentOnAccountRows = payments.paymentOnAccount.map(buildPaymentOnAccountRow(_, returnsDateUtils, repaymentUrl)),
      clearedRows = payments.cleared.map(buildClearedRow(_, returnsDateUtils))
    )
  }

  private def buildOutstandingRow(payment: OutstandingPayment, returnsDateUtils: ReturnsDateUtils, repaymentUrl: String)(implicit messages: Messages): Seq[TableRow] = {
    val isRefund = payment.amountDue < 0
    val descriptionKey = if (isRefund) "payments.viewPayments.table.description.repayment" else descriptionMessageKey(payment)
    val status = if (isRefund) PaymentStatus.NothingToPay else payment.status

    Seq(
      TableRow(
        content = Text(formatDateWithTranslatedMonth(if (isRefund) None else Some(payment.dueDate), returnsDateUtils))
      ),
      TableRow(
        content = HtmlContent(
          s"""<strong>${messages(descriptionKey)}</strong><br>${messages("payments.viewPayments.table.chargeReference")}: ${payment.chargeReference}"""
        )
      ),
      TableRow(
        content = Text(CurrencyFormatter.currencyFormatInTableWithLeadingSign(payment.amountDue)),
        classes = CssConstants.tableCellNumericNoWrap
      ),
      TableRow(
        content = HtmlContent(
          govukTag(Tag(
            content = Text(messages(statusMessageKey(status))),
            classes = statusTagStyle(status)
          ))
        )
      ),
      TableRow(
        content = HtmlContent(
          actionLink(payment, isRefund, returnsDateUtils, repaymentUrl)
        )
      )
    )
  }

  private def actionLink(payment: OutstandingPayment, isRefund: Boolean, returnsDateUtils: ReturnsDateUtils, repaymentUrl: String)(implicit messages: Messages): String =
    if (isRefund) claimRefundLink(payment, repaymentUrl)
    else centralAssessmentPeriodKey(payment).fold(payNowLink(payment, returnsDateUtils))(periodKey => manageLink(payment, periodKey))

  // Only central assessments raised for a known period can be managed, as the manage page needs the missed return's period and its start date
  private def centralAssessmentPeriodKey(payment: OutstandingPayment): Option[String] =
    payment.periodKey.filter(_ => payment.mainTransaction == MainTransactionType.CentralAssessment && payment.periodFromDate.isDefined)

  private def manageLink(payment: OutstandingPayment, periodKey: String)(implicit messages: Messages): String =
    s"""<a href="${routes.ManageCentralAssessmentController.onPageLoad(payment.chargeReference).url}?${ReturnsConstants.QUERY_PARAM_PERIOD}=$periodKey" class="govuk-link">
       |${messages("payments.viewPayments.table.manage")}
       |<span class="govuk-visually-hidden">
       | ${messages(
         "payments.viewPayments.table.manage.hidden",
         CurrencyFormatter.currencyFormat(payment.amountDue)
       )}
       |</span>
       |</a>""".stripMargin

  private def payNowLink(payment: OutstandingPayment, returnsDateUtils: ReturnsDateUtils)(implicit messages: Messages): String =
    s"""<a href="${routes.StartPaymentController.startPayment(payment.chargeReference).url}" class="govuk-link">
       |${messages("payments.viewPayments.table.payNow")}
       |<span class="govuk-visually-hidden">
       | ${messages(
         "payments.viewPayments.table.payNow.hidden",
         CurrencyFormatter.currencyFormat(payment.amountDue),
         formatDateWithTranslatedMonth(Some(payment.dueDate), returnsDateUtils)
       )}
       |</span>
       |</a>""".stripMargin

  private def claimRefundLink(payment: OutstandingPayment, repaymentUrl: String)(implicit messages: Messages): String =
    s"""<a href="$repaymentUrl" class="${CssConstants.linkNoWrap}">
       |${messages("payments.viewPayments.table.claimRepayment")}
       |<span class="govuk-visually-hidden">
       | ${messages(
         "payments.viewPayments.table.claimRepayment.hidden",
         CurrencyFormatter.currencyFormat(payment.amountDue.abs)
       )}
       |</span>
       |</a>""".stripMargin

  private def buildPaymentOnAccountRow(payment: PaymentOnAccount, returnsDateUtils: ReturnsDateUtils, repaymentUrl: String)(implicit messages: Messages): Seq[TableRow] =
    Seq(
      TableRow(
        content = Text(formatDateWithTranslatedMonth(payment.paymentDate, returnsDateUtils))
      ),
      TableRow(content = Text(messages("payments.viewPayments.unallocated.description.placeholder"))),
      TableRow(
        content = Text(CurrencyFormatter.currencyFormatInTable(payment.amount)),
        classes = CssConstants.tableCellNumeric
      ),
      TableRow(
        content = HtmlContent(
          s"""<a href="$repaymentUrl" class="govuk-link">
             |${messages("payments.viewPayments.unallocated.action.claimRepayment")}
             |<span class="govuk-visually-hidden">
             | ${messages(
               "payments.viewPayments.unallocated.action.claimRepayment.hidden",
               CurrencyFormatter.currencyFormat(payment.amount),
               formatDateWithTranslatedMonth(payment.paymentDate, returnsDateUtils)
             )}
             |</span>
             |</a>""".stripMargin
        )
      )
    )

  private def buildClearedRow(payment: ClearedPayment, returnsDateUtils: ReturnsDateUtils)(implicit messages: Messages): Seq[TableRow] =
    Seq(
      TableRow(
        content = Text(formatDateWithTranslatedMonth(payment.clearedDate, returnsDateUtils))
      ),
      TableRow(
        content = HtmlContent(
          s"""<strong>${messages("payments.viewPayments.cleared.description.text")}</strong><br>${messages("payments.viewPayments.table.chargeReference")}: ${payment.chargeReference}"""
        )
      ),
      TableRow(
        content = Text(CurrencyFormatter.currencyFormatInTable(payment.amountPaid)),
        classes = CssConstants.tableCellNumeric
      )
    )

  private def formatDateWithTranslatedMonth(dateOpt: Option[LocalDate], returnsDateUtils: ReturnsDateUtils)(implicit messages: Messages): String =
    dateOpt.fold(messages("payments.viewPayments.notAvailable")) { date =>
      val monthName = returnsDateUtils.getMonthMessage(date.getMonth)
      s"${date.getDayOfMonth} $monthName ${date.getYear}"
    }

  private def descriptionMessageKey(payment: OutstandingPayment): String = payment.mainTransaction match {
    case MainTransactionType.Return                     => "payments.viewPayments.table.description.text"
    case MainTransactionType.LatePaymentInterest        => "payments.viewPayments.table.description.interest"
    case MainTransactionType.PaymentOnAccount           => "payments.viewPayments.table.description.text"
    case MainTransactionType.CentralAssessment          => "payments.viewPayments.table.description.central"
    case MainTransactionType.CentralAssessmentInterest  => "payments.viewPayments.table.description.centralInterest"
  }

  private def statusMessageKey(status: PaymentStatus): String = status match {
    case PaymentStatus.Due => "payments.viewPayments.status.due"
    case PaymentStatus.Overdue => "payments.viewPayments.status.overdue"
    case PaymentStatus.NothingToPay => "payments.viewPayments.status.nothingToPay"
  }

  private def statusTagStyle(status: PaymentStatus): String = status match {
    case PaymentStatus.Due => CssConstants.tagLightBlue
    case PaymentStatus.Overdue => CssConstants.tagRed
    case PaymentStatus.NothingToPay => CssConstants.tagGrey
  }
}
