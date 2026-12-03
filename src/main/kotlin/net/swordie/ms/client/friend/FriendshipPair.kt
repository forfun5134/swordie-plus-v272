package net.swordie.ms.client.friend

import net.swordie.ms.constants.ItemConstants

/**
 * One Friendship or Couple Ring pair bought in the Cash Shop: the two characters and the database id (serial) of
 * each one's ring. A character can have any number of pairs. unlinkedBy is the character who unlinked the pair while
 * the other was offline; the other's ring is taken away at their next login.
 * Contributed by sn00py (from the Discord).
 */
@JvmRecord
data class FriendshipPair(
    val id: Long,
    val kind: Kind,
    val worldId: Int,
    val itemId: Int,
    val charA: Int,
    val nameA: String,
    val ringA: Long,
    val charB: Int,
    val nameB: String,
    val ringB: Long,
    val unlinkedBy: Int,
) {

    enum class Kind(private val value: Int) {
        FRIENDSHIP(1),
        COUPLE(2),
        ;

        fun getValue(): Int = value

        companion object {
            /**
             * The Java parameter and loop variable were both `value`, which is a Kotlin property keyword shadow; the
             * name is not part of the JVM signature.
             */
            @JvmStatic
            fun getByValue(v: Int): Kind? {
                for (kind in entries) {
                    if (kind.value == v) {
                        return kind
                    }
                }
                return null
            }

            /** The kind of pair a ring is bought as, or null for a ring that isn't either. */
            @JvmStatic
            fun ofRing(itemId: Int): Kind? {
                if (ItemConstants.isFriendshipRing(itemId)) {
                    return FRIENDSHIP
                }
                return if (ItemConstants.isCoupleRing(itemId)) COUPLE else null
            }
        }
    }

    /** One character's view of the pair: its own ring and its partner. */
    @JvmRecord
    data class Side(
        val ownerId: Int,
        val ownRing: Long,
        val partnerId: Int,
        val partnerName: String,
        val partnerRing: Long,
    )

    /** The side of the given character, or null when it isn't in this pair. */
    fun side(charId: Int): Side? {
        if (charId == charA) {
            return Side(charA, ringA, charB, nameB, ringB)
        }
        if (charId == charB) {
            return Side(charB, ringB, charA, nameA, ringA)
        }
        return null
    }

    fun isLinked(): Boolean = unlinkedBy == 0

    fun unlinkedBy(charId: Int): FriendshipPair =
        FriendshipPair(id, kind, worldId, itemId, charA, nameA, ringA, charB, nameB, ringB, charId)
}
