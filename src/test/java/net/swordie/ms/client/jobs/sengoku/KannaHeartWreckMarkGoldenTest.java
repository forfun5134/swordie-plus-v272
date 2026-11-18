package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.life.mob.V271MobStat;
import net.swordie.ms.loaders.SkillData;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Heart-Wreck Talisman's mark as GMS sends it (session.txt 20:31:00.603, MOB_STAT_SET after the 20:31:00.535 attack
 * 42121023 at level 10, the same on both mobs hit): one n/r/t stat, n 20 (Skill.wz 4212.img 42121023 x = 10+x),
 * r 42121023, t 60 s (time 60) sent as 120 half-seconds. 271.5 sets mask bit 96 (fourth int 0x80000000); v272 reads it
 * one bit later, as every stat from bit 94 on (V272MobStatBitsTest), so the expected mask has 0x40000000. The
 * movement and calc-index tail is blanked.
 */
public class KannaHeartWreckMarkGoldenTest {

    private static final int OPCODE_CHARS = 4;
    private static final int TAIL_CHARS = 6;
    private static final int MOB_OID = 0x0058CD4A;
    private static final int LEVEL = 10;
    private static final int V272_BIT = 97;

    private Field offsets;
    private Object savedOffsets;

    @Before
    @SuppressWarnings("unchecked")
    public void heartWreckData() throws Exception {
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = offsets.get(null);
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }
        SkillInfo si = new SkillInfo();
        si.setSkillId(Kanna.HEART_WRECK_TALISMAN_ATTACK);
        si.setRootId(Kanna.HEART_WRECK_TALISMAN_ATTACK / 10000);
        si.setMaxLevel(LEVEL);
        si.getSkillStatInfo().put(SkillStat.x, "10+x");
        si.getSkillStatInfo().put(SkillStat.time, "60");
        SkillData.getSkillInfos().put(Kanna.HEART_WRECK_TALISMAN_ATTACK, si);
        testOffsets.put(Kanna.HEART_WRECK_TALISMAN_ATTACK, 0);
        offsets.set(null, testOffsets);
    }

    @After
    public void restore() throws Exception {
        offsets.set(null, savedOffsets);
        SkillData.getSkillInfos().remove(Kanna.HEART_WRECK_TALISMAN_ATTACK);
    }

    private static String blank(String hex) {
        return hex.substring(0, hex.length() - TAIL_CHARS);
    }

    @Test
    public void theMarkSitsOnV272BitNinetySeven() {
        Assert.assertEquals(V272_BIT, V271MobStat.bit(MobStat.KannaAddAttack));
    }

    @Test
    public void heartWreckMarkMatchesGms() {
        Option mark = Kanna.heartWreckMark(Kanna.HEART_WRECK_TALISMAN_ATTACK, LEVEL);
        Assert.assertNotNull(mark);
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(mob.getObjectId()).thenReturn(MOB_OID);
        mts.addStatOptions(MobStat.KannaAddAttack, mark);
        String gms = "4ACD5800" + "00000000" + "00000000" + "00000000" + "00000040" + "00000000"
                + "14000000" + "3FB78202" + "7800"
                + "000002";
        String actual = PacketBytes.hex(MobPool.statSet(mob, (short) 0)).replace(" ", "").substring(OPCODE_CHARS);
        Assert.assertEquals(blank(gms), blank(actual));
    }
}
