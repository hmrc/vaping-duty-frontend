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

package models.payments.transactions

import base.SpecBase
import play.api.libs.json.{JsError, JsPath, JsString, JsSuccess, Json}

class FinancialTransactionSpec extends SpecBase {

  private val UNKNOWN_CODE           = "9999"
  private val CHARGE_REFERENCE_FIELD = "chargeReference"
  private val DUE_DATE_FIELD         = "dueDate"
  private val PERIOD_KEY_FIELD       = "periodKey"
  private val PERIOD_FROM_DATE_FIELD = "periodFromDate"
  private val TOTAL_AMOUNT_FIELD     = "totalAmount"
  private val POSTING_DATE_FIELD     = "postingDate"

  private val t = testOutstandingReturnTransaction
  private val mainTransactionPath = JsPath \ FinancialTransaction.MAIN_TRANSACTION_FIELD

  private val transactionsWithCode: Seq[(FinancialTransaction, String)] = Seq(
    t -> FinancialTransaction.RETURN_CODE,
    LatePaymentInterest(t.chargeReference, t.outstandingAmount, t.clearedAmount, t.clearedDate, t.dueDate) ->
      FinancialTransaction.LATE_PAYMENT_INTEREST_CODE,
    testCentralAssessmentTransaction -> FinancialTransaction.CENTRAL_ASSESSMENT_CODE,
    CentralAssessmentInterest(t.chargeReference, t.outstandingAmount, t.clearedAmount, t.clearedDate, t.dueDate) ->
      FinancialTransaction.CENTRAL_ASSESSMENT_INTEREST_CODE,
    testPaymentOnAccountTransaction -> FinancialTransaction.PAYMENT_ON_ACCOUNT_CODE
  )

  "FinancialTransaction format" - {
    transactionsWithCode.foreach { case (transaction, code) =>
      s"must write main transaction $code and read it back as ${transaction.getClass.getSimpleName}" in {
        val json = Json.toJson(transaction)

        (json \ FinancialTransaction.MAIN_TRANSACTION_FIELD).as[String] mustBe code
        json.validate[FinancialTransaction] mustBe JsSuccess(transaction)
      }
    }

    "must fail to read a main transaction code this frontend does not know" in {
      val json = Json.toJsObject(t: FinancialTransaction) + (FinancialTransaction.MAIN_TRANSACTION_FIELD -> JsString(UNKNOWN_CODE))

      json.validate[FinancialTransaction] mustBe
        JsError(mainTransactionPath, FinancialTransaction.UNKNOWN_MAIN_TRANSACTION_ERROR)
    }

    "must fail to read a transaction with no main transaction code" in {
      val json = Json.toJsObject(t: FinancialTransaction) - FinancialTransaction.MAIN_TRANSACTION_FIELD

      json.validate[FinancialTransaction] mustBe
        JsError(mainTransactionPath, FinancialTransaction.MISSING_MAIN_TRANSACTION_ERROR)
    }

    // Finance drops a document missing a required field, so one arriving here means the two services are out of step
    Seq(
      t                                -> Seq(CHARGE_REFERENCE_FIELD, DUE_DATE_FIELD, PERIOD_KEY_FIELD, PERIOD_FROM_DATE_FIELD),
      testCentralAssessmentTransaction -> Seq(CHARGE_REFERENCE_FIELD, DUE_DATE_FIELD, PERIOD_KEY_FIELD, PERIOD_FROM_DATE_FIELD),
      testPaymentOnAccountTransaction  -> Seq(TOTAL_AMOUNT_FIELD, POSTING_DATE_FIELD)
    ).foreach { case (transaction, requiredFields) =>
      requiredFields.foreach { field =>
        s"must fail to read a ${transaction.getClass.getSimpleName} with no $field" in {
          val json = Json.toJsObject(transaction: FinancialTransaction) - field

          json.validate[FinancialTransaction] mustBe a[JsError]
        }
      }
    }
  }

  "FinancialTransactionsResponse format" - {
    "must write and read back every transaction and the balance" in {
      Json.toJson(testTransactionsResponse).validate[FinancialTransactionsResponse] mustBe JsSuccess(testTransactionsResponse)
    }

    "must write and read back an empty response" in {
      Json.toJson(FinancialTransactionsResponse.empty).validate[FinancialTransactionsResponse] mustBe JsSuccess(FinancialTransactionsResponse.empty)
    }
  }
}
