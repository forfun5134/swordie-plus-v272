package moe.maple.miho.point

/** Receives each point of a [moe.maple.miho.line.Line.path] walk. */
fun interface PointConsumer {
    fun accept(x: Int, y: Int)
}
