package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 9/12/2018.
 */
enum class RandomMissionType(private val v: Int) {

    Close(0),
    Res_Success(11),
    Res_InventoryFull(13),
    Res_TooManyMesos(15),
    Res_EquipmentWornByCharacter(17),
    Res_UniqueItem(18),
    Res_TimeLimitPassed_1(20),
    Res_TimeLimitPassed_2(21);

    fun getVal(): Int = v
}
