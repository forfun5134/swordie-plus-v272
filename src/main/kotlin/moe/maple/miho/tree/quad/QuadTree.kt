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

package moe.maple.miho.tree.quad

import moe.maple.miho.point.Point
import moe.maple.miho.tree.PointTree
import java.util.stream.Stream

/**
 * The quadrant tree, kept for the maps that still ask for it.
 *
 * You shouldn't use this: see [moe.maple.miho.tree.bst.BstNode]. The class was deprecated in the Java library and
 * its logic is kept as it was, so a map built with it before is built the same way now.
 */
@Deprecated("Use moe.maple.miho.tree.bst.BstNode")
interface QuadTree<T> : PointTree<T> {

    val depth: Int

    val size: Int

    /** The x span of this quadrant. */
    val width: Int

    /** The y span of this quadrant. */
    val height: Int

    override val low: Point

    override val high: Point

    val center: Point

    fun getQuadrant(obj: T): Int

    fun getQuadrant(x: Int, y: Int): Int

    override fun insert(obj: T)

    override fun searchDown(check: (T) -> Unit, x: Int, y: Int, radius: Int)

    fun streamQuads(): Stream<QuadTree<T>>
}

/** The quadrant indices of [QuadTree], from the north-west corner clockwise-by-rows. */
object Quadrants {
    const val QUAD_NW: Int = 0
    const val QUAD_NE: Int = 1
    const val QUAD_SW: Int = 2
    const val QUAD_SE: Int = 3
}
