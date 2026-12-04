package net.swordie.ms.client.character.quest.reward

import java.io.IOException
import java.io.RandomAccessFile

/** What a quest hands out, by the reward class that carries it. */
enum class QuestRewardType(private val v: Byte) {
    EXP(0),
    ITEM(1),
    MONEY(2),
    POP(3),
    BUFFITEM(4),
    SKILL(5),
    SP(6),
    TRAIT_EXP(7),
    RECORD(8),
    EXP_TABLE(9),
    QUEST_STATE(10),
    PET(11);

    fun getVal(): Byte = v

    /** @return the reward class this picks, or null when there is none */
    @Throws(IOException::class)
    fun load(dis: RandomAccessFile): QuestReward? = when (this) {
        EXP -> QuestExpReward().load(dis) as QuestReward?
        ITEM -> QuestItemReward().load(dis) as QuestReward?
        MONEY -> QuestMoneyReward().load(dis) as QuestReward?
        POP -> QuestPopReward().load(dis) as QuestReward?
        BUFFITEM -> QuestBuffItemReward().load(dis) as QuestReward?
        SKILL -> QuestSkillReward().load(dis) as QuestReward?
        SP -> QuestSpReward().load(dis) as QuestReward?
        TRAIT_EXP -> QuestTraitExpReward().load(dis) as QuestReward?
        RECORD -> QuestRecordReward().load(dis) as QuestReward?
        EXP_TABLE -> QuestExpTableReward().load(dis) as QuestReward?
        QUEST_STATE -> QuestStateReward().load(dis) as QuestReward?
        PET -> QuestPetReward().load(dis) as QuestReward?
    }

    companion object {
        /** @return the type this reward object is an instance of; null when it is none of them */
        @JvmStatic
        fun getQPRTByObj(o: Any?): QuestRewardType? = when (o) {
            is QuestExpReward -> EXP
            is QuestItemReward -> ITEM
            is QuestMoneyReward -> MONEY
            is QuestPopReward -> POP
            is QuestBuffItemReward -> BUFFITEM
            is QuestSkillReward -> SKILL
            is QuestSpReward -> SP
            is QuestTraitExpReward -> TRAIT_EXP
            is QuestRecordReward -> RECORD
            is QuestExpTableReward -> EXP_TABLE
            is QuestStateReward -> QUEST_STATE
            is QuestPetReward -> PET
            else -> null
        }

        /** @return the type with this value, or null */
        @JvmStatic
        fun getQPRTByVal(`val`: Byte): QuestRewardType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
