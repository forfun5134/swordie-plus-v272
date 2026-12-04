package net.swordie.orm.dao

/** A saved row that knows whether it still has to be inserted (its id is not assigned yet). */
interface IdManager {

    fun setNeedsInsert(needsInsert: Boolean)

    fun needsInsert(): Boolean
}
