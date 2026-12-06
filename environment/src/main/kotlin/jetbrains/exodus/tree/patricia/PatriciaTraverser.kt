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
package jetbrains.exodus.tree.patricia

import jetbrains.exodus.ArrayByteIterable
import jetbrains.exodus.ByteIterable
import jetbrains.exodus.tree.INode
import jetbrains.exodus.tree.MutableTreeRoot
import jetbrains.exodus.tree.TreeTraverser

internal open class PatriciaTraverser(private val tree: PatriciaTreeBase, @JvmField var currentNode: NodeBase) : TreeTraverser {

    @JvmField
    var stack = arrayOfNulls<NodeChildrenIterator>(INITIAL_STACK_CAPACITY)

    @JvmField
    var top = 0

    private var currentValue: ByteIterable? = currentNode.value

    @JvmField
    var currentChild: ChildReference? = null

    @JvmField
    var currentIterator: NodeChildrenIterator? = null

    // the bytes that the first prefixLevels levels of the stack add to the key, prefixEnds[i] is the end of level i
    private var prefix = ByteArray(INITIAL_PREFIX_CAPACITY)
    private var prefixEnds = IntArray(INITIAL_STACK_CAPACITY)
    private var prefixLevels = 0

    val isValidPos: Boolean get() = currentIterator != null

    override fun init(left: Boolean) {
        if (left) {
            getItr()
        } else {
            val itr = currentNode.childrenLast
            currentIterator = itr
            currentChild = itr.node
        }
    }

    override fun isNotEmpty() = currentNode.childrenCount > 0

    override fun moveDown(): INode {
        stack = pushIterator(stack, currentIterator, top)
        setCurrentNode(childNode())
        getItr()
        ++top
        return currentNode
    }

    override fun moveDownToLast(): INode {
        stack = pushIterator(stack, currentIterator, top)
        setCurrentNode(childNode())
        if (currentNode.childrenCount > 0) {
            val itr = currentNode.childrenLast
            currentIterator = itr
            currentChild = itr.node
        } else {
            currentIterator = null
            currentChild = null
        }
        ++top
        return currentNode
    }

    override fun getKey(): ByteIterable {
        if (top == 0) {
            return if (currentNode.hasValue()) currentNode.keySequence else ByteIterable.EMPTY
        }
        if (prefixLevels < top) {
            buildPrefix()
        }
        val prefixLength = prefixEnds[top - 1]
        val currentKey = currentNode.keySequence
        val currentKeyLength = currentKey.length
        val bytes = ByteArray(prefixLength + currentKeyLength)
        // System.arraycopy instead of copyInto: the default arguments of copyInto slow down iterating cursors
        System.arraycopy(prefix, 0, bytes, 0, prefixLength)
        if (currentKeyLength > 0) {
            copyKey(currentKey, bytes, prefixLength, currentKeyLength)
        }
        return ArrayByteIterable(bytes)
    }

    private fun buildPrefix() {
        if (prefixEnds.size < top) {
            prefixEnds = prefixEnds.copyOf(stack.size)
        }
        var length = if (prefixLevels == 0) 0 else prefixEnds[prefixLevels - 1]
        for (i in prefixLevels until top) {
            val itr = level(stack, i)
            val key = itr.key
            val keyLength = key.length
            if (prefix.size < length + keyLength + 1) {
                prefix = prefix.copyOf(maxOf(prefix.size shl 1, length + keyLength + 1))
            }
            if (keyLength > 0) {
                copyKey(key, prefix, length, keyLength)
                length += keyLength
            }
            val child = checkNotNull(itr.node) { "No child at level $i" }
            prefix[length++] = child.firstByte // seems that firstByte isn't mutated
            prefixEnds[i] = length
        }
        prefixLevels = top
    }

    /**
     * Must be called whenever the stack loses levels or an iterator at a level below [levels] changes.
     */
    protected fun invalidatePrefix(levels: Int) {
        if (prefixLevels > levels) {
            prefixLevels = levels
        }
    }

    override fun getValue(): ByteIterable = currentValue ?: ByteIterable.EMPTY

    override fun hasValue() = currentValue != null

    override fun moveUp() {
        --top
        invalidatePrefix(top)
        val topItr = level(stack, top)
        setCurrentNode(topItr.parentNode)
        currentIterator = topItr
        currentChild = topItr.node
        stack[top] = null // help gc
    }

    override fun compareCurrent(key: ByteIterable): Int = throw UnsupportedOperationException()

    override fun canMoveRight() = currentIterator?.hasNext() == true

    override fun moveRight(): INode {
        val itr = checkNotNull(currentIterator) { "Can't move right without children" }
        if (itr.hasNext()) {
            if (itr.isMutable) {
                currentChild = itr.next()
            } else {
                itr.nextInPlace()
            }
        } else {
            currentIterator = null
            currentChild = null
        }
        return currentNode
    }

    override fun canMoveLeft(): Boolean {
        val itr = currentIterator ?: return currentNode.childrenCount > 0
        return itr.hasPrev()
    }

    override fun moveLeft(): INode {
        val itr = checkNotNull(currentIterator) { "Can't move left without children" }
        if (!itr.hasPrev()) {
            throw IllegalStateException()
        }
        if (itr.isMutable || currentChild == null) {
            currentChild = itr.prev()
        } else {
            itr.prevInPlace()
        }
        return currentNode
    }

    override fun getCurrentAddress() = currentNode.address

    override fun canMoveUp() = top != 0

    override fun canMoveDown() = currentChild != null

    override fun reset(root: MutableTreeRoot) {
        top = 0
        invalidatePrefix(0)
        setCurrentNode(root as NodeBase)
        getItr()
    }

