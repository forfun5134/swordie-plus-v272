package net.swordie.ms.life.mob.skill

/**
 * Created on 3/18/2018.
 */
enum class MobSkillStat {
    x,
    mpCon,
    interval,
    time,
    hp,
    minHP,
    info,
    y,
    zero,
    limit,
    broadCastScreenMsg,
    w,
    z,
    parsing,
    prop,
    ignoreResist,
    targetAggro,
    fieldScript,
    elemAttr,
    delay,
    rank,
    HPDeltaR,
    summonEffect,
    y2,
    q,
    q2,
    s,
    s2,
    u,
    u2,
    v,
    v2,
    z2,
    w2,
    skillAfter,
    x2,
    script,
    attackSuccessProp,
    bossHeal,
    face,
    callSkill,
    level,
    linkHP,
    timeLimitedExchange,
    summonDir,
    summonTerm,
    castingTime,
    subTime,
    reduceCasting,
    additionalTime,
    notDestroyByCollide,
    noGravity,
    rangeGap,
    sideAttack,
    forcex,
    targetType,
    force,
    count,
    areaSequenceDelay,
    areaSequenceRandomSplit,
    fixDamR,
    rewardMob, userTimeMin, userTimeMax,
    consumeItemCoolTime,
    ;

    companion object {
        /**
         * The Java built this in a static block that ran after the constants existed. A Kotlin companion property
         * would be initialized in the companion's own <clinit>, so it is lazy: the map is still built once, and only
         * when [byName] is first asked.
         */
        private val BY_NAME: Map<String, MobSkillStat> by lazy { entries.associateBy { it.name } }

        /** The stat with this Skill.wz name, or null for nodes that are no stat. */
        @JvmStatic
        fun byName(name: String): MobSkillStat? = BY_NAME[name]
    }
}
