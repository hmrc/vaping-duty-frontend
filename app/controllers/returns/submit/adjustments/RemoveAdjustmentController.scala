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

package controllers.returns.submit.adjustments

import controllers.actions.{ApprovedVapingManufacturerAuthAction, CheckInsolvencyAction}
import controllers.actions.returns.{ReturnsDataRequiredAction, ReturnsDataRetrievalAction}
import controllers.returns.PeriodKeyExtraction
import forms.returns.adjustments.RemoveAdjustmentFormProvider
import models.identifiers.PeriodKey
import models.Mode
import models.returns.ReturnsConstants
import pages.returns.adjustments.AdjustmentListPage
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.returns.AdjustmentCheckYourAnswersService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.returns.submit.adjustments.RemoveAdjustmentViewModel
import views.html.returns.submit.adjustments.RemoveAdjustmentView

import javax.inject.Inject
import scala.concurrent.ExecutionContext

class RemoveAdjustmentController @Inject()(
                                            override val messagesApi: MessagesApi,
                                            identify: ApprovedVapingManufacturerAuthAction,
                                            checkInsolvency: CheckInsolvencyAction,
                                            getData: ReturnsDataRetrievalAction,
                                            requireData: ReturnsDataRequiredAction,
                                            formProvider: RemoveAdjustmentFormProvider,
                                            adjustmentCheckYourAnswersService: AdjustmentCheckYourAnswersService,
                                            val controllerComponents: MessagesControllerComponents,
                                            view: RemoveAdjustmentView
                                          )(using ExecutionContext) extends FrontendBaseController with I18nSupport with PeriodKeyExtraction {

  val form: Form[Boolean] = formProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] = (identify andThen checkInsolvency andThen getData andThen requireData).async {
    implicit request =>
      withPeriodKey(ReturnsConstants.QUERY_PARAM_ADJUSTMENT_PERIOD) { adjustmentPeriod =>
        adjustmentCheckYourAnswersService
          .removalData(request.userAnswers.get(AdjustmentListPage), adjustmentPeriod, request.enrolmentVpdId)
          .map(_.map(data => RemoveAdjustmentViewModel(data.entry, data.obligation, data.dutyRate)))
          .map {
            case Some(vm) => Ok(view(request.periodKey, adjustmentPeriod, form, vm, mode))
            case None => Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          }
      }
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (identify andThen checkInsolvency andThen getData andThen requireData).async {
    implicit request =>
      withPeriodKey(ReturnsConstants.QUERY_PARAM_ADJUSTMENT_PERIOD) { adjustmentPeriod =>
        form.bindFromRequest().fold(
          formWithErrors =>
            adjustmentCheckYourAnswersService
              .removalData(request.userAnswers.get(AdjustmentListPage), adjustmentPeriod, request.enrolmentVpdId)
              .map(_.map(data => RemoveAdjustmentViewModel(data.entry, data.obligation, data.dutyRate)))
              .map {
                case Some(vm) => BadRequest(view(request.periodKey, adjustmentPeriod, formWithErrors, vm, mode))
                case None => Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
              },

          confirmed =>
            adjustmentCheckYourAnswersService
              .handleRemoval(request.userAnswers, adjustmentPeriod, confirmed)
              .map { _ =>
                Redirect(withPeriod(
                  controllers.returns.submit.adjustments.routes.AdjustmentCheckYourAnswersController.onPageLoad(mode).url,
                  request.periodKey
                ))
              }
        )
      }
  }

  private def withPeriod(url: String, periodKey: PeriodKey): String = s"$url?period=${periodKey.value}"
}
