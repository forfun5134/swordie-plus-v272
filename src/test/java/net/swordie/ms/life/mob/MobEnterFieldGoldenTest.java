package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.Map;
import java.util.function.Function;

import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/** A monster entering the field as GMS sends it: the stat mask every monster carries, and the stat block only some templates get. */
public class MobEnterFieldGoldenTest {

    private static final int EXPIRY_TICK_MS = 500;
    private static final String OPCODE = "B906";

    private record Entry(int template, int objectId, int x, int y, byte moveAction, int foothold, long hp, int expiry) {
    }

    private static String packet(Entry e, ForcedMobStat stat, int controllerId, byte appearType,
                                 Function<Mob, OutPacket> writer) {
        Mob mob = spy(new Mob(e.template()));
        MobInfo info = mock(MobInfo.class);
        Field field = mock(Field.class);
        if (controllerId != 0) {
            Char controller = mock(Char.class);
            when(controller.getId()).thenReturn(controllerId);
            when(field.getLifeToControllers()).thenReturn(Map.of(mob, controller));
        }
        Foothold fh = mock(Foothold.class);
        when(fh.getId()).thenReturn(e.foothold());
        doReturn(info).when(mob).getMobInfo();
        doReturn(field).when(mob).getField();
        mob.setObjectId(e.objectId());
        mob.setPosition(new Position(e.x(), e.y()));
        mob.setMoveAction(e.moveAction());
        mob.setCurFoodhold(fh);
        mob.setHomeFoothold(fh);
        mob.setAppearType(appearType);
        mob.setHp(e.hp());
        mob.setEliteGrade(-1);
        mob.setAfterAttack(-1);
        mob.setCurrentAction(0);
        if (stat != null) {
            mob.setForcedMobStat(stat);
        }
        try (MockedStatic<Util> util = mockStatic(Util.class, CALLS_REAL_METHODS)) {
            util.when(Util::getCurrentTime).thenReturn(-e.expiry() * EXPIRY_TICK_MS);
            return PacketBytes.hex(writer.apply(mob)).replace(" ", "");
        }
    }

    private static final Entry V272_MONSTER = new Entry(9800188, 4121795, 538, -780, (byte) 2, 45, 46056000L, 23245);
    private static final String V272_FROM_CALC_INDEX_TO_CONTROLLER = "01FC899500" + "00"
            + "0000C0FF" + "00000000" + "00000000" + "FFFF3F08" + "00000080"
            + "00".repeat(48) + "CD5A" + "00".repeat(39) + "CD5A" + "00".repeat(112) + "CD5A" + "00".repeat(12)
            + "1A02F4FC" + "02" + "2D00" + "2D00" + "00" + "FF" + "FF" + "64000000" + "40C2BE0200000000" + "00000000"
            + "00000000" + "00000000" + "00000000" + "00000000" + "FFFFFFFF" + "00000000" + "FFFFFFFF" + "00" + "00" + "00"
            + "00000000" + "64000000" + "FFFFFFFF" + "00".repeat(46);
    private static final String V272_AFTER_CONTROLLER = "00".repeat(14);
    private static final String V272_ENTER_HEAD = "B906" + "00";
    private static final String V272_ENTER_NAME = "0A006D5061726B343037305F";
    private static final String EMPTY_NAME = "0000";
    private static final String V272_OBJECT_ID = "C3E43E00";
    private static final byte ALREADY_THERE = -1;
    private static final byte REGEN = -2;
    private static final int LEVEL_WITHOUT_STAT_BLOCK = 230;

    /** GMS sends this monster without the stat block. */
    private static ForcedMobStat withoutStatBlock() {
        ForcedMobStat stat = new ForcedMobStat();
        stat.setLevel(LEVEL_WITHOUT_STAT_BLOCK);
        return stat;
    }

    /** GMS v272, a Monster Park monster shown to the player: all but the map's name before the object id, which we leave empty. */
    @Test
    public void monsterEntersAsGmsV272() {
        String gms = V272_ENTER_HEAD + V272_ENTER_NAME + V272_OBJECT_ID + V272_FROM_CALC_INDEX_TO_CONTROLLER
                + "00000000" + V272_AFTER_CONTROLLER;
        String ours = packet(V272_MONSTER, withoutStatBlock(), 0, ALREADY_THERE, mob -> MobPool.enterField(mob, false));
        Assert.assertEquals(gms.replace(V272_ENTER_NAME, EMPTY_NAME), ours);
    }

    /** GMS v272, the same monster handed to the player to control. */
    @Test
    public void controllerChangeMatchesGmsV272() {
        String gms = "C506" + "01" + V272_OBJECT_ID + V272_FROM_CALC_INDEX_TO_CONTROLLER + "4DF3C600"
                + V272_AFTER_CONTROLLER;
        Assert.assertEquals(gms, packet(V272_MONSTER, withoutStatBlock(), 0x00C6F34D, ALREADY_THERE,
                mob -> MobPool.changeController(mob, false, true)));
    }

