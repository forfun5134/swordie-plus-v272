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

package moe.maple.miho.tree

import moe.maple.miho.point.Point
import moe.maple.miho.rect.Rect
import java.io.IOException
import java.nio.file.Path
import java.util.stream.Stream

/**
 * A spatial index over objects that are found by their position.
 *
 * [searchDown] reports every candidate near ([x], [y]) within [radius] pixels; the implementations prune the parts of
 * the index that cannot contain the point.
 */
interface PointTree<T> {

    val bounds: Rect

    val low: Point

    val high: Point

    /** Writes a PNG of the tree's contents, for debugging a map's footholds. */
    @Throws(IOException::class)
    fun draw(filePath: Path)

    fun insert(obj: T)

    @Suppress("UNCHECKED_CAST")
    fun insert(vararg objects: T) {
        for (obj in objects) insert(obj)
    }

    fun insert(objects: Collection<T>) {
        objects.forEach(::insert)
    }

    fun searchDown(check: (T) -> Unit, x: Int, y: Int, radius: Int)

    fun stream(): Stream<T>
}

/** Every object in this tree that [predicate] accepts. */
fun <T> PointTree<T>.filter(predicate: (T) -> Boolean): List<T> = stream().filter(predicate).toList()
