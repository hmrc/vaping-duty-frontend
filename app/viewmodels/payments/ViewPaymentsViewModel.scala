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
import models.ChargeReference
import models.payments.*
import models.payments.transactions.{CentralAssessment, CentralAssessmentInterest, Charge, LatePaymentInterest, Return}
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

  private val RETURN_DESCRIPTION_KEY           = "payments.viewPayments.table.description.return"
  private val INTEREST_DESCRIPTION_KEY         = "payments.viewPayments.table.description.interest"
  private val CENTRAL_DESCRIPTION_KEY          = "payments.viewPayments.table.description.central"
  private val CENTRAL_INTEREST_DESCRIPTION_KEY = "payments.viewPayments.table.description.centralInterest"
  private val REPAYMENT_DESCRIPTION_KEY        = "payments.viewPayments.table.description.repayment"

  def apply(payments: ViewPaymentsResponse, returnsDateUtils: ReturnsDateUtils, repaymentUrl: String)(implicit messages: Messages): ViewPaymentsViewModel = {
    val totalOwed = payments.totalAccountBalance.getOrElse(BigDecimal(0))

    ViewPaymentsViewModel(
      totalOwed = CurrencyFormatter.currencyFormat(totalOwed),
      hasOutstandingBalance = totalOwed > 0,
      outstandingRows = payments.outstanding.map(buildOutstandingRow(_, returnsDateUtils, repaymentUrl)),
      paymentOnAccountRows = payments.paymentOnAccount.map(buildPaymentOnAccountRow(_, returnsDateUtils, repaymentUrl)),
      clearedRows = payments.cleared.flatMap(t => t.chargeReference.map(buildClearedRow(t, _, returnsDateUtils)))
    )
  }

  private def buildOutstandingRow(payment: OutstandingCharge, returnsDateUtils: ReturnsDateUtils, repaymentUrl: String)(implicit messages: Messages): Seq[TableRow] = {
    val status = payment.status

    Seq(
      TableRow(
        content = Text(formatDateWithTranslatedMonth(displayedDueDate(payment), returnsDateUtils))
      ),
      TableRow(
        content = HtmlContent(
          s"""<strong>${messages(descriptionMessageKey(payment))}</strong><br>${messages("payments.viewPayments.table.chargeReference")}: ${payment.chargeReference}"""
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
          actionLink(payment, returnsDateUtils, repaymentUrl)
        )
      )
    )
  }

  private def actionLink(payment: OutstandingCharge, returnsDateUtils: ReturnsDateUtils, repaymentUrl: String)(implicit messages: Messages): String =
    payment match {
      case repayment: RepaymentCharge                 => claimRefundLink(repayment, repaymentUrl)
      case centralAssessment: CentralAssessmentCharge => manageLink(centralAssessment)
      case other                                      => payNowLink(other, returnsDateUtils)
    }

  // A repayment has nothing to pay, so it shows no due date and a nothing to pay status
  private def displayedDueDate(payment: OutstandingCharge): Option[LocalDate] = payment match {
    case _: RepaymentCharge => None
    case other              => Some(other.dueDate)
  }

  private def manageLink(payment: CentralAssessmentCharge)(implicit messages: Messages): String =
    s"""<a href="${routes.ManageCentralAssessmentController.onPageLoad(payment.chargeReference).url}?${ReturnsConstants.QUERY_PARAM_PERIOD}=${payment.periodKey}" class="govuk-link">
       |${messages("payments.viewPayments.table.manage")}
       |<span class="govuk-visually-hidden">
       | ${messages(
         "payments.viewPayments.table.manage.hidden",
         CurrencyFormatter.currencyFormat(payment.amountDue)
       )}
       |</span>
       |</a>""".stripMargin

  private def payNowLink(payment: OutstandingCharge, returnsDateUtils: ReturnsDateUtils)(implicit messages: Messages): String =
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

  private def claimRefundLink(payment: RepaymentCharge, repaymentUrl: String)(implicit messages: Messages): String =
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

  private def buildClearedRow(transaction: Charge, chargeReference: ChargeReference, returnsDateUtils: ReturnsDateUtils)
                             (implicit messages: Messages): Seq[TableRow] =
    Seq(
      TableRow(
        content = Text(formatDateWithTranslatedMonth(transaction.clearedDate, returnsDateUtils))
      ),
      TableRow(
        content = HtmlContent(
          s"""<strong>${messages(clearedDescriptionMessageKey(transaction))}</strong><br>${messages("payments.viewPayments.table.chargeReference")}: $chargeReference"""
        )
      ),
      TableRow(
        content = Text(CurrencyFormatter.currencyFormatInTable(transaction.clearedAmount)),
        classes = CssConstants.tableCellNumeric
      )
    )

  private def formatDateWithTranslatedMonth(dateOpt: Option[LocalDate], returnsDateUtils: ReturnsDateUtils)(implicit messages: Messages): String =
    dateOpt.fold(messages("payments.viewPayments.notAvailable")) { date =>
      val monthName = returnsDateUtils.getMonthMessage(date.getMonth)
      s"${date.getDayOfMonth} $monthName ${date.getYear}"
    }

  private def descriptionMessageKey(payment: OutstandingCharge): String = payment match {
    case _: ReturnCharge                    => RETURN_DESCRIPTION_KEY
    case _: LatePaymentInterestCharge       => INTEREST_DESCRIPTION_KEY
    case _: CentralAssessmentCharge         => CENTRAL_DESCRIPTION_KEY
    case _: CentralAssessmentInterestCharge => CENTRAL_INTEREST_DESCRIPTION_KEY
    case _: RepaymentCharge                 => REPAYMENT_DESCRIPTION_KEY
  }

  private def clearedDescriptionMessageKey(transaction: Charge): String = transaction match {
    case _: Return                    => RETURN_DESCRIPTION_KEY
    case _: LatePaymentInterest       => INTEREST_DESCRIPTION_KEY
    case _: CentralAssessment         => CENTRAL_DESCRIPTION_KEY
    case _: CentralAssessmentInterest => CENTRAL_INTEREST_DESCRIPTION_KEY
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
