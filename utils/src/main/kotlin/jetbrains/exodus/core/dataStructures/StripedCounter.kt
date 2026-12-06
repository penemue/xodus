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
package jetbrains.exodus.core.dataStructures

import java.lang.invoke.MethodHandles

/**
 * A statistics counter that many threads increment concurrently and that is read rarely.
 */
class StripedCounter {

    private val slots = LongArray((SLOT_MASK + 2) * SLOT_STRIDE)

    fun increment() {
        val index = slotIndex(Thread.currentThread().threadId().toInt() and SLOT_MASK)
        SLOTS.getAndAdd(slots, index, 1L) as Long
    }

    fun sum(): Long = (0..SLOT_MASK).sumOf { SLOTS.getOpaque(slots, slotIndex(it)) as Long }

    private companion object {

        // Slots are 128 bytes (16 longs) apart, so no two of them share a cache line on common platforms:
        // - Apple M1-M4 and IBM POWER have 128-byte cache lines (hw.cachelinesize is 128 on macOS);
        // - x86-64 has 64-byte lines, but the Intel adjacent-line prefetcher fetches them in 128-byte aligned
        //   pairs, so two threads writing to the two halves of a pair still slow each other down;
        // - ARM Neoverse (AWS Graviton, Ampere) has 64-byte lines.
        // The JDK pads @Contended fields by 128 bytes for the same reason (-XX:ContendedPaddingWidth=128).
        // The array itself is not aligned to 128 bytes, and the stride alone keeps every slot in its own line.
        const val SLOT_STRIDE = 16

        val SLOT_MASK = Runtime.getRuntime().availableProcessors().minus(1).takeHighestOneBit().shl(1).coerceAtLeast(1) - 1

        val SLOTS = MethodHandles.arrayElementVarHandle(LongArray::class.java)

        // the first stride is skipped to keep the slots away from the array header
        fun slotIndex(slot: Int) = (slot + 1) * SLOT_STRIDE
    }
}
