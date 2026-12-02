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

/**
 * Two coordinates packed into the high and low halves of one [Int], for the places that store points in arrays of
 * primitives (a foothold's closest point, a spawn point) and cannot afford an object per point.
 *
 * The functions are top-level because they act on a packed value, not on an object: `PackedPoint.x(packed)`,
 * `PackedPoint.of(x, y)`. Kotlin collects them in a `PackedPointKt` class on the JVM.
 */
object PackedPoint {

    @JvmStatic
    fun x(point: Int): Short = (point ushr 16).toShort()

    @JvmStatic
    fun y(point: Int): Short = (point and 0xFFFF).toShort()

    @JvmStatic
    fun angle(point: Int, x: Int, y: Int): Float = Point.angle(x(point).toInt(), y(point).toInt(), x, y)

    @JvmStatic
    fun angle(point: Int, other: Int): Float = angle(point, x(other).toInt(), y(other).toInt())

    @JvmStatic
    fun angle(point: Int, other: Point): Float = angle(point, other.x, other.y)

    @JvmStatic
    fun distance(point: Int, x: Int, y: Int): Int = Point.distance(x(point).toInt(), y(point).toInt(), x, y)

    @JvmStatic
    fun distance(point: Int, other: Int): Int = distance(point, x(other).toInt(), y(other).toInt())

    @JvmStatic
    fun distance(point: Int, other: Point): Int = distance(point, other.x, other.y)

    @JvmStatic
    fun dot(point: Int, x2: Int, y2: Int): Int = Point.dot(x(point).toInt(), y(point).toInt(), x2, y2)

    @JvmStatic
    fun dot(point: Int, other: Int): Int = dot(point, x(other).toInt(), y(other).toInt())

    @JvmStatic
    fun dot(point: Int, p: Point): Int = dot(point, p.x, p.y)

    @JvmStatic
    fun squared(point: Int): Int = Point.squared(x(point).toInt(), y(point).toInt())

    @JvmStatic
    fun of(x: Short, y: Short): Int = (x.toInt() shl 16) or (y.toInt() and 0xFFFF)

    @JvmStatic
    fun of(x: Int, y: Int): Int = of(x.toShort(), y.toShort())

    @JvmStatic
    fun of(point: Point): Int = of(point.x, point.y)

    @JvmStatic
    fun max(vararg points: Int): Int {
        require(points.isNotEmpty()) { "Points aren't set" }
        var maxX = x(points[0])
        var maxY = y(points[0])
        for (p in points) {
            maxX = maxOf(maxX, x(p)).toShort()
            maxY = maxOf(maxY, y(p)).toShort()
        }
        return of(maxX, maxY)
    }

    @JvmStatic
    fun max(points: Collection<Int>): Int {
        require(points.isNotEmpty()) { "Points aren't set" }
        return of(points.maxOf { x(it) }, points.maxOf { y(it) })
    }

    @JvmStatic
    fun min(vararg points: Int): Int {
        require(points.isNotEmpty()) { "Points aren't set" }
        var minX = x(points[0])
        var minY = y(points[0])
        for (p in points) {
            minX = minOf(minX, x(p)).toShort()
            minY = minOf(minY, y(p)).toShort()
        }
        return of(minX, minY)
    }

    @JvmStatic
    fun min(points: Collection<Int>): Int {
        require(points.isNotEmpty()) { "Points aren't set" }
        return of(points.minOf { x(it) }, points.minOf { y(it) })
    }
}

/** The high half of a packed point. */
val Int.pointX: Short get() = PackedPoint.x(this)

/** The low half of a packed point. */
val Int.pointY: Short get() = PackedPoint.y(this)
