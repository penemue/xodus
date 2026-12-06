/**
 * Copyright 2022 - 2026 Vyacheslav Lukianov
 * Copyright 2010 - 2022 JetBrains s.r.o.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package jetbrains.exodus.entitystore.iterate

/**
 * Finds [value] in strings like [String.contains]. With [ignoreCase], chars are compared the way
 * `String.regionMatches(ignoreCase = true)` compares them.
 */
internal class SubstringMatcher(private val value: String, private val ignoreCase: Boolean) {

    private val foldedValue: CharArray? =
        if (ignoreCase && value.isNotEmpty() && value.none { it.isSurrogate() }) {
            CharArray(value.length) { CaseFolding.TABLE[value[it].code] }
        } else {
            null
        }

    fun matches(s: String): Boolean {
        val folded = foldedValue ?: return s.contains(value, ignoreCase)
        val table = CaseFolding.TABLE
        val first = folded[0]
        // `until` instead of a closed range: the JIT compiles this loop several times slower with `0..last`
        for (i in 0 until s.length - folded.size + 1) {
            if (table[s[i].code] == first && matchesAt(s, i, folded, table)) {
                return true
            }
        }
        return false
    }

    private fun matchesAt(s: String, start: Int, folded: CharArray, table: CharArray): Boolean {
        for (j in 1 until folded.size) {
            if (table[s[start + j].code] != folded[j]) {
                return false
            }
        }
        return true
    }
}

// chars outside surrogate pairs are equal ignoring case if and only if their folded chars are equal
private object CaseFolding {

    @JvmField
    val TABLE = CharArray(Char.MAX_VALUE.code + 1) { it.toChar().uppercaseChar().lowercaseChar() }
}
