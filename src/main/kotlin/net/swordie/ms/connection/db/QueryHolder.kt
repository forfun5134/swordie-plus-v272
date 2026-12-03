package net.swordie.ms.connection.db

import net.swordie.ms.client.character.items.Item
import org.apache.logging.log4j.LogManager

/**
 * One statement waiting to be run: the element it writes, the SQL, its arguments and whether it is an insert.
 *
 * Every accessor is spelled out with its Java name because the ORM's daos (`AccountBossCooldownDao`,
 * `ItemDao`, `FamiliarDao`, ...) build these and read them back, and `SwordieSqlDatabaseManager` batches them.
 */
class QueryHolder<T : Saveable> {

    private var element: T?
    private var query: String? = null
    private var args: Array<Any?>? = null
    private var insert: Boolean
    private var needsId: Boolean = true
    private var id: Int = 0
    private var clean: Boolean = false

    constructor(element: T?, insert: Boolean) {
        this.element = element
        this.insert = insert
    }

    constructor(element: T?, insert: Boolean, needsId: Boolean) {
        this.element = element
        this.insert = insert
        this.needsId = needsId
    }

    fun getQuery(): String? = query

    fun setQuery(query: String?) {
        this.query = query
    }

    /**
     * The JDBC arguments. Typed `Array<Any>` (not `Any?`) so a Java caller can pass it straight to
     * `EconomicTransaction.update(Connection, String, Object...)`: `Object[]` is accepted there, `Object?[]` is not.
     */
    @Suppress("UNCHECKED_CAST")
    fun getArgs(): Array<Any>? = args as Array<Any>?

    fun setArgs(vararg args: Any?) {
        this.args = args
    }

    fun isInsert(): Boolean = insert

    fun setInsert(insert: Boolean) {
        this.insert = insert
    }

    fun needsId(): Boolean = needsId

    fun setNeedsId(needsId: Boolean) {
        this.needsId = needsId
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun getElement(): T? = element

    fun setClean(clean: Boolean) {
        this.clean = clean
    }

    fun isClean(): Boolean = clean

    override fun toString(): String =
        "QueryHolder{isInsert=$insert, query='$query', args=${args?.contentToString()}}"

    fun assignId(id: Long) {
        if (needsId()) {
            getElement()?.setId(id)
        }
    }

    /** A rolled back insert: a generated id it got is not in the table, so the next save inserts the row again. */
    fun unassignId() {
        if (needsId() && getElement() != null) {
            getElement()!!.setId(0)
        }
    }

    /** Run if this query's statement fails (e.g. to mark a new row as not yet inserted again). */
    private var onFailure: Runnable? = null

    fun setOnFailure(onFailure: Runnable?) {
        this.onFailure = onFailure
    }

    fun failed() {
        val onFailure = onFailure ?: return
        try {
            onFailure.run()
        } catch (e: Exception) {
            log.error("Could not mark a failed insert for the next save: $this", e)
        }
    }

    // the element's state when its query arguments were taken; stored as "saved" once the write succeeded, so a change
    // made while the batch was running still counts as unsaved
    private var pendingHash: Int? = null
    private var pendingQuantity: Int? = null

    fun captureHash() {
        val element = getElement()
        if (element is TrackedObject) {
            pendingHash = element.getTransactionalHash()
        }
        if (element is Item) {
            pendingQuantity = element.quantity
        }
    }

    fun setLastSavedHash() {
        val element = getElement()
        if (element is TrackedObject) {
            val pendingHash = pendingHash
            if (pendingHash != null) {
                val pendingQuantity = pendingQuantity
                if (element is Item && pendingQuantity != null) {
                    element.setLastSavedHash(pendingHash, pendingQuantity)
                } else {
                    element.setLastSavedHash(pendingHash)
                }
            } else {
                element.setLastSavedHash()
            }
        }
    }

    companion object {
        private val log = LogManager.getLogger()

        @JvmStatic
        fun clean(): QueryHolder<T> {
            val qh = QueryHolder<T>(null, false)
            qh.setClean(true)
            return qh
        }
    }
}
