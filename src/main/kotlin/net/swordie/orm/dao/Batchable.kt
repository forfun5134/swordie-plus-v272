package net.swordie.orm.dao

/** A DAO whose inserts can be batched: the arguments its query takes for one item. */
interface Batchable<T> : SworDao<T> {

    fun fillQueryArgs(fkey: Long, item: T): List<Any>
}
