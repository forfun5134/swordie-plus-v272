package net.swordie.ms.enums

/**
 * Created on 2/15/2020.
 *
 * @author Asura
 */
enum class EgoEquipItemUpgradeType(
    internal val v: Int,
    internal val mesoCost: Int,
    internal val wpCost: Int
) {

    AddBonusStat(0, 50_000, 500),
    ChangePotential(1, 100_000, 600);

    fun getMesoCost(): Int = mesoCost
    fun getWpCost(): Int = wpCost
    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(value: Int): EgoEquipItemUpgradeType? = values().firstOrNull { it.v == value }
    }
}
