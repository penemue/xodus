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
package jetbrains.exodus.env;

import jetbrains.exodus.core.dataStructures.hash.LongIterator;
import org.jetbrains.annotations.NotNull;

/**
 * A persistent set of bits stored in an {@linkplain Environment environment} and opened by
 * {@link Environment#openBitmap(String, StoreConfig, Transaction)}. Bits are numbered from {@code 0} to
 * {@link Long#MAX_VALUE}, and every method that takes a bit number throws {@link IllegalArgumentException} if it is
 * negative. Every method reads or modifies the bitmap in the given transaction.
 */
public interface Bitmap {

    @NotNull
    Environment getEnvironment();

    boolean get(@NotNull Transaction txn, long bit);

    /**
     * Sets the bit to {@code value} and returns {@code true} if its value has changed.
     */
    boolean set(@NotNull Transaction txn, long bit, boolean value);

    /**
     * Clears the bit and returns {@code true} if it was set.
     */
    boolean clear(@NotNull Transaction txn, long bit);

    /**
     * Returns an iterator over the set bits in ascending order. Its {@code remove()} clears the last returned bit.
     */
    @NotNull
    LongIterator iterator(@NotNull Transaction txn);

    /**
     * Returns an iterator over the set bits in descending order. Its {@code remove()} clears the last returned bit.
     */
    @NotNull
    LongIterator reverseIterator(@NotNull Transaction txn);

    /**
     * Returns the least set bit, or {@code -1} if no bit is set.
     */
    long getFirst(@NotNull Transaction txn);

    /**
     * Returns the greatest set bit, or {@code -1} if no bit is set.
     */
    long getLast(@NotNull Transaction txn);

    long count(@NotNull Transaction txn);

    /**
     * Returns the number of set bits from {@code firstBit} to {@code lastBit} inclusive.
     *
     * @throws IllegalArgumentException if {@code firstBit} is greater than {@code lastBit}
     */
    long count(@NotNull Transaction txn, long firstBit, long lastBit);
}
