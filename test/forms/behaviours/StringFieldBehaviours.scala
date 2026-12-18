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

package forms.behaviours

import play.api.data.{Form, FormError}

trait StringFieldBehaviours extends FieldBehaviours {

    def fieldWithMaxLength(form: Form[_],
                           fieldName: String,
                           maxLength: Int,
                           lengthError: FormError): Unit = {

      s"not bind strings longer than $maxLength characters" in {

        forAll(stringsLongerThan(maxLength) -> "longString") {
          (string: String) =>
            val result = form.bind(Map(fieldName -> checkFilteredLength(string, maxLength))).apply(fieldName)
            result.errors must contain only lengthError
        }
      }
    }

    def emailFieldWithMaxLength(form: Form[_],
                                fieldName: String,
                                maxLength: Int,
                                errors: Seq[FormError]): Unit = {

      s"not bind strings longer than $maxLength characters" in {

        forAll(stringsLongerThan(maxLength) -> "longString") {
          (string: String) =>
            val result = form.bind(Map(fieldName -> checkFilteredLength(string, maxLength))).apply(fieldName)
            result.errors mustBe errors
      }
    }
  }
}

private def checkFilteredLength(s: String, maxLength: Int): String = {
  // Formatters remove whitespace or call trim, and trim also strips control characters (e.g. \u0000) that
  // isWhitespace does not match. Removing both here stops a bound string dropping to maxLength or below.
  // Padding the filtered string to maxLength + 1 when the length is too short.
  val filteredString = s.filterNot(c => c.isWhitespace || c.isControl)

  if (filteredString.lengthIs <= maxLength) {
    filteredString.padTo(maxLength + 1, 'a')
  } else {
    filteredString
  }
}
