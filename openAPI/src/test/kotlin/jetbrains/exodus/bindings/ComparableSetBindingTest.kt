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
}

private fun <T : Comparable<T>> comparableSetOf(vararg items: T): ComparableSet<T> =
    ComparableSet<T>().apply { items.forEach { addItem(it) } }

@Suppress("UNCHECKED_CAST")
private fun <T : Comparable<T>> ComparableSet<T>.copyThroughEntry(): ComparableSet<T> =
    ComparableSetBinding.entryToComparableSet(ComparableSetBinding.comparableSetToEntry(this)) as ComparableSet<T>
