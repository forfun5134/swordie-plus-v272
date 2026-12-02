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

package moe.maple.miho.tree.bst

import moe.maple.miho.foothold.Foothold
import moe.maple.miho.tree.PointTree
import java.util.stream.Stream

/**
 * A node of the foothold tree: a small bucket of footholds ([data]) plus a left and a right child that split the
 * bucket's area in two.
 */
interface BstNode<T : Foothold> : PointTree<T> {

    val data: Collection<T>

    val level: Int

    val parent: BstNode<T>?

    val left: BstNode<T>?

    val right: BstNode<T>?

    /**
     * Visits the data of every node whose [pathCheck] accepts the child path to it, without the [searchDown] pruning
     * of the current position.
     */
    fun search(check: (T) -> Unit, pathCheck: (BstNode<T>) -> Boolean, x: Int, y: Int)

    fun streamNodes(): Stream<BstNode<T>>
}
