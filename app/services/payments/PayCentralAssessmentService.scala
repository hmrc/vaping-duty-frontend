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

import connectors.payments.PaymentConnector
import models.ChargeReference
import models.emailverification.ErrorModel
import models.identifiers.{PeriodKey, VpdId}
import models.payments.{StartPaymentRequest, StartPaymentResponse}
import play.api.Logging
import play.api.http.Status.INTERNAL_SERVER_ERROR
import play.api.i18n.Messages
import uk.gov.hmrc.http.HeaderCarrier
import utils.ReturnsDateUtils
import viewmodels.payments.PayCentralAssessmentViewModel

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class PayCentralAssessmentService @Inject()(
                                             financialDataService: FinancialDataService,
                                             connector: PaymentConnector,
                                             returnsDateUtils: ReturnsDateUtils
                                           )(using ExecutionContext) extends Logging {

  private val START_PAYMENT_ERROR_MESSAGE = "Unable to start payment for charge reference"

  def buildViewModel(vpdId: VpdId, chargeReference: ChargeReference, periodKey: PeriodKey)
                    (using HeaderCarrier, Messages): Future[Either[ErrorModel, PayCentralAssessmentViewModel]] =
    financialDataService.getCentralAssessmentForPeriod(vpdId, chargeReference, periodKey)
      .map(_.map(PayCentralAssessmentViewModel(_, periodKey, returnsDateUtils)))

  def startPayment(
                    vpdId: VpdId,
                    chargeReference: ChargeReference,
                    periodKey: PeriodKey,
                    returnUrl: String,
                    backUrl: String
                  )(using HeaderCarrier): Future[Either[ErrorModel, StartPaymentResponse]] =
    financialDataService.getCentralAssessmentForPeriod(vpdId, chargeReference, periodKey).flatMap {
      case Right(centralAssessment) =>
        connector.startPayment(
            StartPaymentRequest.forVpd(vpdId, chargeReference, centralAssessment.payment.amountDue, returnUrl, backUrl)
          )
          .map(Right(_))
          .recover { case e: Exception =>
            logger.warn("[PayCentralAssessmentService][startPayment] Error starting payment for charge reference " +
              s"${chargeReference.value}. Message: ${e.getMessage}")
            Left(ErrorModel(INTERNAL_SERVER_ERROR, s"$START_PAYMENT_ERROR_MESSAGE ${chargeReference.value}"))
          }
      case Left(error) =>
        Future.successful(Left(error))
    }
}
