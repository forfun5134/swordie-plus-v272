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

/**
 * A [Rect] that never changes after it is built.
 *
 * Open because [MutableRect] is the same rectangle with setters; see [moe.maple.miho.point.MutablePoint] for the same
 * arrangement on points.
 */
open class ImmutableRect(
    override val x: Int,
    override val y: Int,
    override val width: Int,
    override val height: Int,
) : Rect {

    override val cx: Int get() = x + width / 2

    override val cy: Int get() = y + height / 2

    override fun copy(): Rect = ImmutableRect(x, y, width, height)

    override fun angle(x: Int, y: Int): Float = Point.angle(this.x + width / 2, this.y + height / 2, x, y)

    override fun compareX(x: Int): Int = Line.compX(this.x, this.x + width, x)

    override fun compareY(y: Int): Int = Line.compY(this.y, this.y + height, y)

    override fun contains(x: Int, y: Int, radius: Int): Boolean =
        (x >= this.x || x - radius >= this.x || x + radius >= this.x) &&
            (y >= this.y || y - radius >= this.y || y + radius >= this.y) &&
            (x < this.x + width || x - radius < this.x + width || x + radius < this.x + width) &&
            (y < this.y + height || y - radius < this.y + height || y + radius < this.y + height)

    override fun contains(x: Int, y: Int): Boolean =
        x >= this.x && y >= this.y && x < this.x + width && y < this.y + height

    override fun intersects(rect: Rect): Boolean {
        if (width <= 0 || height <= 0) return false
        val tx = rect.x
        val ty = rect.y
        val tw = rect.width
        val th = rect.height
        return tx + tw > x && ty + th > y && tx < x + width && y < ty + th
    }

    override fun toString(): String = """{ "x": $x, "y": $y, "h": $height, "w": $width }"""
}
