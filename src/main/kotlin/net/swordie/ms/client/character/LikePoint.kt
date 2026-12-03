package net.swordie.ms.client.character

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.FileTime

/**
 * Created on 12/20/2017.
 */
class LikePoint {

    private var point: Int = 0

    private var incTime: FileTime = FileTime.fromType(FileTime.Type.ZERO_TIME)

    private var season: Int = 0

    fun setPoint(point: Int) {
        this.point = point
    }

    fun setIncTime(incTime: FileTime) {
        this.incTime = incTime
    }

    fun setSeason(season: Int) {
        this.season = season
    }

    fun getPoint(): Int = point

    fun getIncTime(): FileTime = incTime

    fun getSeason(): Int = season

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getPoint())
        outPacket.encodeFT(getIncTime())
        outPacket.encodeInt(getSeason())
    }
}
