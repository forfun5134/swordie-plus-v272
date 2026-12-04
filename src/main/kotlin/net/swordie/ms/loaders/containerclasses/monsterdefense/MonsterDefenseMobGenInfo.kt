package net.swordie.ms.loaders.containerclasses.monsterdefense

import java.io.IOException
import java.io.RandomAccessFile

/** A monster defense spawn point: where it is, and which way it faces. */
class MonsterDefenseMobGenInfo {

    var id: Int = 0

    var x: Int = 0

    var y: Int = 0

    var left: Boolean = false

    @Throws(IOException::class)
    fun read(raf: RandomAccessFile) {
        id = raf.readInt()
        x = raf.readInt()
        y = raf.readInt()
        left = raf.readBoolean()
    }

    @Throws(IOException::class)
    fun write(os: RandomAccessFile) {
        os.writeInt(id)
        os.writeInt(x)
        os.writeInt(y)
        os.writeBoolean(left)
    }
}
