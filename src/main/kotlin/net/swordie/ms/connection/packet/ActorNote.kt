package net.swordie.ms.connection.packet

/** A note of which actors a field knows about, and how it came to know. */
@JvmRecord
data class ActorNote(val kind: Kind, val ownerId: Int, val ids: IntArray, val source: ActorOwner?) {

    enum class Kind {
        FIELD, ENTER, LEAVE, CREATE, UPDATE, RPC, DESTROY,
    }

    companion object {
        private val NONE = intArrayOf()

        @JvmStatic
        fun field(ownerId: Int, ids: IntArray?): ActorNote = ActorNote(Kind.FIELD, ownerId, ids ?: NONE, null)

        @JvmStatic
        fun enter(ownerId: Int, ids: IntArray?): ActorNote = ActorNote(Kind.ENTER, ownerId, ids ?: NONE, null)

        @JvmStatic
        fun leave(ownerId: Int): ActorNote = ActorNote(Kind.LEAVE, ownerId, NONE, null)
    }
}
