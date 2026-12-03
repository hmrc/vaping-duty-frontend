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

import base.SpecBase
import controllers.routes
import models.payments.ManageCentralAssessment
import pages.*
import pages.payments.ManageCentralAssessmentPage

class PaymentsNavigatorSpec extends SpecBase {

  private val navigator = new PaymentsNavigator
  private val chargeReference = testCentralAssessmentPayment.chargeReference

  private def answeredWith(answer: ManageCentralAssessment) =
    testCentralAssessmentReturnsUserAnswers.set(ManageCentralAssessmentPage, answer).success.value

  "PaymentsNavigator" - {

    "must go from ManageCentralAssessment to BeforeYouStart for the assessed period when submit my return is selected" in {
      navigator.nextPage(ManageCentralAssessmentPage, answeredWith(ManageCentralAssessment.SubmitReturn), chargeReference).url mustBe
        s"${controllers.returns.submit.routes.BeforeYouStartController.onPageLoad().url}?period=$testCentralAssessmentPeriodKey"
    }

    "must go from ManageCentralAssessment back to ManageCentralAssessment for the assessed period when pay central assessment charge is selected" in {
      navigator.nextPage(ManageCentralAssessmentPage, answeredWith(ManageCentralAssessment.PayCharge), chargeReference).url mustBe
        s"${controllers.payments.routes.ManageCentralAssessmentController.onPageLoad(chargeReference).url}?period=$testCentralAssessmentPeriodKey"
    }

    "must go from ManageCentralAssessment to JourneyRecovery when no answer has been saved" in {
      navigator.nextPage(ManageCentralAssessmentPage, testCentralAssessmentReturnsUserAnswers, chargeReference) mustBe
        routes.JourneyRecoveryController.onPageLoad()
    }

    "must go from an unknown page to JourneyRecovery" in {
      case object UnknownPage extends Page

      navigator.nextPage(UnknownPage, testCentralAssessmentReturnsUserAnswers, chargeReference) mustBe
        routes.JourneyRecoveryController.onPageLoad()
    }
  }
}
