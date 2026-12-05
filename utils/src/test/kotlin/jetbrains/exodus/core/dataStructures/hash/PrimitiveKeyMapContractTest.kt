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
package jetbrains.exodus.core.dataStructures.hash

import org.junit.Assert
import org.junit.Test
import java.util.AbstractMap

abstract class PrimitiveKeyMapContractTest<K : Any> {

    abstract fun newMap(): MutableMap<K, String?>

    abstract fun key(i: Int): K

    /**
     * A key of another boxed type that is numerically equal to `key(1)`.
     */
    abstract val foreignKey: Any

    @Test
    fun testEqualMapsHaveEqualHashCodes() {
        val left = newMap().apply { put(key(1), "a"); put(key(2), null) }
        val right = newMap().apply { put(key(2), null); put(key(1), "a") }
        Assert.assertEquals(left, right)
        Assert.assertEquals(left.hashCode(), right.hashCode())
        Assert.assertEquals(mapOf(key(1) to "a", key(2) to null).hashCode(), left.hashCode())
    }

    @Test
    fun testEntryEqualsMapEntry() {
        val entry = newMap().apply { put(key(1), "a") }.entries.single()
        val expected = AbstractMap.SimpleEntry(key(1), "a")
        Assert.assertEquals(expected, entry)
        Assert.assertEquals(entry, expected)
        Assert.assertEquals(expected.hashCode(), entry.hashCode())
        Assert.assertNotEquals(entry, AbstractMap.SimpleEntry(key(1), "b"))
        Assert.assertNotEquals(entry, AbstractMap.SimpleEntry(foreignKey, "a"))
    }

    @Test
    fun testForeignKeyType() {
        val map = newMap().apply { put(key(1), "a") }
        @Suppress("UNCHECKED_CAST")
        val untyped = map as MutableMap<Any?, String?>
        for (key in listOf(foreignKey, null)) {
            Assert.assertNull(untyped[key])
            Assert.assertFalse(untyped.containsKey(key))
            Assert.assertNull(untyped.remove(key))
            Assert.assertFalse((map.entries as Set<Any>).contains(AbstractMap.SimpleEntry(key, "a")))
        }
        Assert.assertTrue((map.entries as Set<Any>).contains(AbstractMap.SimpleEntry(key(1), "a")))
        Assert.assertEquals(1, map.size)
    }
}
