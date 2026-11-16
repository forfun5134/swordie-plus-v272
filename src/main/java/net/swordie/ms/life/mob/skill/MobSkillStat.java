package net.swordie.ms.life.mob.skill;

/**
 * Created on 3/18/2018.
 */
public enum MobSkillStat {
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

    private static final java.util.Map<String, MobSkillStat> BY_NAME = new java.util.HashMap<>();

    static {
        for (MobSkillStat stat : values()) {
            BY_NAME.put(stat.name(), stat);
        }
    }

    /** The stat with this Skill.wz name, or null for nodes that are no stat. */
    public static MobSkillStat byName(String name) {
        return BY_NAME.get(name);
    }
}
