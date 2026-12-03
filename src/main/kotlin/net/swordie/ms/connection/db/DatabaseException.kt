package net.swordie.ms.connection.db

/**
 * A failed database operation, unchecked so a caller that does not expect one still sees it as a failed write rather
 * than a silently missing row.
 *
 * The serialVersionUID of the original class is kept: the exception travels through code that may serialise it.
 */
class DatabaseException : RuntimeException {

    constructor(msg: String) : super(msg)

    constructor(message: String, cause: Throwable) : super(message, cause)

    companion object {
        private const val serialVersionUID = -420103154764822555L
    }
}
