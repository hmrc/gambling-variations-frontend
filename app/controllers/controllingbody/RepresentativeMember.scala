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

package controllers.controllingbody

import models.UserAnswers
import pages.groupmembers.{GroupMemberBusinessNamePage, GroupMemberIsRepMemberOfGroupPage, GroupMembersSection}
import play.api.libs.json.JsObject

// A controlling body exists only for a group, and the registration of a group holds no name of its own, so the name is
// that of the group member which the backend flags as the representative member. A member who has left is not
// skipped, since the flag is what the backend holds. The controlling body section holds no name when the
// representative member is the controlling body.
object RepresentativeMember {

  def name(answers: UserAnswers): Option[String] =
    memberKeys(answers)
      .find(businessPartnerNumber => answers.get(GroupMemberIsRepMemberOfGroupPage(businessPartnerNumber)).contains(true))
      .flatMap(businessPartnerNumber => answers.get(GroupMemberBusinessNamePage(businessPartnerNumber)))

  // The members are keyed by business partner number, and no page reads the section whole
  private def memberKeys(answers: UserAnswers): Seq[String] =
    GroupMembersSection.path.asSingleJson(answers.data).asOpt[JsObject].fold(Seq.empty[String])(_.fields.map(_._1).toSeq)
}
