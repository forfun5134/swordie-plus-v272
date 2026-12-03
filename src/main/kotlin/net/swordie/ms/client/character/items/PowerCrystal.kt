package net.swordie.ms.client.character.items

import net.swordie.ms.util.FileTime

class PowerCrystal {

    private val bossId: Int
    private val playerCount: Int
    private val price: Long
    private val idk1: Long = 0L
    private val obtainedDate: FileTime?

    constructor(bossId: Int, playerCount: Int, price: Long) {
        this.bossId = bossId
        this.playerCount = playerCount
        this.price = price
        this.obtainedDate = FileTime.currentTime()
    }

    constructor(bossId: Int, playerCount: Int, price: Long, obtainedDate: FileTime?) {
        this.bossId = bossId
        this.playerCount = playerCount
        this.price = price
        this.obtainedDate = obtainedDate
    }

    fun getBossId(): Int = bossId

    fun getPlayerCount(): Int = playerCount

    fun getPrice(): Long = price

    fun getIdk1(): Long = idk1

    fun getObtainedDate(): FileTime? = obtainedDate
}
