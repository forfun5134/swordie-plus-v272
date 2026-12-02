package moe.maple.miho.line

/** Receives both end points of a segment. */
fun interface LineConsumer {
    fun accept(x1: Int, y1: Int, x2: Int, y2: Int)
}
