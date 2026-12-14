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
import connectors.payments.PaymentConnector
import models.ChargeReference
import models.emailverification.ErrorModel
import models.identifiers.PeriodKey
import models.payments.{CentralAssessmentForPeriod, MainTransactionType, OutstandingPayment, PaymentStatus, PaymentsResponse, StartPaymentRequest, StartPaymentResponse}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{verify, when}
import org.scalatest.concurrent.ScalaFutures
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.http.Status.{INTERNAL_SERVER_ERROR, NOT_FOUND}

import java.time.LocalDate
import scala.concurrent.Future

class PaymentServiceSpec extends SpecBase with ScalaFutures {

  private val mockConnector: PaymentConnector = mock[PaymentConnector]
  private val mockFinancialDataService: FinancialDataService = mock[FinancialDataService]
  private val service = new PaymentService(mockConnector, mockFinancialDataService)

  private val chargeReference = ChargeReference("VPD38270541977")
  private val amountDue = BigDecimal("330000.00")
  private val amountInPence = 33000000L
  private val returnUrl = "http://localhost:9000/vaping-duty/view-payments"
  private val backUrl = "http://localhost:9000/vaping-duty/view-payments"

  private val outstandingPayment = OutstandingPayment(
    chargeReference = chargeReference,
    amountDue = amountDue,
    dueDate = LocalDate.of(2026, 8, 25),
    status = PaymentStatus.Due,
    mainTransaction = MainTransactionType.Return
  )

  private val expectedRequest = StartPaymentRequest(
    vapingDutyReference = vpdId.value,
    amountInPence = amountInPence,
    chargeReferenceNumber = Some(chargeReference.value),
    returnUrl = returnUrl,
    backUrl = backUrl
  )

  private val expectedResponse = StartPaymentResponse(
    journeyId = "journey-123",
    nextUrl = "https://payment-provider.example.com/pay"
  )

  "startPayment must" - {

    "build correct StartPaymentRequest and call connector" in {
      when(mockFinancialDataService.getOutstandingPayment(eqTo(vpdId), any[ChargeReference])(using any()))
        .thenReturn(Future.successful(outstandingPayment))
      when(mockConnector.startPayment(eqTo(expectedRequest))(using any()))
        .thenReturn(Future.successful(expectedResponse))

      val result = service.startPayment(
        vpdId,
        chargeReference,
        returnUrl,
        backUrl
      )

      whenReady(result) { response =>
        response mustBe expectedResponse
        verify(mockFinancialDataService).getOutstandingPayment(eqTo(vpdId), any[ChargeReference])(using any())
        verify(mockConnector).startPayment(eqTo(expectedRequest))(using any())
      }
    }

    "return StartPaymentResponse from connector" in {
      when(mockFinancialDataService.getOutstandingPayment(eqTo(vpdId), eqTo(chargeReference))(using any()))
        .thenReturn(Future.successful(outstandingPayment))
      when(mockConnector.startPayment(any())(using any()))
        .thenReturn(Future.successful(expectedResponse))

      val result = service.startPayment(
        vpdId,
        chargeReference,
        returnUrl,
        backUrl
      )

      whenReady(result) { response =>
        response.journeyId mustBe "journey-123"
        response.nextUrl mustBe "https://payment-provider.example.com/pay"
      }
    }

    "propagate connector failures" in {
      val expectedException = new RuntimeException("Connector error")

      when(mockFinancialDataService.getOutstandingPayment(eqTo(vpdId), eqTo(chargeReference))(using any()))
        .thenReturn(Future.successful(outstandingPayment))
      when(mockConnector.startPayment(any())(using any()))
        .thenReturn(Future.failed(expectedException))

      val result = service.startPayment(
        vpdId,
        chargeReference,
        returnUrl,
        backUrl
      )

      whenReady(result.failed) { exception =>
        exception mustBe expectedException
      }
    }

    "propagate financial data service failures" in {
      val expectedException = new NoSuchElementException("Payment not found")

      when(mockFinancialDataService.getOutstandingPayment(eqTo(vpdId), any[ChargeReference])(using any()))
        .thenReturn(Future.failed(expectedException))

      val result = service.startPayment(
        vpdId,
        chargeReference,
        returnUrl,
        backUrl
      )

      whenReady(result.failed) { exception =>
        exception mustBe a[NoSuchElementException]
        exception.getMessage must include("Payment not found")
      }
    }
  }

