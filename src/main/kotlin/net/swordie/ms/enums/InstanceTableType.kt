package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 7/26/2018.
 */
enum class InstanceTableType(
    internal val tableName: String,
    internal var type: Int,
    internal var subType: Int
) {

    HyperPassiveSkill("hyper", 28, 0),
    HyperActiveSkill("hyper", 28, 1),
    HyperStatIncAmount("incHyperStat", 0, 0),
    NeedHyperStatLv("needHyperStatLv", 0, 0),
    HyperBeastTamer("hyper_shaman", 28, 0),
    Skill_9200("92000000", 0, 0),
    Skill_9201("92010000", 0, 0),
    Skill_9202("92020000", 0, 0),
    Skill_9203("92030000", 0, 0),
    Skill_9204("92040000", 0, 0);

    fun getTableName(): String = tableName
    fun getType(): Int = type
    fun getSubType(): Int = subType

    companion object {
        @JvmStatic
        fun getByStr(requestStr: String): InstanceTableType? = values().firstOrNull { it.getTableName().equals(requestStr) }
    }
}