    private fun setCurrentNode(node: NodeBase) {
        currentNode = node
        currentValue = node.value
    }

    override fun moveTo(key: ByteIterable, value: ByteIterable?): Boolean {
        val it = key.iterator()
        var node = if (top == 0) currentNode else level(stack, 0).parentNode // the most bottom node, ignoring lower bound
        var depth = 0
        var tmp = arrayOfNulls<NodeChildrenIterator>(INITIAL_STACK_CAPACITY)
        // go down and search
        while (true) {
            if (NodeBase.MatchResult.getMatchingLength(node.matchesKeySequence(it)) < 0) {
                return false
            }
            if (!it.hasNext()) {
                break
            }
            val itr = node.getChildren(it.next())
            val ref = itr.node ?: return false
            tmp = pushIterator(tmp, itr, depth++)
            node = ref.getNode(tree)
        }
        // key match
        val nodeValue = node.value
        if (nodeValue != null && (value == null || value.compareTo(nodeValue) == 0)) {
            setCurrentNode(node)
            getItr()
            stack = tmp
            top = depth
            invalidatePrefix(0)
            return true
        }
        return false
    }

    override fun moveToRange(key: ByteIterable, value: ByteIterable?): Boolean {
        val it = key.iterator()
        var node = if (top == 0) currentNode else level(stack, 0).parentNode // the most bottom node, ignoring lower bound
        var depth = 0
        var tmp = arrayOfNulls<NodeChildrenIterator>(INITIAL_STACK_CAPACITY)
        // go down and search
        var dive: Boolean
        var smaller = false
        while (true) {
            val hasNext = it.hasNext()
            val matchResult = node.matchesKeySequence(it)
            if (NodeBase.MatchResult.getMatchingLength(matchResult) < 0) {
                if (value == null) {
                    smaller = NodeBase.MatchResult.hasNext(matchResult) && (!hasNext ||
                        NodeBase.MatchResult.getKeyByte(matchResult) < NodeBase.MatchResult.getNextByte(matchResult))
                    dive = !smaller
                    break
                }
                return false
            }
            if (!it.hasNext()) {
                // key match
                val nodeValue = node.value
                if (nodeValue == null) {
                    dive = true
                    break
                }
                if (value == null || value <= nodeValue) {
                    setCurrentNode(node)
                    getItr()
                    stack = tmp
                    top = depth
                    invalidatePrefix(0)
                    return true
                }
                return false
            }
            val nextByte = it.next()
            var itr = node.getChildren(nextByte)
            var ref = itr.node
            if (ref == null) {
                itr = node.getChildrenRange(nextByte)
                ref = itr.node
                if (ref != null) {
                    tmp = pushIterator(tmp, itr, depth++)
                    node = ref.getNode(tree)
                    dive = true
                    break
                }
                smaller = true
                dive = false
                break
            }
            tmp = pushIterator(tmp, itr, depth++)
            node = ref.getNode(tree)
        }
        if (smaller || !node.hasValue()) {
            if (dive && node.childrenCount > 0) {
                val itr = node.children.iterator()
                tmp = pushIterator(tmp, itr, depth)
                node = firstChild(itr).getNode(tree)
            } else {
                // go up and try range search
                var itr: NodeChildrenIterator
                do {
                    if (depth > 0) {
                        itr = level(tmp, --depth)
                    } else {
                        return false // search already gave us the max
                    }
                } while (!itr.hasNext())
                node = firstChild(itr).getNode(tree)
                // trick: tmp[depth] was already in stack
            }
            ++depth
            while (!node.hasValue()) {
                val itr = node.children.iterator()
                if (!itr.hasNext()) {
                    throw IllegalStateException("Can't dive into tree branch")
                }
                val ref = firstChild(itr)
                tmp = pushIterator(tmp, itr, depth++)
                node = ref.getNode(tree)
            }
        }
        setCurrentNode(node)
        getItr()
        stack = tmp
        top = depth
        invalidatePrefix(0)
        return true
    }

    override fun getTree() = tree

    // getBytesUnsafe() of a key read from the log may replace its contents, which other cursors can be reading
    private fun copyKey(key: ByteIterable, destination: ByteArray, offset: Int, length: Int) {
        if (key is ArrayByteIterable) {
            System.arraycopy(key.bytesUnsafe, 0, destination, offset, length)
        } else {
            val it = key.iterator()
            for (i in offset until offset + length) {
                destination[i] = it.next()
            }
        }
    }

    private fun childNode() = checkNotNull(currentChild) { "Can't move down without a child" }.getNode(tree)

    protected fun level(stack: Array<NodeChildrenIterator?>, depth: Int) =
        checkNotNull(stack[depth]) { "No iterator at level $depth" }

    private fun firstChild(itr: NodeChildrenIterator) = checkNotNull(itr.next()) { "Can't dive into tree branch" }

    private fun pushIterator(
        stack: Array<NodeChildrenIterator?>,
        itr: NodeChildrenIterator?,
        depth: Int
    ): Array<NodeChildrenIterator?> {
        val result = if (depth >= stack.size) stack.copyOf(stack.size shl 1) else stack // ensure capacity
        result[depth] = itr
        return result
    }

    fun getItr() {
        if (currentNode.childrenCount > 0) {
            val itr = currentNode.children.iterator()
            currentIterator = itr
            currentChild = itr.next()
        } else {
            currentIterator = null
            currentChild = null
        }
    }
}

private const val INITIAL_STACK_CAPACITY = 8
private const val INITIAL_PREFIX_CAPACITY = 32
