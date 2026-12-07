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
package jetbrains.exodus.bindings

import jetbrains.exodus.ExodusException
import org.junit.Assert
import org.junit.Test

class ComparableSetBindingTest {

    @Test(expected = ExodusException::class)
    fun empty() {
        ComparableSetBinding.comparableSetToEntry(ComparableSet<String>())
    }

    @Test(expected = ClassCastException::class)
    fun mixingTypes() {
        val set = ComparableSet<Int>()
        set.addItem(0)
        @Suppress("UNCHECKED_CAST")
        (set as ComparableSet<String>).addItem("0")
    }

    @Test
    fun strings() {
        val set = comparableSetOf(
            "Xodus", "is", "a", "transactional", "schema-less", "embedded", "database", "written", "in", "pure", "Java"
        )
        Assert.assertFalse(set.addItem("Java"))
        val copy = set.copyThroughEntry()
        Assert.assertTrue(set.isDirty)
        Assert.assertFalse(copy.isDirty)
        Assert.assertEquals(set, copy)
        copy.addItem("not found")
        Assert.assertNotEquals(set, copy)
    }

    @Test
    fun numbers() {
        val set = comparableSetOf(0, -12345, 987, 5, 6, 7)
        Assert.assertFalse(set.addItem(0))
        val copy = set.copyThroughEntry()
        Assert.assertTrue(set.isDirty)
        Assert.assertFalse(copy.isDirty)
        Assert.assertEquals(set, copy)
        copy.addItem(Int.MAX_VALUE)
        Assert.assertNotEquals(set, copy)
    }

    @Test
    fun remove() {
        val set = comparableSetOf(0, -12345, 987, 5, 6, 7)
        Assert.assertFalse(set.addItem(0))
        Assert.assertFalse(set.removeItem(Int.MAX_VALUE))
        val copy = set.copyThroughEntry()
        Assert.assertTrue(set.isDirty)
        Assert.assertFalse(copy.isDirty)
        Assert.assertEquals(set, copy)
        Assert.assertTrue(copy.removeItem(0))
        Assert.assertNotEquals(set, copy)
    }

    @Test
    fun testCaseInsensitive() {
        Assert.assertEquals(0, comparableSetOf("xodus").compareTo(comparableSetOf("Xodus")))
    }

    @Test
    fun caseInsensitiveItems() {
        val set = comparableSetOf("Java")
        Assert.assertFalse(set.addItem("java"))
        Assert.assertEquals(1, set.size())
        Assert.assertTrue(set.containsItem("JAVA"))
        Assert.assertEquals(listOf("Java"), set.copyThroughEntry().toList())
    }

    @Test
    fun equalSetsOfStringsHaveEqualHashCodes() {
        val set = comparableSetOf("xodus", "Java", "ß", "𐐀")
        val other = comparableSetOf("XODUS", "java", "ẞ", "𐐨")
        Assert.assertEquals(set, other)
        Assert.assertEquals(set.hashCode(), other.hashCode())
        Assert.assertTrue(other in hashSetOf(set))
    }

    @Test
    fun notEqualToOtherTypes() {
        Assert.assertNotEquals(comparableSetOf("xodus"), "xodus")
        Assert.assertNotEquals(comparableSetOf(1), comparableSetOf("1"))
    }

    @Test
    fun minus() {
        val set = comparableSetOf(1, 2, 3, 4)
        Assert.assertEquals(comparableSetOf(1, 3), set.minus(comparableSetOf(2, 4, 5)))
        Assert.assertTrue(set.minus(set).isEmpty)
        Assert.assertSame(set, set.minus(null))
        Assert.assertEquals(comparableSetOf("b"), comparableSetOf("A", "b").minus(comparableSetOf("a")))
    }

    @Test
    fun compareTo() {
        val prefix = comparableSetOf(1, 2)
        val longer = comparableSetOf(1, 2, 3)
        val greaterItem = comparableSetOf(1, 3)
        Assert.assertTrue(prefix < longer)
        Assert.assertTrue(longer > prefix)
        Assert.assertTrue(greaterItem > longer)
        Assert.assertTrue(longer < greaterItem)
        Assert.assertEquals(0, longer.compareTo(comparableSetOf(3, 2, 1)))
    }

    @Test
    fun minimumAndMaximum() {
        val numbers = comparableSetOf(5, -12345, 987)
        Assert.assertEquals(-12345, numbers.minimum)
        Assert.assertEquals(987, numbers.maximum)
        val strings = comparableSetOf("b", "A", "c")
        Assert.assertEquals("A", strings.minimum)
        Assert.assertEquals("c", strings.maximum)
    }
}

private fun <T : Comparable<T>> comparableSetOf(vararg items: T): ComparableSet<T> =
    ComparableSet<T>().apply { items.forEach { addItem(it) } }

@Suppress("UNCHECKED_CAST")
private fun <T : Comparable<T>> ComparableSet<T>.copyThroughEntry(): ComparableSet<T> =
    ComparableSetBinding.entryToComparableSet(ComparableSetBinding.comparableSetToEntry(this)) as ComparableSet<T>
