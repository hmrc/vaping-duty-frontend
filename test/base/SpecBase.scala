/*
 * Copyright 2025 HM Revenue & Customs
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

package base

import config.FrontendAppConfig
import connectors.SubscriptionConnector
import connectors.contactPreference.{EmailVerificationConnector, SubmitPreferencesConnector}
import connectors.returns.GetReturnsConnector
import controllers.actions.*
import controllers.actions.contactPreference.{DataRequiredAction, DataRequiredActionImpl, DataRetrievalAction, FakeDataRetrievalAction}
import controllers.actions.enrolment.*
import controllers.actions.returns.{FakeReturnsDataRetrievalAction, ReturnsDataRetrievalAction}
import data.TestData
import models.ChargeReference
import models.contactPreference.PreferenceUserAnswers
import models.enrolment.EnrolmentUserAnswers
import models.returns.ReturnsUserAnswers
import org.mockito.ArgumentMatchers
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatest.{OptionValues, TryValues}
import org.scalatestplus.mockito.MockitoSugar.mock
import play.api.Application
import play.api.i18n.{Messages, MessagesApi}
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.FakeRequest
import play.api.test.Helpers.stubControllerComponents
import services.returns.{DutyRateService, ObligationService, ReturnsUserAnswersService}
import uk.gov.hmrc.http.HeaderCarrier
import utils.ReturnsDateUtils

import scala.concurrent.ExecutionContext

trait SpecBase
  extends AnyFreeSpec
    with Matchers
    with TryValues
    with OptionValues
    with ScalaFutures
    with IntegrationPatience
    with TestData {

  def messages(app: Application): Messages = app.injector.instanceOf[MessagesApi].preferred(FakeRequest())

  protected def applicationBuilder(userAnswers: Option[PreferenceUserAnswers] = None,
                                   enrolmentUserAnswers: Option[EnrolmentUserAnswers] = None,
                                   returnsUserAnswers: Option[ReturnsUserAnswers] = None,
                                   directDebitEnabled: Boolean = true): GuiceApplicationBuilder =
    new GuiceApplicationBuilder()
      .overrides(
        bind[DataRequiredAction].to[DataRequiredActionImpl],
        bind[ApprovedVapingManufacturerAuthAction].to[FakeApprovedVapingManufacturerAuthAction],
        bind[CheckSignedInAction].to[FakeCheckSignedInAction],
        bind[CheckInsolvencyAction].to[FakeCheckInsolvencyAction],
        bind[EnrolmentClaimAuthAction].to[FakeClaimEnrolmentAuthAction],
        bind[DataRetrievalAction].toInstance(new FakeDataRetrievalAction(userAnswers)),
        bind[EnrolmentDataRetrievalAction].toInstance(new FakeEnrolmentDataRetrievalAction(enrolmentUserAnswers)),
        bind[ReturnsDataRetrievalAction].toInstance(new FakeReturnsDataRetrievalAction(returnsUserAnswers))
      )
      .configure(
        "features.directDebitEnabled" -> directDebitEnabled
      )
  
  given hc: HeaderCarrier = HeaderCarrier()
  given ec: ExecutionContext = scala.concurrent.ExecutionContext.Implicits.global
  given Messages = messages(app)

  private lazy val app: Application = applicationBuilder().build()
  
  val fakeApprovedVapingManufacturerAuthAction: FakeApprovedVapingManufacturerAuthAction = 
    new FakeApprovedVapingManufacturerAuthAction(stubControllerComponents().parsers)
  
  val fakeCheckInsolvencyAction: FakeCheckInsolvencyAction =
    new FakeCheckInsolvencyAction

  val fakeDirectDebitEnabledAction: FakeDirectDebitEnabledAction =
    new FakeDirectDebitEnabledAction
  
  // Common mocks for config and connectors
  val mockAppConfig: FrontendAppConfig = mock[FrontendAppConfig]
  val mockEmailVerificationConnector: EmailVerificationConnector = mock[EmailVerificationConnector]
  val mockSubscriptionConnector: SubscriptionConnector = mock[SubscriptionConnector]
  val mockSubmitPreferencesConnector: SubmitPreferencesConnector = mock[SubmitPreferencesConnector]
  
  // Common mocks for returns domain
  val mockObligationService: ObligationService = mock[ObligationService]
  val mockReturnsUserAnswersService: ReturnsUserAnswersService = mock[ReturnsUserAnswersService]
  val mockDutyRateService: DutyRateService = mock[DutyRateService]
  val mockGetReturnsConnector: GetReturnsConnector = mock[GetReturnsConnector]
  
  // Common utilities (uses clock from TestData trait)
  val returnsDateUtils: ReturnsDateUtils = new ReturnsDateUtils(clock)

  // ChargeReference is a value class, so at runtime mocks receive the underlying String.
  // Mockito's eq must therefore compare against the raw value, not the ChargeReference wrapper.
  def eqChargeReference(chargeReference: ChargeReference): ChargeReference =
    ArgumentMatchers.eq(chargeReference.value).asInstanceOf[ChargeReference]
}
