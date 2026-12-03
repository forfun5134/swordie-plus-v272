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

package moe.maple.miho.space

import moe.maple.miho.foothold.Foothold
import moe.maple.miho.line.Line
import moe.maple.miho.line.Line.Companion.max
import moe.maple.miho.line.Line.Companion.min
import moe.maple.miho.point.Point
import moe.maple.miho.rect.Rect
import moe.maple.miho.space.bst.MoeBstFootholdTree
import moe.maple.miho.space.quad.MoeFootholdQuadTree
import moe.maple.miho.tree.PointTree
import java.util.function.Supplier

/**
 * The walkable space of a map: its footholds in a [PointTree], queried by position.
 *
 * Build one with [ofBST] (the tree the maps use) or [ofQuad]. The overloads take either an array or a collection of
 * footholds and compute the bounds from them, or take explicit bounds.
 */
interface PhysicalSpace2D : Iterable<Foothold> {

    /**
     * The Java interface only inherited `iterator()` from `Iterable`; spelling it out with the JVM type keeps every
     * implementation's override (which returns a `java.util.Iterator`) matching.
     */
    override fun iterator(): kotlin.collections.Iterator<Foothold>

    val tree: PointTree<Foothold>

    fun getFootholdUnderneath(x: Int, y: Int): Foothold?

    /** The foothold directly underneath ([x], [y]) within [maxDistance] px, or null. */
    fun getFootholdUnderneath(x: Int, y: Int, maxDistance: Int): Foothold?

    fun getFootholdUnderneath(point: Point): Foothold? = getFootholdUnderneath(point.x, point.y)

    fun getFootholdUnderneath(x: Int, y: Int, fallback: Supplier<Foothold?>): Foothold? =
        getFootholdUnderneath(x, y) ?: fallback.get()

    fun getFootholdUnderneath(point: Point, fallback: Supplier<Foothold?>): Foothold? =
        getFootholdUnderneath(point) ?: fallback.get()

    fun getFootholdClosest(x: Int, y: Int, pcx: Int, pcy: Int, ptHitx: Int): Foothold?

    fun getFootholdRandom(rect: Rect): Foothold?

    fun getFootholdRandom(rect: Rect, max: Int): List<Foothold>?

    fun isInBounds(x: Int, y: Int): Boolean

    fun isInBounds(point: Point): Boolean = isInBounds(point.x, point.y)

    companion object {
        @JvmStatic
        fun ofBST(footholds: Array<Foothold>): PhysicalSpace2D = ofBST(min(*footholds), max(*footholds), footholds)

        @JvmStatic
        fun ofBST(footholds: Collection<Foothold>): PhysicalSpace2D =
            ofBST(min(footholds), max(footholds), footholds)

        @JvmStatic
        fun ofBST(low: Point, high: Point, footholds: Array<Foothold>): PhysicalSpace2D =
            MoeBstFootholdTree(low, high, footholds)

        @JvmStatic
        fun ofBST(low: Point, high: Point, footholds: Collection<Foothold>): PhysicalSpace2D =
            MoeBstFootholdTree(low, high, footholds.toTypedArray())

        @JvmStatic
        fun ofQuad(low: Point, high: Point, footholds: Array<Foothold>): PhysicalSpace2D =
            MoeFootholdQuadTree(low, high, footholds)

        @JvmStatic
        fun ofQuad(low: Point, high: Point, footholds: Collection<Foothold>): PhysicalSpace2D =
            ofQuad(low, high, footholds.toTypedArray())

        @JvmStatic
        fun ofQuad(footholds: Array<Foothold>): PhysicalSpace2D = ofQuad(min(*footholds), max(*footholds), footholds)

        @JvmStatic
        fun ofQuad(footholds: Collection<Foothold>): PhysicalSpace2D =
            ofQuad(min(footholds), max(footholds), footholds)
    }
}
