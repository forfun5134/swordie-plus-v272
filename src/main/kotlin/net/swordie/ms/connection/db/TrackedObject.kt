package net.swordie.ms.connection.db

/**
 * An entity that knows the hash of the state its row was last written from, so [isClean] can tell a save that nothing
 * changed (and skip it) from one that must write.
 *
 * The three "saved" methods are spelled as functions, not properties, because 21 Java subclasses override them
 * (`Item.setLastSavedHash()` and `Item.isClean()` among them) and the ORM calls them through `QueryHolder`.
 */
abstract class TrackedObject : Saveable {

    private var lastSavedHash: Int = 0

    open fun getLastSavedHash(): Int = lastSavedHash

    /** Records the current hash as saved: right away outside a unit of work, after its commit inside one. */
    open fun setLastSavedHash() {
        val hash = getTransactionalHash()
        UnitOfWork.afterCommit { lastSavedHash = hash }
    }

    open fun setLastSavedHash(hash: Int) {
        lastSavedHash = hash
    }

    /** True when the row exists and its state is the one that was written. */
    open fun isClean(): Boolean = getId() != 0L && getLastSavedHash() == getTransactionalHash()

    abstract fun getTransactionalHash(): Int
}
