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
package jetbrains.exodus.core.dataStructures.persistent

import jetbrains.exodus.core.dataStructures.hash.LongIterator

internal fun skipTail(source: LongIterator, key: Long): LongIterator = SkipLessThanLongIterator(source, key)

private class SkipLessThanLongIterator(private val source: LongIterator, private val key: Long) : LongIterator {

    private var next = 0L
    private var hasNext = fetchNext()

    override fun hasNext() = hasNext

    override fun nextLong(): Long {
        if (!hasNext) {
            throw NoSuchElementException()
        }
        return next.also { hasNext = fetchNext() }
    }

    override fun next() = nextLong()

    override fun remove() = throw UnsupportedOperationException()

    private fun fetchNext(): Boolean {
        while (source.hasNext()) {
            val candidate = source.nextLong()
            if (candidate >= key) {
                next = candidate
                return true
            }
        }
        return false
    }
}