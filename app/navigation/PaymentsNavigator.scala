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

package navigation

import controllers.routes
import models.ChargeReference
import models.payments.ManageCentralAssessment
import models.returns.ReturnsUserAnswers
import pages.*
import pages.payments.ManageCentralAssessmentPage
import play.api.Logging
import play.api.mvc.Call

import javax.inject.Singleton

@Singleton
class PaymentsNavigator extends Logging {

  private val PERIOD_QUERY_PARAM = "period"

  private def withPeriod(call: Call, periodKey: String): Call =
    Call(call.method, s"${call.url}?$PERIOD_QUERY_PARAM=$periodKey")

  private def normalRoutes(chargeReference: ChargeReference): Page => ReturnsUserAnswers => Call = {
    case ManageCentralAssessmentPage => ua => manageCentralAssessmentPageRoutes(ua, chargeReference)
    case _                           => _  => routes.JourneyRecoveryController.onPageLoad()
  }

  private def manageCentralAssessmentPageRoutes(ua: ReturnsUserAnswers, chargeReference: ChargeReference): Call =
    ua.get(ManageCentralAssessmentPage) match {
      case Some(ManageCentralAssessment.SubmitReturn) =>
        withPeriod(controllers.returns.submit.routes.BeforeYouStartController.onPageLoad(), ua.periodKey)
      // The intermediate pay page is still to be built, so stay on this page for now
      case Some(ManageCentralAssessment.PayCharge)    =>
        withPeriod(controllers.payments.routes.ManageCentralAssessmentController.onPageLoad(chargeReference), ua.periodKey)
      case None                                       =>
        routes.JourneyRecoveryController.onPageLoad()
    }

  def nextPage(page: Page, userAnswers: ReturnsUserAnswers, chargeReference: ChargeReference): Call =
    normalRoutes(chargeReference)(page)(userAnswers)
}
