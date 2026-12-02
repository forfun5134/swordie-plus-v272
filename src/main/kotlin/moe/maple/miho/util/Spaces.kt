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

package moe.maple.miho.util

import moe.maple.miho.point.PackedPoint
import moe.maple.miho.space.PhysicalSpace2D
import java.util.concurrent.ThreadLocalRandom

/** Spread-out positions on a map's footholds: where a death, a spawn or a portal exit puts something. */
object Spaces {

    @JvmStatic
    fun randomX(x1: Int, x2: Int): Int {
        val min = minOf(x1, x2)
        val max = maxOf(x1, x2)
        return ThreadLocalRandom.current().nextInt(min, max)
    }

    @JvmStatic
    fun randomY(y1: Int, y2: Int): Int {
        val min = minOf(y1, y2)
        val max = maxOf(y1, y2)
        return ThreadLocalRandom.current().nextInt(min, max)
    }

    /**
     * A point [spacing] pixels further from ([fromX], [fromY]) at every [iter], alternating left and right, snapped
     * onto the foothold below it. Falls back to the foothold directly under the origin, and to the origin itself when
     * there is none.
     *
     * @return the point, packed as a [PackedPoint]
     */
    @JvmStatic
    fun explosion(space: PhysicalSpace2D, fromX: Int, fromY: Int, iter: Int, spacing: Int): Int {
        val low = space.tree.low
        val high = space.tree.high

        val left = iter % 2 == 0
        var x = if (left) fromX - spacing * iter else fromX + spacing * iter

        if (x > high.x || x < low.x) x = randomX(x, fromX)

        val fh = space.getFootholdUnderneath(x, fromY) { space.getFootholdUnderneath(fromX, fromY) }
        if (fh == null) return PackedPoint.of(fromX, fromY)

        return fh.closest(x, fromY)
    }
}
