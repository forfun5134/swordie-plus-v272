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

import java.util.function.Consumer
import java.util.function.Function
import java.util.function.Predicate

/**
 * A nullable result holder, used by the tree searches that have to report "the best candidate so far" from inside a
 * traversal lambda: `Result.of<Foothold>(null).setIf(...)`.
 *
 * Kotlin code does not need this: a `var best: Foothold? = null` in the enclosing lambda does the same, and
 * [bestOf] below is a ready-made version. The class is kept because the Java sources and the tree code use it.
 */
class Result<E>(var value: E?) {

    fun ifPresent(action: Consumer<E>) {
        value?.let(action::accept)
    }

    fun isNull(): Boolean = value == null

    fun get(): E? = value

    fun set(value: E?) {
        this.value = value
    }

    fun setIf(check: Predicate<E>, value: E) {
        val current = this.value
        if (current == null) {
            this.value = value
        } else if (check.test(current)) {
            this.value = value
        }
    }

    fun map(func: Function<E, E>, other: E) {
        val current = value
        this.value = if (current == null) other else func.apply(current)
    }

    override fun hashCode(): Int = value?.hashCode() ?: super.hashCode()

    override fun equals(obj: Any?): Boolean = value?.equals(obj) ?: super.equals(obj)

    override fun toString(): String = value?.toString() ?: super.toString()

    companion object {
        @JvmStatic
        fun <E> of(value: E?): Result<E> = Result(value)
    }
}

/** The best object of this sequence according to [comparator], or null when it is empty. */
fun <T> Sequence<T>.bestOf(comparator: Comparator<in T>): T? = maxWithOrNull(comparator)
