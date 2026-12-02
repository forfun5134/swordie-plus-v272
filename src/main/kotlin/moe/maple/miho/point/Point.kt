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

package moe.maple.miho.point

import moe.maple.miho.line.Line
import moe.maple.miho.rect.Rect
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * An immutable two-dimensional integer point.
 *
 * The axis convention is MapleStory's: x grows to the right, y grows downwards. A point "above" a line is
 * therefore a point with a smaller y, which is what [Line.above] reports.
 *
 * Construct with [Point.of]: `Point.of(1, 2)`, `Point.of(other)`, or `Point.of()` for the origin. [x] and [y] are
 * `val`s here, so a point never changes after it is made; the mutable counterpart is [MutablePoint]
 * (`MutablePoint.of(...)`), which Kotlin code can also use as the receiver of `p.x = 3`.
 *
 * Equality compares the coordinates only, so a [Point] and a [MutablePoint] at the same position are equal (the Java
 * version compared classes through `isAssignableFrom`, which made that comparison depend on the argument order).
 */
open class Point(open val x: Int, open val y: Int) : Comparable<Point> {

    constructor() : this(0, 0)

    constructor(other: Point) : this(other.x, other.y)

    /** True when this point is above [line], i.e. [Line.below] it. */
    open fun above(line: Line): Boolean = line.below(this)

    /** True when this point is below [line], i.e. [Line.above] it. */
    open fun below(line: Line): Boolean = line.above(this)

    open fun copy(): Point = Point(x, y)

    /** Distance to the point ([x], [y]), the same as [Point.distance]. */
    fun distance(x: Int, y: Int): Int = distance(this.x, this.y, x, y)

    /** Distance to [other], the same as [Point.distance]. */
    fun distance(other: Point): Int = distance(other.x, other.y)

    /** Distance from the origin, as the Java version. */
    open fun length(): Float = sqrt((x * x + y * y).toFloat())

    override fun compareTo(other: Point): Int = when {
        x < other.x || y < other.y -> -1
        x > other.x || y > other.y -> 1
        else -> 0
    }

    /** Cantor pairing of the coordinates, as the Java version (kept so existing hash maps see the same layout). */
    override fun hashCode(): Int = (x + y) * (x + y + 1) / 2 + x

    override fun equals(other: Any?): Boolean = other is Point && x == other.x && y == other.y

    override fun toString(): String = """{ "x": $x, "y": $y }"""

    companion object {
        /** The angle in degrees of the vector from ([fromX], [fromY]) to ([x], [y]). */
        @JvmStatic
        fun angle(fromX: Int, fromY: Int, x: Int, y: Int): Float =
            Math.toDegrees(atan2((y - fromY).toDouble(), (x - fromX).toDouble())).toFloat()

        /** The angle in degrees of the vector from [from] to [to]. */
        @JvmStatic
        fun angle(from: Point, to: Point): Float = angle(from.x, from.y, to.x, to.y)

        /**
         * The rounded distance between two points, computed the same way as the Java version: the integer square
         * root, plus one when the remainder rounds up.
         */
        @JvmStatic
        fun distance(x1: Int, y1: Int, x2: Int, y2: Int): Int {
            val fix = (x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1)
            val root = sqrt(fix.toDouble()).toInt()
            val halfSquared = root * root + root
            // The Java original was `~~(hsqr - fix) >>> 31`: 1 when the real distance is longer than the root.
            return root + (halfSquared - fix).ushr(Int.SIZE_BITS - 1)
        }

        @JvmStatic
        fun distance(a: Point, b: Point): Int = distance(a.x, a.y, b.x, b.y)

        @JvmStatic
        fun dot(x1: Int, y1: Int, x2: Int, y2: Int): Int = x1 * x2 + y1 * y2

        @JvmStatic
        fun dot(a: Point, b: Point): Int = dot(a.x, a.y, b.x, b.y)

        @JvmStatic
        fun squared(x: Int, y: Int): Int = x * x + y * y

        @JvmStatic
        fun squared(point: Point): Int = squared(point.x, point.y)

        @JvmStatic
        fun of(): Point = Point(0, 0)

        @JvmStatic
        fun of(other: Point): Point = Point(other.x, other.y)

        @JvmStatic
        fun of(x: Int, y: Int): Point = Point(x, y)

        @JvmStatic
        fun ofCenter(rect: Rect): Point = of(rect.x + rect.width / 2, rect.y + rect.height / 2)

        @JvmStatic
        fun ofTopLeft(rect: Rect): Point = of(rect.x, rect.y + rect.height)

        @JvmStatic
        fun ofTopRight(rect: Rect): Point = of(rect.x + rect.width, rect.y + rect.height)

        @JvmStatic
        fun ofBottomLeft(rect: Rect): Point = of(rect.x, rect.y)

        @JvmStatic
        fun ofBottomRight(rect: Rect): Point = of(rect.x + rect.width, rect.y)

        @JvmStatic
        fun max(vararg points: Point): Point {
            require(points.isNotEmpty()) { "Points aren't set" }
            var maxX = points[0].x
            var maxY = points[0].y
            for (point in points) {
                maxX = maxOf(point.x, maxX)
                maxY = maxOf(point.y, maxY)
            }
            return of(maxX, maxY)
        }

        @JvmStatic
        fun max(points: Collection<Point>): Point {
            require(points.isNotEmpty()) { "Points aren't set" }
            return of(points.map { it.x }.maxOrNull()!!, points.map { it.y }.maxOrNull()!!)
        }

        @JvmStatic
        fun min(vararg points: Point): Point {
            require(points.isNotEmpty()) { "Points aren't set" }
            var minX = points[0].x
            var minY = points[0].y
            for (point in points) {
                minX = minOf(point.x, minX)
                minY = minOf(point.y, minY)
            }
            return of(minX, minY)
        }

        @JvmStatic
        fun min(points: Collection<Point>): Point {
            require(points.isNotEmpty()) { "Points aren't set" }
            return of(points.map { it.x }.minOrNull()!!, points.map { it.y }.minOrNull()!!)
        }
    }
}
