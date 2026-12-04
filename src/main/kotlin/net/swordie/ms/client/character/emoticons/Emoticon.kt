package net.swordie.ms.client.character.emoticons

import java.util.Objects

/** An emoticon in the player's favourites tab: which emoticon, and where it sits. */
class Emoticon {

    var id: Int = 0

    var emoticonId: Int = 0

    /** in fav tab */
    var position: Int = 0

    constructor()

    constructor(emoticonId: Int, position: Int) {
        this.emoticonId = emoticonId
        this.position = position
    }

    /** two entries are the same emoticon when they name the same emoticon, wherever it sits */
    override fun equals(other: Any?): Boolean {
        if (other !is Emoticon) {
            return false
        }
        return other.emoticonId == emoticonId
    }

    override fun hashCode(): Int = Objects.hashCode(emoticonId)
}
