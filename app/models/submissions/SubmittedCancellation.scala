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

package models.submissions

import models.cancellation.ReasonForCancellation
import play.api.libs.json.{Json, OWrites}

import java.time.LocalDate

// The cancellation as the backend reads it, at the top level: field names are the backend's keys.
// A group member disbands the group; anyone else de-registers and provides a reason.
final case class SubmittedCancellation(
  isGroupMember: Boolean,
  cancelRegistrationDate: Option[LocalDate] = None,
  reasonForCancellation: Option[String] = None,
  changeGroupRegistrationNumber: Option[String] = None,
  cancelGroupRegistrationDate: Option[LocalDate] = None
)

object SubmittedCancellation {

  given writes: OWrites[SubmittedCancellation] = Json.writes[SubmittedCancellation]

  def disband(date: LocalDate): SubmittedCancellation =
    SubmittedCancellation(isGroupMember = true, cancelGroupRegistrationDate = Some(date))

  // The group's reg number is posted only when the business is joining a group
  def deRegister(date: LocalDate, reason: ReasonForCancellation, groupRegistrationNumber: Option[String]): SubmittedCancellation =
    SubmittedCancellation(
      isGroupMember                 = false,
      cancelRegistrationDate        = Some(date),
      reasonForCancellation         = Some(deRegReason(reason)),
      changeGroupRegistrationNumber = groupRegistrationNumber.filter(_ => reason == ReasonForCancellation.BusinessIsPartOfTheGroup)
    )

  // The backend matches the iForm DeRegReason text and not the frontend's keys TODO: maybe look to improve this.
  private[submissions] def deRegReason(reason: ReasonForCancellation): String =
    reason match {
      case ReasonForCancellation.NoLongerNeedToBeRegistered       => "Cease to be registerable person"
      case ReasonForCancellation.AllMachineGamesAreExcluded       => "Machine Games located on premises are all excluded machines"
      case ReasonForCancellation.NoMachineGamesAreAvailableToPlay => "Machine Games located on premises cease to be made available to others for play"
      case ReasonForCancellation.AllTakingsFromMGDAreExcluded     => "All takings from machines are excluded (e.g. Charity)"
      case ReasonForCancellation.BusinessIsPartOfTheGroup         => "Join Machine Games duty group"
    }
}
