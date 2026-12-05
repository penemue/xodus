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

class LongLongHashMapTest {

    @Test
    fun testEqualMapsHaveEqualHashCodes() {
        val left = LongLongHashMap().apply { put(1L, 2L); put(3L, 4L) }
        val right = LongLongHashMap().apply { put(3L, 4L); put(1L, 2L) }
        Assert.assertEquals(left, right)
        Assert.assertEquals(left.hashCode(), right.hashCode())
        Assert.assertEquals(mapOf(1L to 2L, 3L to 4L).hashCode(), left.hashCode())
        Assert.assertEquals(left.entries.single { it.key == 1L }, AbstractMap.SimpleEntry(1L, 2L))
    }

    @Test
    fun testEntriesContainEntryWithForeignKeyType() {
        val map = LongLongHashMap().apply { put(1L, 2L) }
        Assert.assertFalse((map.entries as Set<Any>).contains(AbstractMap.SimpleEntry(1, 2L)))
        Assert.assertTrue((map.entries as Set<Any>).contains(AbstractMap.SimpleEntry(1L, 2L)))
    }
}
