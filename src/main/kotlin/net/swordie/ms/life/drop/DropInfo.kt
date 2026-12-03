package net.swordie.ms.life.drop

import net.swordie.ms.constants.GameConstants
import net.swordie.ms.util.Util
import javax.persistence.Entity
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id
import javax.persistence.Table
import javax.persistence.Transient

/** One row of a mob's drop table: an item with its chance, or a meso range. */
@Entity
@Table(name = "mob_drops")
class DropInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0

    var mobId: Int = 0

    var itemID: Int = 0

    /** out of a 10000 */
    var chance: Int = 0

    @Transient
    var money: Int = 0

    @Transient
    var minMoney: Int = 0

    @Transient
    var maxMoney: Int = 0

    var minQuant: Int = 1

    var maxQuant: Int = 1

    @Transient
    var quantity: Int = 1

    constructor()

    constructor(itemID: Int, chance: Int) {
        this.itemID = itemID
        this.chance = chance
    }

    constructor(chance: Int, minMoney: Int, maxMoney: Int) {
        this.chance = chance
        this.minMoney = minMoney
        this.maxMoney = maxMoney
        generateNextDrop()
    }

    constructor(itemID: Int, chance: Int, minQuant: Int, maxQuant: Int) {
        this.itemID = itemID
        this.chance = chance
        this.minQuant = minQuant
        this.maxQuant = maxQuant
        generateNextDrop()
    }

    fun generateNextDrop() {
        if (maxMoney > 0) {
            money = minMoney + Util.getRandom(maxMoney - minMoney)
        } else {
            quantity = minQuant + Util.getRandom(maxQuant - minQuant)
        }
    }

    /**
     * Does an RNG roll to check if this should be dropped.
     *
     * @param dropRate the drop rate of the Char
     * @return whether the drop is successful
     */
    fun willDrop(dropRate: Int): Boolean =
        Util.succeedProp(chanceAtRate(chance, dropRate), GameConstants.MAX_DROP_CHANCE)

    fun isMoney(): Boolean = money > 0 || minMoney > 0

    override fun toString(): String =
        if (itemID != 0) {
            String.format("Item %d, chance %d", itemID, chance)
        } else {
            String.format("%d mesos.", money)
        }

    fun deepCopy(): DropInfo {
        val di = DropInfo()
        di.mobId = mobId
        di.itemID = itemID
        di.chance = chance
        di.money = money
        di.minMoney = minMoney
        di.maxMoney = maxMoney
        di.minQuant = minQuant
        di.maxQuant = maxQuant
        di.quantity = quantity
        return di
    }

    companion object {
        /** @return the chance out of [GameConstants.MAX_DROP_CHANCE] a row gets at this drop rate (100 = 1x) */
        @JvmStatic
        fun chanceAtRate(chance: Int, dropRate: Int): Int = atRate(chance, dropRate)

        /** @return the meso amount at this meso rate (100 = 1x) */
        @JvmStatic
        fun mesosAtRate(money: Int, mesoRate: Int): Int = atRate(money, mesoRate)

        private fun atRate(amount: Int, ratePercent: Int): Int {
            val scaled = amount.toLong() * ratePercent / GameConstants.PERCENT
            return Math.max(Int.MIN_VALUE.toLong(), Math.min(Int.MAX_VALUE.toLong(), scaled)).toInt()
        }
    }
}
