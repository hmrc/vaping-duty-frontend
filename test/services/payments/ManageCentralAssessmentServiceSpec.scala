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
import models.payments.ManageCentralAssessment
import models.returns.ReturnsUserAnswers
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatest.BeforeAndAfterEach
import org.scalatestplus.mockito.MockitoSugar.mock
import pages.payments.ManageCentralAssessmentPage
import play.api.http.Status.{INTERNAL_SERVER_ERROR, NOT_FOUND, OK}
import uk.gov.hmrc.http.HttpResponse
import viewmodels.payments.ManageCentralAssessmentViewModel

import scala.concurrent.Future

class ManageCentralAssessmentServiceSpec extends SpecBase with BeforeAndAfterEach {

  private val mockFinancialDataService: FinancialDataService = mock[FinancialDataService]

  private val service = new ManageCentralAssessmentService(mockFinancialDataService, mockReturnsUserAnswersService, returnsDateUtils)

  private val chargeReference = testCentralAssessmentPayment.chargeReference
  private val centralAssessmentPeriodKey = PeriodKey(testCentralAssessmentPeriodKey)
  private val otherPeriodKey = PeriodKey("26KJ")
  private val expectedViewModel =
    ManageCentralAssessmentViewModel(testCentralAssessmentPayment, centralAssessmentPeriodKey, returnsDateUtils).value
  private val saveError = ErrorModel(INTERNAL_SERVER_ERROR, "Unexpected error setting user answers, status: 500")

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockFinancialDataService, mockReturnsUserAnswersService)
  }

  "buildViewModel" - {

    "must return the view model when the central assessment was raised for the given period" in {
      when(mockFinancialDataService.getCentralAssessment(eqTo(vpdId), eqTo(chargeReference))(using any()))
        .thenReturn(Future.successful(Some(testCentralAssessmentPayment)))

      whenReady(service.buildViewModel(vpdId, chargeReference, centralAssessmentPeriodKey)) { result =>
        result mustBe Right(expectedViewModel)
      }
    }

    "must return a not found error when no central assessment exists for the charge reference" in {
      when(mockFinancialDataService.getCentralAssessment(eqTo(vpdId), eqTo(chargeReference))(using any()))
        .thenReturn(Future.successful(None))

      whenReady(service.buildViewModel(vpdId, chargeReference, centralAssessmentPeriodKey)) { result =>
        result.left.map(_.status) mustBe Left(NOT_FOUND)
      }
    }

    "must return a not found error when the central assessment was raised for a different period" in {
      when(mockFinancialDataService.getCentralAssessment(eqTo(vpdId), eqTo(chargeReference))(using any()))
        .thenReturn(Future.successful(Some(testCentralAssessmentPayment)))

      whenReady(service.buildViewModel(vpdId, chargeReference, otherPeriodKey)) { result =>
        result.left.map(_.status) mustBe Left(NOT_FOUND)
      }
    }

    "must return a not found error when the central assessment has no period" in {
      when(mockFinancialDataService.getCentralAssessment(eqTo(vpdId), eqTo(chargeReference))(using any()))
        .thenReturn(Future.successful(Some(testCentralAssessmentPayment.copy(periodKey = None))))

      whenReady(service.buildViewModel(vpdId, chargeReference, centralAssessmentPeriodKey)) { result =>
        result.left.map(_.status) mustBe Left(NOT_FOUND)
      }
    }

    "must return a not found error when the central assessment has no period from date" in {
      when(mockFinancialDataService.getCentralAssessment(eqTo(vpdId), eqTo(chargeReference))(using any()))
        .thenReturn(Future.successful(Some(testCentralAssessmentPayment.copy(periodFromDate = None))))

      whenReady(service.buildViewModel(vpdId, chargeReference, centralAssessmentPeriodKey)) { result =>
        result.left.map(_.status) mustBe Left(NOT_FOUND)
      }
    }

    "must return an internal server error when the financial data cannot be retrieved" in {
      when(mockFinancialDataService.getCentralAssessment(eqTo(vpdId), eqTo(chargeReference))(using any()))
        .thenReturn(Future.failed(new RuntimeException("Connector error")))

      whenReady(service.buildViewModel(vpdId, chargeReference, centralAssessmentPeriodKey)) { result =>
        result.left.map(_.status) mustBe Left(INTERNAL_SERVER_ERROR)
      }
    }
  }

  "saveAnswer" - {

    "must save the answer against the existing returns user answers for the period" in {
      val existingAnswers = testCentralAssessmentReturnsUserAnswers
      val captor: ArgumentCaptor[ReturnsUserAnswers] = ArgumentCaptor.forClass(classOf[ReturnsUserAnswers])
      when(mockReturnsUserAnswersService.set(any())(any())).thenReturn(Future.successful(Right(HttpResponse(OK, ""))))

      whenReady(service.saveAnswer(Some(existingAnswers), vpdId, centralAssessmentPeriodKey, ManageCentralAssessment.SubmitReturn)) { result =>
        verify(mockReturnsUserAnswersService).set(captor.capture())(any())
        val saved = captor.getValue

        saved.startedTime mustBe existingAnswers.startedTime
        saved.periodKey mustBe testCentralAssessmentPeriodKey
        saved.get(ManageCentralAssessmentPage) mustBe Some(ManageCentralAssessment.SubmitReturn)
        result mustBe Right(saved)
      }
    }

    "must create returns user answers for the period when the return has not been started" in {
      val captor: ArgumentCaptor[ReturnsUserAnswers] = ArgumentCaptor.forClass(classOf[ReturnsUserAnswers])
      when(mockReturnsUserAnswersService.set(any())(any())).thenReturn(Future.successful(Right(HttpResponse(OK, ""))))

      whenReady(service.saveAnswer(None, vpdId, centralAssessmentPeriodKey, ManageCentralAssessment.PayCharge)) { result =>
        verify(mockReturnsUserAnswersService).set(captor.capture())(any())
        val saved = captor.getValue

        saved.vpdId mustBe vpdId.value
        saved.periodKey mustBe testCentralAssessmentPeriodKey
        saved.get(ManageCentralAssessmentPage) mustBe Some(ManageCentralAssessment.PayCharge)
        result mustBe Right(saved)
      }
    }

    "must return the error when the user answers cannot be saved" in {
      when(mockReturnsUserAnswersService.set(any())(any())).thenReturn(Future.successful(Left(saveError)))

      whenReady(service.saveAnswer(Some(testCentralAssessmentReturnsUserAnswers), vpdId, centralAssessmentPeriodKey, ManageCentralAssessment.SubmitReturn)) { result =>
        result mustBe Left(saveError)
      }
    }
  }
}