  "startBtaPayment must" - {

    val totalBalance = BigDecimal("4574.84")

    val expectedBtaRequest = StartPaymentRequest(
      vapingDutyReference = vpdId.value,
      amountInPence = 457484L,
      chargeReferenceNumber = None,
      returnUrl = returnUrl,
      backUrl = backUrl
    )

    "build correct StartPaymentRequest for the total balance and call connector" in {
      val payments = PaymentsResponse(Seq.empty, Seq.empty, Seq.empty, Some(totalBalance))

      when(mockFinancialDataService.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(payments))
      when(mockConnector.startBtaPayment(eqTo(expectedBtaRequest))(using any()))
        .thenReturn(Future.successful(expectedResponse))

      val result = service.startBtaPayment(vpdId, None, returnUrl, backUrl)

      whenReady(result) { response =>
        response mustBe expectedResponse
        verify(mockConnector).startBtaPayment(eqTo(expectedBtaRequest))(using any())
      }
    }

    "build correct StartPaymentRequest for a single charge and call connector" in {
      val request = expectedBtaRequest.copy(
        vapingDutyReference = vpdId.value,
        amountInPence = (outstandingPayment.amountDue * 100).toLong,
        chargeReferenceNumber = Some(outstandingPayment.chargeReference.value)
      )

      when(mockFinancialDataService.getOutstandingPayment(eqTo(vpdId), any[ChargeReference])(using any()))
        .thenReturn(Future.successful(outstandingPayment))
      when(mockConnector.startBtaPayment(eqTo(request))(using any()))
        .thenReturn(Future.successful(expectedResponse))

      val result = service.startBtaPayment(vpdId, Some(outstandingPayment.chargeReference), returnUrl, backUrl)

      whenReady(result) { response =>
        response mustBe expectedResponse
        verify(mockConnector).startBtaPayment(eqTo(request))(using any())
      }
    }

    "fail when there is no positive outstanding balance" in {
      val payments = PaymentsResponse(Seq.empty, Seq.empty, Seq.empty, None)

      when(mockFinancialDataService.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(payments))

      val result = service.startBtaPayment(vpdId, None, returnUrl, backUrl)

      whenReady(result.failed) { exception =>
        exception mustBe a[NoSuchElementException]
      }
    }

    "propagate connector failures" in {
      val payments = PaymentsResponse(Seq.empty, Seq.empty, Seq.empty, Some(totalBalance))
      val expectedException = new RuntimeException("Connector error")

      when(mockFinancialDataService.getPayments(eqTo(vpdId))(using any()))
        .thenReturn(Future.successful(payments))
      when(mockConnector.startBtaPayment(any())(using any()))
        .thenReturn(Future.failed(expectedException))

      val result = service.startBtaPayment(vpdId, None, returnUrl, backUrl)

      whenReady(result.failed) { exception =>
        exception mustBe expectedException
      }
    }
  }

  "startCentralAssessmentPayment must" - {

    val centralAssessmentChargeReference = testCentralAssessmentPayment.chargeReference
    val centralAssessmentPeriodKey = PeriodKey(testCentralAssessmentPeriodKey)
    val centralAssessmentAmountInPence = 1000098L
    val lookupError = ErrorModel(NOT_FOUND, "No central assessment found")

    val centralAssessmentRequest = StartPaymentRequest(
      vapingDutyReference = vpdId.value,
      amountInPence = centralAssessmentAmountInPence,
      chargeReferenceNumber = Some(centralAssessmentChargeReference.value),
      returnUrl = returnUrl,
      backUrl = backUrl
    )

    def stubCentralAssessment(result: Either[ErrorModel, CentralAssessmentForPeriod]): Unit =
      when(mockFinancialDataService.getCentralAssessmentForPeriod(
        eqTo(vpdId), eqChargeReference(centralAssessmentChargeReference), eqTo(centralAssessmentPeriodKey)
      )(using any())).thenReturn(Future.successful(result))

    "start a payment for the central assessment amount when it was raised for the given period" in {
      stubCentralAssessment(Right(testCentralAssessmentForPeriod))
      when(mockConnector.startPayment(eqTo(centralAssessmentRequest))(using any()))
        .thenReturn(Future.successful(expectedResponse))

      whenReady(service.startCentralAssessmentPayment(vpdId, centralAssessmentChargeReference, centralAssessmentPeriodKey, returnUrl, backUrl)) { result =>
        result mustBe Right(expectedResponse)
      }
    }

    "return the lookup error without starting a payment when the central assessment is not for the given period" in {
      stubCentralAssessment(Left(lookupError))

      whenReady(service.startCentralAssessmentPayment(vpdId, centralAssessmentChargeReference, centralAssessmentPeriodKey, returnUrl, backUrl)) { result =>
        result mustBe Left(lookupError)
      }
    }

    "return an internal server error when the payment cannot be started" in {
      stubCentralAssessment(Right(testCentralAssessmentForPeriod))
      when(mockConnector.startPayment(eqTo(centralAssessmentRequest))(using any()))
        .thenReturn(Future.failed(new RuntimeException("Payment service error")))

      whenReady(service.startCentralAssessmentPayment(vpdId, centralAssessmentChargeReference, centralAssessmentPeriodKey, returnUrl, backUrl)) { result =>
        result.left.map(_.status) mustBe Left(INTERNAL_SERVER_ERROR)
      }
    }
  }
}
