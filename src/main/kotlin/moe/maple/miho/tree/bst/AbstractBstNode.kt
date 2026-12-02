/*
 * Copyright (C) 2019, y785, http://github.com/y785
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package moe.maple.miho.tree.bst

import moe.maple.miho.foothold.Foothold
import java.io.IOException
import java.nio.file.Path
import java.util.stream.Stream

/**
 * The shared traversal of the tree nodes.
 *
 * The Java version built every stream with `Stream.concat(Stream.of(this), ...)`, so a node always came before its
 * children; [streamNodes] and [stream] keep that order (node first, then its subtree, depth first).
 */
abstract class AbstractBstNode<T : Foothold>(final override val level: Int) : BstNode<T> {

    protected val values: MutableList<T> = ArrayList()

    override val data: Collection<T> get() = values

    @Throws(IOException::class)
    override fun draw(filePath: Path) {
        throw UnsupportedOperationException("Drawing a subquad isn't supported, yet")
    }

    /**
     * This node, then the nodes of its children (depth first, left before right).
     *
     * The Java version returned only [this] when it had no children, and otherwise concatenated the children's
     * `streamNodes()`, which start with the children themselves. Both branches are the same traversal here; a leaf
     * still yields exactly itself.
     */
    override fun streamNodes(): Stream<BstNode<T>> {
        val result = ArrayList<BstNode<T>>()
        val stack = ArrayDeque<BstNode<T>>()
        stack.addLast(this)
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            result.add(node)
            node.right?.let { stack.addLast(it) }
            node.left?.let { stack.addLast(it) }
        }
        return result.stream()
    }

    override fun stream(): Stream<T> {
        val result = ArrayList<T>()
        for (node in streamNodes()) {
            result.addAll(node.data)
        }
        return result.stream()
    }

    companion object {
        /** How many footholds a node holds before it splits. */
        const val MAX_DATA_SIZE: Int = 5
    }
}
