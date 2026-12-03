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

package moe.maple.miho.rect

import moe.maple.miho.line.Line
import moe.maple.miho.line.PackedLine
import moe.maple.miho.point.PackedPoint
import moe.maple.miho.point.Point
import kotlin.math.abs

/**
 * A rectangle stored as one [Long]: the position ([xy]) in the high half and the size ([wh]) in the low half, each
 * being two packed shorts (see [PackedPoint]).
 *
 * The functions are top-level over the packed value. Kotlin code can use the extension properties at the bottom of the
 * file to read a rectangle that is held as a `Long`.
 */
object PackedRect {

    @JvmStatic
    fun x(rect: Long, x: Short): Long = (rect and (0xFFFFL shl 48).inv()) or ((x.toLong() and 0xFFFFL) shl 48)

    @JvmStatic
    fun x(rect: Long, x: Int): Long = x(rect, x.toShort())

    @JvmStatic
    fun y(rect: Long, y: Short): Long = (rect and (0xFFFFL shl 32).inv()) or ((y.toLong() and 0xFFFFL) shl 32)

    @JvmStatic
    fun y(rect: Long, y: Int): Long = y(rect, y.toShort())

    @JvmStatic
    fun w(rect: Long, width: Short): Long = (rect and (0xFFFFL shl 16).inv()) or ((width.toLong() and 0xFFFFL) shl 16)

    @JvmStatic
    fun w(rect: Long, width: Int): Long = w(rect, width.toShort())

    @JvmStatic
    fun h(rect: Long, height: Short): Long = (rect and 0xFFFFL.inv()) or (height.toLong() and 0xFFFFL)

    @JvmStatic
    fun h(rect: Long, height: Int): Long = h(rect, height.toShort())

    @JvmStatic
    fun x(rect: Long): Short = PackedPoint.x(xy(rect))

    @JvmStatic
    fun y(rect: Long): Short = PackedPoint.y(xy(rect))

    @JvmStatic
    fun w(rect: Long): Short = PackedPoint.x(wh(rect))

    @JvmStatic
    fun h(rect: Long): Short = PackedPoint.y(wh(rect))

    // Kotlin reads the four fields as ints through these: `x(rect)` stays the Java's Short, so the arithmetic below
    // would otherwise meet Kotlin's "no implicit Short -> Int" rule.
    private fun xi(rect: Long): Int = x(rect).toInt()
    private fun yi(rect: Long): Int = y(rect).toInt()
    private fun wi(rect: Long): Int = w(rect).toInt()
    private fun hi(rect: Long): Int = h(rect).toInt()

    @JvmStatic
    fun xy(rect: Long): Int = (rect ushr 32).toInt()

    @JvmStatic
    fun wh(rect: Long): Int = (rect and 0xFFFFFFFFL).toInt()

    @JvmStatic
    fun angle(rect: Long, x: Int, y: Int): Float {
        val center = center(rect)
        return Point.angle(PackedPoint.x(center).toInt(), PackedPoint.y(center).toInt(), x, y)
    }

    @JvmStatic
    fun center(rect: Long): Int = PackedPoint.of(xi(rect) + wi(rect) / 2, yi(rect) + hi(rect) / 2)

    @JvmStatic
    fun center(rect: Long, x: Int, y: Int): Long {
        val w = wi(rect)
        val h = hi(rect)
        return y(x(rect, x - w / 2), y - h / 2)
    }

    @JvmStatic
    fun center(rect: Long, point: Point): Long = center(rect, point.x, point.y)

    @JvmStatic
    fun center(rect: Long, point: Int): Long =
        center(rect, PackedPoint.x(point).toInt(), PackedPoint.y(point).toInt())

    @JvmStatic
    fun contains(rect: Long, x: Int, y: Int): Boolean {
        val rx = xi(rect)
        val ry = yi(rect)
        return x >= rx && y >= ry && x < rx + wi(rect) && y < ry + hi(rect)
    }

    @JvmStatic
    fun contains(rect: Long, point: Int): Boolean =
        contains(rect, PackedPoint.x(point).toInt(), PackedPoint.y(point).toInt())

    @JvmStatic
    fun contains(rect: Long, point: Point): Boolean = contains(rect, point.x, point.y)

    @JvmStatic
    fun containsR(rect: Long, other: Long): Boolean =
        contains(rect, xi(other), yi(other)) &&
            contains(rect, xi(other), yi(other) + hi(other)) &&
            contains(rect, xi(other) + wi(other), yi(other) + hi(other)) &&
            contains(rect, xi(other) + wi(other), yi(other))

    @JvmStatic
    fun contains(rect: Long, other: Rect): Boolean = containsR(rect, of(other))

