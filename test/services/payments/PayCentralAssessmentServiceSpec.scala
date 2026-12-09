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
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatest.BeforeAndAfterEach
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.http.Status.NOT_FOUND
import viewmodels.payments.PayCentralAssessmentViewModel

import scala.concurrent.Future

class PayCentralAssessmentServiceSpec extends SpecBase with BeforeAndAfterEach {

  private val mockFinancialDataService: FinancialDataService = mock[FinancialDataService]

  private val service = new PayCentralAssessmentService(mockFinancialDataService, returnsDateUtils)

  private val chargeReference = testCentralAssessmentPayment.chargeReference
  private val centralAssessmentPeriodKey = PeriodKey(testCentralAssessmentPeriodKey)
  private val lookupError = ErrorModel(NOT_FOUND, "No central assessment found")
  private val expectedViewModel = PayCentralAssessmentViewModel(testCentralAssessmentPayment, centralAssessmentPeriodKey, returnsDateUtils).value

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockFinancialDataService)
  }

  "buildViewModel" - {

    "must return the view model when the central assessment was raised for the given period" in {
      when(mockFinancialDataService.getCentralAssessmentForPeriod(eqTo(vpdId), eqChargeReference(chargeReference), eqTo(centralAssessmentPeriodKey))(using any()))
        .thenReturn(Future.successful(Right(testCentralAssessmentPayment)))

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

    "must return a not found error when the central assessment has no period from date" in {
      when(mockFinancialDataService.getCentralAssessmentForPeriod(eqTo(vpdId), eqChargeReference(chargeReference), eqTo(centralAssessmentPeriodKey))(using any()))
        .thenReturn(Future.successful(Right(testCentralAssessmentPayment.copy(periodFromDate = None))))

      whenReady(service.buildViewModel(vpdId, chargeReference, centralAssessmentPeriodKey)) { result =>
        result.left.map(_.status) mustBe Left(NOT_FOUND)
      }
    }
  }
}
