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
import models.obligations.{Obligation, ObligationStatus}
import models.payments.ManageCentralAssessment
import models.returns.ReturnsUserAnswers
import pages.payments.ManageCentralAssessmentPage
import play.api.Logging
import play.api.http.Status.{INTERNAL_SERVER_ERROR, NOT_FOUND}
import play.api.i18n.Messages
import services.returns.{ObligationService, ReturnsUserAnswersService}
import uk.gov.hmrc.http.HeaderCarrier
import utils.ReturnsDateUtils
import viewmodels.payments.ManageCentralAssessmentViewModel

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success}

class ManageCentralAssessmentService @Inject()(
                                                financialDataService: FinancialDataService,
                                                returnsUserAnswersService: ReturnsUserAnswersService,
                                                obligationService: ObligationService,
                                                returnsDateUtils: ReturnsDateUtils
                                              )(using ExecutionContext) extends Logging {

  private val NO_OPEN_OBLIGATION_MESSAGE = "No open obligation found for period"
  private val OBLIGATIONS_ERROR_MESSAGE  = "Unable to retrieve obligations for period"

  def buildViewModel(vpdId: VpdId, chargeReference: ChargeReference, periodKey: PeriodKey)
                    (using HeaderCarrier, Messages): Future[Either[ErrorModel, ManageCentralAssessmentViewModel]] =
    financialDataService.getCentralAssessmentForPeriod(vpdId, chargeReference, periodKey).flatMap {
      case Right(centralAssessment) =>
        checkOpenObligation(vpdId, periodKey)
          .map(_.map(_ => ManageCentralAssessmentViewModel(centralAssessment, periodKey, returnsDateUtils)))
      case Left(error) =>
        Future.successful(Left(error))
    }

  private def checkOpenObligation(vpdId: VpdId, periodKey: PeriodKey)
                                 (using HeaderCarrier): Future[Either[ErrorModel, Obligation]] =
    obligationService.getObligationByPeriodKey(vpdId, periodKey)
      .map(_.filter(_.openOrFulfilledStatus == ObligationStatus.O.toString)
          .toRight(ErrorModel(NOT_FOUND, s"$NO_OPEN_OBLIGATION_MESSAGE ${periodKey.value}"))
      )
      .recover { case e: Exception =>
        logger.warn(s"[ManageCentralAssessmentService][checkOpenObligation] Error retrieving obligations. Message: ${e.getMessage}")
        Left(ErrorModel(INTERNAL_SERVER_ERROR, s"$OBLIGATIONS_ERROR_MESSAGE ${periodKey.value}"))
      }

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
