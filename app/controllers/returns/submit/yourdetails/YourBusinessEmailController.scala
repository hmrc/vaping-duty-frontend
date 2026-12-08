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

package controllers.returns.submit.yourdetails

import controllers.actions.{ApprovedVapingManufacturerAuthAction, CheckInsolvencyAction}
import controllers.actions.returns.*
import forms.returns.yourdetails.YourBusinessEmailFormProvider
import models.Mode
import models.obligations.Obligation
import models.requests.returns.ReturnsDataRequest
import navigation.ReturnsNavigator
import pages.returns.yourdetails.YourBusinessEmailPage
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.returns.{ObligationService, ReturnsUserAnswersService, YourDetailsService}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.returns.submit.yourdetails.YourBusinessEmailView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class YourBusinessEmailController @Inject()(
                                       override val messagesApi: MessagesApi,
                                       sessionRepository: ReturnsUserAnswersService,
                                       navigator: ReturnsNavigator,
                                       identify: ApprovedVapingManufacturerAuthAction,
                                       checkInsolvency: CheckInsolvencyAction,
                                       getData: ReturnsDataRetrievalAction,
                                       requireData: ReturnsDataRequiredAction,
                                       obligationService: ObligationService,
                                       yourDetailsService: YourDetailsService,
                                       formProvider: YourBusinessEmailFormProvider,
                                       val controllerComponents: MessagesControllerComponents,
                                       view: YourBusinessEmailView
                                     )(implicit ec: ExecutionContext) extends FrontendBaseController with I18nSupport {

  val form: Form[String] = formProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] = (identify andThen checkInsolvency andThen getData andThen requireData).async {
    implicit request =>
      val preparedForm = request.userAnswers.get(YourBusinessEmailPage) match {
        case None => form
        case Some(value) => form.fill(value)
      }

      yourDetailsService.allTasksCompleted(request.userAnswers, request.enrolmentVpdId).flatMap {
        case false => Future.successful(Redirect(controllers.returns.submit.routes.ReturnSubmissionRecoveryController.onPageLoad().url + s"?period=${request.periodKey.value}"))
        case true  =>
          obligation.map { obligation =>
            Ok(view(request.periodKey, preparedForm, mode, obligation))
          }
      }
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (identify andThen checkInsolvency andThen getData andThen requireData).async {
    implicit request =>
      form.bindFromRequest().fold(
        formWithErrors =>
          obligation.map { obligation =>
            BadRequest(view(request.periodKey, formWithErrors, mode, obligation))
          },

        value =>
          for {
            updatedAnswers <- Future.fromTry(request.userAnswers.set(YourBusinessEmailPage, value))
            _ <- sessionRepository.set(updatedAnswers)
          } yield Redirect(navigator.nextPage(YourBusinessEmailPage, mode, updatedAnswers))
      )
  }

  private def obligation(using request: ReturnsDataRequest[?]): Future[Obligation] =
    obligationService.getObligation(request.userAnswers, request.enrolmentVpdId, request.periodKey)
}
