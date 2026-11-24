package net.swordie.ms.client.character;

import java.time.Instant;
import java.util.function.Supplier;

/** Lets tests outside this package move the burning clock (BurningModule.useClock is package-private). */
public final class BurningTestClock {
    private BurningTestClock() {
    }

    /** @return the clock it replaces */
    public static Supplier<Instant> use(Supplier<Instant> clock) {
        return BurningModule.useClock(clock);
    }

    /** Keeps the burn allowance ledger in memory. @return what puts the real ledger back */
    public static Runnable memoryAllowance() {
        BurnAllowance.Store real = BurnAllowance.useStore(new BurnAllowanceTest.MemoryStore());
        return () -> BurnAllowance.useStore(real);
    }
}