    /** GMS v272, gms-1111-v272-1111-night 2356 Channel 1 00:39:07.220: a level-above-190 monster (Pink Bean's map), no stat block. */
    @Test
    public void monster8820022EntersWithoutStats() {
        Assert.assertEquals(OPCODE + HEX_8820022, packet(new Entry(8820022, 9605779, 5, -42, (byte) 4, 35, 15L, -8224),
                withoutStatBlock(), 0, ALREADY_THERE, mob -> MobPool.enterField(mob, false)));
    }

    /** GMS v272, gms-1111-v272-1111-night 2356 Channel 1 00:05:37.191: a test-room monster, no stat block. */
    @Test
    public void monster9300474EntersWithoutStats() {
        Assert.assertEquals(OPCODE + HEX_9300474, packet(new Entry(9300474, 9216032, 289, 0, (byte) 2, 4, 1350000L, -4204),
                withoutStatBlock(), 0, ALREADY_THERE, mob -> MobPool.enterField(mob, false)));
    }

    /** GMS v272, gms-1111-v272-1111-night 2234 Channel 1 23:40:31.297: a Balrog map monster with its stat block. */
    @Test
    public void monster8230010EntersWithItsStats() {
        ForcedMobStat stat = new ForcedMobStat();
        stat.setMaxHP(870000L);
        stat.setMaxMP(3000);
        stat.setExp(4740L);
        stat.setPad(1541);
        stat.setMad(1529);
        stat.setPdr(12);
        stat.setMdr(12);
        stat.setAcc(360);
        stat.setEva(97);
        stat.setPushed(1500L);
        stat.setSpeed(0);
        stat.setLevel(111);
        Assert.assertEquals(OPCODE + HEX_8230010, packet(new Entry(8230010, 9801662, 1727, 365, (byte) 4, 33, 870000L, -1155),
                stat, 0, ALREADY_THERE, mob -> MobPool.enterField(mob, false)));
    }

    /**
     * GMS sends the stat block with every elite (32 of 32 elite enters in the GMS logs), knock-back 2,100,000,000 and
     * speed 140 (31 of 32); Kanna Create.txt 10:02:40.674, 3501004, from the template id to the level.
     */
    @Test
    public void eliteEntersWithItsStatsAtAnyLevel() {
        ForcedMobStat stat = new ForcedMobStat();
        stat.setMaxHP(34200L);
        stat.setMaxMP(1900);
        stat.setExp(864L);
        stat.setPad(200);
        stat.setMad(194);
        stat.setPdr(10);
        stat.setMdr(10);
        stat.setAcc(63);
        stat.setEva(6);
        stat.setPushed(100);
        stat.setLevel(40);
        Mob mob = new Mob(3501004);
        mob.setForcedMobStat(stat);
        mob.setEliteGrade(0);
        String hex = PacketBytes.hex(MobPool.enterField(mob, true)).replace(" ", "");
        String gms = "CC6B3500 01 9885000000000000 6C070000 6003000000000000 C8000000 C2000000 0A000000 0A000000"
                + " 3F000000 06000000 00752B7D 8C000000 28000000 00000000 00";
        Assert.assertTrue(hex, hex.contains(gms.replace(" ", "")));
        stat.setLevel(230);
        Assert.assertTrue(PacketBytes.hex(MobPool.enterField(mob, true)).replace(" ", "").contains("CC6B350001"));
    }

    /** GMS v272, gms-1111-v272-1111-night 2234 Channel 1 22:57:59.611: the Explorer spirit enters with its map's name first. */
    @Test
    public void storyMonsterEntersWithItsMapTag() {
        String gmsHead = "B906" + "00" + "0D006C657468655F73746F7279345F" + "E1138C00" + "01" + "76EB8300";
        String ours = packet(new Entry(8645494, 0x008C13E1, 150, 1, (byte) 2, 163, 20000L, 0), withoutStatBlock(), 0,
                ALREADY_THERE, mob -> {
                    mob.setEnterTag(MobEnterTags.forField(993299780));
                    return MobPool.enterField(mob, false);
                });
        Assert.assertTrue(ours, ours.startsWith(gmsHead));
        Assert.assertEquals("", MobEnterTags.forField(100000000));
    }

    /** GMS v272, gms-1112-v272-friend1112 Lethe up to 250 20:25:22.532: a field monster the client aims at its controller (the flag after the footholds). */
    @Test
    public void monster8644712EntersAimedAtItsController() {
        Assert.assertTrue(MobEnterTags.targetsController(8644712));
        Assert.assertEquals(OPCODE + HEX_8644712, packet(new Entry(8644712, 15526689, -265, 206, (byte) 2, 7, 622956400L, -12279),
                withoutStatBlock(), 0x00C6F34D, REGEN, mob -> MobPool.enterField(mob, false)));
    }

