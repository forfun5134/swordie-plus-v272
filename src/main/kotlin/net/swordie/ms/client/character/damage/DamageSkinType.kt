package net.swordie.ms.client.character.damage

/** DAMAGE_SKIN types: the requests and their results. */
enum class DamageSkinType(private val v: Int) {
    Req_Reg(0),
    Req_Remove(1),
    Req_Active(2),
    Req_ActiveUnit(3),
    Res_Success(4),
    Res_Fail_Unknown(5),
    Res_Fail_SlotCount(6),
    Res_Fail_AlreadyExist(7),
    Res_Fail_NotSave(8),
    Res_Fail_ServerValueBlock(9),
    Res_Fail_AlreadyActive(10);

    fun getVal(): Int = v

    companion object {
        /** @return the type with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): DamageSkinType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
