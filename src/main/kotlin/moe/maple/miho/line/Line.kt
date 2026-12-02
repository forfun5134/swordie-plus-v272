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

package moe.maple.miho.line

import moe.maple.miho.point.MutablePoint
import moe.maple.miho.point.PackedPoint
import moe.maple.miho.point.Point
import moe.maple.miho.point.PointConsumer
import moe.maple.miho.rect.Rect
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt

/**
 * A line segment from ([x1], [y1]) to ([x2], [y2]), the base of [moe.maple.miho.foothold.Foothold].
 *
 * The interface keeps the `x1()`/`y1()` style of the original library on purpose: the calls read like the fields of
 * the segment and they are used from Java, where `x1` would otherwise become `getX1()`.
 *
 * [ImmutableLine] is the plain segment and [MutableLine] the one with setters. Lines that lie on the same horizontal
 * or vertical band are comparable through [compareX] and [compareY], which the foothold tree uses to prune searches.
 */
interface Line {

    val x1: Int
    val y1: Int
    val x2: Int
    val y2: Int

    fun copy(): Line

    val start: Point
    val end: Point

    fun above(x: Int, y: Int): Boolean

    fun above(point: Point): Boolean = above(point.x, point.y)

    fun below(x: Int, y: Int): Boolean

    fun below(point: Point): Boolean = below(point.x, point.y)

    fun contains(x: Int, y: Int): Boolean

    fun contains(point: Point): Boolean = contains(point.x, point.y)

    /** The point of this segment closest to ([x], [y]), packed as a [PackedPoint]. */
    fun closest(x: Int, y: Int): Int

    fun closest(point: MutablePoint): MutablePoint =
        closest(point.x, point.y).let { MutablePoint.of(PackedPoint.x(it).toInt(), PackedPoint.y(it).toInt()) }

    fun closest(point: Point): Point =
        closest(point.x, point.y).let { Point.of(PackedPoint.x(it).toInt(), PackedPoint.y(it).toInt()) }

    /** -1 when this segment is entirely left of [x], 1 when entirely right of it, 0 when [x] is in its span. */
    fun compareX(x: Int): Int

    fun compareX(o: Point): Int = compareX(o.x)

    fun compareX(o: Line): Int

    /** -1 when this segment is entirely above [y], 1 when entirely below it, 0 when [y] is in its span. */
    fun compareY(y: Int): Int

    fun compareY(o: Point): Int = compareY(o.y)

    fun compareY(o: Line): Int

    /** The cross product of this segment and the vector to ([x], [y]); its sign tells on which side the point lies. */
    fun cross(x: Int, y: Int): Int

    fun cross(p: Point): Int = cross(p.x, p.y)

    fun distance(x: Int, y: Int): Int

    fun distance(point: Point): Int = distance(point.x, point.y)

    fun intersects(line: Line): Boolean

    fun intersects(rect: Rect): Boolean = rect.intersects(this)

    /** Calls [action] for every point on the segment, end points included. */
    fun path(action: PointConsumer)

    companion object {
        @JvmStatic
        fun compX(x1: Int, x2: Int, x: Int): Int = when {
            x1 > x && x2 > x -> -1
            x1 < x && x2 < x -> 1
            else -> 0
        }

        @JvmStatic
        fun compY(y1: Int, y2: Int, y: Int): Int = when {
            y1 > y && y2 > y -> -1
            y1 < y && y2 < y -> 1
            else -> 0
        }

        /**
         * Walks the segment in equal steps, one per pixel of its length, and reports each rounded point.
         *
         * A zero-length segment (a wall, in a foothold) keeps the Java behaviour: the step is infinite, so the
         * rounded points all collapse onto the start.
         */
        @JvmStatic
        fun plot(x1: Int, y1: Int, x2: Int, y2: Int, action: PointConsumer) {
            val dx = x2 - x1
            val dy = y2 - y1
            val dst = sqrt((dx * dx + dy * dy).toFloat())
            val ix = dx.toFloat() / (dst - 1)
            val iy = dy.toFloat() / (dst - 1)
            var tx = x1.toFloat()
            var ty = y1.toFloat()
            var i = 1
            while (i <= dst) {
                action.accept(round(tx).toInt(), round(ty).toInt())
                tx = x1 + ix * i
                ty = y1 + iy * i
                i++
            }
        }

        @JvmStatic
        fun of(): Line = ImmutableLine()

        @JvmStatic
        fun of(other: Line): Line = of(other.start, other.end)

        @JvmStatic
        fun of(start: Point, end: Point): Line = ImmutableLine(start, end)

        @JvmStatic
        fun of(x1: Int, y1: Int, x2: Int, y2: Int): Line = ImmutableLine(x1, y1, x2, y2)

        @JvmStatic
        fun ofTop(rect: Rect): Line {
            val x = rect.x
            val y = rect.y
            val h = rect.height
            return of(x, y + h, x + rect.width, y + h)
        }

        @JvmStatic
        fun ofBottom(rect: Rect): Line {
            val x = rect.x
            val y = rect.y
            return of(x, y, x + rect.width, y)
        }

        @JvmStatic
        fun ofLeft(rect: Rect): Line {
            val x = rect.x
            val y = rect.y
            return of(x, y, x, y + rect.height)
        }

        @JvmStatic
        fun ofRight(rect: Rect): Line {
            val x = rect.x
            val y = rect.y
            val w = rect.width
            return of(x + w, y, x + w, y + rect.height)
        }

        /**
         * The far corner of the lines: the greatest x and y. Like the Java version, the result starts at (0, 0), so it
         * never reports a negative coordinate.
         */
        @JvmStatic
        fun max(vararg lines: Line): Point {
            var maxX = 0
            var maxY = 0
            for (line in lines) {
                maxX = maxOf(maxOf(line.x1, maxX), line.x2)
                maxY = maxOf(maxOf(line.y1, maxY), line.y2)
            }
            return Point.of(maxX, maxY)
        }

        @JvmStatic
        fun max(lines: Collection<out Line>): Point {
            var maxX = 0
            var maxY = 0
            for (line in lines) {
                maxX = maxOf(maxOf(line.x1, maxX), line.x2)
                maxY = maxOf(maxOf(line.y1, maxY), line.y2)
            }
            return Point.of(maxX, maxY)
        }

        /** The near corner of the lines: the smallest x and y, starting from (0, 0) as the Java version did. */
        @JvmStatic
        fun min(vararg lines: Line): Point {
            var minX = 0
            var minY = 0
            for (line in lines) {
                minX = minOf(minOf(line.x1, minX), line.x2)
                minY = minOf(minOf(line.y1, minY), line.y2)
            }
            return Point.of(minX, minY)
        }

        @JvmStatic
        fun min(lines: Collection<out Line>): Point {
            var minX = 0
            var minY = 0
            for (line in lines) {
                minX = minOf(minOf(line.x1, minX), line.x2)
                minY = minOf(minOf(line.y1, minY), line.y2)
            }
            return Point.of(minX, minY)
        }
    }
}

/** Number of pixels covered by [this] segment, used by drawing and spacing code. */
val Line.length: Int get() = Point.distance(x1, y1, x2, y2)

/** True when [this] segment is vertical. */
val Line.isVertical: Boolean get() = x1 == x2

/** True when [this] segment is horizontal. */
val Line.isHorizontal: Boolean get() = y1 == y2

/** Absolute width of [this] segment. */
val Line.width: Int get() = abs(x2 - x1)

/** Absolute height of [this] segment. */
val Line.height: Int get() = abs(y2 - y1)
