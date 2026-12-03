package net.swordie.ms.enums

/**
 * Created on 6/7/2018.
 */
enum class LinkedSkillResultType(private val v: Int) {

    SetSonOfLinkedSkillResult_Success(0),
    SetSonOfLinkedSkillResult_Fail_ParentAlreadyExist(1),
    SetSonOfLinkedSkillResult_Fail_Unknown(2),
    SetSonOfLinkedSkillResult_Fail_MaxCount(3),
    SetSonOfLinkedSkillResult_Fail_DBRequestFail(4);

    fun getVal(): Int = v
}
