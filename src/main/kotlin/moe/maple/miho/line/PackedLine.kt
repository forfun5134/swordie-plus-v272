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

import moe.maple.miho.point.PackedPoint
import moe.maple.miho.point.Point

/**
 * A segment stored as one [Long]: the start point in the high half, the end point in the low half (each point being
 * two packed shorts, see [PackedPoint]).
 *
 * The functions are top-level over the packed value. Kotlin code can also use the extension properties at the bottom
 * of the file (`x1`, `y1`, ...) to read a segment that is held as a `Long`.
 */
object PackedLine {

    @JvmStatic
    fun x1(line: Long, x: Short): Long = (line and (0xFFFFL shl 48).inv()) or ((x.toLong() and 0xFFFFL) shl 48)

    @JvmStatic
    fun x1(line: Long, x: Int): Long = x1(line, x.toShort())

    @JvmStatic
    fun y1(line: Long, y: Short): Long = (line and (0xFFFFL shl 32).inv()) or ((y.toLong() and 0xFFFFL) shl 32)

    @JvmStatic
    fun y1(line: Long, y: Int): Long = y1(line, y.toShort())

    @JvmStatic
    fun x2(line: Long, x: Short): Long = (line and (0xFFFFL shl 16).inv()) or ((x.toLong() and 0xFFFFL) shl 16)

    @JvmStatic
    fun x2(line: Long, x: Int): Long = x2(line, x.toShort())

    @JvmStatic
    fun y2(line: Long, y: Short): Long = (line and 0xFFFFL.inv()) or (y.toLong() and 0xFFFFL)

    @JvmStatic
    fun y2(line: Long, y: Int): Long = y2(line, y.toShort())

    @JvmStatic
    fun x1(line: Long): Short = PackedPoint.x(start(line))

    @JvmStatic
    fun y1(line: Long): Short = PackedPoint.y(start(line))

    @JvmStatic
    fun x2(line: Long): Short = PackedPoint.x(end(line))

    @JvmStatic
    fun y2(line: Long): Short = PackedPoint.y(end(line))

    @JvmStatic
    fun start(line: Long): Int = (line ushr 32).toInt()

    @JvmStatic
    fun end(line: Long): Int = (line and 0xFFFFFFFFL).toInt()

    private fun cross(line: Long, x: Int, y: Int): Int {
        val x1 = x1(line).toInt()
        val x2 = x2(line).toInt()
        val y1 = y1(line).toInt()
        val y2 = y2(line).toInt()
        return (x - x1) * (y2 - y1) - (y - y1) * (x2 - x1)
    }

    @JvmStatic
    fun above(line: Long, x: Int, y: Int): Boolean = cross(line, x, y) > 0

    @JvmStatic
    fun above(line: Long, point: Point): Boolean = above(line, point.x, point.y)

    @JvmStatic
    fun above(line: Long, point: Int): Boolean = above(line, PackedPoint.x(point).toInt(), PackedPoint.y(point).toInt())

    @JvmStatic
    fun below(line: Long, x: Int, y: Int): Boolean = cross(line, x, y) < 0

    @JvmStatic
    fun below(line: Long, point: Point): Boolean = below(line, point.x, point.y)

    @JvmStatic
    fun below(line: Long, point: Int): Boolean = below(line, PackedPoint.x(point).toInt(), PackedPoint.y(point).toInt())

    @JvmStatic
    fun closest(line: Long, x: Int, y: Int): Int {
        val x1 = x1(line).toInt()
        val x2 = x2(line).toInt()
        val y1 = y1(line).toInt()
        val y2 = y2(line).toInt()
        val pdx = x - x1
        val pdy = y - y1
        val dx = x2 - x1
        val dy = y2 - y1

        val sqr = Point.squared(dx, dy).toFloat()
        val dot = Point.dot(pdx, pdy, dx, dy).toFloat()
        val dst = dot / sqr

        if (dst < 0) return PackedPoint.of(x1, y1)
        if (dst > 1) return PackedPoint.of(x2, y2)

        val rx = (x1 + dx * dst).toInt()
        val ry = (y1 + dy * dst).toInt()
        return PackedPoint.of(rx, ry)
    }

    @JvmStatic
    fun closest(line: Long, point: Int): Int = closest(line, PackedPoint.x(point).toInt(), PackedPoint.y(point).toInt())

    @JvmStatic
    fun closest(line: Long, point: Point): Int = closest(line, point.x, point.y)

    @JvmStatic
    fun compareX(line: Long, x: Int): Int = Line.compX(x1(line).toInt(), x2(line).toInt(), x)

    @JvmStatic
    fun compareX(line: Long, point: Point): Int = compareX(line, point.x)

    @JvmStatic
    fun compareX(line: Long, other: Long): Int = when {
        x2(line) < x1(other) -> -1
        x1(line) > x2(other) -> 1
        else -> 0
    }

    @JvmStatic
    fun compareY(line: Long, y: Int): Int = Line.compY(y1(line).toInt(), y2(line).toInt(), y)

    @JvmStatic
    fun compareY(line: Long, point: Point): Int = compareY(line, point.y)

    @JvmStatic
    fun compareY(line: Long, other: Long): Int = when {
        y2(line) < y1(other) -> -1
        y1(line) > y2(other) -> 1
        else -> 0
    }

    @JvmStatic
    fun contains(line: Long, x: Int, y: Int): Boolean {
        val x1 = x1(line).toInt()
        val x2 = x2(line).toInt()
        val y1 = y1(line).toInt()
        val y2 = y2(line).toInt()
        if (x1 == x) return x2 == x
        if (y1 == y) return y2 == y
        return (x1 - x) * (y1 - y) == (x - x2) * (y - y2)
    }

    @JvmStatic
    fun contains(line: Long, point: Int): Boolean =
        contains(line, PackedPoint.x(point).toInt(), PackedPoint.y(point).toInt())

    @JvmStatic
    fun contains(line: Long, point: Point): Boolean = contains(line, point.x, point.y)

    @JvmStatic
    fun of(x1: Short, y1: Short, x2: Short, y2: Short): Long =
        (PackedPoint.of(x1, y1).toLong() shl 32) or (PackedPoint.of(x2, y2).toLong() and 0xFFFFFFFFL)

    @JvmStatic
    fun of(x1: Int, y1: Int, x2: Int, y2: Int): Long =
        of(x1.toShort(), y1.toShort(), x2.toShort(), y2.toShort())

    @JvmStatic
    fun of(line: Line): Long = of(line.x1, line.y1, line.x2, line.y2)

    @JvmStatic
    fun of(start: Point, end: Point): Long = of(start.x, start.y, end.x, end.y)

    @JvmStatic
    fun of(joinedStart: Int, joinedEnd: Int): Long = of(
        PackedPoint.x(joinedStart).toInt(),
        PackedPoint.y(joinedStart).toInt(),
        PackedPoint.x(joinedEnd).toInt(),
        PackedPoint.y(joinedEnd).toInt(),
    )
}

val Long.packedStart: Int get() = PackedLine.start(this)
val Long.packedEnd: Int get() = PackedLine.end(this)
val Long.lineX1: Short get() = PackedLine.x1(this)
val Long.lineY1: Short get() = PackedLine.y1(this)
val Long.lineX2: Short get() = PackedLine.x2(this)
val Long.lineY2: Short get() = PackedLine.y2(this)
