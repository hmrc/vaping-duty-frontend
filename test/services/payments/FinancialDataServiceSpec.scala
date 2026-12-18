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

package services.payments

import base.SpecBase
import connectors.payments.FinancialDataConnector
import models.ChargeReference
import models.identifiers.PeriodKey
import models.payments.ViewPaymentsResponse
import models.payments.transactions.FinancialTransactionsResponse
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.http.Status.{INTERNAL_SERVER_ERROR, NOT_FOUND}

import java.time.LocalDate
import scala.concurrent.Future

class FinancialDataServiceSpec extends SpecBase {

  private val classifier = new PaymentsClassifier(clock)

  "getCentralAssessment" - {
    "must return the central assessment matching the charge reference" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(testCentralAssessmentTransactionsResponse))

      whenReady(service.getCentralAssessment(vpdId, testCentralAssessmentPayment.chargeReference)) { result =>
        result mustBe Some(testCentralAssessmentPayment)
      }
    }

    "must return None when no outstanding payment matches the charge reference" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(testCentralAssessmentTransactionsResponse))

      whenReady(service.getCentralAssessment(vpdId, ChargeReference("XUNKNOWN000001"))) { result =>
        result mustBe None
      }
    }

    "must return None when the matching outstanding payment is not a central assessment" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(testCentralAssessmentTransactionsResponse))

      whenReady(service.getCentralAssessment(vpdId, testOutstandingPayment.chargeReference)) { result =>
        result mustBe None
      }
    }

    "must propagate errors from the connector" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.failed(new RuntimeException("Connector error")))

      whenReady(service.getCentralAssessment(vpdId, testCentralAssessmentPayment.chargeReference).failed) { exception =>
        exception.getMessage mustBe "Connector error"
      }
    }
  }

  "getCentralAssessmentForPeriod" - {

    val centralAssessmentPeriodKey = PeriodKey(testCentralAssessmentPeriodKey)
    val otherPeriodKey = PeriodKey("26KJ")

    def serviceReturning(response: Future[FinancialTransactionsResponse]): FinancialDataService = {
      val mockConnector = mock[FinancialDataConnector]
      when(mockConnector.getPayments(eqTo(vpdId))(using any())).thenReturn(response)
      new FinancialDataService(mockConnector, classifier)
    }

    "must return the central assessment when it was raised for the given period" in {
      val service = serviceReturning(Future.successful(testCentralAssessmentTransactionsResponse))

      whenReady(service.getCentralAssessmentForPeriod(vpdId, testCentralAssessmentPayment.chargeReference, centralAssessmentPeriodKey)) { result =>
        result mustBe Right(testCentralAssessmentPayment)
      }
    }

    "must return a not found error when no central assessment exists for the charge reference" in {
      val service = serviceReturning(Future.successful(testCentralAssessmentTransactionsResponse))

      whenReady(service.getCentralAssessmentForPeriod(vpdId, testOutstandingPayment.chargeReference, centralAssessmentPeriodKey)) { result =>
        result.left.map(_.status) mustBe Left(NOT_FOUND)
      }
    }

    "must return a not found error when the central assessment was raised for a different period" in {
      val service = serviceReturning(Future.successful(testCentralAssessmentTransactionsResponse))

      whenReady(service.getCentralAssessmentForPeriod(vpdId, testCentralAssessmentPayment.chargeReference, otherPeriodKey)) { result =>
        result.left.map(_.status) mustBe Left(NOT_FOUND)
      }
    }

    "must return a not found error when the central assessment has no period" in {
      val withoutPeriod = testCentralAssessmentTransactionsResponse.copy(
        transactions = Seq(testCentralAssessmentTransaction.copy(periodKey = None))
      )
      val service = serviceReturning(Future.successful(withoutPeriod))

      whenReady(service.getCentralAssessmentForPeriod(vpdId, testCentralAssessmentPayment.chargeReference, centralAssessmentPeriodKey)) { result =>
        result.left.map(_.status) mustBe Left(NOT_FOUND)
      }
    }

    "must return an internal server error when the financial data cannot be retrieved" in {
      val service = serviceReturning(Future.failed(new RuntimeException("Connector error")))

      whenReady(service.getCentralAssessmentForPeriod(vpdId, testCentralAssessmentPayment.chargeReference, centralAssessmentPeriodKey)) { result =>
        result.left.map(_.status) mustBe Left(INTERNAL_SERVER_ERROR)
      }
    }
  }

  "getPayments" - {
    "must return the connector transactions classified for the view-payments page" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(testTransactionsResponse))

      whenReady(service.getPayments(vpdId)) { result =>
        result mustBe testPaymentsResponse
      }
    }

    "must return empty sections when connector returns nothing" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(FinancialTransactionsResponse.empty))

      whenReady(service.getPayments(vpdId)) { result =>
        result mustBe ViewPaymentsResponse.empty
      }
    }

    "must propagate errors from the connector" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.failed(new RuntimeException("Connector error")))

      whenReady(service.getPayments(vpdId).failed) { exception =>
        exception.getMessage mustBe "Connector error"
      }
    }
  }

  "getOutstandingPayment" - {
    "must return the outstanding payment when charge reference exists" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)
      val chargeReference = ChargeReference("VPD38270541980")
      
      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(testTransactionsResponse))

      whenReady(service.getOutstandingPayment(vpdId, chargeReference)) { result =>
        result.chargeReference mustBe chargeReference
        result.amountDue mustBe BigDecimal("500.00")
      }
    }

    "must throw NoSuchElementException when charge reference does not exist" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)
      val nonExistentReference = ChargeReference("DOES_NOT_EXIST")

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(testTransactionsResponse))

      whenReady(service.getOutstandingPayment(vpdId, nonExistentReference).failed) { exception =>
        exception mustBe a[NoSuchElementException]
        exception.getMessage must include(nonExistentReference.value)
      }
    }

    "must throw NoSuchElementException when there are no outstanding payments" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)
      val chargeReference = ChargeReference("XYZ123")

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(FinancialTransactionsResponse.empty))

      whenReady(service.getOutstandingPayment(vpdId, chargeReference).failed) { exception =>
        exception mustBe a[NoSuchElementException]
        exception.getMessage must include(chargeReference.value)
      }
    }

    "must propagate errors from the connector" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)
      val chargeReference = ChargeReference("XYZ123")

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.failed(new RuntimeException("Connector error")))

      whenReady(service.getOutstandingPayment(vpdId, chargeReference).failed) { exception =>
        exception.getMessage mustBe "Connector error"
      }
    }
  }

  "getPaymentDueDate" - {
    "must return the due date from outstanding payment when charge reference exists" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)
      val chargeReference = ChargeReference("XYZ123")
      val expectedDueDate = LocalDate.of(2024, 3, 15)

      val paymentsResponse = FinancialTransactionsResponse(
        Seq(testOutstandingReturnTransaction.copy(chargeReference = Some(chargeReference), dueDate = Some(expectedDueDate))),
        Some(BigDecimal("100"))
      )
      
      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(paymentsResponse))
      
      whenReady(service.getPaymentDueDate(vpdId, chargeReference)) { result =>
        result mustBe Some(expectedDueDate)
      }
    }

    "must return the due date of a charge with a negative amount" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)
      val chargeReference = ChargeReference("XYZ123")
      val expectedDueDate = LocalDate.of(2024, 3, 15)

      val paymentsResponse = FinancialTransactionsResponse(
        Seq(testOutstandingReturnTransaction.copy(
          chargeReference = Some(chargeReference), outstandingAmount = BigDecimal("-100.00"), dueDate = Some(expectedDueDate)
        )),
        Some(BigDecimal("-100"))
      )

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(paymentsResponse))

      whenReady(service.getPaymentDueDate(vpdId, chargeReference)) { result =>
        result mustBe Some(expectedDueDate)
      }
    }

    "must return None when payment not found" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)
      val chargeReference = ChargeReference("XYZ123")
      
      val paymentsResponse = FinancialTransactionsResponse.empty
      
      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(paymentsResponse))
      
      whenReady(service.getPaymentDueDate(vpdId, chargeReference)) { result =>
        result mustBe None
      }
    }

    "must return None when connector fails" in {
      val mockConnector = mock[FinancialDataConnector]
      val service = new FinancialDataService(mockConnector, classifier)
      val chargeReference = ChargeReference("XYZ123")

      when(mockConnector.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.failed(new RuntimeException("Service unavailable")))
      
      whenReady(service.getPaymentDueDate(vpdId, chargeReference)) { result =>
        result mustBe None
      }
    }
  }
}
