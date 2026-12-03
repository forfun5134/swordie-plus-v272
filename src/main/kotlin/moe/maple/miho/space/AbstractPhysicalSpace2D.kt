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
import moe.maple.miho.rect.Rect
import moe.maple.miho.tree.PointTree
import moe.maple.miho.tree.Result
import java.util.Iterator as JavaIterator

/**
 * The shared behaviour of the foothold spaces: a tree to search, and the "foothold underneath" query every map needs.
 */
abstract class AbstractPhysicalSpace2D(val root: PointTree<Foothold>) : PhysicalSpace2D {

    override val tree: PointTree<Foothold> get() = root

    override fun isInBounds(x: Int, y: Int): Boolean = root.bounds.contains(x, y)

    override fun getFootholdUnderneath(x: Int, y: Int): Foothold? = getFootholdUnderneath(x, y, 150)

    /**
     * The foothold the point ([x], [y]) stands on or falls to, within [maxDistance] pixels, or null.
     *
     * Walls are ignored. Of the footholds whose segment is above the point, the highest one wins (the smallest y),
     * because that is the nearest floor under it.
     */
    override fun getFootholdUnderneath(x: Int, y: Int, maxDistance: Int): Foothold? {
        val result = Result.of<Foothold>(null)

        root.searchDown({ match ->
            if (!match.isWall && match.above(x, y)) {
                result.setIf({ current -> current.compareY(match) == 1 }, match)
            }
        }, x, y, maxDistance)

        return result.get()
    }

    override fun getFootholdClosest(x: Int, y: Int, pcx: Int, pcy: Int, ptHitx: Int): Foothold? = null

    override fun getFootholdRandom(rect: Rect): Foothold? = null

    override fun getFootholdRandom(rect: Rect, max: Int): List<Foothold>? = null

    override fun iterator(): Iterator<Foothold> = root.stream().iterator()
}
