package net.swordie.ms.life.mob;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.Assert;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Mob.encodeInit against GMS v271 MOB_ENTER_FIELD packets: the bytes from CMob::Init's first field (the position) to
 * the end, with the v272 end after the controller. The controller's character id is replaced with a test id.
 */
public class MobInitGoldenTest {

    private static final int CONTROLLER_ID = 42;
    /** No elite block, shooting move, lists, buffer, name, attack block, gauge or id list. */
    private static final String TAIL_BEFORE_CONTROLLER = "FFFFFFFF 00 00000000 00000000 00 0000 00000000 00 00"
            + " 00000000 00000000 00000000 00000000 00000000 00000000 00000000";
    /** v272: a long follows the controller (every GMS v272 monster entry has these 14 zero bytes after the id). */
    private static final String CONTROLLER_AND_END = "2A000000 0000000000000000 00000000 0000";

    /** head: position, move action, footholds, a 0 byte and the appear type. */
    private static String expected(String head, String hp) {
        return head + " FF 64000000 " + hp
                + " 00000000 00000000 00000000 00000000 00000000 FFFFFFFF 00000000 FFFFFFFF 00 00 00 00000000"
                + " 64000000 " + TAIL_BEFORE_CONTROLLER + " " + CONTROLLER_AND_END;
    }

    /** A mob with MobInfo.toMob's init defaults (toMob itself reads drops from the database). */
    private static Mob freshMob(int templateId) {
        Mob mob = new Mob(templateId);
        mob.setAppearType(MobAppearType.REGEN);
        mob.setAfterAttack(-1);
        mob.setCurrentAction(0);
        mob.setEliteGrade(-1);
        return mob;
    }

    private static String encode(int templateId, int x, int y, int moveAction, int fh, byte appearType, long hp) {
        Mob mob = freshMob(templateId);
        mob.setPosition(new Position(x, y));
        mob.setMoveAction((byte) moveAction);
        mob.setCurFoodhold(new Foothold(fh, 0, 0));
        mob.setHomeFoothold(new Foothold(fh, 0, 0));
        mob.setAppearType(appearType);
        mob.setHp(hp);
        OutPacket out = new OutPacket();
        mob.encodeInit(out, new MobInfo(templateId), CONTROLLER_ID);
        return PacketBytes.hex(out).replace(" ", "");
    }

    private static void check(String expectedHex, String actual) {
        Assert.assertEquals(expectedHex.replaceAll("\\s+", "").toUpperCase(), actual);
    }

    @Test
    public void shroom() {
        check(expected("DE01 1301 02 3C00 3C00 00 FE", "1900000000000000"),
                encode(120100, 478, 275, 2, 60, MobAppearType.REGEN, 25));
    }

    @Test
    public void redSnail() {
        check(expected("8400 0302 02 1700 1700 00 FE", "3200000000000000"),
                encode(130101, 132, 515, 2, 23, MobAppearType.REGEN, 50));
    }

    @Test
    public void snail() {
        check(expected("ECFD C302 02 2000 2000 00 FE", "0F00000000000000"),
                encode(100100, -532, 707, 2, 32, MobAppearType.REGEN, 15));
    }

    @Test
    public void orangeMushroom() {
        check(expected("2206 C9FF 02 4000 4000 00 FE", "7D00000000000000"),
                encode(1210102, 1570, -55, 2, 64, MobAppearType.REGEN, 125));
    }

    @Test
    public void crimsonBalrog() {
        check(expected("9001 EB00 04 0300 0300 00 FF", "009F240000000000"),
                encode(8830007, 400, 235, 4, 3, MobAppearType.NORMAL, 2_400_000));
    }

    /** The second int is the size percent: a buffed-channel mob is drawn bigger, its HP bar stays whole. */
    @Test
    public void scaleIsTheSecondInt() {
        Mob mob = freshMob(120100);
        mob.setPosition(new Position(0, 0));
        mob.setCurFoodhold(new Foothold(1, 0, 0));
        mob.setHomeFoothold(new Foothold(1, 0, 0));
        mob.setHp(25);
        mob.setScale(120);
        OutPacket out = new OutPacket();
        mob.encodeInit(out, new MobInfo(120100), CONTROLLER_ID);
        String hex = PacketBytes.hex(out).replace(" ", "");
        // position 4, move action 1, footholds 4, byte 1, appear 1, team 1: then the max HP percent
        Assert.assertEquals("64000000", hex.substring(24, 32));
        Assert.assertTrue(hex.contains("FFFFFFFF 00 00 00 00000000".replace(" ", "") + "78000000" + "FFFFFFFF"));
    }

