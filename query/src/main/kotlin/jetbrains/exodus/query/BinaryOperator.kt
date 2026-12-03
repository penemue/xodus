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
package jetbrains.exodus.query

import jetbrains.exodus.ExodusException
import org.slf4j.LoggerFactory
import java.lang.Integer.max

@Suppress("LeakingThis")
abstract class BinaryOperator internal constructor(left: NodeBase, right: NodeBase) : NodeBase() {

    private var children: MutableList<NodeBase>? = null
    protected var depth: Int = 0

    var left: NodeBase = getUnderRoot(left)
        protected set(value) {
            field = value
            children?.set(0, value)
            invalidateDepth(value, right)
        }

    var right: NodeBase = getUnderRoot(right)
        protected set(value) {
            field = value
            children?.set(1, value)
            invalidateDepth(left, value)
        }

    init {
        this.left.parent = this
        this.right.parent = this
        invalidateDepth(left, right)
        if (isWarnEnabled && depth >= MAXIMUM_LEGAL_DEPTH && depth % MAXIMUM_LEGAL_DEPTH == 0) {
            val millis = System.currentTimeMillis()
            if (millis - lastLoggedMillis > LARGE_DEPTH_LOGGING_FREQ) {
                lastLoggedMillis = millis
                logger.warn("Binary operator of too great depth", Throwable())
            }
        }
    }

    override fun replaceChild(child: NodeBase, newChild: NodeBase): NodeBase {
        when {
            child === left -> left = newChild
            child === right -> right = newChild
            else -> throw ExodusException("$javaClass: can't replace not own child")
        }
        newChild.parent = this
        return child
    }

    override fun getChildren(): Collection<NodeBase> {
        return children ?: ArrayList<NodeBase>(2).apply {
            add(left)
            add(right)
            children = this
        }
    }

    internal override fun matchChildren(node: NodeBase, ctx: MatchContext): Boolean {
        val bo = node as BinaryOperator
        return left.match(bo.left, ctx) && right.match(bo.right, ctx)
    }

    private fun invalidateDepth(left: NodeBase, right: NodeBase) {
        val leftDepth = (left as? BinaryOperator)?.depth ?: 1
        val rightDepth = (right as? BinaryOperator)?.depth ?: 1
        depth = max(leftDepth, rightDepth) + 1
    }

    override fun getHandle(sb: StringBuilder): StringBuilder {
        super.getHandle(sb).append('{')
        return right.getHandle(left.getHandle(sb).append(',')).append('}')
    }

    companion object {

        private val logger = LoggerFactory.getLogger(BinaryOperator::class.java)
        private val isWarnEnabled = logger.isWarnEnabled
        private const val MAXIMUM_LEGAL_DEPTH = 200
        private const val LARGE_DEPTH_LOGGING_FREQ = 10000
        @Volatile
        private var lastLoggedMillis: Long = 0
    }
}
