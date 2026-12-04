package net.swordie.ms.client.character.skills.info

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.skills.SkillStat
import net.swordie.ms.constants.SkillConstants
import net.swordie.ms.enums.BaseStat
import net.swordie.ms.enums.Stat
import net.swordie.ms.enums.WeaponType
import net.swordie.ms.util.Rect
import net.swordie.ms.util.Util
import net.swordie.ms.util.container.Tuple
import org.apache.logging.log4j.LogManager
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory
import java.util.concurrent.ConcurrentHashMap
import javax.script.ScriptEngine
import javax.script.ScriptException

/**
 * Created on 12/20/2017.
 */
class SkillInfo {
    private var skillId: Int = 0
    private var rootId: Int = 0
    private var maxLevel: Int = 0
    private var currentLevel: Int = 0
    private var skillStatInfo: MutableMap<SkillStat, String> = HashMap()
    private var invisible: Boolean = false
    private var masterLevel: Int = 0
    private var fixLevel: Int = 0
    private var rects: MutableList<Rect> = ArrayList()
    private var massSpell: Boolean = false
    private var type: Int = 0
    private var infoType: Int = 0

    /** Skills this Skill benefits */
    private var psdSkills: MutableSet<Int> = HashSet()

    /** PSD Skills benefiting this Skill Id */
    private var psdSkillsOrigin: MutableSet<Int> = HashSet()
    private var elemAttr: String = ""

    /** info/mes: the status an attack puts on monsters (stun, freeze, seal...) */
    private var mes: String = ""
    private var hyper: Int = 0
    private var hyperstat: Int = 0
    private var vehicleId: Int = 0
    private var reqTierPoint: Int = 0
    private var reqSkills: MutableMap<Int, Int> = HashMap()
    private var notCooltimeReset: Boolean = false

    /** Skill.wz notCooltimeReduce: cooldown reductions don't apply */
    private var notCooltimeReduce: Boolean = false
    private var notIncBuffDuration: Boolean = false
    private var vSkill: Byte = 0

    /** FuncKeyRules.KEY_*: Skill.wz data the client's not-keyable test reads */
    private var keyFlags: Byte = 0
    private var psd: Boolean = false
    private var canNotStealableSkill: Boolean = false
    private var addAttackSkills: MutableSet<Int> = HashSet()
    private var extraSkillInfo: MutableList<HashMap<Int, Int>> = ArrayList()
    private val extraSkillDelays: MutableMap<Int, MutableList<Int>> = HashMap()
    private var randomSkills: MutableList<MutableMap<Int, Int>> = ArrayList()
    private var ignoreCounter: Boolean = false
    private var normalGauge: Int = 0
    private var isBallSkill: Boolean = false
    private var isSummon: Boolean = false
    private var isDragonAction: Boolean = false
    private var isFinalAttack: Boolean = false
    private var isShootObject: Boolean = false
    private var isAffectedArea: Boolean = false

    /** &lt;WeaponType, &lt;SkillStat, Value&gt;&gt; */
    private var psdWT: MutableMap<WeaponType, MutableMap<SkillStat, Double>> = HashMap()

    // read and filled by every thread that uses the skill (players' handlers, bots, timers): a concurrent map
    /** &lt;Level, &lt;SkillStat, Value&gt;&gt; */
    private var cachedData: MutableMap<Int, MutableMap<SkillStat, Double>> = ConcurrentHashMap()

    /** &lt;Level, &lt;SkillStat, Value&gt;&gt; */
    private var oldSkillStats: MutableMap<Int, MutableMap<SkillStat, String>> = HashMap()
    private var assistSkillLink: Int = 0
    private var keyDownConsumptionInterval: Int = 0
    private var isPetAutoBuff: Boolean = false
    private var secondAtomInfos: MutableList<SecondAtomInfo> = ArrayList()

    /** &lt;number of the Skill.wz skillList node, skill ids&gt; */
    private var skillLists: MutableMap<Int, MutableList<Int>> = HashMap()

    fun getSkillId(): Int = skillId

    fun setSkillId(skillId: Int) {
        this.skillId = skillId
    }

    fun getRootId(): Int = rootId

    fun setRootId(rootId: Int) {
        this.rootId = rootId
    }

    fun getMaxLevel(): Int = maxLevel

    fun setMaxLevel(maxLevel: Int) {
        this.maxLevel = maxLevel
    }

    fun getCurrentLevel(): Int = currentLevel