    /**
     * An elite from GMS (Kanna Create log, 3501004 at 551,7): size 200, grade 0, one skill (135 level 7), elite type 1.
     * Checked from the size to the end; the bytes before it depend on the mob, not on it being an elite.
     */
    @Test
    public void elite() {
        Mob mob = freshMob(3501004);
        mob.setPosition(new Position(551, 7));
        mob.setCurFoodhold(new Foothold(14, 0, 0));
        mob.setHomeFoothold(new Foothold(14, 0, 0));
        mob.setHp(34200);
        mob.setScale(GameConstants.ELITE_MOB_SCALE);
        mob.setEliteGrade(0);
        mob.addEliteSkill(135, 7);
        mob.setEliteType(1);
        OutPacket out = new OutPacket();
        mob.encodeInit(out, new MobInfo(3501004), CONTROLLER_ID);
        String hex = PacketBytes.hex(out).replace(" ", "");
        String gms = "C8000000 00000000 01000000 87000000 07000000 01000000"
                + " 00 00000000 00000000 00 0000 00000000 00 00 00000000 00000000 00000000 00000000 00000000 00000000"
                + " 00000000 " + CONTROLLER_AND_END;
        Assert.assertTrue(hex, hex.endsWith(gms.replace(" ", "")));
    }

    /**
     * GMS sends the foothold the mob stands on with its position (2209 of 2209 MOB_ENTER_FIELDs in the gms-1107 and
     * gms-1108 Kanna logs have the x on that foothold); a mob that walked off its spawn foothold, or the elite made
     * from it, was sent with the spawn one. A 0 from a move in the air keeps the last foothold.
     */
    @Test
    public void enterSendsTheFootholdTheMobStandsOn() {
        FieldInfo info = mock(FieldInfo.class);
        when(info.getFootholdById(7)).thenReturn(new Foothold(7, 0, 0, 630, 1785, 720, 1785, 58, 4, 0));
        Field field = mock(Field.class);
        when(field.getInfo()).thenReturn(info);
        Mob mob = freshMob(130100);
        mob.setPosition(new Position(643, 1785));
        mob.setCurFoodhold(new Foothold(4, 0, 0));
        mob.setHomeFoothold(new Foothold(4, 0, 0));
        mob.setHp(42);
        mob.setField(field);
        mob.setFh(7);
        mob.setFh(0);
        OutPacket out = new OutPacket();
        mob.encodeInit(out, new MobInfo(130100), CONTROLLER_ID);
        // position 4, move action 1, then the current and the home foothold
        Assert.assertEquals("0700" + "0400", PacketBytes.hex(out).replace(" ", "").substring(10, 18));
    }

    /**
     * An info/ex boss on 272 (First Adversary Easy 8881701, GMS 272 End Bosses.txt 18:36:16.333, 436 bytes): the ex
     * block after the controller's end, then the int 272 reads after its record flag (every ex mob in the 272 logs).
     */
    @Test
    public void exBossEndsWithThe272Int() {
        Mob mob = freshMob(8881701);
        mob.setPosition(new Position(0, 0));
        mob.setCurFoodhold(new Foothold(1, 0, 0));
        mob.setHomeFoothold(new Foothold(1, 0, 0));
        mob.setHp(1);
        MobInfo info = new MobInfo(8881701);
        info.setEx(true);
        OutPacket out = new OutPacket();
        mob.encodeInit(out, info, CONTROLLER_ID);
        String hex = PacketBytes.hex(out).replace(" ", "");
        String gms = "FFFFFFFF00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                + "2A000000" + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000";
        Assert.assertTrue(hex, hex.endsWith(gms));
        Assert.assertTrue(hex, hex.endsWith(TAIL_BEFORE_CONTROLLER.replace(" ", "")
                + CONTROLLER_AND_END.replace(" ", "") + "00".repeat(27)));
    }

    /**
     * A boss with HP gauge layers carries them after the attack block (Qiongqi, 46,000 layers: 271 Akechi Normal
     * 18:00:57.232 and Bosses 20261023 17:18:59.456 end in 01000000 B0B30000, four 0 ints, an empty list, the controller).
     */
    @Test
    public void gaugeLayers() {
        Mob mob = freshMob(8880900);
        mob.setPosition(new Position(0, 0));
        mob.setCurFoodhold(new Foothold(1, 0, 0));
        mob.setHomeFoothold(new Foothold(1, 0, 0));
        mob.setHp(1);
        OutPacket out = new OutPacket();
        mob.encodeInit(out, new MobInfo(8880900), CONTROLLER_ID);
        String hex = PacketBytes.hex(out).replace(" ", "");
        Assert.assertTrue(hex, hex.endsWith(("01000000 B0B30000 00000000 00000000 00000000 00000000 00000000 "
                + CONTROLLER_AND_END).replace(" ", "")));
    }
}
