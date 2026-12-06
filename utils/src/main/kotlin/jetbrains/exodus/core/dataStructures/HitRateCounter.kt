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

/**
 * Lookup and hit counts of a cache.
 */
sealed interface HitRateCounter {

    var attempts: Int

    var hits: Int

    fun incAttempts()

    fun incHits()

    /**
     * Halves the counts once more than 256 lookups have been counted, so the hit rate follows recent lookups.
     */
    fun adjust() {
        val hits = hits
        // due to lack of thread-safety the counts can be inconsistent
        val attempts = maxOf(attempts, hits)
        if (attempts > 256) {
            this.attempts = (attempts + 1) shr 1
            this.hits = (hits + 1) shr 1
        }
    }
}

/**
 * A counter that counts nothing.
 */
object NoHitRateCounter : HitRateCounter {

    override var attempts
        get() = 0
        set(_) {}

    override var hits
        get() = 0
        set(_) {}

    override fun incAttempts() {}

    override fun incHits() {}
}

/**
 * Counts of a cache that counts lookups under its own lock.
 */
class LockedHitRateCounter : HitRateCounter {

    override var attempts = 0

    override var hits = 0

    override fun incAttempts() {
        ++attempts
    }

    override fun incHits() {
        ++hits
    }
}

/**
 * Counts of a cache that many threads look up at once without a lock.
 *
 * The counter takes `256 * (n + 1)` bytes, where `n` is the number of available processors rounded up to a power
 * of two.
 */
class ConcurrentHitRateCounter : HitRateCounter {

    private val attemptsCounter = StripedCounter()
    private val hitsCounter = StripedCounter()

    // the counts are the sums of the counters minus these bases, so setting a count does not write to the counters
    @Volatile
    private var attemptsBase = 0L

    @Volatile
    private var hitsBase = 0L

    override var attempts: Int
        get() = count(attemptsCounter, attemptsBase)
        set(value) {
            attemptsBase = attemptsCounter.sum() - value
        }

    override var hits: Int
        get() = count(hitsCounter, hitsBase)
        set(value) {
            hitsBase = hitsCounter.sum() - value
        }

    override fun incAttempts() = attemptsCounter.increment()

    override fun incHits() = hitsCounter.increment()

    private companion object {

        // the base is read before the sum, which only grows
        fun count(counter: StripedCounter, base: Long) = (counter.sum() - base).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
    }
}
