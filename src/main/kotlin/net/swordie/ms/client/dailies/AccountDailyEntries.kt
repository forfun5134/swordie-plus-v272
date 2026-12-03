package net.swordie.ms.client.dailies

import net.swordie.ms.enums.DailyEntry

/** One account's remaining daily entries, a counter per content. -1 means "not initialised yet". */
class AccountDailyEntries {

    var id: Long = 0

    var monsterParkEntries: Int = -1
    var evoLabEntries: Int = -1
    var dojoEntries: Int = -1
    var pqEntries: Int = -1
    var whipTheWhelpsQuest: Int = -1
    var defeatGoldenWyvernQuest: Int = -1
    var powerCrystalCount: Int = -1
    var vanishingJourneyCount: Int = -1
    var chuchuCount: Int = -1
    var lacheleinCount: Int = -1
    var arcanaCount: Int = -1
    var morassCount: Int = -1
    var esferaCount: Int = -1
    var cerniumCount: Int = -1
    var hotelArcusCount: Int = -1

    fun getRemainingEntries(dailyEntry: DailyEntry?): Int = when (dailyEntry) {
        DailyEntry.MonsterPark -> monsterParkEntries
        DailyEntry.EvoLab -> evoLabEntries
        DailyEntry.Dojo -> dojoEntries
        DailyEntry.PQ -> pqEntries
        DailyEntry.WhipTheWhelps -> whipTheWhelpsQuest
        DailyEntry.DefeatGoldenWyvern -> defeatGoldenWyvernQuest
        DailyEntry.PowerCrystal -> powerCrystalCount
        DailyEntry.VanishingJourney -> vanishingJourneyCount
        DailyEntry.ChuChu -> chuchuCount
        DailyEntry.Lachelein -> lacheleinCount
        DailyEntry.Arcana -> arcanaCount
        DailyEntry.Morass -> morassCount
        DailyEntry.Esfera -> esferaCount
        DailyEntry.Cernium -> cerniumCount
        DailyEntry.HotelArcus -> hotelArcusCount
        else -> 0
    }

    fun setRemainingEntries(dailyEntry: DailyEntry?, remainingEntries: Int) {
        when (dailyEntry) {
            DailyEntry.MonsterPark -> monsterParkEntries = remainingEntries
            DailyEntry.EvoLab -> evoLabEntries = remainingEntries
            DailyEntry.Dojo -> dojoEntries = remainingEntries
            DailyEntry.PQ -> pqEntries = remainingEntries
            DailyEntry.WhipTheWhelps -> whipTheWhelpsQuest = remainingEntries
            DailyEntry.DefeatGoldenWyvern -> defeatGoldenWyvernQuest = remainingEntries
            DailyEntry.PowerCrystal -> powerCrystalCount = remainingEntries
            DailyEntry.VanishingJourney -> vanishingJourneyCount = remainingEntries
            DailyEntry.ChuChu -> chuchuCount = remainingEntries
            DailyEntry.Lachelein -> lacheleinCount = remainingEntries
            DailyEntry.Arcana -> arcanaCount = remainingEntries
            DailyEntry.Morass -> morassCount = remainingEntries
            DailyEntry.Esfera -> esferaCount = remainingEntries
            DailyEntry.Cernium -> cerniumCount = remainingEntries
            DailyEntry.HotelArcus -> hotelArcusCount = remainingEntries
            else -> {}
        }
    }
}
