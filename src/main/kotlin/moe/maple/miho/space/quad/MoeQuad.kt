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

package moe.maple.miho.space.quad

import moe.maple.miho.foothold.Foothold
import moe.maple.miho.point.Point
import moe.maple.miho.tree.quad.AbstractQuad
import moe.maple.miho.tree.quad.Quadrants
import java.awt.BasicStroke
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.IOException
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.max

/**
 * A quadrant of the map, splitting into four children until a foothold fits in one of them.
 *
 * Deprecated, as in the Java library: the foothold tree ([moe.maple.miho.space.bst.MoeBstFootholdTree]) is the index
 * the maps use. The logic is kept unchanged, including its quirks.
 */
@Deprecated("Use moe.maple.miho.space.bst.MoeBstFootholdTree")
class MoeQuad(depth: Int, low: Point, high: Point) : AbstractQuad<Foothold>(depth, low, high) {

    private var flx: Int = low.x
    private var fly: Int = low.y
    private var fhx: Int = high.x
    private var fhy: Int = high.y

    override fun getQuadrant(obj: Foothold): Int {
        val x1 = obj.x1
        val x2 = obj.x2
        val y1 = obj.y1
        val y2 = obj.y2
        if (x2 <= cx && y2 <= cy) return Quadrants.QUAD_NW
        if (x1 > cx && y2 <= cy) return Quadrants.QUAD_NE
        if (x2 <= cx && y1 >= cy) return Quadrants.QUAD_SW
        return Quadrants.QUAD_SE
    }

    override fun accept(obj: Foothold): Boolean =
        depth == MAX_DEPTH || (obj.x1 >= lx && obj.x2 <= hx && obj.y1 >= ly && obj.y2 <= hy)

    override fun contains(x: Int, y: Int, radius: Int): Boolean =
        flx - radius <= x && fly - radius <= y && fhx + radius >= x && fhy + radius >= y

    @Deprecated("Use moe.maple.miho.space.bst.MoeBstFootholdTree")
    override fun insert(obj: Foothold) {
        if (flx > obj.x1) flx = obj.x1
        if (fhx < obj.x1) fhx = obj.x1
        if (fly > obj.y1) fly = obj.y1
        if (fhy < obj.y1) fhy = obj.y1

        if (flx > obj.x2) flx = obj.x2
        if (fhx < obj.x2) fhx = obj.x2
        if (fly > obj.y2) fly = obj.y2
        if (fhy < obj.y2) fhy = obj.y2

        if (depth == MAX_DEPTH || (abs(hx - lx) <= 1 || abs(ly - hy) <= 1)) {
            values.add(obj)
        } else {
            if (quadrants == null) split()
            val quads = quadrants!!
            val maybes = booleanArrayOf(false, false, false, false)
            obj.path { x, y -> maybes[getQuadrant(x, y)] = true }
            for (index in maybes.indices) {
                if (maybes[index]) quads[index].insert(obj)
            }
        }
    }

    override fun split() {
        val center = center
        val quads = arrayOfNulls<AbstractQuad<Foothold>>(4) as Array<AbstractQuad<Foothold>>
        quads[Quadrants.QUAD_NW] = MoeQuad(depth + 1, low, center)
        quads[Quadrants.QUAD_NE] = MoeQuad(depth + 1, Point.of(cx, ly), Point.of(hx, cy))
        quads[Quadrants.QUAD_SW] = MoeQuad(depth + 1, Point.of(lx, cy), Point.of(cx, hy))
        quads[Quadrants.QUAD_SE] = MoeQuad(depth + 1, center, high)
        quadrants = quads
    }

    @Throws(IOException::class)
    override fun draw(filePath: Path) {
        val quadBounds = bounds
        val img = BufferedImage(quadBounds.width + 2, quadBounds.height + 2, BufferedImage.TYPE_INT_ARGB)
        val gfx = img.createGraphics()
        val tx = abs(quadBounds.x)
        val ty = abs(quadBounds.y)

        gfx.stroke = BasicStroke(1f)
        streamQuads().map { it as MoeQuad }.forEach { node ->
            val rect = node.bounds
            gfx.color = Color(200, max(100 - node.depth * 5, 0), max(100 - node.depth * 5, 0), 255)
            gfx.drawRect(rect.x + tx, rect.y + ty, rect.width, rect.height)
            gfx.color = Color.GREEN
            node.values.forEach { fh ->
                gfx.drawLine(fh.x1 + tx, fh.y1 + ty, fh.x2 + tx, fh.y2 + ty)
            }
        }

        ImageIO.write(img, "PNG", filePath.toFile())
    }

    private companion object {
        private const val MAX_DEPTH = 3
    }
}
