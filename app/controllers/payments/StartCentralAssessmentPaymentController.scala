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

import config.FrontendAppConfig
import controllers.actions.{ApprovedVapingManufacturerAuthAction, CheckInsolvencyAction}
import controllers.returns.PeriodKeyExtraction
import models.ChargeReference
import models.identifiers.PeriodKey
import models.returns.ReturnsConstants
import play.api.Logging
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.payments.PayCentralAssessmentService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController

import javax.inject.Inject
import scala.concurrent.ExecutionContext

class StartCentralAssessmentPaymentController @Inject()(
                                                         identify: ApprovedVapingManufacturerAuthAction,
                                                         checkInsolvency: CheckInsolvencyAction,
                                                         payCentralAssessmentService: PayCentralAssessmentService,
                                                         config: FrontendAppConfig,
                                                         val controllerComponents: MessagesControllerComponents
                                                       )(using ExecutionContext) extends FrontendBaseController with PeriodKeyExtraction with Logging {

  def startPayment(chargeReference: ChargeReference): Action[AnyContent] =
    (identify andThen checkInsolvency).async { implicit request =>
      withPeriodKey(ReturnsConstants.QUERY_PARAM_PERIOD) { periodKey =>
        payCentralAssessmentService.startPayment(
          request.enrolmentVpdId,
          chargeReference,
          periodKey,
          returnUrl,
          backUrl(chargeReference, periodKey)
        ).map {
          case Right(response) =>
            Redirect(response.nextUrl)
          case Left(error) =>
            logger.warn(s"[StartCentralAssessmentPaymentController][startPayment] Unable to start payment for charge reference ${chargeReference.value}. Status: ${error.status} Message: ${error.message}")
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
      }
    }

  private def returnUrl: String =
    s"${config.host}${routes.ViewPaymentsController.onPageLoad().url}"

  private def backUrl(chargeReference: ChargeReference, periodKey: PeriodKey): String =
    s"${config.host}${routes.PayCentralAssessmentController.onPageLoad(chargeReference).url}?${ReturnsConstants.QUERY_PARAM_PERIOD}=${periodKey.value}"
}
