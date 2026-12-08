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

package services.returns

import com.google.inject.{Inject, Singleton}
import connectors.returns.ObligationsConnector
import models.identifiers.{PeriodKey, VpdId}
import models.obligations.Obligation
import models.returns.ReturnsUserAnswers
import queries.returns.ObligationsQuery
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

@Singleton
class ObligationService @Inject()(
                                   obligationsConnector: ObligationsConnector
                                 )(using ExecutionContext) {

  def getObligations(vpdId: VpdId)(using HeaderCarrier): Future[Seq[Obligation]] =
    obligationsConnector.getObligations(vpdId)

  // Uses the obligations saved in the user answers when present, falling back to the Obligations API
  def getObligations(userAnswers: ReturnsUserAnswers, vpdId: VpdId)(using HeaderCarrier): Future[Seq[Obligation]] =
    userAnswers.get(ObligationsQuery) match {
      case Some(obligations) => Future.successful(obligations)
      case None              => getObligations(vpdId)
    }

  def getObligationByPeriodKey(vpdId: VpdId, periodKey: PeriodKey)
                              (using HeaderCarrier): Future[Option[Obligation]] =
    getObligations(vpdId).map(ObligationService.findObligation(periodKey, _))

  // Uses the obligations saved in the user answers when present; fails if the period key has no obligation
  def getObligation(userAnswers: ReturnsUserAnswers, vpdId: VpdId, periodKey: PeriodKey)
                   (using HeaderCarrier): Future[Obligation] =
    getObligations(userAnswers, vpdId).flatMap { obligations =>
      Future.fromTry(ObligationService.requireObligation(periodKey, obligations).toTry)
    }
}

object ObligationService {

  def findObligation(periodKey: PeriodKey, obligations: Seq[Obligation]): Option[Obligation] =
    obligations.find(_.periodKey == periodKey.toString)

  def requireObligation(periodKey: PeriodKey, obligations: Seq[Obligation]): Either[IllegalStateException, Obligation] =
    findObligation(periodKey, obligations).toRight {
      val availableKeys = if (obligations.isEmpty) "none" else obligations.map(_.periodKey).mkString(", ")
      IllegalStateException(
        s"Period key '${periodKey.value}' not found in obligations. Available period keys: $availableKeys"
      )
    }
}
