package net.swordie.ms.client

import net.swordie.ms.connection.db.TrackedObject
import net.swordie.ms.enums.BossCooldown
import net.swordie.ms.util.FileTime
import java.util.Objects

class AccountBossCooldown : TrackedObject(), Comparable<Any> {
    private var id: Long = 0

    private var bossCooldown: BossCooldown? = null

    private var nextEntryTime: FileTime? = null

    override fun getId(): Long = id

    override fun setId(id: Long) {
        this.id = id
    }

    fun getBossCooldown(): BossCooldown? = bossCooldown

    fun setBossCooldown(bossCooldown: BossCooldown?) {
        this.bossCooldown = bossCooldown
    }

    fun getNextEntryTime(): FileTime? = nextEntryTime

    fun setNextEntryTime(nextEntryTime: FileTime?) {
        this.nextEntryTime = nextEntryTime
    }

    override fun getTransactionalHash(): Int = Objects.hash(bossCooldown, nextEntryTime)

    override fun compareTo(o: Any): Int {
        val otherCd = o as AccountBossCooldown

        return bossCooldown.toString().compareTo(otherCd.getBossCooldown().toString(), ignoreCase = true)
    }
}
