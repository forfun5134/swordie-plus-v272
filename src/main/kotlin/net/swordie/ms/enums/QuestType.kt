package net.swordie.ms.enums

/**
 * Created on 5/26/2018.
 */
enum class QuestType(
    internal var v: Int
) {

    QuestReq_LostItem(0),
    QuestReq_AcceptQuest(1),
    QuestReq_CompleteQuest(2),
    QuestReq_ResignQuest(3),
    QuestReq_OpeningScript(4),
    QuestReq_CompleteScript(5),
    QuestReq_LaterStep(6),
    QuestReq_AfterActSuccess(7),
    QuestRes_Start_QuestTimer(8),
    QuestRes_End_QuestTimer(9),
    QuestRes_Start_TimeKeepQuestTimer(10),
    QuestRes_End_TimeKeepQuestTimer(11),
    QuestRes_Act_Success(12),
    QuestRes_Act_Failed_Unknown(13),
    QuestRes_Act_Failed_Inventory(14),
    QuestRes_Act_Failed_Meso(15),
    QuestRes_Act_Failed_OverflowMeso(16),
    QuestRes_Act_Failed_Pet(17),
    QuestRes_Act_Failed_Equipped(18),
    QuestRes_Act_Failed_OnlyItem(19),
    QuestRes_Act_Failed_TimeOver(20),
    QuestRes_Act_Failed_State(21),
    QuestRes_Act_Failed_Quest(22),
    QuestRes_Act_Failed_Block(23),
    QuestRes_Act_Failed_Universe(24),
    QuestRes_Act_Reset_QuestTimer(25),
    MakingRes_Success_SoSo(25),
    MakingRes_Success_Good(26),
    MakingRes_Success_Cool(27),
    MakingRes_Fail_Unknown(28),
    MakingRes_Fail_Prob(29),
    MakingRes_Fail_NoDecomposer(30),
    MakingRes_Fail_MesoOverflow(31),
    MakingRes_Fail_TooHighFee(32),
    MakingRes_Fail_NotEnoughMeso(33);

    fun getVal(): Byte = v.toByte()

    companion object {
        @JvmStatic
        fun getQTFromByte(type: Byte): QuestType? = values().firstOrNull { it.v == type.toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt() }
    }
}
