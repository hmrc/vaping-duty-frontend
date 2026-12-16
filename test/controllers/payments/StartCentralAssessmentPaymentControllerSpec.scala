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
import models.payments.StartPaymentResponse
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.Application
import play.api.http.Status.NOT_FOUND
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.payments.PayCentralAssessmentService

import scala.concurrent.Future

class StartCentralAssessmentPaymentControllerSpec extends SpecBase {

  private val chargeReference = testCentralAssessmentPayment.chargeReference
  private val periodKey = PeriodKey(testCentralAssessmentPeriodKey)

  private val paymentResponse = StartPaymentResponse(
    journeyId = "journey-123",
    nextUrl = "https://payment-provider.example.com/pay"
  )

  private lazy val startPaymentRoute =
    s"${routes.StartCentralAssessmentPaymentController.startPayment(chargeReference).url}?period=$periodKey"
  private lazy val startPaymentRouteWithoutPeriod =
    routes.StartCentralAssessmentPaymentController.startPayment(chargeReference).url

  private lazy val expectedReturnUrl = s"$host${routes.ViewPaymentsController.onPageLoad().url}"
  private lazy val expectedBackUrl = s"$host${routes.PayCentralAssessmentController.onPageLoad(chargeReference).url}?period=$periodKey"
  private lazy val journeyRecoveryUrl = controllers.routes.JourneyRecoveryController.onPageLoad().url

  private val lookupError = ErrorModel(NOT_FOUND, "No central assessment found")

  private def mockPayCentralAssessmentService(result: Future[Either[ErrorModel, StartPaymentResponse]]): PayCentralAssessmentService = {
    val mockPayCentralAssessmentService: PayCentralAssessmentService = mock[PayCentralAssessmentService]
    when(mockPayCentralAssessmentService.startPayment(
      eqTo(vpdId),
      eqChargeReference(chargeReference),
      eqTo(periodKey),
      eqTo(expectedReturnUrl),
      eqTo(expectedBackUrl)
    )(using any())).thenReturn(result)
    mockPayCentralAssessmentService
  }

  private def buildApplication(payCentralAssessmentService: PayCentralAssessmentService): Application =
    applicationBuilder()
      .overrides(bind[PayCentralAssessmentService].toInstance(payCentralAssessmentService))
      .build()

  "StartCentralAssessmentPaymentController" - {

    "startPayment" - {

      "must redirect to the payment provider with a back url to the pay central assessment page" in {
        val application = buildApplication(mockPayCentralAssessmentService(Future.successful(Right(paymentResponse))))

        running(application) {
          val request = FakeRequest(GET, startPaymentRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual paymentResponse.nextUrl
        }
      }

      "must redirect to Journey Recovery when the payment cannot be started" in {
        val application = buildApplication(mockPayCentralAssessmentService(Future.successful(Left(lookupError))))

        running(application) {
          val request = FakeRequest(GET, startPaymentRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
        }
      }

      "must redirect to Journey Recovery without starting a payment when there is no period" in {
        val mockPayCentralAssessmentService: PayCentralAssessmentService = mock[PayCentralAssessmentService]
        val application = buildApplication(mockPayCentralAssessmentService)

        running(application) {
          val request = FakeRequest(GET, startPaymentRouteWithoutPeriod)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
        }
      }
    }
  }
}
