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

package controllers.returns.submit.spoilt

import controllers.actions.{ApprovedVapingManufacturerAuthAction, CheckInsolvencyAction}
import controllers.actions.returns.{ReturnsDataRequiredAction, ReturnsDataRetrievalAction}
import forms.returns.AddSpoiltAdjustmentFormProvider
import models.requests.returns.ReturnsDataRequest
import models.{Mode, NormalMode, TaskStatus}
import models.returns.SpoiltVolumeByPeriod
import navigation.ReturnsNavigator
import pages.returns.{DeclareSpoiltProductsPage, SpoiltCheckYourAnswersPage, SpoiltVolumeByPeriodPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, Messages, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import services.returns.{ReturnsUserAnswersService, SpoiltCheckYourAnswersService, TaskStatusService}
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.returns.submit.spoilt.SpoiltCheckYourAnswersViewModel
import views.html.returns.submit.spoilt.SpoiltCheckYourAnswersView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class SpoiltCheckYourAnswersController @Inject()(
                                                  override val messagesApi: MessagesApi,
                                                  sessionRepository: ReturnsUserAnswersService,
                                                  navigator: ReturnsNavigator,
                                                  identify: ApprovedVapingManufacturerAuthAction,
                                                  checkInsolvency: CheckInsolvencyAction,
                                                  getData: ReturnsDataRetrievalAction,
                                                  requireData: ReturnsDataRequiredAction,
                                                  formProvider: AddSpoiltAdjustmentFormProvider,
                                                  spoiltCheckYourAnswersService: SpoiltCheckYourAnswersService,
                                                  val controllerComponents: MessagesControllerComponents,
                                                  view: SpoiltCheckYourAnswersView
                                                )(using ExecutionContext) extends FrontendBaseController with I18nSupport {

  val form: Form[Boolean] = formProvider()

  def onPageLoad(mode: Mode = NormalMode): Action[AnyContent] = (identify andThen checkInsolvency andThen getData andThen requireData).async {
    implicit request =>

      if (TaskStatusService.declareSpoiltProductsTaskStatus(request.userAnswers) != TaskStatus.Completed) {
        Future.successful(Redirect(controllers.returns.submit.routes.ReturnSubmissionRecoveryController.onPageLoad().url + s"?period=${request.periodKey.value}"))
      } else {
        val declareSpoiltProducts = request.userAnswers.get(DeclareSpoiltProductsPage)
        val spoiltList = request.userAnswers.get(SpoiltVolumeByPeriodPage)

        buildViewModel(declareSpoiltProducts, spoiltList, request, mode)
          .map { vm =>
            val preparedForm = request.userAnswers.get(SpoiltCheckYourAnswersPage) match {
              case None => form
              case Some(value) => form.fill(value)
            }

            Ok(view(request.periodKey, vm, preparedForm, mode))
          }
      }
  }

  def onSubmit(mode: Mode = NormalMode): Action[AnyContent] = (identify andThen checkInsolvency andThen getData andThen requireData).async {
    implicit request =>

      val declareSpoiltProducts = request.userAnswers.get(DeclareSpoiltProductsPage)
      val spoiltList = request.userAnswers.get(SpoiltVolumeByPeriodPage)

      declareSpoiltProducts match {
        case Some(false) =>
          redirectToNextPageWithoutAddingAnother(request, mode)
        case _ =>
          spoiltCheckYourAnswersService
            .hasAvailablePeriodsToAdd(spoiltList, request.periodKey, request.enrolmentVpdId)
            .flatMap {
              case false =>
                redirectToNextPageWithoutAddingAnother(request, mode)
              case true =>
                form.bindFromRequest().fold(
                  formWithErrors =>
                    buildViewModel(declareSpoiltProducts, spoiltList, request, mode)
                      .map(vm => BadRequest(view(request.periodKey, vm, formWithErrors, mode))),

                  value =>
                    for {
                      updatedAnswers <- Future.fromTry(request.userAnswers.set(SpoiltCheckYourAnswersPage, value))
                      _ <- sessionRepository.set(updatedAnswers)
                    } yield Redirect(navigator.nextPage(SpoiltCheckYourAnswersPage, mode, updatedAnswers))
                )
            }
      }
  }

  private def buildViewModel(
                              declareSpoiltProducts: Option[Boolean],
                              spoiltList: Option[List[SpoiltVolumeByPeriod]],
                              request: ReturnsDataRequest[AnyContent],
                              mode: Mode
                            )(using HeaderCarrier, Messages): Future[SpoiltCheckYourAnswersViewModel] =
    spoiltCheckYourAnswersService.checkYourAnswersData(spoiltList, request.enrolmentVpdId).map { data =>
      SpoiltCheckYourAnswersViewModel(declareSpoiltProducts, spoiltList, data.obligations, request.periodKey, data.dutyRates, mode)
    }

  private def redirectToNextPageWithoutAddingAnother(request: ReturnsDataRequest[AnyContent], mode: Mode)
                                                    (using HeaderCarrier): Future[Result] = {
    for {
      updatedAnswers <- Future.fromTry(request.userAnswers.set(SpoiltCheckYourAnswersPage, false))
      _ <- sessionRepository.set(updatedAnswers)
    } yield Redirect(navigator.nextPage(SpoiltCheckYourAnswersPage, mode, updatedAnswers))
  }
}
