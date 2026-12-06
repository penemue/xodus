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

import org.junit.Assert
import org.junit.Test
import kotlin.concurrent.thread

class StripedCounterTest {

    @Test
    fun testNewCounterIsZero() {
        Assert.assertEquals(0L, StripedCounter().sum())
    }

    @Test
    fun testSumsIncrementsOfSequentialThreads() {
        val counter = StripedCounter()
        repeat(THREADS) { thread { repeat(INCREMENTS) { counter.increment() } }.join() }
        Assert.assertEquals(THREADS.toLong() * INCREMENTS, counter.sum())
    }

    @Test
    fun testSumsIncrementsOfConcurrentThreads() {
        val counter = StripedCounter()
        List(THREADS) { thread { repeat(INCREMENTS) { counter.increment() } } }.forEach { it.join() }
        Assert.assertEquals(THREADS.toLong() * INCREMENTS, counter.sum())
    }

    private companion object {
        const val THREADS = 8
        const val INCREMENTS = 100_000
    }
}
