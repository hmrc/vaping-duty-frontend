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

import models.ChargeReference
import models.emailverification.ErrorModel
import models.identifiers.{PeriodKey, VpdId}
import models.payments.{ManageCentralAssessment, OutstandingPayment}
import models.returns.ReturnsUserAnswers
import pages.payments.ManageCentralAssessmentPage
import play.api.Logging
import play.api.http.Status.{INTERNAL_SERVER_ERROR, NOT_FOUND}
import play.api.i18n.Messages
import services.returns.ReturnsUserAnswersService
import uk.gov.hmrc.http.HeaderCarrier
import utils.ReturnsDateUtils
import viewmodels.payments.ManageCentralAssessmentViewModel

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success}

class ManageCentralAssessmentService @Inject()(
                                                financialDataService: FinancialDataService,
                                                returnsUserAnswersService: ReturnsUserAnswersService,
                                                returnsDateUtils: ReturnsDateUtils
                                              )(using ExecutionContext) extends Logging {

  // Builds the page view model for the central assessment, only when it was raised for the given period
  def buildViewModel(vpdId: VpdId, chargeReference: ChargeReference, periodKey: PeriodKey)
                    (using HeaderCarrier, Messages): Future[Either[ErrorModel, ManageCentralAssessmentViewModel]] =
    getCentralAssessment(vpdId, chargeReference, periodKey).map(_.flatMap { payment =>
      ManageCentralAssessmentViewModel(payment, periodKey, returnsDateUtils).toRight(
        ErrorModel(NOT_FOUND, s"Central assessment for charge reference ${chargeReference.value} has no period")
      )
    })

  private def getCentralAssessment(vpdId: VpdId, chargeReference: ChargeReference, periodKey: PeriodKey)
                                  (using HeaderCarrier): Future[Either[ErrorModel, OutstandingPayment]] =
    financialDataService.getCentralAssessment(vpdId, chargeReference)
      .map {
        case Some(payment) if payment.periodKey.contains(periodKey.value) =>
          Right(payment)
        case Some(_) =>
          Left(ErrorModel(NOT_FOUND, s"Central assessment for charge reference ${chargeReference.value} is not for period ${periodKey.value}"))
        case None =>
          Left(ErrorModel(NOT_FOUND, s"No central assessment found for charge reference ${chargeReference.value}"))
      }
      .recover { case e: Exception =>
        logger.warn(s"[ManageCentralAssessmentService][getCentralAssessment] Error retrieving financial data. Message: ${e.getMessage}")
        Left(ErrorModel(INTERNAL_SERVER_ERROR, s"Error retrieving central assessment for charge reference ${chargeReference.value}"))
      }

  // Saves the answer against the returns user answers for the assessed period, creating them if the return has not been started
  def saveAnswer(userAnswers: Option[ReturnsUserAnswers], vpdId: VpdId, periodKey: PeriodKey, answer: ManageCentralAssessment)
                (using HeaderCarrier): Future[Either[ErrorModel, ReturnsUserAnswers]] = {
    val currentAnswers = userAnswers.getOrElse(ReturnsUserAnswers.getEmptyReturnsUA(vpdId, periodKey))

    currentAnswers.set(ManageCentralAssessmentPage, answer) match {
      case Success(updatedAnswers) =>
        returnsUserAnswersService.set(updatedAnswers).map(_.map(_ => updatedAnswers))
      case Failure(e) =>
        logger.warn(s"[ManageCentralAssessmentService][saveAnswer] Unable to set answer. Message: ${e.getMessage}")
        Future.successful(Left(ErrorModel(INTERNAL_SERVER_ERROR, s"Unable to set answer for period ${periodKey.value}")))
    }
  }
}
