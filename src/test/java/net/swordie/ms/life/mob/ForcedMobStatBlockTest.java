package net.swordie.ms.life.mob;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.Assert;
import org.junit.Test;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/** The MOB_ENTER_FIELD stat block (v272 reader 0x14403ac00) as GMS v272 sends it, its last byte included. */
public class ForcedMobStatBlockTest {

    private static ForcedMobStat stat(long maxHP, long maxMP, long exp, int pad, int mad, int acc, int eva,
                                      long pushed, int speed, int level) {
        ForcedMobStat s = new ForcedMobStat();
        s.setMaxHP(maxHP);
        s.setMaxMP(maxMP);
        s.setExp(exp);
        s.setPad(pad);
        s.setMad(mad);
        s.setPdr(10);
        s.setMdr(10);
        s.setAcc(acc);
        s.setEva(eva);
        s.setPushed(pushed);
        s.setSpeed(speed);
        s.setLevel(level);
        return s;
    }

    private static String encode(ForcedMobStat s, ForcedMobStat template) {
        OutPacket out = new OutPacket();
        s.encode(out, template);
        return PacketBytes.hex(out).replace(" ", "");
    }

    /** 2026-11-11 2234 Channel 1 22:36:53.935: monster 1210102 with its Mob.wz stats (level 10, 125 HP) ends with 1. */
    @Test
    public void templateStatsEndWithOne() {
        ForcedMobStat wz = stat(125, 10, 17, 41, 35, 10, 0, 10, 0, 10);
        Assert.assertEquals("7D00000000000000" + "0A000000" + "1100000000000000" + "29000000" + "23000000"
                + "0A000000" + "0A000000" + "0A000000" + "00000000" + "0A000000" + "00000000" + "0A000000"
                + "00000000" + "01", encode(wz.deepCopy(), wz));
    }

    /** 22:50:14.174: monster 3501000 sent at level 46 with 2520 HP (Mob.wz level 30, 1800 HP) ends with 0. */
    @Test
    public void scaledStatsEndWithZero() {
        ForcedMobStat wz = stat(1800, 120, 86, 137, 130, 40, 3, 150, -30, 30);
        ForcedMobStat scaled = stat(2520, 600, 88, 236, 230, 63, 13, 350, 0, 46);
        Assert.assertEquals("D809000000000000" + "58020000" + "5800000000000000" + "EC000000" + "E6000000"
                + "0A000000" + "0A000000" + "3F000000" + "0D000000" + "5E010000" + "00000000" + "2E000000"
                + "00000000" + "00", encode(scaled, wz));
    }

    @Test
    public void noTemplateEndsWithZero() {
        Assert.assertTrue(encode(stat(125, 10, 17, 41, 35, 10, 0, 10, 0, 10), null).endsWith("00"));
    }

    /**
     * 2026-11-11 2234 Channel 1 22:36:54.364: the controller change of an Orange Mushroom with its Mob.wz stats, up to
     * the end of its stat block.
     */
    @Test
    public void controllerChangeCarriesTheTemplateByte() {
        ForcedMobStat wz = stat(125, 10, 17, 41, 35, 10, 0, 10, 0, 10);
        Mob mob = spy(new Mob(1210102));
        MobInfo info = mock(MobInfo.class);
        when(info.getForcedMobStat()).thenReturn(wz);
        Foothold fh = mock(Foothold.class);
        doReturn(info).when(mob).getMobInfo();
        doReturn(mock(Field.class)).when(mob).getField();
        mob.setObjectId(0x871C84);
        mob.setPosition(new Position(0, 0));
        mob.setCurFoodhold(fh);
        mob.setHomeFoothold(fh);
        mob.setEliteGrade(-1);
        mob.setForcedMobStat(wz.deepCopy());
        String head = "01" + "841C8700" + "01" + "F6761200" + "01";
        String block = "7D00000000000000" + "0A000000" + "1100000000000000" + "29000000" + "23000000" + "0A000000"
                + "0A000000" + "0A000000" + "00000000" + "0A000000" + "00000000" + "0A000000" + "00000000" + "01";
        String ours = PacketBytes.hex(MobPool.changeController(mob, false, true)).replace(" ", "").substring(4);
        Assert.assertEquals(head + block, ours.substring(0, (head + block).length()));
    }
}
