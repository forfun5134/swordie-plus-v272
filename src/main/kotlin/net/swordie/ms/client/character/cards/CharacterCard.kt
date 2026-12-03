package net.swordie.ms.client.character.cards

import net.swordie.ms.connection.OutPacket
import javax.persistence.Entity
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id
import javax.persistence.Table

/** One character-card row: the character, its job and its level, as the card deck reads them. */
@Entity
@Table(name = "charactercards")
class CharacterCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Int = 0

    private var characterId: Int = 0

    var job: Int = 0

    var level: Byte = 0

    constructor()

    constructor(characterId: Int, job: Int, level: Byte) {
        this.characterId = characterId
        this.job = job
        this.level = level
    }

    /**
     * The Java getter returned the row id, not the character id it is named after; the setter still wrote the
     * character id. Callers on the Java side read this through the getter, so that is what it keeps returning.
     */
    fun getCharacterId(): Int = id

    fun setCharacterId(characterId: Int) {
        this.characterId = characterId
    }

    fun encode(outPacket: OutPacket) {
        // CHARACTERCARD::Decode
        for (i in 0 until 9) {
            outPacket.encodeInt(getCharacterId())
            outPacket.encodeByte(level.toInt())
            outPacket.encodeInt(job)
        }
    }
}
