package net.swordie.ms.client.character;

import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.loaders.ArtifactData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Extreme Black Mage (#bug-reports: no Artifact mission, no medal on the boss window). Both modes spawn the Hard
 * Genesis Crux (8880518) as the reward box; broken in Extreme's reward map it counts as Extreme's crux (8880548), whose
 * boss window record (35383) and Artifact mission (149) the client and Etc.wz name.
 */
public class BlackMageClearCreditTest {

    private static final int HARD_REWARD_MAP = BossConstants.BLACK_MAGE_FIELDS[0][4];
    private static final int EXTREME_REWARD_MAP = BossConstants.BLACK_MAGE_FIELDS[1][4];
    private static final int HARD_CRUX = BossConstants.BLACK_MAGE_GENESIS_CRUX;
    private static final int EXTREME_CRUX = BossConstants.BLACK_MAGE_GENESIS_CRUX_EXTREME;
    private static final int HARD_RECORD = 3679, EXTREME_RECORD = 35383;
    private static final int HARD_MISSION = 142, EXTREME_MISSION = 149;

    @Test
    public void theCruxCountsForTheModeOfItsMap() {
        assertEquals(HARD_CRUX, BossConstants.clearCreditMob(HARD_CRUX, HARD_REWARD_MAP));
        assertEquals(EXTREME_CRUX, BossConstants.clearCreditMob(HARD_CRUX, EXTREME_REWARD_MAP));
        // anything else counts as itself
        assertEquals(HARD_CRUX, BossConstants.clearCreditMob(HARD_CRUX, 100000000));
        assertEquals(8880534, BossConstants.clearCreditMob(8880534, EXTREME_REWARD_MAP));
    }

    @Test
    public void eachModesCruxIsItsOwnBossWindowRecord() {
        GameDataAssume.wz();
        assertEquals(Integer.valueOf(HARD_RECORD),
                BossClearRecords.recordIds().get(BossConstants.clearCreditMob(HARD_CRUX, HARD_REWARD_MAP)));
        assertEquals(Integer.valueOf(EXTREME_RECORD),
                BossClearRecords.recordIds().get(BossConstants.clearCreditMob(HARD_CRUX, EXTREME_REWARD_MAP)));
    }

    @Test
    public void eachModesCruxIsItsOwnArtifactMission() {
        GameDataAssume.wz();
        assertEquals(List.of(HARD_MISSION), ArtifactData.getBossSpecialMissions(
                BossConstants.clearCreditMob(HARD_CRUX, HARD_REWARD_MAP)).stream().map(m -> m.id()).toList());
        assertEquals(List.of(EXTREME_MISSION), ArtifactData.getBossSpecialMissions(
                BossConstants.clearCreditMob(HARD_CRUX, EXTREME_REWARD_MAP)).stream().map(m -> m.id()).toList());
    }
}
