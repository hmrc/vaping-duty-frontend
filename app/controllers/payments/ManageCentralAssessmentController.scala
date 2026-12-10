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
import forms.payments.ManageCentralAssessmentFormProvider
import models.ChargeReference
import models.payments.ManageCentralAssessment
import navigation.PaymentsNavigator
import pages.payments.ManageCentralAssessmentPage
import play.api.Logging
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import services.payments.ManageCentralAssessmentService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.payments.ManageCentralAssessmentView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ManageCentralAssessmentController @Inject()(
                                                   override val messagesApi: MessagesApi,
                                                   identify: ApprovedVapingManufacturerAuthAction,
                                                   checkInsolvency: CheckInsolvencyAction,
                                                   getData: ReturnsDataRetrievalAction,
                                                   service: ManageCentralAssessmentService,
                                                   navigator: PaymentsNavigator,
                                                   formProvider: ManageCentralAssessmentFormProvider,
                                                   val controllerComponents: MessagesControllerComponents,
                                                   view: ManageCentralAssessmentView
                                                 )(using ExecutionContext) extends FrontendBaseController with I18nSupport with Logging {

  private val ON_PAGE_LOAD = "onPageLoad"
  private val ON_SUBMIT = "onSubmit"

  val form: Form[ManageCentralAssessment] = formProvider()

  def onPageLoad(chargeReference: ChargeReference): Action[AnyContent] = (identify andThen checkInsolvency andThen getData).async {
    implicit request =>
      service.buildViewModel(request.enrolmentVpdId, chargeReference, request.periodKey).map {
        case Right(vm) =>
          val preparedForm = request.userAnswers.flatMap(_.get(ManageCentralAssessmentPage)).fold(form)(form.fill)
          Ok(view(preparedForm, vm))
        case Left(error) =>
          journeyRecovery(ON_PAGE_LOAD, chargeReference, error.message)
      }
  }

  def onSubmit(chargeReference: ChargeReference): Action[AnyContent] = (identify andThen checkInsolvency andThen getData).async {
    implicit request =>
      service.buildViewModel(request.enrolmentVpdId, chargeReference, request.periodKey).flatMap {
        case Right(vm) =>
          form.bindFromRequest().fold(
            formWithErrors =>
              Future.successful(BadRequest(view(formWithErrors, vm))),
            value =>
              service.saveAnswer(request.userAnswers, request.enrolmentVpdId, request.periodKey, value).map {
                case Right(updatedAnswers) => Redirect(navigator.nextPage(ManageCentralAssessmentPage, updatedAnswers, chargeReference))
                case Left(error)           => journeyRecovery(ON_SUBMIT, chargeReference, error.message)
              }
          )
        case Left(error) =>
          Future.successful(journeyRecovery(ON_SUBMIT, chargeReference, error.message))
      }
  }

  private def journeyRecovery(method: String, chargeReference: ChargeReference, message: String): Result = {
    logger.warn(s"[ManageCentralAssessmentController][$method] Unable to manage charge reference ${chargeReference.value}. Message: $message")
    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
  }
}
