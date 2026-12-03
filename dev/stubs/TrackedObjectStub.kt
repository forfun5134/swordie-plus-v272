// Signature-only stand-in for net.swordie.ms.connection.db.TrackedObject.
//
// The real class schedules its hash write through UnitOfWork, which needs the whole ORM; subclasses only override
// getId/setId/getTransactionalHash, so that much is enough to type-check them.
package net.swordie.ms.connection.db

abstract class TrackedObject {
    private var lastSavedHash: Int = 0

    open fun getLastSavedHash(): Int = lastSavedHash

    open fun setLastSavedHash() {
        lastSavedHash = getTransactionalHash()
    }

    open fun setLastSavedHash(hash: Int) {
        lastSavedHash = hash
    }

    open fun isClean(): Boolean = getId() != 0L && getLastSavedHash() == getTransactionalHash()

    abstract fun getTransactionalHash(): Int

    abstract fun getId(): Long

    abstract fun setId(id: Long)
}
