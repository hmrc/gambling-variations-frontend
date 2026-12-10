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

package queries

import play.api.libs.json.{JsArray, JsPath}

// The partners added in this session, as a whole list
case object NewPartnersQuery extends Gettable[JsArray] with Settable[JsArray] {
  override def path: JsPath = JsPath \ "newPartnersSection"
}

// The flags of a new partner are kept at the same index in flags as its data in modified,
// so removing a partner has to shift both lists, and both queries need the path newPartnersSection.
case object NewPartnersQueryFlags extends Gettable[JsArray] with Settable[JsArray] with Flag {
  override def path: JsPath = JsPath \ "newPartnersSection"
}
