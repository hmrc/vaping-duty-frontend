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

package services.payments

import base.SpecBase
import models.emailverification.ErrorModel
import models.identifiers.PeriodKey
import models.payments.{CentralAssessmentForPeriod, StartPaymentResponse}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatest.BeforeAndAfterEach
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.http.Status.{INTERNAL_SERVER_ERROR, NOT_FOUND}
import viewmodels.payments.PayCentralAssessmentViewModel

import scala.concurrent.Future

class PayCentralAssessmentServiceSpec extends SpecBase with BeforeAndAfterEach {

  private val mockFinancialDataService: FinancialDataService = mock[FinancialDataService]
  private val mockPaymentService: PaymentService = mock[PaymentService]

  private val service = new PayCentralAssessmentService(mockFinancialDataService, mockPaymentService, returnsDateUtils)

  private val chargeReference = testCentralAssessmentPayment.chargeReference
  private val centralAssessmentPeriodKey = PeriodKey(testCentralAssessmentPeriodKey)
  private val lookupError = ErrorModel(NOT_FOUND, "No central assessment found")
  private val expectedViewModel = PayCentralAssessmentViewModel(testCentralAssessmentForPeriod, centralAssessmentPeriodKey, returnsDateUtils)
  private val centralAssessmentAmountDue = testCentralAssessmentForPeriod.payment.amountDue
  private val returnUrl = "http://localhost:9000/vaping-duty/view-payments"
  private val backUrl = "http://localhost:9000/vaping-duty/pay-central-assessment"

  private val expectedResponse = StartPaymentResponse(
    journeyId = "journey-123",
    nextUrl = "https://payment-provider.example.com/pay"
  )

  private def stubCentralAssessment(result: Either[ErrorModel, CentralAssessmentForPeriod]): Unit =
    when(mockFinancialDataService.getCentralAssessmentForPeriod(eqTo(vpdId), eqChargeReference(chargeReference), eqTo(centralAssessmentPeriodKey))(using any()))
      .thenReturn(Future.successful(result))

  private def stubStartPayment(result: Future[StartPaymentResponse]): Unit =
    when(mockPaymentService.startPaymentForAmount(
      eqTo(vpdId), eqChargeReference(chargeReference), eqTo(centralAssessmentAmountDue), eqTo(returnUrl), eqTo(backUrl)
    )(using any())).thenReturn(result)

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockFinancialDataService, mockPaymentService)
  }

  "buildViewModel" - {

    "must return the view model when the central assessment was raised for the given period" in {
      when(mockFinancialDataService.getCentralAssessmentForPeriod(eqTo(vpdId), eqChargeReference(chargeReference), eqTo(centralAssessmentPeriodKey))(using any()))
        .thenReturn(Future.successful(Right(testCentralAssessmentForPeriod)))

      whenReady(service.buildViewModel(vpdId, chargeReference, centralAssessmentPeriodKey)) { result =>
        result mustBe Right(expectedViewModel)
      }
    }

    "must return the error when the central assessment cannot be found for the period" in {
      when(mockFinancialDataService.getCentralAssessmentForPeriod(eqTo(vpdId), eqChargeReference(chargeReference), eqTo(centralAssessmentPeriodKey))(using any()))
        .thenReturn(Future.successful(Left(lookupError)))

      whenReady(service.buildViewModel(vpdId, chargeReference, centralAssessmentPeriodKey)) { result =>
        result mustBe Left(lookupError)
      }
    }
  }

  "startPayment" - {

    "must start a payment for the central assessment amount when it was raised for the given period" in {
      stubCentralAssessment(Right(testCentralAssessmentForPeriod))
      stubStartPayment(Future.successful(expectedResponse))

      whenReady(service.startPayment(vpdId, chargeReference, centralAssessmentPeriodKey, returnUrl, backUrl)) { result =>
        result mustBe Right(expectedResponse)
      }
    }

    "must return the lookup error without starting a payment when the central assessment is not for the given period" in {
      stubCentralAssessment(Left(lookupError))

      whenReady(service.startPayment(vpdId, chargeReference, centralAssessmentPeriodKey, returnUrl, backUrl)) { result =>
        result mustBe Left(lookupError)
        verifyNoInteractions(mockPaymentService)
      }
    }

    "must return an internal server error when the payment cannot be started" in {
      stubCentralAssessment(Right(testCentralAssessmentForPeriod))
      stubStartPayment(Future.failed(new RuntimeException("Payment service error")))

      whenReady(service.startPayment(vpdId, chargeReference, centralAssessmentPeriodKey, returnUrl, backUrl)) { result =>
        result.left.map(_.status) mustBe Left(INTERNAL_SERVER_ERROR)
      }
    }
  }
}
