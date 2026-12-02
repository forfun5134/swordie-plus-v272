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

package moe.maple.miho.space.array

import moe.maple.miho.foothold.Foothold
import moe.maple.miho.line.Line.Companion.max
import moe.maple.miho.line.Line.Companion.min
import moe.maple.miho.point.Point
import moe.maple.miho.rect.MutableRect
import moe.maple.miho.rect.Rect
import moe.maple.miho.tree.PointTree
import java.awt.BasicStroke
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.IOException
import java.nio.file.Path
import java.util.Arrays
import java.util.stream.Stream
import javax.imageio.ImageIO
import kotlin.math.abs

/**
 * The baseline space: no index at all, every query walks the array. Used to compare a tree against the plain answer.
 */
class ArrayTree(@Suppress("UNUSED_PARAMETER") low: Point, @Suppress("UNUSED_PARAMETER") high: Point, footholds: Array<Foothold>) :
    PointTree<Foothold> {

    private val data: Array<Foothold> = footholds

    override val bounds: Rect get() = MutableRect.of(min(*data), max(*data))

    override val low: Point get() = min(*data)

    override val high: Point get() = max(*data)

    override fun insert(obj: Foothold) {
        throw UnsupportedOperationException("Nope.")
    }

    override fun searchDown(check: (Foothold) -> Unit, x: Int, y: Int, radius: Int) {
        for (foothold in data) check(foothold)
    }

    override fun stream(): Stream<Foothold> = Arrays.stream(data)

    @Throws(IOException::class)
    override fun draw(filePath: Path) {
        val min = min(*data)
        val max = max(*data)
        val tx = abs(min.x)
        val ty = abs(min.y)
        val image = MutableRect.of(min, max)

        val img = BufferedImage(image.width + 2, image.height + 2, BufferedImage.TYPE_INT_ARGB)
        val gfx = img.createGraphics()
        gfx.stroke = BasicStroke(1f)
        gfx.color = Color.GREEN
        for (fh in data) {
            gfx.drawLine(fh.x1 + tx, fh.y1 + ty, fh.x2 + tx, fh.y2 + ty)
        }
        ImageIO.write(img, "PNG", filePath.toFile())
    }
}
