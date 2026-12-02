package moe.maple.miho.tree.tsrt

/** A node of the (unfinished) TSR tree. */
interface TrsNode<T> : TrsBounds {
    val parent: TrsNode<T>?
    val entry: Array<TrsEntry<T>>
}
