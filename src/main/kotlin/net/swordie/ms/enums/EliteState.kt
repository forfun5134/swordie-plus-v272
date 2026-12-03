package net.swordie.ms.enums

/**
 * Created on 6/8/2018.
 */
enum class EliteState(private val v: Int) {

    None(0),
    EliteMob(1),
    EliteBoss(2),
    BonusStage(3),
    BonusStage2(4),
    EliteBoss2(5),
    Unk(6);

    fun getVal(): Int = v
}
