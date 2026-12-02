package moe.maple.miho.rect

/** Receives the position and the size of a rectangle. */
fun interface RectConsumer {
    fun accept(x: Int, y: Int, width: Int, height: Int)
}
