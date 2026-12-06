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
package jetbrains.exodus.core.dataStructures;

import jetbrains.exodus.core.execution.SharedTimer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;

public abstract class CacheHitRateable {

    @NotNull
    private final HitRateCounter counter;
    @Nullable
    private final SharedTimer.ExpirablePeriodicTask cacheAdjuster;

    protected CacheHitRateable() {
        this(new LockedHitRateCounter());
    }

    protected CacheHitRateable(@NotNull final HitRateCounter counter) {
        this.counter = counter;
        cacheAdjuster = getCacheAdjuster();
        if (cacheAdjuster != null) {
            SharedTimer.registerPeriodicTask(cacheAdjuster);
        }
    }

    /**
     * Creates a version of the source cache that shares its counter. The version registers no cache adjuster.
     */
    protected CacheHitRateable(@NotNull final CacheHitRateable source) {
        counter = source.counter;
        cacheAdjuster = null;
    }

    public void close() {
        if (cacheAdjuster != null) {
            SharedTimer.unregisterPeriodicTask(cacheAdjuster);
        }
    }

    public int getAttempts() {
        return counter.getAttempts();
    }

    public void setAttempts(final int attempts) {
        counter.setAttempts(attempts);
    }

    public int getHits() {
        return counter.getHits();
    }

    public void setHits(final int hits) {
        counter.setHits(hits);
    }

    public float hitRate() {
        final int hits = counter.getHits();
        int attempts = counter.getAttempts();
        // due to lack of thread-safety there can appear not that consistent results
        if (hits > attempts) {
            attempts = hits;
        }
        return attempts > 0 ? (float) hits / (float) attempts : 0;
    }

    protected void incAttempts() {
        counter.incAttempts();
    }

    protected void incHits() {
        counter.incHits();
    }

    public void adjustHitRate() {
        counter.adjust();
    }

    @Nullable
    protected SharedTimer.ExpirablePeriodicTask getCacheAdjuster() {
        return new CacheAdjuster(this);
    }

    /**
     * Returns an adjuster that adjusts the counter without the cache and expires with the counter.
     */
    @NotNull
    protected SharedTimer.ExpirablePeriodicTask getCounterAdjuster() {
        return new CounterAdjuster(counter);
    }

    private static class CacheAdjuster implements SharedTimer.ExpirablePeriodicTask {

        private final WeakReference<CacheHitRateable> cacheRef;

        public CacheAdjuster(@NotNull final CacheHitRateable cache) {
            cacheRef = new WeakReference<>(cache);
        }

        @Override
        public boolean isExpired() {
            return cacheRef.get() == null;
        }

        @Override
        public void run() {
            final CacheHitRateable cache = cacheRef.get();
            if (cache != null) {
                cache.adjustHitRate();
            }
        }
    }

    private static class CounterAdjuster implements SharedTimer.ExpirablePeriodicTask {

        private final WeakReference<HitRateCounter> counterRef;

        private CounterAdjuster(@NotNull final HitRateCounter counter) {
            counterRef = new WeakReference<>(counter);
        }

        @Override
        public boolean isExpired() {
            return counterRef.get() == null;
        }

        @Override
        public void run() {
            final HitRateCounter counter = counterRef.get();
            if (counter != null) {
                counter.adjust();
            }
        }
    }
}
