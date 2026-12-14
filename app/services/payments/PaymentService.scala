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

import connectors.payments.PaymentConnector
import models.ChargeReference
import models.emailverification.ErrorModel
import models.identifiers.{PeriodKey, VpdId}
import models.payments.{StartPaymentRequest, StartPaymentResponse}
import play.api.Logging
import play.api.http.Status.INTERNAL_SERVER_ERROR
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class PaymentService @Inject()(
                                connector: PaymentConnector,
                                financialDataService: FinancialDataService
                              )(using ExecutionContext) extends Logging {

  private val PENCE_IN_POUND = 100

  def startPayment(
                    vpdId: VpdId,
                    chargeReference: ChargeReference,
                    returnUrl: String,
                    backUrl: String
                  )(using HeaderCarrier): Future[StartPaymentResponse] = {
    for {
      payment  <- financialDataService.getOutstandingPayment(vpdId, chargeReference)
      response <- connector.startPayment(startPaymentRequest(vpdId, chargeReference, payment.amountDue, returnUrl, backUrl))
    } yield response
  }

  // Starts a payment for a central assessment, only when it was raised for the given period
  def startCentralAssessmentPayment(
                                     vpdId: VpdId,
                                     chargeReference: ChargeReference,
                                     periodKey: PeriodKey,
                                     returnUrl: String,
                                     backUrl: String
                                   )(using HeaderCarrier): Future[Either[ErrorModel, StartPaymentResponse]] =
    financialDataService.getCentralAssessmentForPeriod(vpdId, chargeReference, periodKey).flatMap {
      case Right(centralAssessment) =>
        connector.startPayment(startPaymentRequest(vpdId, chargeReference, centralAssessment.payment.amountDue, returnUrl, backUrl))
          .map(Right(_))
          .recover { case e: Exception =>
            logger.warn(s"[PaymentService][startCentralAssessmentPayment] Error starting payment for charge reference ${chargeReference.value}. Message: ${e.getMessage}")
            Left(ErrorModel(INTERNAL_SERVER_ERROR, s"Unable to start payment for charge reference ${chargeReference.value}"))
          }
      case Left(error) =>
        Future.successful(Left(error))
    }

  private def startPaymentRequest(
                                   vpdId: VpdId,
                                   chargeReference: ChargeReference,
                                   amountDue: BigDecimal,
                                   returnUrl: String,
                                   backUrl: String
                                 ): StartPaymentRequest =
    StartPaymentRequest(
      vapingDutyReference = vpdId.value,
      amountInPence = (amountDue * PENCE_IN_POUND).toLong,
      chargeReferenceNumber = Some(chargeReference.value),
      returnUrl = returnUrl,
      backUrl = backUrl
    )

  def startBtaPayment(
                       vpdId: VpdId,
                       chargeReference: Option[ChargeReference],
                       returnUrl: String,
                       backUrl: String
                     )(using HeaderCarrier): Future[StartPaymentResponse] =
    startBtaPayment(vpdId, chargeReference, amountInPence(vpdId, chargeReference), returnUrl, backUrl)

  private def amountInPence(vpdId: VpdId, chargeReference: Option[ChargeReference])(using HeaderCarrier) =
    chargeReference.fold(
      amountInPenceForMultipleCharges(vpdId))
      (chargeReference => amountInPenceForChargeRef(vpdId, chargeReference))

  private def amountInPenceForMultipleCharges(vpdId: VpdId)(using HeaderCarrier) =
    for {
      payments <- financialDataService.getPayments(vpdId)
      amount = payments.totalAccountBalance.filter(_ > 0).getOrElse(
        // scalafix:off DisableSyntax.throw
        throw new NoSuchElementException(s"No positive outstanding balance for VpdId: ${vpdId.value}")
      )
      amountInPence = (amount * 100).toLong
    }
    yield amountInPence

  private def amountInPenceForChargeRef(vpdId: VpdId, chargeReference: ChargeReference)(using HeaderCarrier) =
    for {
      payment <- financialDataService.getOutstandingPayment(vpdId, chargeReference)
      amountInPence = (payment.amountDue * 100).toLong
    } yield amountInPence

  private def startBtaPayment(vpdId: VpdId,
                              chargeRef: Option[ChargeReference],
                              amountInPenceFuture: Future[Long],
                              returnUrl: String,
                              backUrl: String)(using HeaderCarrier) = {
    for {
      amountInPence <- amountInPenceFuture
      request = StartPaymentRequest(
        vapingDutyReference = vpdId.value,
        amountInPence = amountInPence,
        chargeReferenceNumber = chargeRef.map(_.value),
        returnUrl = returnUrl,
        backUrl = backUrl
      )
      response <- connector.startBtaPayment(request)
    } yield response
  }
}