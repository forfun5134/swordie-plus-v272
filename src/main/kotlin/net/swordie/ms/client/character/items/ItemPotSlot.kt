package net.swordie.ms.client.character.items

import net.swordie.ms.util.FileTime

/**
 * Created on 12/14/2017.
 */
class ItemPotSlot {
    private var lifeId: Int = 0
    private var level: Byte = 0
    private var lastState: Byte = 0
    private var satiety: Int = 0
    private var friendly: Int = 0
    private var friendlyremainAbleFriendly: Int = 0
    private var remainFriendlyTime: Int = 0
    private var maximumIncLevel: Byte = 0
    private var maximumIncSatiety: Byte = 0
    private var lastEatTime: FileTime? = null
    private var lastSleepStartTime: FileTime? = null
    private var lastDecSatietyTime: FileTime? = null
    private var consumedLastTime: FileTime? = null
}
