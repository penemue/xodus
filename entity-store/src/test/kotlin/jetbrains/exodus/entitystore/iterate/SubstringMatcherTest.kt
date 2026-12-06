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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SubstringMatcherTest {

    @Test
    fun `every char matches chars related to it by case as in String contains ignoring case`() {
        val chars = (Char.MIN_VALUE..Char.MAX_VALUE).filterNot { it.isSurrogate() }
        val groups = chars.groupBy { it.uppercaseChar().lowercaseChar() }
        for (needle in chars) {
            val matcher = SubstringMatcher(needle.toString(), true)
            val related = listOf(needle, needle.uppercaseChar(), needle.lowercaseChar(), needle.titlecaseChar())
                .flatMap { groups[it.uppercaseChar().lowercaseChar()].orEmpty() + it }
                .toSet()
            for (char in related) {
                assertEquals(
                    "'$char' contains '$needle'",
                    char.toString().contains(needle, ignoreCase = true),
                    matcher.matches(char.toString())
                )
            }
        }
    }

    @Test
    fun `chars with special case mappings match all chars as in String contains ignoring case`() {
        val chars = (Char.MIN_VALUE..Char.MAX_VALUE).filterNot { it.isSurrogate() }.map { it.toString() }
        for (needle in SPECIAL_CHARS) {
            val matcher = SubstringMatcher(needle.toString(), true)
            for (char in chars) {
                assertEquals(
                    "'$char' contains '$needle'",
                    char.contains(needle, ignoreCase = true),
                    matcher.matches(char)
                )
            }
        }
    }

    @Test
    fun `all chars with the same folded char match each other`() {
        val groups = (Char.MIN_VALUE..Char.MAX_VALUE)
            .filterNot { it.isSurrogate() }
            .groupBy { it.uppercaseChar().lowercaseChar() }
            .values
            .filter { it.size > 1 }
        for (group in groups) {
            for (needle in group) {
                val matcher = SubstringMatcher(needle.toString(), true)
                for (char in group) {
                    assertTrue("'$char' contains '$needle'", char.toString().contains(needle, ignoreCase = true))
                    assertTrue("'$char' matches '$needle'", matcher.matches(char.toString()))
                }
            }
        }
    }

    @Test
    fun `random strings match as in String contains`() {
        val random = Random(42)
        repeat(100_000) {
            val string = randomString(random, random.nextInt(12))
            val needle = randomString(random, random.nextInt(5))
            for (ignoreCase in listOf(true, false)) {
                assertEquals(
                    "'$string' contains '$needle', ignoreCase = $ignoreCase",
                    string.contains(needle, ignoreCase),
                    SubstringMatcher(needle, ignoreCase).matches(string)
                )
            }
        }
    }

    private fun randomString(random: Random, length: Int) = buildString {
        repeat(length) {
            append(ALPHABET[random.nextInt(ALPHABET.size)])
        }
    }

    private companion object {

        val SPECIAL_CHARS = "Iiİı\u017FsSß\u1E9Eµ\u039C\u03BCσςΣ\u212A\u212B\u01C5\u0345\u1FBEÿ\u0178\u10D0\u1C90\u0390\u1FD3"

        val ALPHABET = listOf(
            "a", "A", "i", "I", "İ", "ı", "s", "S", "ſ", "ß", "ẞ", "µ", "Μ",
            "μ", "σ", "ς", "Σ", "k", "K", "K", "д", "Д", "ᲁ", "ა",
            "Ა", "𐐀", "𐐨", "\uD801", "\uDC00", "1", " ", "é", "É", "ÿ", "Ÿ"
        )
    }
}
