package net.swordie.ms.client.character

import net.swordie.ms.connection.OutPacket

/**
 * Created on 11/17/2017.
 */
class Ranking {

    constructor(totRank: Int, totRankGap: Int, worldRank: Int, worldRankGap: Int) {
        this.totRank = totRank
        this.totRankGap = totRankGap
        this.worldRank = worldRank
        this.worldRankGap = worldRankGap
    }

    constructor() {
        this.totRank = 1
        this.totRankGap = 3
        this.worldRank = 3
        this.worldRankGap = 7
    }

    private var totRank: Int = 0

    private var totRankGap: Int = 0

    private var worldRank: Int = 0

    private var worldRankGap: Int = 0

    fun setTotRank(totRank: Int) {
        this.totRank = totRank
    }

    fun setTotRankGap(totRankGap: Int) {
        this.totRankGap = totRankGap
    }

    fun setWorldRank(worldRank: Int) {
        this.worldRank = worldRank
    }

    fun setWorldRankGap(worldRankGap: Int) {
        this.worldRankGap = worldRankGap
    }

    fun getTotRank(): Int = totRank

    fun getTotRankGap(): Int = totRankGap

    fun getWorldRank(): Int = worldRank

    fun getWorldRankGap(): Int = worldRankGap

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getTotRank())
        outPacket.encodeInt(getTotRankGap())
        outPacket.encodeInt(getWorldRank())
        outPacket.encodeInt(getWorldRankGap())
    }
}
