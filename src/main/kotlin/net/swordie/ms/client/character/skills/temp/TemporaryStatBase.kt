package net.swordie.ms.client.character.skills.temp

import net.swordie.ms.client.character.skills.Option
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.FileTime

/**
 * Created on 2/3/2018.
 */
open class TemporaryStatBase(dynamicTermSet: Boolean) {

    private val option: Option = Option()

    private var lastUpdated: FileTime

    @JvmField
    protected var expireTerm: Int = 0

    private var dynamicTermSet: Boolean = dynamicTermSet

    init {
        option.nOption = 0
        option.rOption = 0
        lastUpdated = FileTime.currentTime()
        this.dynamicTermSet = dynamicTermSet
    }

    open fun getOption(): Option = option

    fun getLastUpdated(): FileTime = lastUpdated

    fun setLastUpdated(lastUpdated: FileTime) {
        this.lastUpdated = lastUpdated
    }

    fun getExpireTerm(): Int = expireTerm * 1000

    fun setExpireTerm(expireTerm: Int) {
        this.expireTerm = expireTerm
    }

    fun isDynamicTermSet(): Boolean = dynamicTermSet

    fun setDynamicTermSet(dynamicTermSet: Boolean) {
        this.dynamicTermSet = dynamicTermSet
    }

    open fun getMaxValue(): Int = 10000

    open fun isActive(): Boolean = getOption().nOption >= 10000

    fun hasExpired(): Boolean = hasExpired(System.currentTimeMillis())

    fun hasExpired(time: Long): Boolean {
        var result = false
        if (isDynamicTermSet() || getExpireTerm() != 0) {
            result = getExpireTerm() < FileTime.fromEpochMillis(time).toLong() - getLastUpdated().toLong()
        }
        return result
    }

    fun getNOption(): Int = getOption().nOption

    fun getROption(): Int = getOption().rOption

    fun reset() {
        getOption().nOption = 0
        getOption().rOption = 0
        setLastUpdated(System.currentTimeMillis())
    }

    /**
     * The Java original called FileTime.fromEpochMillis and dropped the result, so the timestamp was never stored;
     * kept as it was (an unused argument check) so behaviour does not change with the port.
     */
    private fun setLastUpdated(epochMillis: Long) {
        FileTime.fromEpochMillis(epochMillis)
    }

    open fun encode(cts: CharacterTemporaryStat, outPacket: OutPacket) {
        val o = getOption()
        outPacket.encodeInt(o.nOption)
        outPacket.encodeInt(o.rOption)
        outPacket.encodeByte(isDynamicTermSet())
        outPacket.encodeInt(getExpireTerm())
        if (isDynamicTermSet()) {
            outPacket.encodeByte(0)
            outPacket.encodeInt(0)
            outPacket.encodeShort(getExpireTerm() / 1000) // in seconds
        }
        if (cts == CharacterTemporaryStat.Grave) {
            outPacket.encodeInt(o.xOption)
            outPacket.encodeInt(o.yOption)
        }
    }

    fun setNOption(i: Int) {
        getOption().nOption = i
    }

    fun setROption(reason: Int) {
        getOption().rOption = reason
    }

    fun setSlv(slv: Int) {
        getOption().slv = slv
    }
}
