package net.swordie.ms.client.character.quest.progress

import java.io.IOException
import java.io.RandomAccessFile

/** What a quest requirement counts: items, level, mobs or money. */
enum class QuestProgressRequirementType(private val v: Byte) {
    ITEM(0),
    LEVEL(1),
    MOB(2),
    MONEY(3);

    fun getVal(): Byte = v

    /** @return the requirement this object is an instance of; null when it is none of them */
    @Throws(IOException::class)
    fun load(dis: RandomAccessFile): QuestProgressRequirement? = when (this) {
        ITEM -> QuestProgressItemRequirement().load(dis) as QuestProgressRequirement?
        LEVEL -> QuestProgressLevelRequirement(0).load(dis) as QuestProgressRequirement?
        MOB -> QuestProgressMobRequirement().load(dis) as QuestProgressRequirement?
        MONEY -> QuestProgressMoneyRequirement(0).load(dis) as QuestProgressRequirement?
    }

    companion object {
        /** @return the type this requirement object counts, or null */
        @JvmStatic
        fun getQPRTByObj(o: Any?): QuestProgressRequirementType? = when (o) {
            is QuestProgressItemRequirement -> ITEM
            is QuestProgressLevelRequirement -> LEVEL
            is QuestProgressMobRequirement -> MOB
            is QuestProgressMoneyRequirement -> MONEY
            else -> null
        }

        /** @return the type with this value, or null */
        @JvmStatic
        fun getQPRTByVal(`val`: Byte): QuestProgressRequirementType? =
            entries.firstOrNull { it.getVal() == `val` }
    }
}
