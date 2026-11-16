package net.swordie.ms.client.character;

import org.junit.Test;
import java.time.*;
import static org.junit.Assert.*;

public class RewardPointWalletTest {
    @Test public void currentBossDataAndPacificExpiryAreExact() {
        assertEquals(75,RewardPointWallet.sources().size());
        var zakum=RewardPointWallet.sources().get("boss:26430");
        assertEquals(30,zakum.amount());assertEquals(8800002,zakum.mobId());
        assertEquals(1000,RewardPointWallet.sources().get("boss:26627").amount());
        assertEquals(Instant.parse("2027-01-01T08:00:00Z").toEpochMilli(),
                RewardPointWallet.creditExpiry(Instant.parse("2026-11-05T20:00:00Z").toEpochMilli()));
        assertEquals(Instant.parse("2026-04-01T07:00:00Z").toEpochMilli(),
                RewardPointWallet.creditExpiry(Instant.parse("2026-03-01T07:59:59Z").toEpochMilli()));
    }
}
