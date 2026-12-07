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
package jetbrains.exodus.bindings

import java.util.NavigableSet
import java.util.TreeSet

class ComparableSet<T : Comparable<T>>() : Comparable<ComparableSet<T>>, Iterable<T> {

    private val comparator = ComparableSetItemComparator<T>()
    private val set: NavigableSet<T> = TreeSet(comparator)

    var isDirty: Boolean = false
        @JvmName("setIsDirty") internal set

    constructor(items: Iterable<T>) : this() {
        set.addAll(items)
    }

    override fun compareTo(other: ComparableSet<T>): Int {
        val thisIt = set.iterator()
        val otherIt = other.set.iterator()
        while (thisIt.hasNext() && otherIt.hasNext()) {
            val cmp = comparator.compare(thisIt.next(), otherIt.next())
            if (cmp != 0) {
                return cmp
            }
        }
        return when {
            thisIt.hasNext() -> 1
            otherIt.hasNext() -> -1
            else -> 0
        }
    }

    val minimum: T get() = set.first()

    val maximum: T get() = set.last()

    /**
     * Returns the items of this set that [subtrahend] does not contain, or this set itself if [subtrahend] is `null`.
     */
    fun minus(subtrahend: ComparableSet<T>?): ComparableSet<T> {
        if (subtrahend == null) {
            return this
        }
        val result = ComparableSet<T>()
        for (item in set) {
            if (item !in subtrahend.set) {
                result.addItem(item)
            }
        }
        return result
    }

    fun containsItem(item: T): Boolean = item in set

    @Suppress("UNCHECKED_CAST")
    fun containsItem(item: Any): Boolean = (set as Set<Any>).contains(item)

    fun addItem(item: T): Boolean = set.add(item).also { if (it) isDirty = true }

    fun removeItem(item: T): Boolean = set.remove(item).also { if (it) isDirty = true }

    fun size(): Int = set.size

    val isEmpty: Boolean get() = set.isEmpty()

    fun forEach(action: Consumer<T>) {
        set.forEachIndexed { index, item -> action.accept(item, index) }
    }

    @Suppress("UNCHECKED_CAST")
    fun toArray(): Array<T> = set.toTypedArray<Comparable<*>>() as Array<T>

    override fun equals(other: Any?): Boolean = other is ComparableSet<*> && set == other.set

    override fun hashCode(): Int = set.sumOf { if (it is String) it.caseInsensitiveHashCode() else it.hashCode() }

    override fun toString(): String = "ComparableSet$set"

    val itemClass: Class<out T>? get() = set.firstOrNull()?.javaClass

    override fun iterator(): Iterator<T> = set.iterator()

    fun interface Consumer<T : Comparable<T>> {

        fun accept(item: T, index: Int)
    }

    private class ComparableSetItemComparator<T : Comparable<T>> : Comparator<T> {

        override fun compare(o1: T, o2: T): Int =
            if (o1 is String && o2 is String) o1.compareTo(o2, ignoreCase = true) else o1.compareTo(o2)
    }
}

private fun String.caseInsensitiveHashCode(): Int {
    var result = 0
    var i = 0
    while (i < length) {
        val codePoint = codePointAt(i)
        result = 31 * result + Character.toLowerCase(Character.toUpperCase(codePoint))
        i += Character.charCount(codePoint)
    }
    return result
}
