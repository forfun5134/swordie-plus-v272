package net.swordie.ms.loaders.containerclasses

/**
 * @author Sjonnie
 * Created on 7/21/2018.
 */
class ItemRewardInfo {
    private var count: Int = 0
    private var itemID: Int = 0
    private var prob: Double = 0.0
    private var period: Int = 0
    private var effect: String = ""

    fun setCount(count: Int) {
        this.count = count
    }

    fun getCount(): Int = count

    fun setItemID(itemID: Int) {
        this.itemID = itemID
    }

    fun getItemID(): Int = itemID

    fun setProb(prob: Double) {
        this.prob = prob
    }

    fun getProb(): Double = prob

    fun setPeriod(period: Int) {
        this.period = period
    }

    fun getPeriod(): Int = period

    fun setEffect(effect: String) {
        this.effect = effect
    }

    fun getEffect(): String = effect
}
