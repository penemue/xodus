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

import jetbrains.exodus.core.dataStructures.persistent.PersistentObjectCache
import org.junit.Assert
import org.junit.Test

class HitRateCounterTest {

    @Test
    fun testLockedCounterAdjustment() = checkAdjustment(LockedHitRateCounter())

    @Test
    fun testConcurrentCounterAdjustment() = checkAdjustment(ConcurrentHitRateCounter())

    @Test
    fun testConcurrentCounterSetsCounts() {
        val counter = ConcurrentHitRateCounter()
        repeat(10) { counter.incAttempts() }
        counter.attempts = 3
        counter.hits = 2
        counter.incAttempts()
        counter.incHits()
        Assert.assertEquals(4, counter.attempts)
        Assert.assertEquals(3, counter.hits)
    }

    @Test
    fun testConcurrentCounterCountsAreNotNegative() {
        val counter = ConcurrentHitRateCounter()
        counter.attempts = -5
        Assert.assertEquals(0, counter.attempts)
    }

    @Test
    fun testNoCounterCountsNothing() {
        repeat(10) {
            NoHitRateCounter.incAttempts()
            NoHitRateCounter.incHits()
        }
        NoHitRateCounter.attempts = 5
        NoHitRateCounter.adjust()
        Assert.assertEquals(0, NoHitRateCounter.attempts)
        Assert.assertEquals(0, NoHitRateCounter.hits)
    }

    @Test
    fun testPersistentCacheVersionsShareCounter() {
        val cache = PersistentObjectCache<Int, String>(100)
        cache.cacheObject(1, "1")
        val version = cache.getClone(null)
        Assert.assertNotNull(cache.tryKey(1))
        Assert.assertNull(version.tryKey(2))
        Assert.assertEquals(2, cache.attempts)
        Assert.assertEquals(1, cache.hits)
        Assert.assertEquals(2, version.attempts)
        Assert.assertEquals(1, version.hits)
        version.adjustHitRate()
        cache.close()
        Assert.assertEquals(0.5f, version.hitRate(), 1e-6f)
    }

    private fun checkAdjustment(counter: HitRateCounter) {
        repeat(200) { counter.incAttempts() }
        repeat(150) { counter.incHits() }
        // 200 lookups are too few to halve the counts
        counter.adjust()
        Assert.assertEquals(200, counter.attempts)
        Assert.assertEquals(150, counter.hits)
        repeat(300) { counter.incAttempts() }
        repeat(250) { counter.incHits() }
        counter.adjust()
        Assert.assertEquals(250, counter.attempts)
        Assert.assertEquals(200, counter.hits)
    }
}
