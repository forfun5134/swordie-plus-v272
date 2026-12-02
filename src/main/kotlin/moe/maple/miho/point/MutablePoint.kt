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
 * A [Point] whose coordinates can be changed in place.
 *
 * `MutablePoint` is a class and not an interface: the Java version had an interface and three implementations
 * (`Point`, `MutablePoint`, `ImmutablePoint`, `MoePoint`, `PackedPoint`) to get the same behaviour. [Point] is the
 * immutable one here, and this type adds the setters and the in-place arithmetic.
 */
class MutablePoint(initialX: Int, initialY: Int) : Point(initialX, initialY) {

    override var x: Int = initialX
    override var y: Int = initialY

    constructor() : this(0, 0)

    constructor(other: Point) : this(other.x, other.y)

    override fun copy(): MutablePoint = MutablePoint(x, y)

    fun plus(x: Int, y: Int) {
        this.x += x
        this.y += y
    }

    fun plus(other: Point) = plus(other.x, other.y)

    fun minus(x: Int, y: Int) {
        this.x -= x
        this.y -= y
    }

    fun minus(other: Point) = minus(other.x, other.y)

    fun multiply(x: Int, y: Int) {
        this.x *= x
        this.y *= y
    }

    fun multiply(other: Point) = multiply(other.x, other.y)

    fun divide(x: Int, y: Int) {
        this.x /= x
        this.y /= y
    }

    fun divide(other: Point) = divide(other.x, other.y)

    companion object {
        @JvmStatic
        fun of(): MutablePoint = MutablePoint()

        @JvmStatic
        fun of(other: Point): MutablePoint = MutablePoint(other)

        @JvmStatic
        fun of(x: Int, y: Int): MutablePoint = MutablePoint(x, y)
    }
}
