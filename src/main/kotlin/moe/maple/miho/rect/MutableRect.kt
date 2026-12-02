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
import moe.maple.miho.point.Point
import kotlin.math.abs

/**
 * A [Rect] with setters, used while a tree grows its bounds around the footholds it receives.
 *
 * Kotlin code writes `rect.width = 30` or uses the helpers below; Java code calls the `width(int)` style setters and
 * the `bounds`/`center`/`grow`/`union` methods, which are declared as members (not extension functions) for that.
 */
class MutableRect(override var x: Int, override var y: Int, override var width: Int, override var height: Int) :
    ImmutableRect(x, y, width, height) {

    /** Sets the position and the size at once; both sizes must be non-negative. */
    fun bounds(x: Int, y: Int, w: Int, h: Int) {
        require(w >= 0) { "Invalid rect width: $w" }
        require(h >= 0) { "Invalid rect height: $h" }

        this.x = x
        this.y = y
        this.width = w
        this.height = h
    }

    /** Moves this rectangle so that ([x], [y]) is its centre. */
    fun center(x: Int, y: Int) = bounds(x - width / 2, y - height / 2, width, height)

    fun center(point: Point) = center(point.x, point.y)

    /** Grows this rectangle by [amountToGrow] pixels, keeping its centre. */
    fun grow(amountToGrow: Int) {
        val cx = x + width / 2
        val cy = y + height / 2
        width += amountToGrow
        height += amountToGrow
        center(cx, cy)
    }

    fun union(other: Rect) {
        val x1 = minOf(x, other.x)
        val x2 = maxOf(x + width, other.x + other.width)
        val y1 = minOf(y, other.y)
        val y2 = maxOf(y + height, other.y + other.height)
        bounds(x1, y1, x2 - x1, y2 - y1)
    }

    fun union(x: Int, y: Int) {
        val x1 = minOf(this.x, x)
        val x2 = maxOf(this.x + width, x)
        val y1 = minOf(this.y, y)
        val y2 = maxOf(this.y + height, y)
        bounds(x1, y1, x2 - x1, y2 - y1)
    }

    fun union(point: Point) = union(point.x, point.y)

    fun union(line: Line) {
        union(line.start)
        union(line.end)
    }

    // Setters in the Java style, so both languages can drive a rectangle.
    fun x(x: Int) {
        this.x = x // todo resize, as in the Java version
    }

    fun y(y: Int) {
        this.y = y // todo resize, as in the Java version
    }

    fun width(width: Int) {
        this.width = width
    }

    fun height(height: Int) {
        this.height = height
    }

    override fun copy(): MutableRect = MutableRect(x, y, width, height)

    companion object {
        @JvmStatic
        fun of(): MutableRect = MutableRect(0, 0, 1, 1)

        @JvmStatic
        fun of(other: Rect): MutableRect = of(other.x, other.y, other.width, other.height)

        @JvmStatic
        fun of(x: Int, y: Int, width: Int, height: Int): MutableRect = MutableRect(x, y, width, height)

        @JvmStatic
        fun of(a: Point, b: Point): MutableRect {
            val min = Point.min(a, b)
            val max = Point.max(a, b)
            return of(min.x - 1, min.y - 1, abs(min.x - max.x) + 2, abs(min.y - max.y) + 2)
        }

        @JvmStatic
        fun of(line: Line): MutableRect = of(line.start, line.end)
    }
}
