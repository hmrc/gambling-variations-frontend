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

package models.licencespremises

import models.{Enumerable, Journey, WithName}
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.Aliases.Text
import uk.gov.hmrc.govukfrontend.views.viewmodels.hint.Hint
import uk.gov.hmrc.govukfrontend.views.viewmodels.radios.RadioItem

sealed trait LicencesAndPremisesRadioOptions

object LicencesAndPremisesRadioOptions extends Enumerable.Implicits {

  case object Online extends WithName("online") with LicencesAndPremisesRadioOptions
  case object ByPost extends WithName("byPost") with LicencesAndPremisesRadioOptions

  val values: Seq[LicencesAndPremisesRadioOptions] = Seq(
    Online,
    ByPost
  )

  def derivedFrom(premisesCount: Int): LicencesAndPremisesRadioOptions =
    if (premisesCount > 0) Online else ByPost

  def options(journey: Journey)(implicit messages: Messages): Seq[RadioItem] = values.zipWithIndex.map { case (value, index) =>
    RadioItem(
      content    = Text(messages(journey.messageKey(s"LicencesPremises.${value.toString}"))),
      value      = Some(value.toString),
      id         = Some(s"value_$index"),
      hint       = Some(Hint(content = Text(messages(journey.messageKey(s"LicencesPremises.${value.toString}.hint"))))),
      attributes = Map("data-testid" -> s"licences-premises-${value.toString}")
    )
  }

  implicit val enumerable: Enumerable[LicencesAndPremisesRadioOptions] =
    Enumerable(values.map(v => v.toString -> v)*)
}