    /** GMS v272, gms-1111-v272-1111-night 2234 Channel 1 23:26:05.734: an Easy Balrog part, its map's name first, the flag clear. */
    @Test
    public void boss8830013EntersWithItsMapTag() {
        Assert.assertFalse(MobEnterTags.targetsController(8830013));
        Assert.assertEquals(OPCODE + HEX_8830013, packet(new Entry(8830013, 9584357, 400, 235, (byte) 4, 3, 1L, 576),
                withoutStatBlock(), 0x00C71368, ALREADY_THERE, mob -> {
                    mob.setEnterTag(MobEnterTags.forField(105100400));
                    return MobPool.enterField(mob, false);
                }));
    }

    /** GMS v272, gms-1111-v272-1111-night 2356 Channel 1 00:14:03.248: a monster summoned in World Inside the Hat, with its stats. */
    @Test
    public void summoned9834328EntersWithItsStatsAndMapTag() {
        ForcedMobStat stat = new ForcedMobStat();
        stat.setMaxHP(510000L);
        stat.setMaxMP(16000);
        stat.setExp(700508L);
        stat.setPad(5400);
        stat.setMad(5328);
        stat.setPdr(10);
        stat.setMdr(10);
        stat.setAcc(640);
        stat.setEva(180);
        stat.setPushed(5000L);
        stat.setSpeed(0);
        stat.setLevel(161);
        Assert.assertEquals(OPCODE + HEX_9834328, packet(new Entry(9834328, 9316974, -100, 2, (byte) 2, 2, 510000L, -5216),
                stat, 0x00C71368, REGEN, mob -> {
                    mob.setEnterTag(MobEnterTags.forField(993236800));
                    return MobPool.enterField(mob, false);
                }));
    }

    @Test
    public void unlistedTemplatesEnterWithStatsBelowLevel190() {
        ForcedMobStat low = new ForcedMobStat();
        low.setLevel(150);
        ForcedMobStat high = new ForcedMobStat();
        high.setLevel(230);
        Assert.assertTrue(low.sentOnEnter(1));
        Assert.assertFalse(high.sentOnEnter(1));
    }

    private static final String HEX_8820022 = "000000939292000136958600000000C0FF0000000000000000FFFF3F08000000800000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000E0DF0000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000E0DF0000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000E0DF000000000000000000000000"
            + "0500D6FF042300230000FFFF640000000F000000000000000000000000000000000000000000000000000000FFFFFFFF0000"
            + "0000FFFFFFFF0000000000000064000000FFFFFFFF0000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000";
    private static final String HEX_9300474 = "00000020A08C0001FAE98D00000000C0FF0000000000000000FFFF3F08000000800000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000094EF0000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000094EF0000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000000000094EF000000000000000000000000"
            + "21010000020400040000FFFF6400000070991400000000000000000000000000000000000000000000000000FFFFFFFF0000"
            + "0000FFFFFFFF0000000000000064000000FFFFFFFF0000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000";
    private static final String HEX_8230010 = "000000BE8F9500017A947D000170460D0000000000B80B0000841200000000000005060000F90500000C0000000C00000068"
            + "01000061000000DC050000000000006F00000000000000000000C0FF0000000000000000FFFF3F0800000080000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000007DFB000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000007DFB000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000007DFB00"
            + "0000000000000000000000BF066D01042100210000FFFF6400000070460D0000000000000000000000000000000000000000"
            + "0000000000FFFFFFFF00000000FFFFFFFF0000000000000064000000FFFFFFFF000000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000";
    private static final String HEX_8644712 = "00000021EBEC000168E88300000000C0FF0000000000000000FFFF3F08000000800000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000009D00000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000009D00000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000000000009D0000000000000000000000000"
            + "F7FECE00020700070001FEFF64000000708F2125000000000000000000000000000000000000000000000000FFFFFFFF0000"
            + "0000FFFFFFFF0000000000000064000000FFFFFFFF0000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000004DF3C6000000000000000000000000000000";
    private static final String HEX_8830013 = "000A00456173795F42616C6F67E53E9200013DBC8600000000C0FF0000000000000000FFFF3F080000008000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000400200000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000400200000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000040020000"
            + "000000000000000000009001EB00040300030000FFFF64000000010000000000000000000000000000000000000000000000"
            + "00000000FFFFFFFF00000000FFFFFFFF0000000000000064000000FFFFFFFF00000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000006813C7000000000000000000000000000000";
    private static final String HEX_9834328 = "000E003230323374657261426C696E6B5F6E2A8E0001580F96000130C8070000000000803E00005CB00A0000000000181500"
            + "00D01400000A0000000A00000080020000B40000008813000000000000A100000000000000000000C0FF0000000000000000"
            + "FFFF3F0800000080000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000A0EB000000000000000000000000000000000000000000000000000000000000000000000000000000A0EB00"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000A0EB0000000000000000000000009CFF0200020200020000FEFF6400000030C807000000000000"
            + "00000000000000000000000000000000000000FFFFFFFF00000000FFFFFFFF0000000000000064000000FFFFFFFF00000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000006813C70000000000"
            + "00000000000000000000";
}
