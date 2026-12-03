package net.swordie.ms.client.character

import java.util.Collections

/** v271 descriptions, with the one-coupon/permanent-unless-listed rules.
 * Exact item variants are selected from local WZ metadata; see heroic-v271-gifts.md. */
object HeroicGiftRewards {

    @JvmRecord
    data class RewardItem(val itemId: Int, val quantity: Int, val durationMillis: Long)

    /**
     * One gift stage. Not a data class: Java's compact constructor does `items = List.copyOf(items)`, and a data class
     * assigns its parameters as they are, so the copy has to happen before the field is set.
     */
    class Stage(
        val number: Int,
        val boxId: Int,
        val minimumLevel: Int,
        val mesos: Long,
        items: List<RewardItem>,
        val nextBoxId: Int,
    ) {
        // Java's compact constructor ran List.copyOf: an unmodifiable copy, not the caller's list.
        val items: List<RewardItem> = Collections.unmodifiableList(ArrayList(items))

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Stage) return false
            return number == other.number && boxId == other.boxId && minimumLevel == other.minimumLevel &&
                mesos == other.mesos && items == other.items && nextBoxId == other.nextBoxId
        }

        override fun hashCode(): Int {
            var result = number
            result = 31 * result + boxId
            result = 31 * result + minimumLevel
            result = 31 * result + mesos.hashCode()
            result = 31 * result + items.hashCode()
            result = 31 * result + nextBoxId
            return result
        }

        override fun toString(): String =
            "Stage[number=$number, boxId=$boxId, minimumLevel=$minimumLevel, mesos=$mesos, items=$items, " +
                "nextBoxId=$nextBoxId]"

        operator fun component1(): Int = number

        operator fun component2(): Int = boxId

        operator fun component3(): Int = minimumLevel

        operator fun component4(): Long = mesos

        operator fun component5(): List<RewardItem> = items

        operator fun component6(): Int = nextBoxId
    }

    private val STAGES: List<Stage> = listOf(
        Stage(1, 2434258, 30, 50_000_000L, listOf(
            RewardItem(5040015, 1, 7 * 86_400_000L), RewardItem(2000019, 500, 0)), 0),
        Stage(2, 2434259, 100, 50_000_000L, listOf(
            RewardItem(2350000, 1, 0), RewardItem(2000019, 500, 0), RewardItem(2049702, 3, 0)), 0),
        Stage(3, 2434260, 150, 100_000_000L, listOf(
            RewardItem(2350000, 1, 0), RewardItem(2000019, 500, 0), RewardItem(2049702, 3, 0)), 0),
        Stage(4, 2434261, 200, 200_000_000L, listOf(
            RewardItem(2435902, 30, 0), RewardItem(2048723, 5, 0)), 0),
    )

    @JvmStatic
    fun stages(): List<Stage> = STAGES

    @JvmStatic
    fun acquisitionQuestId(): Int = 501044

    @JvmStatic
    fun forBox(id: Int): Stage? = STAGES.firstOrNull { it.boxId == id }
}
