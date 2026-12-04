package net.swordie.ms.client.character

/** Amounts kept per world account (the coin_rewards table); tests swap in their own. */
interface AccountLedger {

    /** @return the stored amount, [NONE], or [Int.MAX_VALUE] when it can't be read */
    fun read(accId: Int, kind: String, key: String, period: String): Int

    /** @return whether it was saved */
    fun write(accId: Int, kind: String, key: String, period: String, amount: Int): Boolean

    /** @return whether a record is there (an unreadable one counts as there, so nothing is given twice) */
    fun has(accId: Int, kind: String, key: String, period: String): Boolean =
        read(accId, kind, key, period) != NONE

    companion object {
        /** What [read] answers when there is no record. */
        @JvmField
        val NONE: Int = -1

        @JvmField
        val DATABASE: AccountLedger = object : AccountLedger {
            override fun read(accId: Int, kind: String, key: String, period: String): Int =
                SwordieCoinRewards.stored(accId, kind, key, period)

            override fun write(accId: Int, kind: String, key: String, period: String, amount: Int): Boolean =
                SwordieCoinRewards.store(accId, kind, key, period, amount)
        }
    }
}
