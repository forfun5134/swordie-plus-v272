package net.swordie.ms.world.gach

import java.util.Collections
import java.util.LinkedHashSet
import java.util.concurrent.ThreadLocalRandom

/** One gachapon's pool: the items it can give and the lines it shows. */
class GachaponInfo(
    private val messages: List<String>,
    private val items: List<GachItem>,
) {

    /** @return the items this gachapon gives */
    fun getRewards(): List<GachItem> = items

    /**
     * Up to [count] distinct items of the pool, the hot ones first, the rest drawn at random, in random order.
     *
     * The hot items are collected in a LinkedHashSet, so the pool order survives until the shuffle; an item listed
     * both hot and plain counts as hot only.
     */
    fun getFeaturedItems(count: Int): List<Int> {
        val hot = LinkedHashSet<Int>()
        val rest = LinkedHashSet<Int>()
        for (i in items) {
            (if (i.isHotTime()) hot else rest).add(i.getItemID())
        }
        rest.removeAll(hot)
        val featured = ArrayList(hot)
        val others = ArrayList(rest)
        Collections.shuffle(featured, ThreadLocalRandom.current())
        Collections.shuffle(others, ThreadLocalRandom.current())
        featured.addAll(others)
        val shown = ArrayList(featured.subList(0, Math.min(count, featured.size)))
        Collections.shuffle(shown, ThreadLocalRandom.current())
        return shown
    }

    /** @return the lines the gachapon window shows */
    fun getMessages(): List<String> = messages

    /** One item of the pool; a count or weight below 1 is raised to 1. */
    class GachItem(
        private val itemID: Int,
        count: Short,
        weight: Int,
        private val hotTime: Boolean,
    ) {

        private val count: Short = Math.max(1, count.toInt()).toShort()

        private val weight: Int = Math.max(1, weight)

        constructor(itemID: Int, hotTime: Boolean) : this(itemID, 1.toShort(), 1, hotTime)

        constructor(itemID: Int) : this(itemID, false)

        fun getItemID(): Int = itemID

        fun getCount(): Short = count

        fun getWeight(): Int = weight

        fun isHotTime(): Boolean = hotTime
    }
}
