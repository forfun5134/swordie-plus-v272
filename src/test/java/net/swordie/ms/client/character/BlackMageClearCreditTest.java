package net.swordie.ms.client.character;

import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.loaders.ArtifactData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/** Both Black Mage modes spawn the Hard Genesis Crux; broken in an Extreme map it counts as Extreme's crux. */
public class BlackMageClearCreditTest {

    private static final int HARD_REWARD_MAP = BossConstants.BLACK_MAGE_FIELDS[0][4];
    private static final int EXTREME_REWARD_MAP = BossConstants.BLACK_MAGE_FIELDS[1][4];
    private static final int HARD_CRUX = BossConstants.BLACK_MAGE_GENESIS_CRUX;
    private static final int EXTREME_CRUX = BossConstants.BLACK_MAGE_GENESIS_CRUX_EXTREME;
    private static final int HARD_RECORD = 3679, EXTREME_RECORD = 35383;
    private static final int HARD_MISSION = 142, EXTREME_MISSION = 149;
    private static final String HARD_MILEAGE = "boss:26627", EXTREME_MILEAGE = "boss:26632";
    private static final int OTHER_MOB = 8880534, TOWN = 100000000;

    @Test
    public void theCruxCountsForTheModeOfItsMap() {
        assertEquals(HARD_CRUX, BossConstants.clearCreditMob(HARD_CRUX, HARD_REWARD_MAP));
        assertEquals(EXTREME_CRUX, BossConstants.clearCreditMob(HARD_CRUX, EXTREME_REWARD_MAP));
        assertEquals(HARD_CRUX, BossConstants.clearCreditMob(HARD_CRUX, TOWN));
        assertEquals(OTHER_MOB, BossConstants.clearCreditMob(OTHER_MOB, EXTREME_REWARD_MAP));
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

    @Test
    public void eachModesCruxIsItsOwnRewardPointClear() {
        assertEquals(BossConstants.clearCreditMob(HARD_CRUX, HARD_REWARD_MAP),
                RewardPointWallet.sources().get(HARD_MILEAGE).mobId());
        assertEquals(BossConstants.clearCreditMob(HARD_CRUX, EXTREME_REWARD_MAP),
                RewardPointWallet.sources().get(EXTREME_MILEAGE).mobId());
    }
}
