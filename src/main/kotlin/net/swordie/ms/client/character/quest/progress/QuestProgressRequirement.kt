package net.swordie.ms.client.character.quest.progress

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.db.TrackedObject
import net.swordie.ms.loaders.DatSerializable

/**
 * Created on 3/2/2018.
 */
abstract class QuestProgressRequirement : TrackedObject(), DatSerializable {

    private var id: Long = 0

    // order of encoding for quest record messages
    private var order: Int = 999

    /**
     * Returns whether this progress requirement has been completed by the player.
     * @return Completeness.
     */
    abstract fun isComplete(chr: Char): Boolean

    override fun getId(): Long = id

    abstract fun getProgressType(): String

    abstract fun getUnitId(): Int?

    abstract fun getCurrentCount(): Int?

    abstract fun getRequiredCount(): Int?

    override fun setId(id: Long) {
        this.id = id
    }

    abstract fun deepCopy(): QuestProgressRequirement

    fun getOrder(): Int = order

    fun setOrder(order: Int) {
        this.order = order
    }
}
