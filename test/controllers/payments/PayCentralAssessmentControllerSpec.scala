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
package controllers.payments

import base.SpecBase
import models.emailverification.ErrorModel
import models.identifiers.PeriodKey
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.Application
import play.api.http.Status.NOT_FOUND
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.payments.PayCentralAssessmentService
import viewmodels.payments.PayCentralAssessmentViewModel
import views.html.payments.PayCentralAssessmentView

import scala.concurrent.Future

class PayCentralAssessmentControllerSpec extends SpecBase {

  // FakeReturnsDataRetrievalAction always gives the request this period key
  private val requestPeriodKey = PeriodKey("26KA")
  private val chargeReference = testCentralAssessmentPayment.chargeReference

  private lazy val payCentralAssessmentRoute =
    s"${routes.PayCentralAssessmentController.onPageLoad(chargeReference).url}?period=${requestPeriodKey.value}"
  private lazy val journeyRecoveryUrl = controllers.routes.JourneyRecoveryController.onPageLoad().url

  private val notFoundError = ErrorModel(NOT_FOUND, "No central assessment found")

  private val viewModel: PayCentralAssessmentViewModel =
    PayCentralAssessmentViewModel(testCentralAssessmentPayment, requestPeriodKey, returnsDateUtils).value

  private def mockServiceReturning(result: Future[Either[ErrorModel, PayCentralAssessmentViewModel]]): PayCentralAssessmentService = {
    val mockService: PayCentralAssessmentService = mock[PayCentralAssessmentService]
    when(mockService.buildViewModel(eqTo(vpdId), eqChargeReference(chargeReference), eqTo(requestPeriodKey))(using any(), any()))
      .thenReturn(result)
    mockService
  }

  private def buildApplication(service: PayCentralAssessmentService): Application =
    applicationBuilder()
      .overrides(bind[PayCentralAssessmentService].toInstance(service))
      .build()

  "PayCentralAssessmentController" - {

    "onPageLoad" - {

      "must return OK and the correct view for a GET" in {
        val mockService = mockServiceReturning(Future.successful(Right(viewModel)))
        val application = buildApplication(mockService)

        running(application) {
          val request = FakeRequest(GET, payCentralAssessmentRoute)
          val result = route(application, request).value

          val view = application.injector.instanceOf[PayCentralAssessmentView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(viewModel)(request, messages(application)).toString
          verify(mockService).buildViewModel(eqTo(vpdId), eqChargeReference(chargeReference), eqTo(requestPeriodKey))(using any(), any())
        }
      }

      "must link the pay now button to the payment journey for the charge" in {
        val application = buildApplication(mockServiceReturning(Future.successful(Right(viewModel))))

        running(application) {
          val request = FakeRequest(GET, payCentralAssessmentRoute)
          val result = route(application, request).value

          status(result) mustEqual OK
          contentAsString(result) must include(
            s"""href="${routes.StartCentralAssessmentPaymentController.startPayment(chargeReference).url}?period=${requestPeriodKey.value}""""
          )
        }
      }

      "must redirect to Journey Recovery when the view model cannot be built" in {
        val application = buildApplication(mockServiceReturning(Future.successful(Left(notFoundError))))

        running(application) {
          val request = FakeRequest(GET, payCentralAssessmentRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
        }
      }
    }
  }
}
