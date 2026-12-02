package moe.maple.miho.tree.tsrt

/** The edges of a node in the (unfinished) TSR tree. */
interface TrsBounds {
    val left: Int
    val top: Int
    val right: Int
    val bottom: Int
}
