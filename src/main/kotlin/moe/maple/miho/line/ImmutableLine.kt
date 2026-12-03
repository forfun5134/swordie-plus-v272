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
import moe.maple.miho.point.PointConsumer

/**
 * A [Line] that never changes after it is built: the default segment type.
 *
 * `ImmutableLine` is open because [MutableLine] is the same segment with setters, and extending it keeps a single
 * implementation of the geometry instead of the Java pair of classes.
 */
open class ImmutableLine : Line {

    final override var x1: Int = 0
        protected set
    final override var y1: Int = 0
        protected set
    final override var x2: Int = 0
        protected set
    final override var y2: Int = 0
        protected set

    constructor()

    constructor(start: Point, end: Point) {
        x1 = start.x
        y1 = start.y
        x2 = end.x
        y2 = end.y
    }

    constructor(x1: Int, y1: Int, x2: Int, y2: Int) {
        this.x1 = x1
        this.y1 = y1
        this.x2 = x2
        this.y2 = y2
    }

    override val start: Point get() = Point.of(x1, y1)

    override val end: Point get() = Point.of(x2, y2)

    override fun copy(): Line = ImmutableLine(x1, y1, x2, y2)

    override fun above(x: Int, y: Int): Boolean = cross(x, y) > 0

    override fun below(x: Int, y: Int): Boolean = cross(x, y) < 0

    override fun contains(x: Int, y: Int): Boolean {
        if (x1 == x) return x2 == x
        if (y1 == y) return y2 == y
        return (x1 - x) * (y1 - y) == (x - x2) * (y - y2)
    }

    override fun closest(x: Int, y: Int): Int {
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

    override fun compareX(x: Int): Int = Line.compX(x1, x2, x)

    override fun compareX(o: Line): Int = when {
        x2 < o.x1 -> -1
        x1 > o.x2 -> 1
        else -> 0
    }

    override fun compareY(y: Int): Int = Line.compY(y1, y2, y)

    override fun compareY(o: Line): Int = when {
        y2 < o.y1 -> -1
        y1 > o.y2 -> 1
        else -> 0
    }

    override fun cross(x: Int, y: Int): Int = (x - x1) * (y2 - y1) - (y - y1) * (x2 - x1)

    override fun distance(x: Int, y: Int): Int {
        val nearest = closest(x, y)
        return Point.distance(x, y, PackedPoint.x(nearest).toInt(), PackedPoint.y(nearest).toInt())
    }

    override fun intersects(line: Line): Boolean = false // todo, as in the Java version

    override fun path(action: PointConsumer) = Line.plot(x1, y1, x2, y2, action)

    override fun toString(): String = """{ "x1": $x1, "y1": $y1, "x2": $x2, "y2": $y2 }"""
}