    @JvmStatic
    fun containsL(rect: Long, line: Long): Boolean =
        contains(rect, PackedLine.start(line)) && contains(rect, PackedLine.end(line))

    @JvmStatic
    fun contains(rect: Long, line: Line): Boolean = contains(rect, line.start) && contains(rect, line.end)

    @JvmStatic
    fun intersects(rect: Long, x1: Int, y1: Int, x2: Int, y2: Int): Boolean =
        Rect.intersects(x(rect).toInt(), y(rect).toInt(), w(rect).toInt(), h(rect).toInt(), x1, y1, x2, y2)

    @JvmStatic
    fun intersects(rect: Long, line: Line): Boolean = intersects(rect, line.x1, line.y1, line.x2, line.y2)

    @JvmStatic
    fun intersectsL(rect: Long, line: Long): Boolean = intersects(
        rect,
        PackedLine.x1(line).toInt(), PackedLine.y1(line).toInt(),
        PackedLine.x2(line).toInt(), PackedLine.y2(line).toInt(),
    )

    @JvmStatic
    fun unionR(rect: Long, other: Long): Long {
        val x1 = minOf(xi(rect), xi(other))
        val x2 = maxOf(xi(rect) + wi(rect), xi(other) + wi(other))
        val y1 = minOf(yi(rect), yi(other))
        val y2 = maxOf(yi(rect) + hi(rect), yi(other) + hi(other))
        return of(x1, y1, x2 - x1, y2 - y1)
    }

    @JvmStatic
    fun unionL(rect: Long, line: Long): Long = union(union(rect, PackedLine.start(line)), PackedLine.end(line))

    @JvmStatic
    fun union(rect: Long, other: Rect): Long = unionR(rect, of(other))

    @JvmStatic
    fun union(rect: Long, line: Line): Long = unionL(rect, PackedLine.of(line))

    @JvmStatic
    fun union(rect: Long, x: Int, y: Int): Long {
        val x1 = minOf(xi(rect), x)
        val y1 = minOf(yi(rect), y)
        val x2 = maxOf(xi(rect) + wi(rect), x)
        val y2 = maxOf(yi(rect) + hi(rect), y)
        return of(x1, y1, x2 - x1, y2 - y1)
    }

    @JvmStatic
    fun union(rect: Long, point: Int): Long =
        union(rect, PackedPoint.x(point).toInt(), PackedPoint.y(point).toInt())

    @JvmStatic
    fun union(rect: Long, point: Point): Long = union(rect, point.x, point.y)

    @JvmStatic
    fun of(x: Short, y: Short, width: Short, height: Short): Long =
        (PackedPoint.of(x, y).toLong() shl 32) or (PackedPoint.of(width, height).toLong() and 0xFFFFFFFFL)

    @JvmStatic
    fun of(x: Int, y: Int, width: Int, height: Int): Long =
        of(x.toShort(), y.toShort(), width.toShort(), height.toShort())

    @JvmStatic
    fun of(rect: Rect): Long = of(rect.x, rect.y, rect.width, rect.height)

    /** The rectangle covering both points, grown by one pixel on each side. */
    @JvmStatic
    fun of(a: Point, b: Point): Long {
        val min = Point.min(a, b)
        val max = Point.max(a, b)
        return of(min.x - 1, min.y - 1, abs(min.x - max.x) + 2, abs(min.y - max.y) + 2)
    }

    /**
     * The rectangle covering two packed points, grown by one pixel on each side.
     *
     * The Java version passed `mnx - 1` as the y coordinate as well, which skewed every rectangle built from packed
     * points (the fallback of the foothold tree); the y coordinate is `mny - 1` here.
     */
    @JvmStatic
    fun of(joinedPointA: Int, joinedPointB: Int): Long {
        val min = PackedPoint.min(joinedPointA, joinedPointB)
        val max = PackedPoint.max(joinedPointA, joinedPointB)
        val mnx = PackedPoint.x(min).toInt()
        val mny = PackedPoint.y(min).toInt()
        val mxx = PackedPoint.x(max).toInt()
        val mxy = PackedPoint.y(max).toInt()
        return of(mnx - 1, mny - 1, abs(mnx - mxx) + 2, abs(mny - mxy) + 2)
    }
}

val Long.rectXY: Int get() = PackedRect.xy(this)
val Long.rectWH: Int get() = PackedRect.wh(this)
val Long.rectX: Short get() = PackedRect.x(this)
val Long.rectY: Short get() = PackedRect.y(this)
val Long.rectW: Short get() = PackedRect.w(this)
val Long.rectH: Short get() = PackedRect.h(this)
