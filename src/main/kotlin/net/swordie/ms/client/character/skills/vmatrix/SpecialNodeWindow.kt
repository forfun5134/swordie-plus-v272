package net.swordie.ms.client.character.skills.vmatrix

/**
 * Counts events inside a time window that opens with the first one: the condition is met when enough come in before
 * it closes.
 */
internal class SpecialNodeWindow {

    private var windowEnd: Long = 0

    private var count: Int = 0

    /**
     * @param amount events to add at this moment
     * @param needed events the condition asks for
     * @param validTime how long the window stays open after its first event, in ms
     * @return whether the condition is met now (the count starts over when it is)
     */
    fun add(now: Long, amount: Int, needed: Int, validTime: Int): Boolean {
        if (count == 0 || now > windowEnd) {
            count = 0
            windowEnd = now + validTime
        }
        count += amount
        if (count < needed) {
            return false
        }
        count = 0
        return true
    }

    fun getCount(): Int = count

    fun reset() {
        count = 0
    }
}
