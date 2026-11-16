package net.swordie.ms.handlers.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Claw Mastery and Gun Mastery add their y to a full stack of stars or bullets (String.wz: "Throwing Stars: +#y"). */
public class ShopChargeMaxTest {

    private static final int SUBI = 2070000;
    private static final int BULLET = 2330000;
    private static final int CLAW_MASTERY = 4100000;
    private static final int GUN_MASTERY = 5200000;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static int learned(Char chr, int skillId) {
        int max = SkillData.getSkillInfoById(skillId).getMaxLevel();
        chr.addSkill(skillId, max, max);
        return SkillData.getSkillInfoById(skillId).getValue(SkillStat.y, max);
    }

    @Test
    public void masteryAddsItsChargesToTheStack() {
        GameDataAssume.skills();
        Char chr = WorldTestUtil.player(WorldType.Normal);
        var subi = ItemData.getItemInfoByID(SUBI);
        var bullet = ItemData.getItemInfoByID(BULLET);
        assertEquals(subi.getSlotMax(), ShopModule.chargeMax(chr, SUBI, subi));

        int stars = learned(chr, CLAW_MASTERY);
        assertTrue(stars > 0);
        assertEquals(subi.getSlotMax() + stars, ShopModule.chargeMax(chr, SUBI, subi));
        assertEquals(bullet.getSlotMax(), ShopModule.chargeMax(chr, BULLET, bullet));

        int ammo = learned(chr, GUN_MASTERY);
        assertEquals(bullet.getSlotMax() + ammo, ShopModule.chargeMax(chr, BULLET, bullet));
    }
}
