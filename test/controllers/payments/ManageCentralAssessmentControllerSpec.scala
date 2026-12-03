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
import forms.payments.ManageCentralAssessmentFormProvider
import models.emailverification.ErrorModel
import models.identifiers.PeriodKey
import models.payments.ManageCentralAssessment
import models.returns.ReturnsUserAnswers
import navigation.{PaymentsFakeNavigator, PaymentsNavigator}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar.mock
import pages.payments.ManageCentralAssessmentPage
import play.api.Application
import play.api.http.Status.{INTERNAL_SERVER_ERROR, NOT_FOUND}
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.payments.ManageCentralAssessmentService
import viewmodels.payments.ManageCentralAssessmentViewModel
import views.html.payments.ManageCentralAssessmentView

import scala.concurrent.Future

class ManageCentralAssessmentControllerSpec extends SpecBase {

  private def onwardRoute = Call("GET", "/foo")

  private val FORM_FIELD = "value"
  private val INVALID_VALUE = "invalid"

  // FakeReturnsDataRetrievalAction always gives the request this period key
  private val requestPeriodKey = PeriodKey("26KA")
  private val chargeReference = testCentralAssessmentPayment.chargeReference

  private lazy val manageCentralAssessmentRoute =
    s"${routes.ManageCentralAssessmentController.onPageLoad(chargeReference).url}?period=${requestPeriodKey.value}"
  private lazy val manageCentralAssessmentSubmitRoute =
    s"${routes.ManageCentralAssessmentController.onSubmit(chargeReference).url}?period=${requestPeriodKey.value}"
  private lazy val journeyRecoveryUrl = controllers.routes.JourneyRecoveryController.onPageLoad().url

  private val form = new ManageCentralAssessmentFormProvider()()

  private val notFoundError = ErrorModel(NOT_FOUND, "No central assessment found")
  private val saveError = ErrorModel(INTERNAL_SERVER_ERROR, "Unable to save")

  private val answeredUserAnswers: ReturnsUserAnswers =
    testCentralAssessmentReturnsUserAnswers.set(ManageCentralAssessmentPage, ManageCentralAssessment.SubmitReturn).success.value

  private val viewModel: ManageCentralAssessmentViewModel =
    ManageCentralAssessmentViewModel(testCentralAssessmentPayment, requestPeriodKey, returnsDateUtils).value

  private def mockServiceReturning(
                                    viewModelResult: Future[Either[ErrorModel, ManageCentralAssessmentViewModel]]
                                  ): ManageCentralAssessmentService = {
    val mockService: ManageCentralAssessmentService = mock[ManageCentralAssessmentService]
    when(mockService.buildViewModel(eqTo(vpdId), eqTo(chargeReference), eqTo(requestPeriodKey))(using any(), any()))
      .thenReturn(viewModelResult)
    mockService
  }

  private def buildApplication(service: ManageCentralAssessmentService,
                               returnsUserAnswers: Option[ReturnsUserAnswers] = None): Application =
    applicationBuilder(returnsUserAnswers = returnsUserAnswers)
      .overrides(
        bind[ManageCentralAssessmentService].toInstance(service),
        bind[PaymentsNavigator].toInstance(new PaymentsFakeNavigator(onwardRoute))
      )
      .build()

  "ManageCentralAssessmentController" - {

    "onPageLoad" - {

      "must return OK and the correct view for a GET" in {
        val mockService = mockServiceReturning(Future.successful(Right(viewModel)))
        val application = buildApplication(mockService)

        running(application) {
          val request = FakeRequest(GET, manageCentralAssessmentRoute)
          val result = route(application, request).value

          val view = application.injector.instanceOf[ManageCentralAssessmentView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, viewModel)(request, messages(application)).toString
          verify(mockService).buildViewModel(eqTo(vpdId), eqTo(chargeReference), eqTo(requestPeriodKey))(using any(), any())
        }
      }

      "must populate the view correctly on a GET when the question has previously been answered" in {
        val mockService = mockServiceReturning(Future.successful(Right(viewModel)))
        val application = buildApplication(mockService, Some(answeredUserAnswers))

        running(application) {
          val request = FakeRequest(GET, manageCentralAssessmentRoute)
          val result = route(application, request).value

          val view = application.injector.instanceOf[ManageCentralAssessmentView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual
            view(form.fill(ManageCentralAssessment.SubmitReturn), viewModel)(request, messages(application)).toString
        }
      }

      "must redirect to Journey Recovery when the central assessment cannot be retrieved" in {
        val application = buildApplication(mockServiceReturning(Future.successful(Left(notFoundError))))

        running(application) {
          val request = FakeRequest(GET, manageCentralAssessmentRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
        }
      }
    }

    "onSubmit" - {

      Seq(ManageCentralAssessment.SubmitReturn, ManageCentralAssessment.PayCharge).foreach { answer =>
        s"must save the answer and redirect to the next page when '$answer' is submitted" in {
          val mockService = mockServiceReturning(Future.successful(Right(viewModel)))
          when(mockService.saveAnswer(eqTo(None), eqTo(vpdId), eqTo(requestPeriodKey), eqTo(answer))(using any()))
            .thenReturn(Future.successful(Right(testCentralAssessmentReturnsUserAnswers)))
          val application = buildApplication(mockService)

          running(application) {
            val request = FakeRequest(POST, manageCentralAssessmentSubmitRoute)
              .withFormUrlEncodedBody(FORM_FIELD -> answer.toString)
            val result = route(application, request).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
            verify(mockService).saveAnswer(eqTo(None), eqTo(vpdId), eqTo(requestPeriodKey), eqTo(answer))(using any())
          }
        }
      }

      Seq("" -> "no option is selected", INVALID_VALUE -> "an invalid option is submitted").foreach { case (value, description) =>
        s"must return a Bad Request and errors when $description" in {
          val mockService = mockServiceReturning(Future.successful(Right(viewModel)))
          val application = buildApplication(mockService)

          running(application) {
            val request = FakeRequest(POST, manageCentralAssessmentSubmitRoute)
              .withFormUrlEncodedBody(FORM_FIELD -> value)
            val result = route(application, request).value

            val boundForm = form.bind(Map(FORM_FIELD -> value))
            val view = application.injector.instanceOf[ManageCentralAssessmentView]

            status(result) mustEqual BAD_REQUEST
            contentAsString(result) mustEqual view(boundForm, viewModel)(request, messages(application)).toString
            verify(mockService, never()).saveAnswer(any(), any(), any(), any())(using any())
          }
        }
      }

      "must redirect to Journey Recovery when the answer cannot be saved" in {
        val mockService = mockServiceReturning(Future.successful(Right(viewModel)))
        when(mockService.saveAnswer(any(), any(), any(), any())(using any()))
          .thenReturn(Future.successful(Left(saveError)))
        val application = buildApplication(mockService)

        running(application) {
          val request = FakeRequest(POST, manageCentralAssessmentSubmitRoute)
            .withFormUrlEncodedBody(FORM_FIELD -> ManageCentralAssessment.SubmitReturn.toString)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
        }
      }

      "must redirect to Journey Recovery when the central assessment cannot be retrieved" in {
        val mockService = mockServiceReturning(Future.successful(Left(notFoundError)))
        val application = buildApplication(mockService)

        running(application) {
          val request = FakeRequest(POST, manageCentralAssessmentSubmitRoute)
            .withFormUrlEncodedBody(FORM_FIELD -> ManageCentralAssessment.SubmitReturn.toString)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual journeyRecoveryUrl
          verify(mockService, never()).saveAnswer(any(), any(), any(), any())(using any())
        }
      }
    }
  }
}