    fun setCurrentLevel(currentLevel: Int) {
        this.currentLevel = currentLevel
    }

    fun getSkillStatInfo(): MutableMap<SkillStat, String> = skillStatInfo

    fun setSkillStatInfo(skillStatInfo: MutableMap<SkillStat, String>) {
        this.skillStatInfo = skillStatInfo
    }

    fun addSkillStatInfo(sc: SkillStat, value: String) {
        getSkillStatInfo().put(sc, value)
    }

    fun getValue(skillStat: SkillStat, slv: Int): Int = getValueD(skillStat, slv).toInt()

    fun getValueD(skillStat: SkillStat, slv: Int): Double {
        var result = 0.0
        var value: String? = getSkillStatInfo()[skillStat]
        if (value == null) {
            value = getValueOldSS(slv, skillStat)
        }
        if (value == null || slv == 0) {
            return 0.0
        }
        // maybe only cache max lv data
        val lvCache = cachedData.computeIfAbsent(slv) { ConcurrentHashMap() }
        val cached = lvCache[skillStat]
        if (cached != null) {
            return cached
        }
        // Not in cache: evaluate
        // Sometimes newlines get taken, just remove those
        value = value.replace("\n", "").replace("\r", "")
        value = value.replace("\\n", "").replace("\\r", "") // unluko
        // some data uses full-width digits and signs (161001003 x is a full-width 0): NFKC makes them plain ASCII
        value = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFKC).trim()
        val original = value
        if (value.isEmpty()) {
            lvCache[skillStat] = 0.0
            return 0.0
        }
        if (Util.isNumber(value)) {
            result = value.toDouble()
        } else {
            try {
                if (value.contains("log")) {
                    // logN(x) is the whole number of times x reaches N (log10(x) = 1 from level 10 on), every one
                    value = LOG_TERM.matcher(value)
                        .replaceAll("Math.floor(Math.log($$2) / Math.log($$1) + 1e-9)")
                }
                if (value.contains("min")) {
                    value = value.replace("min".toRegex(), "Math.min")
                }
                if (value.contains("max")) {
                    value = value.replace("max".toRegex(), "Math.max")
                }
                // a few formulas leave out the * before u( / d( (2241009 mpCon "123+2d(x/6)")
                value = value.replace("([0-9)])\\s*([ud])\\(".toRegex(), "$$1*$$2(")
                value = value.replace("u", "Math.ceil")
                value = value.replace("d", "Math.floor")
                val toReplace = if (value.contains("y")) "y" else if (value.contains("X")) "X" else "x"
                // the variable alone, not the x of Math.max
                val res = engine.eval(
                    value.replace("(?<![A-Za-z])$toReplace(?![A-Za-z])".toRegex(), slv.toString())
                )
                if (res is Int) {
                    result = res.toDouble()
                } else if (res is Double) {
                    result = res
                }
            } catch (e: ScriptException) {
                log.error(
                    String.format(
                        "Error when parsing: skill %d, level %d, skill stat %s, tried to eval %s.",
                        getSkillId(), slv, skillStat, original
                    )
                )
                log.error("SkillInfo.getValueD", e)
            }
        }
        lvCache[skillStat] = result
        return result
    }

    fun setInvisible(invisible: Boolean) {
        this.invisible = invisible
    }

    fun isInvisible(): Boolean = invisible

    fun getMasterLevel(): Int = masterLevel

    fun setMasterLevel(masterLevel: Int) {
        this.masterLevel = masterLevel
    }

    fun getFixLevel(): Int = fixLevel

    fun setFixLevel(fixLevel: Int) {
        this.fixLevel = fixLevel
    }

    fun addRect(rect: Rect) {
        getRects().add(rect)
    }

    fun getRects(): MutableList<Rect> = rects

    fun getLastRect(): Rect? =
        if (rects.size > 0) rects[rects.size - 1] else null

    fun getFirstRect(): Rect? =
        if (rects.size > 0) rects[0] else null

    fun isMassSpell(): Boolean = massSpell

    fun setMassSpell(massSpell: Boolean) {
        this.massSpell = massSpell
    }

    fun hasCooltime(): Boolean =
        getValue(SkillStat.cooltime, 1) > 0 ||
                getValue(SkillStat.cooltimeMS, 1) > 0 ||
                SkillConstants.getCooldownBySkillId(skillId) > 0 // for when nexon decides using their cooltime/cooltimeMS SkillStat isn't good enough and they use a random-ass SkillStat instead

    fun getBaseStatValues(chr: Char, slv: Int): MutableMap<BaseStat, Int> {
        val stats = HashMap<BaseStat, Int>()
        // a passive with a duration is also a buff: its indie stats come with the buff, not all the time
        val timedBuff = getValue(SkillStat.time, slv) > 0
        for (ss in getSkillStatInfo().keys) {
            if (timedBuff && ss.name.startsWith("indie")) {
                continue
            }
            val bs = getBaseStatValue(ss, slv, chr)
            stats[bs.left] = bs.right
        }
        if (getOldSkillStats().size > 0) {
            for (ss in getOldSkillStats()[1]!!.keys) {
                if (timedBuff && ss.name.startsWith("indie")) {
                    continue
                }
                val bs = getBaseStatValue(ss, slv, chr)
                stats[bs.left] = bs.right
            }
        }
        SkillConstants.putMissingBaseStatsBySkill(stats, this, slv)
        return stats
    }

    fun getBaseStatValue(ss: SkillStat, slv: Int, chr: Char): Tuple<BaseStat, Int> =
        getBaseStatValue(ss, chr, getValue(ss, slv))

    fun getBaseStatValue(ss: SkillStat, chr: Char, value0: Int): Tuple<BaseStat, Int> {
        val bs = ss.getBaseStat()!!
        var value = value0
        when (ss) {
            SkillStat.lv2damX ->
                value *= chr.getLevel()

            // "x% of AP assigned to STR added to DEX" (Inner Ability), "x% of Max HP added as damage"
            SkillStat.str2dex ->
                value = value * chr.getStat(Stat.str) / 100

            SkillStat.dex2luk, SkillStat.dex2str ->
                value = value * chr.getStat(Stat.dex) / 100

            SkillStat.int2luk ->
                value = value * chr.getStat(Stat.inte) / 100

            SkillStat.luk2dex, SkillStat.luk2int ->
                value = value * chr.getStat(Stat.luk) / 100

            SkillStat.mhp2damX ->
                value = value * chr.getStat(Stat.mhp) / 100

            SkillStat.mmp2damX ->
                value = value * chr.getStat(Stat.mmp) / 100

            else -> {}
        }
        if (ss == SkillStat.cdPerM) {
            value = value / 100 // the Union grid's 0.5% squares: whole percents only, never rounded up
        } else if (ss.isPerM()) {
            value = Math.ceil(value / 100.0).toInt()
        }
        return Tuple(bs, value)
    }

    fun setType(type: Int) {
        this.type = type
    }

    fun getType(): Int = type

    fun getInfoType(): Int = infoType

    fun setInfoType(infoType: Int) {
        this.infoType = infoType
    }

    fun setRects(rects: MutableList<Rect>) {
        this.rects = rects
    }

    fun addPsdSkill(skillID: Int) {
        getPsdSkills().add(skillID)
    }

    fun getPsdSkills(): MutableSet<Int> = psdSkills

    fun setPsdSkills(psdSkills: MutableSet<Int>) {
        this.psdSkills = psdSkills
    }

    fun getMes(): String = mes

    fun setMes(mes: String?) {
        this.mes = mes ?: ""
    }

    fun getKeyFlags(): Byte = keyFlags

    fun setKeyFlags(keyFlags: Byte) {
        this.keyFlags = keyFlags
    }

    fun addKeyFlag(flag: Int) {
        this.keyFlags = (this.keyFlags.toInt() or flag).toByte()
    }

    fun getElemAttr(): String = elemAttr

    fun setElemAttr(elemAttr: String) {
        this.elemAttr = elemAttr
    }

    fun setHyper(hyper: Int) {
        this.hyper = hyper
    }

    fun getHyper(): Int = hyper

    fun setHyperStat(hyperstat: Int) {
        this.hyperstat = hyperstat
    }

    fun getHyperStat(): Int = hyperstat

    fun getVehicleId(): Int = vehicleId

    fun setVehicleId(vehicleId: Int) {
        this.vehicleId = vehicleId
    }

    fun setReqTierPoint(reqTierPoint: Int) {
        this.reqTierPoint = reqTierPoint
    }

    fun getReqTierPoint(): Int = reqTierPoint

    fun addReqSkill(skillID: Int, slv: Int) {
        getReqSkills()[skillID] = slv
    }

    fun getReqSkills(): MutableMap<Int, Int> = reqSkills

    fun setNotCooltimeReset(notCooltimeReset: Boolean) {
        this.notCooltimeReset = notCooltimeReset
    }

    fun isNotCooltimeReset(): Boolean = notCooltimeReset

    fun setNotIncBuffDuration(notIncBuffDuration: Boolean) {
        this.notIncBuffDuration = notIncBuffDuration
    }

    fun isNotIncBuffDuration(): Boolean = notIncBuffDuration

    fun getvSkill(): Byte = vSkill

    fun setvSkill(vSkill: Byte) {
        this.vSkill = vSkill
    }

    fun setPsd(psd: Boolean) {
        this.psd = psd
    }

    fun isPsd(): Boolean = psd

    /**
     * Skill.wz canNotStealableSkill: a Phantom can't steal it (the client's check reads it,
     * docs/phantom-stealable-skills.md).
     */
    fun isCanNotStealableSkill(): Boolean = canNotStealableSkill

    fun setCanNotStealableSkill(canNotStealableSkill: Boolean) {
        this.canNotStealableSkill = canNotStealableSkill
    }

    fun getAddAttackSkills(): MutableSet<Int> = addAttackSkills

    fun setAddAttackSkills(addAttackSkills: MutableSet<Int>) {
        this.addAttackSkills = addAttackSkills
    }

    fun addAddAttackSkills(skillId: Int) {
        getAddAttackSkills().add(skillId)
    }

    fun getExtraSkillInfo(): MutableList<HashMap<Int, Int>> = extraSkillInfo

    fun setExtraSkillInfo(extraSkillInfo: MutableList<HashMap<Int, Int>>) {
        this.extraSkillInfo = extraSkillInfo
    }

    fun addExtraSkillInfo(skillid: Int, delay: Int) {
        val hashMap = HashMap<Int, Int>()
        hashMap[skillid] = delay
        getExtraSkillInfo().add(hashMap)
    }

    /** Every delay of an extra skill's extraSkillInfo node (delay, delay2, ...), in that order. */
    fun getExtraSkillDelays(extraSkillId: Int): MutableList<Int> =
        extraSkillDelays.getOrDefault(extraSkillId, ArrayList())

    fun getExtraSkillDelays(): MutableMap<Int, MutableList<Int>> = extraSkillDelays

    fun addExtraSkillDelays(extraSkillId: Int, delays: MutableList<Int>) {
        extraSkillDelays[extraSkillId] = delays
    }

    fun addExtraSkillInfo(hashMap: HashMap<*, *>) {
        @Suppress("UNCHECKED_CAST")
        getExtraSkillInfo().add(hashMap as HashMap<Int, Int>)
    }

    fun isIgnoreCounter(): Boolean = getValue(SkillStat.ignoreCounter, 1) != 0

    fun getRandomSkills(): MutableList<MutableMap<Int, Int>> = randomSkills

    fun setRandomSkills(randomSkills: MutableList<MutableMap<Int, Int>>) {
        this.randomSkills = randomSkills
    }

    fun addRandomSkill(randomSkillMap: MutableMap<Int, Int>) {
        getRandomSkills().add(randomSkillMap)
    }

    fun getNormalGauge(): Int = normalGauge

    fun setNormalGauge(normalGauge: Int) {
        this.normalGauge = normalGauge
    }

    fun isBallSkill(): Boolean = isBallSkill

    fun setBallSkill(ballSkill: Boolean) {
        isBallSkill = ballSkill
    }

    fun isSummon(): Boolean = isSummon

    fun setSummon(summon: Boolean) {
        isSummon = summon
    }

    fun isAffectedArea(): Boolean = isAffectedArea

    fun setAffectedArea(affectedArea: Boolean) {
        isAffectedArea = affectedArea
    }

    fun isFinalAttack(): Boolean = isFinalAttack

    fun setFinalAttack(finalAttack: Boolean) {
        isFinalAttack = finalAttack
    }

    fun isShootObject(): Boolean = isShootObject

    fun setShootObject(shootObject: Boolean) {
        isShootObject = shootObject
    }

    fun getPsdWT(): MutableMap<WeaponType, MutableMap<SkillStat, Double>> = psdWT

    fun setPsdWT(psdWT: MutableMap<WeaponType, MutableMap<SkillStat, Double>>) {
        this.psdWT = psdWT
    }

    fun getSkillStatsByWT(weaponType: WeaponType): MutableMap<SkillStat, Double> =
        getPsdWT().getOrDefault(weaponType, HashMap())

    fun addPsdWT(wt: WeaponType, skillStats: MutableMap<SkillStat, Double>) {
        getPsdWT()[wt] = skillStats
    }

    fun isPsdWTSkill(): Boolean {
        if (psdWT.size == 0) {
            return false
        }

        return getPsdWT().size > 0
    }

    fun isDragonAction(): Boolean = isDragonAction

    fun setDragonAction(dragonAction: Boolean) {
        isDragonAction = dragonAction
    }

    fun getAssistSkillLink(): Int = assistSkillLink

    fun setAssistSkillLink(assistSkillLink: Int) {
        this.assistSkillLink = assistSkillLink
    }

    fun getOldSkillStats(): MutableMap<Int, MutableMap<SkillStat, String>> = oldSkillStats

    fun setOldSkillStats(oldSkillStats: MutableMap<Int, MutableMap<SkillStat, String>>) {
        this.oldSkillStats = oldSkillStats
    }

    fun addOldSkillStats(slv: Int, ssMap: MutableMap<SkillStat, String>) {
        getOldSkillStats()[slv] = ssMap
    }

    fun addOldSkillStats(slv: Int, ss: SkillStat, value: String) {
        if (getOldSkillStats().containsKey(slv)) {
            getOldSkillStats()[slv]!![ss] = value
        } else {
            val ssMap = HashMap<SkillStat, String>()
            ssMap[ss] = value
            getOldSkillStats()[slv] = ssMap
        }
    }

    private fun getValueOldSS(slv: Int, ss: SkillStat): String? {
        val ssMap = getOldSkillStats()[slv] ?: return null
        return ssMap[ss]
    }

    fun getPsdSkillsOrigin(): MutableSet<Int> = psdSkillsOrigin

    fun setPsdSkillsOrigin(psdSkillsOrigin: MutableSet<Int>) {
        this.psdSkillsOrigin = psdSkillsOrigin
    }

    fun addPsdSkillsOrigin(skillId: Int) {
        getPsdSkillsOrigin().add(skillId)
    }

    fun getKeyDownConsumptionInterval(): Int = keyDownConsumptionInterval

    fun setKeyDownConsumptionInterval(keyDownConsumptionInterval: Int) {
        this.keyDownConsumptionInterval = keyDownConsumptionInterval
    }

    fun getSecondAtomInfos(): MutableList<SecondAtomInfo> = secondAtomInfos

    fun setSecondAtomInfos(secondAtomInfos: MutableList<SecondAtomInfo>) {
        this.secondAtomInfos = secondAtomInfos
    }

    fun addSecondAtomInfo(sai: SecondAtomInfo) {
        getSecondAtomInfos().add(sai)
    }

    fun getSkillLists(): MutableMap<Int, MutableList<Int>> = skillLists

    /** The skill ids of Skill.wz skillList (number 1), skillList2, skillList3...; empty when the skill has none. */
    fun getSkillList(number: Int): MutableList<Int> =
        skillLists.getOrDefault(number, ArrayList())

    fun putSkillList(number: Int, skillIds: MutableList<Int>) {
        skillLists[number] = skillIds
    }

    fun isPetAutoBuff(): Boolean = isPetAutoBuff

    fun setPetAutoBuff(petAutoBuff: Boolean) {
        isPetAutoBuff = petAutoBuff
    }

    fun isNotCooltimeReduce(): Boolean = notCooltimeReduce

    fun setNotCooltimeReduce(notCooltimeReduce: Boolean) {
        this.notCooltimeReduce = notCooltimeReduce
    }

    companion object {
        private val log = LogManager.getLogger()

        private val engine: ScriptEngine = NashornScriptEngineFactory().getScriptEngine("JavaScript")
        private val LOG_TERM: java.util.regex.Pattern = java.util.regex.Pattern.compile("log(\\d+)\\(([^)]*)\\)")

        /**
         * Starts the skill formula engine at server start, so the first login or skill use after a restart doesn't wait
         * for it (each formula is worked out once and then kept).
         */
        @JvmStatic
        fun warmUp() {
            try {
                engine.eval("Math.ceil(10 * 1.5) + Math.floor(2.5) + Math.max(1, Math.min(2, 3)) + Math.log(8) / Math.log(2)")
            } catch (e: Exception) {
                log.warn("Could not start the skill formula engine ahead of time", e)
            }
        }
    }
}
