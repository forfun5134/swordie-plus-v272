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

package moe.maple.miho.space.bst

import moe.maple.miho.foothold.Foothold
import moe.maple.miho.line.Line.Companion.max
import moe.maple.miho.line.Line.Companion.min
import moe.maple.miho.point.PackedPoint
import moe.maple.miho.point.Point
import moe.maple.miho.rect.MutableRect
import moe.maple.miho.rect.Rect
import moe.maple.miho.tree.bst.AbstractBstNode
import moe.maple.miho.tree.bst.BstNode

/**
 * A node of the foothold tree: up to [MAX_DATA_SIZE] footholds whose segments are close together, and the two halves
 * of its area as children.
 *
 * A node keeps two rectangles: [rect], around its own footholds, and [rootRect], around everything in its subtree. The
 * searches prune on [rootRect], which a parent extends whenever a foothold is added below it.
 */
open class MoeBstNode internal constructor(private val parentNode: MoeBstNode?) :
    AbstractBstNode<Foothold>(if (parentNode == null) 0 else parentNode.level + 1) {

    private var ownBounds: MutableRect? = null
    private var zoneBounds: MutableRect? = null

    protected var leftNode: MoeBstNode? = null
    protected var rightNode: MoeBstNode? = null

    /** The rectangle around this node's own footholds, or null before the first one is inserted. */
    internal var rect: Rect?
        get() = ownBounds
        set(value) {
            ownBounds = value as? MutableRect
        }

    /** The rectangle around this node and everything below it. */
    internal val rootRect: MutableRect
        get() = zoneBounds ?: error("rootRect of $this is not set")

    /** Sets the subtree rectangle, for the root, whose zone is the whole map rather than its footholds. */
    internal fun initRootRect(rect: MutableRect) {
        zoneBounds = rect
    }

    override val bounds: Rect
        get() = rect ?: error("bounds of $this are not set")

    override val low: Point get() = Point.ofBottomLeft(rootRect)

    override val high: Point get() = Point.ofTopRight(rootRect)

    override val parent: BstNode<Foothold>? get() = parentNode

    override val left: BstNode<Foothold>? get() = leftNode

    override val right: BstNode<Foothold>? get() = rightNode

    @Synchronized
    override fun insert(fh: Foothold) {
        if (ownBounds == null || values.isEmpty()) {
            values.add(fh)
            resize(fh)
        } else if (canJoin(fh)) {
            values.add(fh)
            resize(fh)
        } else {
            insertRaw(fh)
        }
    }

    override fun search(check: (Foothold) -> Unit, pathCheck: (BstNode<Foothold>) -> Boolean, x: Int, y: Int) {
        leftNode?.takeIf(pathCheck)?.search(check, pathCheck, x, y)
        rightNode?.takeIf(pathCheck)?.search(check, pathCheck, x, y)
        values.forEach(check)
    }

    override fun searchDown(check: (Foothold) -> Unit, x: Int, y: Int, radius: Int) {
        leftNode?.let { left ->
            val lb = left.rootRect
            if (lb.compareX(x) == 0 && lb.compareY(y) != 1) left.searchDown(check, x, y, radius)
        }
        rightNode?.let { right ->
            val rb = right.rootRect
            if (rb.compareX(x) == 0 && rb.compareY(y) != 1) right.searchDown(check, x, y, radius)
        }
        val bounds = ownBounds
        if (bounds != null && bounds.compareX(x) == 0 && bounds.compareY(y) != 1) {
            values.forEach(check)
        }
    }

    private val isFull: Boolean get() = values.size == MAX_DATA_SIZE

    /**
     * True when [fh] fits in this node: there is room, or the foothold is closer to the centre of the node than the
     * foothold that is furthest from it, which then moves down into a child.
     */
    private fun canJoin(fh: Foothold): Boolean {
        if (!isFull) return true
        val bounds = ownBounds ?: return false
        if (!bounds.contains(fh)) return false

        val center = Point.ofCenter(bounds)
        val furthest = values.maxWithOrNull(compareBy { it.distance(center) }) ?: return false
        if (fh.distance(center) > furthest.distance(center)) return false

        val iterator = values.iterator()
        while (iterator.hasNext()) {
            val candidate = iterator.next()
            if (candidate.id == furthest.id) {
                iterator.remove()
                insertRaw(candidate)
                this.ownBounds = MutableRect.of(min(values), max(values))
                return true // Found and removed, we have free space now!
            }
        }

        return false
    }

    private fun resize(fh: Foothold) {
        val bounds = ownBounds
        if (bounds == null) {
            this.ownBounds = MutableRect.of(fh)
            if (zoneBounds == null) zoneBounds = MutableRect.of(fh)
        } else {
            bounds.union(fh)
        }
        resizeBounds(fh)
    }

    private fun resizeBounds(fh: Foothold) {
        val zone = zoneBounds
        if (zone == null) {
            zoneBounds = MutableRect.of(fh)
        } else {
            zone.union(fh)
        }
        parentNode?.resizeBounds(fh)
    }

    internal fun insertRaw(fh: Foothold) {
        val bounds = ownBounds
        if (bounds == null) {
            insert(fh)
            return
        }
        val cx = bounds.cx
        val cy = bounds.cy
        val closest = fh.closest(cx, cy)
        if (PackedPoint.x(closest) <= cx) {
            val left = leftNode ?: MoeBstNode(this).also { leftNode = it }
            left.insert(fh)
        } else {
            val right = rightNode ?: MoeBstNode(this).also { rightNode = it }
            right.insert(fh)
        }
    }

    override fun toString(): String = "{ level=$level, data=${values.size}, rect=$ownBounds }"
}
