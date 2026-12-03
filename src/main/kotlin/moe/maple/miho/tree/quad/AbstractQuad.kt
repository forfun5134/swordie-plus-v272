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

package moe.maple.miho.tree.quad

import moe.maple.miho.point.Point
import moe.maple.miho.rect.MutableRect
import moe.maple.miho.rect.Rect
import moe.maple.miho.tree.quad.Quadrants
import java.io.IOException
import java.nio.file.Path
import java.util.stream.Stream
import kotlin.streams.asSequence

/**
 * The shared part of a quadrant: its box, its values and its four children.
 *
 * The public fields of the Java version (`depth`, `lx`, `values`, `quadrants`, ...) are properties here;
 * [moe.maple.miho.space.quad.MoeQuad] and the drawing code reach them through [values] and the sub-class.
 */
@Deprecated("Use moe.maple.miho.tree.bst.BstNode")
abstract class AbstractQuad<T>(override val depth: Int, low: Point, high: Point) : QuadTree<T> {

    protected val lx: Int = low.x
    protected val ly: Int = low.y
    protected val hx: Int = high.x
    protected val hy: Int = high.y

    protected val cx: Int = (lx + hx) / 2
    protected val cy: Int = (ly + hy) / 2

    protected var quadrants: Array<AbstractQuad<T>>? = null

    /** The objects held by this quadrant itself (as opposed to by its children). */
    val values: MutableSet<T> = HashSet()

    init {
        require(low.x != high.x) { "x is invalid: $low, $high" }
        require(low.y != high.y) { "y is invalid: $low, $high" }
    }

    override val bounds: Rect get() = MutableRect.of(low, high)

    @Throws(IOException::class)
    override fun draw(filePath: Path) {
        throw UnsupportedOperationException("Drawing a subquad isn't supported, yet")
    }

    // The Java version returned lx + hx (the far corner) rather than the span; kept for compatibility.
    override val width: Int get() = lx + hx

    override val height: Int get() = ly + hy

    override val size: Int get() = values.size

    override val low: Point get() = Point.of(lx, ly)

    override val high: Point get() = Point.of(hx, hy)

    override val center: Point get() = Point.of(cx, cy)

    // The Java version compared the second half against cx instead of cy; the quadrant test is correct here.
    override fun getQuadrant(x: Int, y: Int): Int = when {
        x <= cx && y <= cy -> Quadrants.QUAD_NW
        x > cx && y <= cy -> Quadrants.QUAD_NE
        x <= cx && y > cy -> Quadrants.QUAD_SW
        else -> Quadrants.QUAD_SE
    }

    protected abstract fun accept(obj: T): Boolean

    protected abstract fun contains(x: Int, y: Int, radius: Int): Boolean

    protected abstract fun split()

    @Deprecated("Use moe.maple.miho.tree.bst.BstNode")
    override fun insert(obj: T) {
        if (accept(obj)) {
            values.add(obj)
        } else {
            val quads = quadrants ?: run {
                split()
                quadrants!!
            }
            quads[getQuadrant(obj)].insert(obj)
        }
    }

    @Deprecated("Use moe.maple.miho.tree.bst.BstNode")
    override fun searchDown(check: (T) -> Unit, x: Int, y: Int, radius: Int) {
        values.forEach(check)
        val quads = quadrants ?: return
        val r = depth * radius shl 1
        for (quadrant in quads) {
            if (quadrant.contains(x, y, r)) quadrant.searchDown(check, x, y, radius)
        }
    }

    override fun stream(): Stream<T> = values.stream()

    override fun streamQuads(): Stream<QuadTree<T>> {
        val quads = quadrants ?: return Stream.of(this)
        return Stream.concat(Stream.of(this), java.util.Arrays.stream(quads).flatMap { it.streamQuads() })
    }

}
