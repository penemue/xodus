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
package jetbrains.exodus.env

import jetbrains.exodus.ByteIterable
import jetbrains.exodus.bindings.LongBinding
import jetbrains.exodus.env.BitmapImpl.Companion.asEntry
import jetbrains.exodus.env.BitmapImpl.Companion.asLong
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class BitmapEntryTest {

    @Test
    fun `values with all bits set or a single bit set or cleared are encoded in one byte`() {
        assertEncodedAsTag(-1L, 0)
        for (i in 0 until Long.SIZE_BITS) {
            assertEncodedAsTag(1L shl i, i + 1)
            assertEncodedAsTag((1L shl i).inv(), i + Long.SIZE_BITS + 1)
        }
    }

    @Test
    fun `other values are encoded as long`() {
        val random = Random(42)
        val values = longArrayOf(0L, 3L, 6040L, Long.MAX_VALUE - 1, 3L.inv()) + LongArray(1000) { random.nextLong() }
        for (value in values) {
            if (value.countOneBits() == 1 || value.countOneBits() >= Long.SIZE_BITS - 1) continue
            assertArrayEquals(LongBinding.longToEntry(value).bytes(), value.asEntry.bytes())
            assertEquals(value, value.asEntry.asLong)
        }
    }

    private fun assertEncodedAsTag(value: Long, tag: Int) {
        val entry = value.asEntry
        assertArrayEquals(byteArrayOf(tag.toByte()), entry.bytes())
        assertEquals(value, entry.asLong)
    }

    private fun ByteIterable.bytes(): ByteArray = bytesUnsafe.copyOf(length)
}
