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

import controllers.actions.returns.ReturnsDataRetrievalAction
import controllers.actions.{ApprovedVapingManufacturerAuthAction, CheckInsolvencyAction}
import models.ChargeReference
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.payments.PayCentralAssessmentService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.payments.PayCentralAssessmentView

import javax.inject.Inject
import scala.concurrent.ExecutionContext

class PayCentralAssessmentController @Inject()(
                                                override val messagesApi: MessagesApi,
                                                identify: ApprovedVapingManufacturerAuthAction,
                                                checkInsolvency: CheckInsolvencyAction,
                                                getData: ReturnsDataRetrievalAction,
                                                service: PayCentralAssessmentService,
                                                val controllerComponents: MessagesControllerComponents,
                                                view: PayCentralAssessmentView
                                              )(using ExecutionContext) extends FrontendBaseController with I18nSupport with Logging {

  def onPageLoad(chargeReference: ChargeReference): Action[AnyContent] = (identify andThen checkInsolvency andThen getData).async {
    implicit request =>
      service.buildViewModel(request.enrolmentVpdId, chargeReference, request.periodKey).map {
        case Right(vm) =>
          Ok(view(vm))
        case Left(error) =>
          logger.warn(s"[PayCentralAssessmentController][onPageLoad] Unable to pay charge reference ${chargeReference.value}. Message: ${error.message}")
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
      }
  }
}
