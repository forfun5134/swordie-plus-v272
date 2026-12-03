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

import moe.maple.miho.point.Point
import moe.maple.miho.rect.Rect

/**
 * A [Line] with setters, and the mutable factory.
 *
 * Kotlin code moves a segment with `line.x1 = 10`; Java code calls `x1(int)`, which Kotlin generates for the setters
 * of a class (but not for properties of an interface). The setters are declared here, on the class, for that reason.
 */
open class MutableLine : ImmutableLine {

    constructor() : super()

    constructor(start: Point, end: Point) : super(start, end)

    constructor(x1: Int, y1: Int, x2: Int, y2: Int) : super(x1, y1, x2, y2)

    fun x1(x1: Int) {
        this.x1 = x1
    }

    fun y1(y1: Int) {
        this.y1 = y1
    }

    fun x2(x2: Int) {
        this.x2 = x2
    }

    fun y2(y2: Int) {
        this.y2 = y2
    }

    override fun copy(): MutableLine = MutableLine(x1, y1, x2, y2)

    companion object {
        @JvmStatic
        fun of(): MutableLine = MutableLine()

        @JvmStatic
        fun of(other: Line): MutableLine = of(other.start, other.end)

        @JvmStatic
        fun of(start: Point, end: Point): MutableLine = MutableLine(start, end)

        @JvmStatic
        fun of(x1: Int, y1: Int, x2: Int, y2: Int): MutableLine = MutableLine(x1, y1, x2, y2)

        @JvmStatic
        fun ofTop(rect: Rect): MutableLine {
            val x = rect.x
            val y = rect.y
            val h = rect.height
            return of(x, y + h, x + rect.width, y + h)
        }

        @JvmStatic
        fun ofBottom(rect: Rect): MutableLine {
            val x = rect.x
            val y = rect.y
            return of(x, y, x + rect.width, y)
        }

        @JvmStatic
        fun ofLeft(rect: Rect): MutableLine {
            val x = rect.x
            val y = rect.y
            return of(x, y, x, y + rect.height)
        }

        @JvmStatic
        fun ofRight(rect: Rect): MutableLine {
            val x = rect.x
            val y = rect.y
            return of(x + rect.width, y, x + rect.width, y + rect.height)
        }
    }
}
