package net.swordie.ms.client.character.skills.atom.forceatom

import net.swordie.ms.connection.OutPacket

/**
 * Created on 1/3/2018.
 */
class StopForceAtom {
    private var idx: Int = 0
    private var count: Int = 0
    private var weaponId: Int = 0
    private var angleInfo: MutableList<Int> = ArrayList()

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getIdx())
        outPacket.encodeInt(getCount())
        outPacket.encodeInt(getWeaponId())
        outPacket.encodeInt(getAngleInfo().size)
        for (i in getAngleInfo()) {
            outPacket.encodeInt(i)
        }
    }

    fun getIdx(): Int = idx

    fun setIdx(idx: Int) {
        this.idx = idx
    }

    fun getCount(): Int = count

    fun setCount(count: Int) {
        this.count = count
    }

    fun getWeaponId(): Int = weaponId

    fun setWeaponId(weaponId: Int) {
        this.weaponId = weaponId
    }

    fun getAngleInfo(): MutableList<Int> = angleInfo

    fun setAngleInfo(angleInfo: MutableList<Int>) {
        this.angleInfo = angleInfo
    }
}
