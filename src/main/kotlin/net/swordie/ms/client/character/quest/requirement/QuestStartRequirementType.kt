package net.swordie.ms.client.character.quest.requirement

import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 3/8/2018.
 */
enum class QuestStartRequirementType(private val value: Byte) {

    QUEST(0),
    ITEM(1),
    JOB(2),
    MARRIAGE(3),
    MAX_LEVEL(4),
    MIN_STAT(5),
    RECORD(6),
    SKILL(7),
    EQUIP(8),
    WORLD(9),
    TIME(10),
    PET(11),
    UNION_LEVEL(12);

    fun getVal(): Byte = value

    @Throws(IOException::class)
    fun load(dis: RandomAccessFile): QuestStartRequirement? {
        return when (this) {
            QUEST -> QuestStartCompletionRequirement().load(dis) as QuestStartRequirement
            ITEM -> QuestStartItemRequirement().load(dis) as QuestStartRequirement
            JOB -> QuestStartJobRequirement().load(dis) as QuestStartRequirement
            MARRIAGE -> QuestStartMarriageRequirement().load(dis) as QuestStartRequirement
            MAX_LEVEL -> QuestStartMaxLevelRequirement().load(dis) as QuestStartRequirement
            MIN_STAT -> QuestStartMinStatRequirement().load(dis) as QuestStartRequirement
            RECORD -> QuestRecordRequirement().load(dis) as QuestStartRequirement
            SKILL -> QuestSkillRequirement().load(dis) as QuestStartRequirement
            EQUIP -> QuestEquipRequirement().load(dis) as QuestStartRequirement
            WORLD -> QuestWorldRequirement().load(dis) as QuestStartRequirement
            TIME -> QuestTimeRequirement().load(dis) as QuestStartRequirement
            PET -> QuestPetRequirement().load(dis) as QuestStartRequirement
            UNION_LEVEL -> QuestStartUnionLevelRequirement().load(dis) as QuestStartRequirement
        }
    }

    companion object {

        @JvmStatic
        fun getQPRTByObj(o: Any?): QuestStartRequirementType? {
            return when (o) {
                is QuestStartCompletionRequirement -> QUEST
                is QuestStartItemRequirement -> ITEM
                is QuestStartJobRequirement -> JOB
                is QuestStartMarriageRequirement -> MARRIAGE
                is QuestStartMaxLevelRequirement -> MAX_LEVEL
                is QuestStartMinStatRequirement -> MIN_STAT
                is QuestRecordRequirement -> RECORD
                is QuestSkillRequirement -> SKILL
                is QuestEquipRequirement -> EQUIP
                is QuestWorldRequirement -> WORLD
                is QuestTimeRequirement -> TIME
                is QuestPetRequirement -> PET
                is QuestStartUnionLevelRequirement -> UNION_LEVEL
                else -> null
            }
        }

        @JvmStatic
        fun getQPRTByVal(`val`: Byte): QuestStartRequirementType? {
            return entries.firstOrNull { it.getVal() == `val` }
        }
    }
}
