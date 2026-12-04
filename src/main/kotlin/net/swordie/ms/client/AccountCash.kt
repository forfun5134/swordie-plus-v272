package net.swordie.ms.client

import net.swordie.ms.constants.ServerFeatures

/** Splits, deducts, and refunds account NX Cash (Prepaid and Credit) under `synchronized (account)`. */
object AccountCash {

    /** Breakdown of deducted NX Prepaid and NX Credit for rollback on downstream failure. */
    @JvmRecord
    data class Deduction(val prepaid: Int, val credit: Int) {

        fun total(): Int = prepaid + credit

        companion object {
            @JvmField
            val ZERO = Deduction(0, 0)
        }
    }

    /** @return total spendable NX Cash (Prepaid + Credit) on [account] */
    @JvmStatic
    fun available(account: Account?): Long {
        if (account == null) {
            return 0L
        }
        return Math.max(0, account.getNxPrepaid()).toLong() + Math.max(0, account.getNxCredit())
    }

    /** @return whether [account] can cover [cost] NX Cash */
    @JvmStatic
    fun has(account: Account?, cost: Int): Boolean = cost <= 0 || available(account) >= cost

    /**
     * Deducts [cost] from [account] (caller must hold `account` lock), or returns null if short.
     *
     * Which pot pays first depends on the account's CASH_SHOP_PREFER_PREPAID setting; the rest comes from the other.
     * A deduction the account cannot cover is refused whole -- nothing is taken.
     */
    @JvmStatic
    fun deduct(account: Account?, cost: Int): Deduction? {
        if (cost <= 0) {
            return Deduction.ZERO
        }
        if (account == null) {
            return null
        }
        val prepaid = Math.max(0, account.getNxPrepaid())
        val credit = Math.max(0, account.getNxCredit())
        val prepaidFirst = ServerFeatures.forAccount(account)
            .on(ServerFeatures.Feature.CASH_SHOP_PREFER_PREPAID)
        val fromPrepaid = if (prepaidFirst) Math.min(cost, prepaid) else Math.max(0, cost - credit)
        val fromCredit = cost - fromPrepaid
        if (fromPrepaid > prepaid || fromCredit > credit) {
            return null
        }
        if (fromPrepaid > 0) {
            account.deductNXPrepaid(fromPrepaid)
        }
        if (fromCredit > 0) {
            account.deductNXCredit(fromCredit)
        }
        return Deduction(fromPrepaid, fromCredit)
    }

    /** Refunds a prior deduction back to [account] (caller must hold `account` lock). */
    @JvmStatic
    fun refund(account: Account?, deduction: Deduction?) {
        if (account == null || deduction == null) {
            return
        }
        if (deduction.prepaid > 0) {
            account.addNXPrepaid(deduction.prepaid)
        }
        if (deduction.credit > 0) {
            account.addNXCredit(deduction.credit)
        }
    }
}
