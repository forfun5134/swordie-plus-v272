package net.swordie.ms.enums

import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat

/**
 * Created on 2/3/2018.
 *
 * @author Eric
 */
enum class TSIndex(
    internal val index: Int
) {

    EnergyCharged(0),
    DashSpeed(1),
    DashJump(2),
    RideVehicle(3),
    PartyBooster(4),
    GuidedBullet(5),
    Undead(6),
    RideVehicleExpire(7),
    RelicGauge(8),
    Grave(9);

    fun getIndex(): Int = index

    companion object {
        @JvmStatic
        fun getTSEByIndex(index: Int): TSIndex? = TSIndex.values().firstOrNull { it.getIndex() == index }
        @JvmStatic
        fun getCTSFromTwoStatIndex(index: Int): CharacterTemporaryStat? = when (index) {
            0 -> CharacterTemporaryStat.EnergyCharged
            1 -> CharacterTemporaryStat.DashSpeed
            2 -> CharacterTemporaryStat.DashJump
            3 -> CharacterTemporaryStat.RideVehicle
            4 -> CharacterTemporaryStat.PartyBooster
            5 -> CharacterTemporaryStat.GuidedBullet
            6 -> CharacterTemporaryStat.Undead
            7 -> CharacterTemporaryStat.RideVehicleExpire
            8 -> CharacterTemporaryStat.RelicGauge
            9 -> CharacterTemporaryStat.Grave
            else -> null
        }
        @JvmStatic
        fun getTSEFromCTS(cts: CharacterTemporaryStat): TSIndex? = when (cts) {
            CharacterTemporaryStat.EnergyCharged -> EnergyCharged
            CharacterTemporaryStat.DashJump -> DashJump
            CharacterTemporaryStat.DashSpeed -> DashSpeed
            CharacterTemporaryStat.RideVehicle -> RideVehicle
            CharacterTemporaryStat.PartyBooster -> PartyBooster
            CharacterTemporaryStat.GuidedBullet -> GuidedBullet
            CharacterTemporaryStat.Undead -> Undead
            CharacterTemporaryStat.RideVehicleExpire -> RideVehicleExpire
            CharacterTemporaryStat.RelicGauge -> RelicGauge
            CharacterTemporaryStat.Grave -> Grave
            else -> null
        }
        @JvmStatic
        fun isTwoState(cts: CharacterTemporaryStat): Boolean = getTSEFromCTS(cts) != null
        @JvmStatic
        fun getAllCTS(): List<CharacterTemporaryStat> {
        val characterTemporaryStats = mutableListOf<CharacterTemporaryStat>()
        for (i in 0 until TSIndex.values().size) {
            getCTSFromTwoStatIndex(i)?.let { characterTemporaryStats.add(it) }
        }
        return characterTemporaryStats
        }
    }
}
