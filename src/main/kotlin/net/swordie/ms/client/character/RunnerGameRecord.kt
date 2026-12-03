package net.swordie.ms.client.character

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.FileTime

/**
 * Created on 12/20/2017.
 */
class RunnerGameRecord {

    private var lastPlayed: FileTime = FileTime.fromType(FileTime.Type.ZERO_TIME)

    private var characterID: Int = 0

    private var lastScore: Int = 0

    private var highScore: Int = 0

    private var runnerPoint: Int = 0

    private var totalLeft: Int = 0

    fun getLastPlayed(): FileTime = lastPlayed

    fun setLastPlayed(lastPlayed: FileTime) {
        this.lastPlayed = lastPlayed
    }

    fun setCharacterID(characterID: Int) {
        this.characterID = characterID
    }

    fun setLastScore(lastScore: Int) {
        this.lastScore = lastScore
    }

    fun setHighScore(highScore: Int) {
        this.highScore = highScore
    }

    fun setRunnerPoint(runnerPoint: Int) {
        this.runnerPoint = runnerPoint
    }

    fun setTotalLeft(totalLeft: Int) {
        this.totalLeft = totalLeft
    }

    fun getCharacterID(): Int = characterID

    fun getLastScore(): Int = lastScore

    fun getHighScore(): Int = highScore

    fun getRunnerPoint(): Int = runnerPoint

    fun getTotalLeft(): Int = totalLeft

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(-1)
        outPacket.encodeInt(-1)
        outPacket.encodeInt(-1)
        outPacket.encodeInt(-1)
        outPacket.encodeLong(-1)
        outPacket.encodeInt(-1)
    }
}
