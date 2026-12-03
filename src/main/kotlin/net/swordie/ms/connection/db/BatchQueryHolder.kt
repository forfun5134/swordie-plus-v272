package net.swordie.ms.connection.db

import java.util.Collections
import java.util.IdentityHashMap

/**
 * The inserts and updates of one save, ready to be sent as two JDBC batches.
 *
 * The two lists and their getters are spelled out because `SwordieSqlDatabaseManager` and the daos read them, and the
 * Java of both is generic-free (`List<QueryHolder>`), so the getters keep that return type.
 */
class BatchQueryHolder<T : TrackedObject> {

    private val insertQueryInfo: MutableList<QueryHolder<*>> = ArrayList()
    private val updateQueryInfo: MutableList<QueryHolder<*>> = ArrayList()

    // each object is written once per batch (its "saved" mark is only set after the batch ran)
    private val elements: MutableSet<Any> = Collections.newSetFromMap(IdentityHashMap())

    fun addQueryInfo(queryHolder: QueryHolder<T>) {
        if (!queryHolder.isClean()) {
            val element = queryHolder.getElement()
            if (element != null && !elements.add(element)) {
                return
            }
            queryHolder.captureHash()
            if (queryHolder.isInsert()) {
                insertQueryInfo.add(queryHolder)
            } else {
                updateQueryInfo.add(queryHolder)
            }
            // marked as saved by the database manager once the statement has actually succeeded (marking it here made a
            // failed write look saved, so it was never retried and the change was lost)
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun getInsertQueryInfo(): List<QueryHolder<*>> = insertQueryInfo

    @Suppress("UNCHECKED_CAST")
    fun getUpdateQueryInfo(): List<QueryHolder<*>> = updateQueryInfo

    fun getInsertString(): String = getInsertQueryInfo()[0].getQuery()!!

    fun getUpdateString(): String = getUpdateQueryInfo()[0].getQuery()!!

    fun isEmpty(): Boolean = insertQueryInfo.isEmpty() && updateQueryInfo.isEmpty()

    override fun toString(): String =
        "BatchQueryHolder{insertQueryInfo=$insertQueryInfo, updateQueryInfo=$updateQueryInfo}"

    fun hasInserts(): Boolean = getInsertQueryInfo().isNotEmpty()

    fun hasUpdates(): Boolean = getUpdateQueryInfo().isNotEmpty()
}
