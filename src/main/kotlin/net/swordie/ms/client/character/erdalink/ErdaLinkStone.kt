package net.swordie.ms.client.character.erdalink

import net.swordie.ms.connection.db.TrackedObject
import java.util.Objects

/** An activated Erda Link stone and its level. */
class ErdaLinkStone(private val stoneId: Int, var level: Int) : TrackedObject() {

    private var id: Long = 0

    override fun getTransactionalHash(): Int = Objects.hash(stoneId, level)

    override fun getId(): Long = id

    override fun setId(id: Long) {
        this.id = id
    }

    fun getStoneId(): Int = stoneId

    fun getLevel(): Int = level

    fun setLevel(level: Int) {
        this.level = level
    }
}
