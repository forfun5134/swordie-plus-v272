package net.swordie.ms.loaders.containerclasses.monsterdefense

import java.io.IOException
import java.io.RandomAccessFile

/** One monster defense wave entry: the spawn point it uses, the mob, and how long after the wave starts it spawns. */
class MonsterDefenseWaveInfo {

    /** MonsterDefenseMobGenInfo used to know the location of the mob's spawn */
    var mobGenId: Int = 0

    var mobId: Int = 0

    /** spawn delay in ms after wave starts */
    var waveAfter: Int = 0

    @Throws(IOException::class)
    fun read(raf: RandomAccessFile) {
        mobGenId = raf.readInt()
        mobId = raf.readInt()
        waveAfter = raf.readInt()
    }

    @Throws(IOException::class)
    fun write(os: RandomAccessFile) {
        os.writeInt(mobGenId)
        os.writeInt(mobId)
        os.writeInt(waveAfter)
    }
}
