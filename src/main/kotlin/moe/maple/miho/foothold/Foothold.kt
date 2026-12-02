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

package moe.maple.miho.foothold

import moe.maple.miho.line.Line
import moe.maple.miho.line.MutableLine
import moe.maple.miho.point.Point

/**
 * A piece of walkable ground: a [MutableLine] that also knows its place in the map's foothold chain ([id], [layer],
 * [group], [prev], [next]).
 *
 * [isSlope] and [isWall] are properties here (Kotlin code writes `foothold.isWall`); Java keeps calling
 * `isWall()` because the property has an `is`-prefixed name.
 */
class Foothold(
    val id: Int,
    val layer: Int,
    val group: Int,
    val prev: Int,
    val next: Int,
    x1: Int,
    y1: Int,
    x2: Int,
    y2: Int,
) : MutableLine(x1, y1, x2, y2) {

    constructor(id: Int, layer: Int, group: Int, prev: Int, next: Int, start: Point, end: Point) :
        this(id, layer, group, prev, next, start.x, start.y, end.x, end.y)

    /** True when the segment is not horizontal. */
    val isSlope: Boolean get() = y1 != y2

    /** True when the segment is vertical. */
    val isWall: Boolean get() = x1 == x2

    /** True when the segment runs from its smaller x to its larger x, which is how the map data stores it. */
    private val forward: Boolean get() = x1 <= x2

    /**
     * True when ([x], [y]) is at or above this foothold's segment, within its x span: the segment is under the point,
     * so the point stands on it or can fall onto it. This is the test the floor search
     * ([moe.maple.miho.space.PhysicalSpace2D.getFootholdUnderneath]) uses, so a point exactly on a foothold counts as
     * standing on it.
     *
     * The side test is the same as [Line.above], but independent of the segment's direction (a segment stored right to
     * left flips the sign of its cross product). The Java version ran the slope check through `ImmutableLine.above`
     * and negated it, which reported every sloped foothold inverted.
     */
    override fun above(x: Int, y: Int): Boolean {
        if (compareX(x) != 0) return false
        val side = cross(x, y)
        return if (forward) side >= 0 else side <= 0
    }

    /** True when ([x], [y]) is strictly below this foothold's segment, within its x span. */
    override fun below(x: Int, y: Int): Boolean {
        if (compareX(x) != 0) return false
        val side = cross(x, y)
        return if (forward) side < 0 else side > 0
    }

    override fun copy(): Foothold = Foothold(id, layer, group, prev, next, x1, y1, x2, y2)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Foothold) return false
        return id == other.id && layer == other.layer && group == other.group && prev == other.prev && next == other.next
    }

    override fun hashCode(): Int = java.util.Objects.hash(id, layer, group, prev, next)

    override fun toString(): String =
        """{ "id": $id, "layer": $layer, "group": $group, "prev": $prev, "next": $next, ${super.toString()} }"""

    companion object {
        @JvmStatic
        fun of(): Foothold = Foothold(0, 0, 0, 0, 0, 0, 0, 0, 0)

        @JvmStatic
        fun of(other: Foothold): Foothold = Foothold(
            other.id, other.layer, other.group, other.prev, other.next,
            other.x1, other.y1, other.x2, other.y2,
        )

        @JvmStatic
        fun of(
            id: Int, layer: Int, group: Int,
            prev: Int, next: Int,
            x1: Int, y1: Int, x2: Int, y2: Int,
        ): Foothold = Foothold(id, layer, group, prev, next, x1, y1, x2, y2)

        @JvmStatic
        fun of(
            id: Int, layer: Int, group: Int,
            prev: Int, next: Int,
            start: Point, end: Point,
        ): Foothold = Foothold(id, layer, group, prev, next, start, end)
    }
}
