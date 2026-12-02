package moe.maple.miho.tree.tsrt

/** An object stored in a [TrsNode], with the child node it leads to. */
interface TrsEntry<T> : TrsBounds {
    val data: T
    val child: TrsNode<T>?
}
