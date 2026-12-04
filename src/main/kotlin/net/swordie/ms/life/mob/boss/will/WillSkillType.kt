package net.swordie.ms.life.mob.boss.will

/** The skills Will's phases use, by their skill level (the mob skill's action). */
enum class WillSkillType(private val v: Int) {
    P1AdvancedDownwardStrike(1),
    P2AdvancedDownwardStrike(2),
    P3AdvancedDownwardStrike(3),
    P1Trigger(4),
    DestroyDimension(5),
    EnergyBlast(6),
    DistortionMirror(7),
    Groggy(8),
    Infection(9),
    LegSproutPlayerLoc(10),
    LegSproutNonPlayerLoc(11),
    BarrageOfBullets(12),
    NarrowWeb(13),
    ReflectedDownwardStrike(14),
    RipIntoTarget(15),

    // v265 MobSkill 242: a strike column with a disease, and the boss's own barrage
    AffectedDownwardStrike(16),
    BossBarrageOfBullets(17);

    fun getVal(): Int = v

    companion object {
        /** @return the skill with this level, or null when there is none */
        @JvmStatic
        fun byVal(slv: Short): WillSkillType? {
            if (slv <= 0 || slv > entries.size) {
                return null
            }
            return entries[slv - 1]
        }
    }
}
