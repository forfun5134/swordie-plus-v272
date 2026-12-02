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

package moe.maple.miho.space.bst

import moe.maple.miho.foothold.Foothold
import moe.maple.miho.point.Point
import moe.maple.miho.rect.MutableRect
import java.awt.BasicStroke
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.IOException
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.max

/**
 * The root of the foothold tree: the box of the whole map, and the entry point of every search.
 *
 * The root holds no data of its own; footholds go straight into its children, so a search only descends. Its subtree
 * rectangle starts as the whole map, which is what makes the root search descend (the Java version left it unset and
 * every query returned null).
 */
class MoeBstRoot internal constructor(rect: MutableRect) : MoeBstNode(null) {

    init {
        this.rect = rect
        initRootRect(MutableRect.of(rect))
    }

    internal constructor(low: Point, high: Point) : this(MutableRect.of(low, high))

    override fun searchDown(check: (Foothold) -> Unit, x: Int, y: Int, radius: Int) {
        if (rootRect.contains(x, y)) {
            leftNode?.searchDown(check, x, y, radius)
            rightNode?.searchDown(check, x, y, radius)
        }
    }

    @Throws(IOException::class)
    override fun draw(filePath: Path) {
        val rootBounds = this.bounds
        val img = BufferedImage(rootBounds.width + 2, rootBounds.height + 2, BufferedImage.TYPE_INT_ARGB)
        val gfx = img.createGraphics()
        val tx = abs(rootBounds.x)
        val ty = abs(rootBounds.y)

        gfx.stroke = BasicStroke(1f)
        streamNodes().map { it as MoeBstNode }.forEach { node ->
            val rect = node.rect
            if (rect != null) {
                gfx.color = Color(200, max(100 - node.level * 5, 0), max(100 - node.level * 5, 0), 255)
                gfx.drawRect(rect.x + tx, rect.y + ty, rect.width, rect.height)
                gfx.color = Color.GREEN
                node.data.forEach { fh ->
                    gfx.drawLine(fh.x1 + tx, fh.y1 + ty, fh.x2 + tx, fh.y2 + ty)
                }
            }
        }

        ImageIO.write(img, "PNG", filePath.toFile())
    }
}
