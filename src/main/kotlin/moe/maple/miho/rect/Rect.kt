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
 * An axis-aligned rectangle: the position of its bottom-left corner ([x], [y]) and its [width] and [height], so the
 * covered area is `x <= px < x + width` and `y <= py < y + height`.
 *
 * Modelled after `java.awt.geom.Rectangle2D`, as the Java version was. [x], [y], [width], [height], [cx] and [cy] are
 * properties; Kotlin code reads and writes `rect.width = 30` (on a [MutableRect]), Java code calls `width()` and
 * `width(int)`.
 */
interface Rect {

    val x: Int
    val y: Int

    /** The centre x, rounded down. */
    val cx: Int

    /** The centre y, rounded down. */
    val cy: Int

    val width: Int
    val height: Int

    fun copy(): Rect

    /** The angle in degrees from the centre of this rectangle to ([x], [y]). */
    fun angle(x: Int, y: Int): Float

    fun angle(point: Point): Float = angle(point.x, point.y)

    /** 0 when [x] lies within the horizontal bounds of this rectangle, -1 or 1 when it is outside. */
    fun compareX(x: Int): Int

    fun compareX(o: Point): Int = compareX(o.x)

    /** 0 when [y] lies within the vertical bounds of this rectangle, -1 or 1 when it is outside. */
    fun compareY(y: Int): Int

    fun compareY(o: Point): Int = compareY(o.y)

    fun contains(x: Int, y: Int): Boolean

    fun contains(x: Int, y: Int, radius: Int): Boolean

    fun contains(point: Point): Boolean = contains(point.x, point.y)

    fun contains(line: Line): Boolean = contains(line.start) && contains(line.end)

    fun intersects(rect: Rect): Boolean

    fun intersects(x1: Int, y1: Int, x2: Int, y2: Int): Boolean = intersects(x, y, width, height, x1, y1, x2, y2)

    fun intersects(line: Line): Boolean = intersects(line.x1, line.y1, line.x2, line.y2)

    companion object {
        /** Inside the rectangle. */
        const val INSIDE: Int = 0

        /** Left of the rectangle. */
        const val OUT_LEFT: Int = 1

        /** Above the rectangle (smaller y). */
        const val OUT_TOP: Int = 2

        /** Right of the rectangle. */
        const val OUT_RIGHT: Int = 4

        /** Below the rectangle (greater y). */
        const val OUT_BOTTOM: Int = 8

        /**
         * Cohen-Sutherland line clipping: true when the segment ([x1], [y1])-([x2], [y2]) touches the rectangle at
         * ([x], [y], [w], [h]).
         */
        @JvmStatic
        fun intersects(x: Int, y: Int, w: Int, h: Int, x1: Int, y1: Int, x2: Int, y2: Int): Boolean {
            var cx1 = x1
            var cy1 = y1
            var cx2 = x2
            var cy2 = y2
            var outcode0 = outcode(x, y, w, h, cx1, cy1)
            var outcode1 = outcode(x, y, w, h, cx2, cy2)

            while (true) {
                if (outcode0 or outcode1 == 0) {
                    return true
                } else if (outcode0 and outcode1 != 0) {
                    return false
                } else {
                    var px = 0
                    var py = 0
                    val out = if (outcode0 == INSIDE) outcode1 else outcode0
                    if (out and OUT_TOP != 0) {
                        px = cx1 + (cx2 - cx1) * (y + h - cy1) / (cy2 - cy1)
                        py = y + h
                    } else if (out and OUT_BOTTOM != 0) {
                        px = cx1 + (cx2 - cx1) * (y - cy1) / (cy2 - cy1)
                        py = y
                    } else if (out and OUT_RIGHT != 0) {
                        py = cy1 + (cy2 - cy1) * (x + w - cx1) / (cx2 - cx1)
                        px = x + w
                    } else if (out and OUT_LEFT != 0) {
                        // The Java version assigned xmax here, so a segment crossing the left edge never shrank and
                        // the loop never ended. Clipping to the left edge is the fix.
                        py = cy1 + (cy2 - cy1) * (x - cx1) / (cx2 - cx1)
                        px = x
                    }
                    if (out == outcode0) {
                        cx1 = px
                        cy1 = py
                        outcode0 = outcode(x, y, w, h, cx1, cy1)
                    } else {
                        cx2 = px
                        cy2 = py
                        outcode1 = outcode(x, y, w, h, cx2, cy2)
                    }
                }
            }
        }

        @JvmStatic
        fun outcode(rx: Int, ry: Int, w: Int, h: Int, x: Int, y: Int): Int {
            var out = INSIDE
            if (x < rx) {
                out = out or OUT_LEFT
            } else if (x > rx + w) {
                out = out or OUT_RIGHT
            } else if (w <= 0) {
                out = out or (OUT_LEFT or OUT_RIGHT)
            }
            if (y < ry) {
                out = out or OUT_BOTTOM
            } else if (y > ry + h) {
                out = out or OUT_TOP
            } else if (h <= 0) {
                out = out or (OUT_TOP or OUT_BOTTOM)
            }
            return out
        }

        @JvmStatic
        fun of(): Rect = ImmutableRect(0, 0, 1, 1)

        @JvmStatic
        fun of(other: Rect): Rect = of(other.x, other.y, other.width, other.height)

        /** The rectangle covering both points, grown by one pixel on each side. */
        @JvmStatic
        fun of(a: Point, b: Point): Rect {
            val min = Point.min(a, b)
            val max = Point.max(a, b)
            return of(min.x - 1, min.y - 1, abs(min.x - max.x) + 2, abs(min.y - max.y) + 2)
        }

        @JvmStatic
        fun of(x: Int, y: Int, width: Int, height: Int): Rect = ImmutableRect(x, y, width, height)
    }
}
