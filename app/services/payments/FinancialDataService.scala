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

import connectors.payments.FinancialDataConnector
import models.ChargeReference
import models.emailverification.ErrorModel
import models.identifiers.{PeriodKey, VpdId}
import models.payments.{CentralAssessmentCharge, OutstandingCharge, ViewPaymentsResponse}
import play.api.Logging
import play.api.http.Status.{INTERNAL_SERVER_ERROR, NOT_FOUND}
import uk.gov.hmrc.http.HeaderCarrier

import java.time.LocalDate
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class FinancialDataService @Inject()(
                                      connector: FinancialDataConnector,
                                      classifier: PaymentsClassifier
                                    )(using ExecutionContext) extends Logging {

  def getPayments(vpdId: VpdId)(using HeaderCarrier): Future[ViewPaymentsResponse] =
    connector.getPayments(vpdId).map(classifier.classify)

  def getOutstandingPayment(vpdId: VpdId, chargeReference: ChargeReference)(using HeaderCarrier): Future[OutstandingCharge] =
    getPayments(vpdId).map { payments =>
      payments.outstanding
        .find(_.chargeReference == chargeReference)
        .getOrElse(
          // scalafix:off DisableSyntax.throw
          throw new NoSuchElementException(s"No outstanding payment found for charge reference: ${chargeReference.value}")
        )
    }

  def getCentralAssessment(vpdId: VpdId, chargeReference: ChargeReference)(using HeaderCarrier): Future[Option[CentralAssessmentCharge]] =
    getPayments(vpdId).map { payments =>
      payments.outstanding.collectFirst {
        case charge: CentralAssessmentCharge if charge.chargeReference == chargeReference => charge
      }
    }

  // Returns the central assessment for the charge reference, only when it was raised for the given period
  def getCentralAssessmentForPeriod(vpdId: VpdId, chargeReference: ChargeReference, periodKey: PeriodKey)
                                   (using HeaderCarrier): Future[Either[ErrorModel, CentralAssessmentCharge]] =
    getCentralAssessment(vpdId, chargeReference)
      .map {
        case Some(payment) if payment.periodKey == periodKey.value =>
          Right(payment)
        case Some(_) =>
          Left(ErrorModel(NOT_FOUND, s"Central assessment for charge reference ${chargeReference.value} is not for period ${periodKey.value}"))
        case None =>
          Left(ErrorModel(NOT_FOUND, s"No central assessment found for charge reference ${chargeReference.value}"))
      }
      .recover { case e: Exception =>
        logger.warn(s"[FinancialDataService][getCentralAssessmentForPeriod] Error retrieving financial data. Message: ${e.getMessage}")
        Left(ErrorModel(INTERNAL_SERVER_ERROR, s"Error retrieving central assessment for charge reference ${chargeReference.value}"))
      }

  def getPaymentDueDate(vpdId: VpdId, chargeReference: ChargeReference)
                       (using HeaderCarrier): Future[Option[LocalDate]] =
    getOutstandingPayment(vpdId, chargeReference)
      .map(outstandingPayment => Some(outstandingPayment.dueDate))
      .recover {
        case _: NoSuchElementException => None
        case _ => None
      }
}