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

package controllers.returns.submit

import controllers.actions.{ApprovedVapingManufacturerAuthAction, CheckInsolvencyAction}
import controllers.actions.returns.ReturnsDataRetrievalAction
import models.identifiers.PeriodKey
import models.returns.ReturnsUserAnswers
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.returns.{ObligationService, ReturnsUserAnswersService}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.ReturnsDateUtils
import viewmodels.returns.submit.BeforeYouStartViewModel
import views.html.returns.submit.BeforeYouStartView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class BeforeYouStartController @Inject()(
                                          override val messagesApi: MessagesApi,
                                          identify: ApprovedVapingManufacturerAuthAction,
                                          checkInsolvency: CheckInsolvencyAction,
                                          sessionRepository: ReturnsUserAnswersService,
                                          obligationService: ObligationService,
                                          returnsDateUtils: ReturnsDateUtils,
                                          val controllerComponents: MessagesControllerComponents,
                                          view: BeforeYouStartView,
                                          getData: ReturnsDataRetrievalAction
                                        )(using ExecutionContext) extends FrontendBaseController with I18nSupport with Logging {


  def onPageLoad(): Action[AnyContent] = (identify andThen checkInsolvency andThen getData).async {
    implicit request =>
      val periodKey = PeriodKey(request.getQueryString("period").getOrElse(""))

      val ua = request.userAnswers match {
        case Some(existingUa) if existingUa.periodKey == periodKey.toString =>
          existingUa
        case _ =>
          ReturnsUserAnswers.getEmptyReturnsUA(request.enrolmentVpdId, periodKey)
      }

      obligationService.getObligations(request.enrolmentVpdId).flatMap { obligations =>
        BeforeYouStartViewModel(obligations, periodKey, returnsDateUtils) match {
          case Some(vm) =>
            sessionRepository.set(ua).map(_ => Ok(view(periodKey, vm)))
          case None =>
            logger.warn(s"[BeforeYouStartController][onPageLoad] No obligation found for period ${periodKey.value}" +
                ", redirecting to journey recovery")
            Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
        }
      }
  }
}
