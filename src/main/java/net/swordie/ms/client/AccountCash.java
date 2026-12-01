package net.swordie.ms.client;

import net.swordie.ms.constants.ServerFeatures;

/**
 * Splits, deducts, and refunds account NX Cash (Prepaid and Credit) under {@code synchronized (account)}.
 */
public final class AccountCash {

    /** Breakdown of deducted NX Prepaid and NX Credit for rollback on downstream failure. */
    public record Deduction(int prepaid, int credit) {
        public static final Deduction ZERO = new Deduction(0, 0);

        public int total() {
            return prepaid + credit;
        }
    }

    private AccountCash() {
    }

    /** @return total spendable NX Cash (Prepaid + Credit) on {@code account} */
    public static long available(Account account) {
        if (account == null) {
            return 0L;
        }
        return (long) Math.max(0, account.getNxPrepaid()) + Math.max(0, account.getNxCredit());
    }

    /** @return whether {@code account} can cover {@code cost} NX Cash */
    public static boolean has(Account account, int cost) {
        return cost <= 0 || available(account) >= cost;
    }

    /** Deducts {@code cost} from {@code account} (caller must hold {@code account} lock), or returns null if short. */
    public static Deduction deduct(Account account, int cost) {
        if (cost <= 0) {
            return Deduction.ZERO;
        }
        if (account == null) {
            return null;
        }
        int prepaid = Math.max(0, account.getNxPrepaid());
        int credit = Math.max(0, account.getNxCredit());
        boolean prepaidFirst = ServerFeatures.forAccount(account)
                .on(ServerFeatures.Feature.CASH_SHOP_PREFER_PREPAID);
        int fromPrepaid = prepaidFirst ? Math.min(cost, prepaid) : Math.max(0, cost - credit);
        int fromCredit = cost - fromPrepaid;
        if (fromPrepaid > prepaid || fromCredit > credit) {
            return null;
        }
        if (fromPrepaid > 0) {
            account.deductNXPrepaid(fromPrepaid);
        }
        if (fromCredit > 0) {
            account.deductNXCredit(fromCredit);
        }
        return new Deduction(fromPrepaid, fromCredit);
    }

    /** Refunds a prior deduction back to {@code account} (caller must hold {@code account} lock). */
    public static void refund(Account account, Deduction deduction) {
        if (account == null || deduction == null) {
            return;
        }
        if (deduction.prepaid() > 0) {
            account.addNXPrepaid(deduction.prepaid());
        }
        if (deduction.credit() > 0) {
            account.addNXCredit(deduction.credit());
        }
    }
}
