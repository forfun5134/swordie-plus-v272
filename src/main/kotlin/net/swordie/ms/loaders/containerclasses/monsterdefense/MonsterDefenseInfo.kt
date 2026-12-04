package net.swordie.ms.loaders.containerclasses.monsterdefense

import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 02/02/2022.
 *
 * @author Asura
 */
class MonsterDefenseInfo {

    private var mobGens: MutableMap<Int, MonsterDefenseMobGenInfo> = HashMap()

    private var waves: MutableMap<Int, MutableList<MonsterDefenseWaveInfo>> = HashMap()

    private var startInterval: Int = 0

    // delayTime
    private var countState: Int = 0
    private var createMobDelay: Int = 0
    private var finishState: Int = 0
    private var playState: Int = 0
    private var prepareState: Int = 0
    private var stopState: Int = 0

    // endCondition
    private var killCount: Int = 0
    private var playTime: Int = 0

    fun getMobGens(): MutableMap<Int, MonsterDefenseMobGenInfo> = mobGens

    fun setMobGens(mobGens: MutableMap<Int, MonsterDefenseMobGenInfo>) {
        this.mobGens = mobGens
    }

    fun getWaves(): MutableMap<Int, MutableList<MonsterDefenseWaveInfo>> = waves

    fun setWaves(waves: MutableMap<Int, MutableList<MonsterDefenseWaveInfo>>) {
        this.waves = waves
    }

    fun getStartInterval(): Int = startInterval

    fun setStartInterval(startInterval: Int) {
        this.startInterval = startInterval
    }

    fun getCountState(): Int = countState

    fun setCountState(countState: Int) {
        this.countState = countState
    }

    fun getCreateMobDelay(): Int = createMobDelay

    fun setCreateMobDelay(createMobDelay: Int) {
        this.createMobDelay = createMobDelay
    }

    fun getFinishState(): Int = finishState

    fun setFinishState(finishState: Int) {
        this.finishState = finishState
    }

    fun getPlayState(): Int = playState

    fun setPlayState(playState: Int) {
        this.playState = playState
    }

    fun getPrepareState(): Int = prepareState

    fun setPrepareState(prepareState: Int) {
        this.prepareState = prepareState
    }

    fun getStopState(): Int = stopState

    fun setStopState(stopState: Int) {
        this.stopState = stopState
    }

    fun getKillCount(): Int = killCount

    fun setKillCount(killCount: Int) {
        this.killCount = killCount
    }

    fun getPlayTime(): Int = playTime

    fun setPlayTime(playTime: Int) {
        this.playTime = playTime
    }

    @Throws(IOException::class)
    fun read(raf: RandomAccessFile) {
        var size = raf.readInt()
        for (i in 0 until size) {
            val mobGenInfo = MonsterDefenseMobGenInfo()
            mobGenInfo.read(raf)
            getMobGens()[mobGenInfo.id] = mobGenInfo
        }

        size = raf.readInt()
        for (i in 0 until size) {
            val waveNumber = raf.readInt()
            val waveInfosSize = raf.readInt()

            val waveInfos = ArrayList<MonsterDefenseWaveInfo>()
            for (ii in 0 until waveInfosSize) {
                val waveInfo = MonsterDefenseWaveInfo()
                waveInfo.read(raf)
                waveInfos.add(waveInfo)
            }

            getWaves()[waveNumber] = waveInfos
        }

        setStartInterval(raf.readInt())

        setCountState(raf.readInt())
        setCreateMobDelay(raf.readInt())
        setFinishState(raf.readInt())
        setPlayState(raf.readInt())
        setPrepareState(raf.readInt())
        setStopState(raf.readInt())

        setKillCount(raf.readInt())
        setPlayTime(raf.readInt())
    }

    @Throws(IOException::class)
    fun write(os: RandomAccessFile) {
        os.writeInt(getMobGens().size)
        for (entry in getMobGens().entries) {
            entry.value.write(os)
        }

        os.writeInt(getWaves().size)
        for (entry in getWaves().entries) {
            os.writeInt(entry.key)
            os.writeInt(entry.value.size)
            for (waveInfo in entry.value) {
                waveInfo.write(os)
            }
        }

        os.writeInt(getStartInterval())

        os.writeInt(getCountState())
        os.writeInt(getCreateMobDelay())
        os.writeInt(getFinishState())
        os.writeInt(getPlayState())
        os.writeInt(getPrepareState())
        os.writeInt(getStopState())

        os.writeInt(getKillCount())
        os.writeInt(getPlayTime())
    }
}
