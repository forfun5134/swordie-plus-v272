package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SecondAtomInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Rect;
import org.junit.Assert;
import org.junit.Test;

/**
 * Sol Janus: Dawn's three skills (500001002-500001004) each wait out their own cooldown: the client casts the next one
 * while the first is on cooldown, so sharing one cooldown refused the 2nd and 3rd spirit. The values below are the
 * v272 Skill.wz ones (50000.img 500001001-500001004).
 */
public class SolJanusDawnTest {

    @Test
    public void eachDawnHasItsOwnCooldown() {
        for (int dawn : new int[]{HexaSkillHandler.SOL_JANUS_DAWN, HexaSkillHandler.SOL_JANUS_DAWN_2,
                HexaSkillHandler.SOL_JANUS_DAWN_3}) {
            Assert.assertEquals(dawn, SkillConstants.getCorrectCooltimeSkillID(dawn));
        }
    }

    @Test
    public void theLevelSetsHowManyRingsStayOut() {
        GameDataAssume.skills();
        SkillInfo dawn = SkillData.getSkillInfoById(HexaSkillHandler.SOL_JANUS_DAWN);
        int[][] ringsByLevel = {{1, 1}, {9, 1}, {10, 2}, {19, 2}, {20, 3}, {30, 3}};
        for (int[] row : ringsByLevel) {
            Assert.assertEquals("Sol Janus level " + row[0], row[1], HexaSkillHandler.maxDawns(dawn, row[0]));
        }
    }

    @Test
    public void aRingLastsItsLevelsTime() {
        GameDataAssume.skills();
        int[][] secondsByLevel = {{1, 60}, {9, 60}, {10, 70}, {20, 80}, {30, 120}};
        for (int dawnId : new int[]{HexaSkillHandler.SOL_JANUS_DAWN, HexaSkillHandler.SOL_JANUS_DAWN_2,
                HexaSkillHandler.SOL_JANUS_DAWN_3}) {
            SkillInfo dawn = SkillData.getSkillInfoById(dawnId);
            for (int[] row : secondsByLevel) {
                Assert.assertEquals(dawnId + " level " + row[0], row[1], dawn.getValue(SkillStat.time, row[0]));
            }
        }
    }

    @Test
    public void duskReadsItsVolleyFromTheSkillData() {
        GameDataAssume.skills();
        SkillInfo dusk = SkillData.getSkillInfoById(HexaSkillHandler.SOL_JANUS_DUSK);
        Assert.assertEquals(9, dusk.getValue(SkillStat.bulletCount, 1));
        Assert.assertEquals(10, dusk.getValue(SkillStat.bulletCount, 15));
        Assert.assertEquals(11, dusk.getValue(SkillStat.bulletCount, 30));
        Assert.assertEquals(100, dusk.getValue(SkillStat.hpCon, 30));
        Assert.assertEquals(3, dusk.getValue(SkillStat.cooltime, 30));
        Rect area = dusk.getRects().get(0);
        Assert.assertEquals("-600,-600,600,400",
                area.getLeft() + "," + area.getTop() + "," + area.getRight() + "," + area.getBottom());
        SecondAtomInfo crystal = dusk.getSecondAtomInfos().get(0);
        Assert.assertEquals("57,0,240,0,4000,1", crystal.getDataIndex() + "," + crystal.getCreateDelay() + ","
                + crystal.getEnableDelay() + "," + crystal.getRotate() + "," + crystal.getExpire() + ","
                + crystal.getAttackableCount());
    }
}
