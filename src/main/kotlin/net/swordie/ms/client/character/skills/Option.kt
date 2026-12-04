package net.swordie.ms.client.character.skills

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.skills.info.SkillInfo
import net.swordie.ms.life.Summon
import net.swordie.ms.loaders.SkillData
import net.swordie.ms.util.Util
import java.util.Objects

class Option {
    @JvmField var nOption: Int = 0
    @JvmField var rOption: Int = 0
    @JvmField var tOption: Int = 0
    @JvmField var xOption: Int = 0
    @JvmField var mOption: Int = 0
    @JvmField var wOption: Int = 0
    @JvmField var uOption: Int = 0
    @JvmField var zOption: Int = 0
    @JvmField var bOption: Int = 0
    @JvmField var sOption: Int = 0
    @JvmField var ssOption: Int = 0
    @JvmField var cOption: Int = 0
    @JvmField var yOption: Int = 0
    @JvmField var nKey: Int = keyRng.nextInt()
    @JvmField var tStart: Int = Util.getCurrentTime()
    @JvmField var tStartLong: Long = System.currentTimeMillis()
    @JvmField var pOption: Int = 0
    @JvmField var slv: Int = 0
    @JvmField var dOption: IntArray? = null
    @JvmField var summon: Summon? = null
    @JvmField var summons: MutableList<Summon> = ArrayList()
    @JvmField var chr: Char? = null
    @JvmField var extraOpts: MutableList<Option> = ArrayList()

    /** An Indie entry's first value map (key, value), in the order the client gets it. */
    @JvmField var indieValues: MutableMap<Int, Int> = LinkedHashMap()

    /** An Indie entry's second value map (key, value), in the order the client gets it. */
    @JvmField var indieValues2: MutableMap<Int, Int> = LinkedHashMap()

    /** An Indie entry's keyed list (key, then the ints GMS sends for it), in the order the client gets it. */
    @JvmField var indieKeyedValues: MutableMap<Int, IntArray> = LinkedHashMap()
    @JvmField var oOption: Any? = null
    @JvmField var mobStunSkillCooldown: Int = 0
    @JvmField var byMob: Boolean = false
    private var inMillis: Boolean = false

    /** tOption after buff duration was applied to it; an option put for several stats is stretched only once */
    @JvmField var stretchedTime: Int = -1

    constructor(skillID: Int) {
        this.rOption = skillID
    }

    constructor(itemID: Int, duration: Long) {
        // hack to have a constructor for items
        this.tOption = duration.toInt()
        this.rOption = itemID
    }

    constructor(nOption: Int, rOption: Int, tOption: Int) {
        this.nOption = nOption
        this.rOption = rOption
        this.tOption = tOption
    }

    constructor(nOption: Int, mobSkillId: Int, slv: Int, tOption: Int) {
        this.nOption = nOption
        this.rOption = mobSkillId
        this.slv = slv
        this.tOption = tOption
    }

    constructor(skillID: Int, slv: Int) {
        val si: SkillInfo? = SkillData.getSkillInfoOrLog(skillID, "buff option")
        rOption = skillID
        tOption = if (si == null) 0 else si.getValue(SkillStat.time, slv)
    }

    constructor()

    fun deepCopy(): Option {
        val copy = Option()
        copy.nOption = nOption
        copy.rOption = rOption
        copy.tOption = tOption
        copy.xOption = xOption
        copy.mOption = mOption
        copy.wOption = wOption
        copy.uOption = uOption
        copy.zOption = zOption
        copy.bOption = bOption
        copy.sOption = sOption
        copy.ssOption = ssOption
        copy.cOption = cOption
        copy.pOption = pOption
        copy.yOption = yOption
        copy.nKey = nKey
        copy.tStart = tStart
        copy.slv = slv
        copy.summon = summon
        summons.forEach { o -> copy.summons.add(o.deepCopy() as Summon) }
        extraOpts.forEach { o -> copy.extraOpts.add(o.deepCopy()) }
        copy.indieValues.putAll(indieValues)
        copy.indieValues2.putAll(indieValues2)
        copy.indieKeyedValues.putAll(indieKeyedValues)
        copy.setInMillis(isInMillis())
        copy.stretchedTime = stretchedTime
        return copy
    }

    override fun equals(o: Any?): Boolean {
        if (this === o) return true
        if (o == null || javaClass != o.javaClass) return false
        val option = o as Option
        return rOption == option.rOption
    }

    override fun hashCode(): Int = Objects.hash(rOption)

    override fun toString(): String = "skill: $rOption, val: $nOption, time: $tOption"

    fun isInMillis(): Boolean = inMillis

    fun setInMillis(inMillis: Boolean) {
        this.inMillis = inMillis
    }

    /**
     * Sets the time options of this Option to milliseconds, if they currently aren't. By default, an Option's time
     * is in seconds.
     */
    fun setTimeToMillis() {
        if (!inMillis) {
            tOption *= 1000
            inMillis = true
        }
    }


    /** Starts this option's time again from now (an Indie entry's key is its start). */
    fun restart() {
        tStart = Util.getCurrentTime()
        tStartLong = System.currentTimeMillis()
    }

    /**
     * A copy that lasts only what is left of this option, for a client that has to show the timer from now. A negative
     * time is a clock the stat counts up (the Continuous Ring once ready), not an end, and stays as it is.
     */
    fun withRemainingTime(): Option {
        val copy = deepCopy()
        if (tOption > 0) {
            copy.tOption = Math.max(1, getRemainingTime()).toInt()
            copy.setInMillis(true)
        }
        return copy
    }

    fun getRemainingTime(): Long {
        if (tOption == 0) {
            return 0
        }
        return tStartLong + (if (inMillis) tOption else tOption * 1000) - System.currentTimeMillis()
    }

    companion object {
        @JvmField
        val keyRng: java.util.Random = Util.random
    }
}
