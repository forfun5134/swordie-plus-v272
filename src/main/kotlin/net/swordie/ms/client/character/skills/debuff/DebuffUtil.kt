package net.swordie.ms.client.character.skills.debuff

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.skills.Option
import net.swordie.ms.life.mob.Mob
import net.swordie.ms.life.mob.MobStat
import net.swordie.ms.util.Util

/**
 * Created on 04/06/2021.
 *
 * @author Asura
 */
object DebuffUtil {

    @JvmStatic
    fun applyDebuffOnMobs(chr: Char, msMap: Map<MobStat, Option>, mobs: Collection<Int>, di: DebuffInfo) {
        val field = chr.field

        val ignoreBoss = di.ignoreBoss // true -> Do not apply Debuff on Boss
        val proc = di.proc // chance of proccing

        for (objId in mobs) {
            val mob: Mob? = field.getLifeByObjectID(Mob::class.java, objId)

            if (mob == null // Cannot find mob -> Skip
                || (ignoreBoss && mob.isBoss) // Mob is boss and ignoreBoss is true -> Skip
                || (!Util.succeedProp(proc)) // Proc chance failed -> Skip
            ) {
                continue
            }

            val mts = mob.temporaryStat
            for ((mobStat, option) in msMap) {
                mts.addStatOptionsAndBroadcast(chr, mobStat, option)
            }
        }
    }

    @JvmStatic
    fun applyDebuffOnMobs(chr: Char, msMap: Map<MobStat, Option>, mobs: Collection<Int>) {
        applyDebuffOnMobs(chr, msMap, mobs, DebuffInfo())
    }

    @JvmStatic
    fun applyDebuffOnMobs(chr: Char, ms: MobStat, o: Option, mobs: Collection<Int>, di: DebuffInfo) {
        applyDebuffOnMobs(chr, mapOf(ms to o), mobs, di)
    }

    @JvmStatic
    fun applyDebuffOnMobs(chr: Char, ms: MobStat, o: Option, mobs: Collection<Int>) {
        applyDebuffOnMobs(chr, ms, o, mobs, DebuffInfo())
    }
}
