package net.swordie.ms.world.field.instance.instancehelper.quanah;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.BattlesimPacket;
import net.swordie.ms.connection.packet.NpcNoticePacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.life.mob.MobEnterTags;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** Quanah's Battlesim against GMS v272: the one run in the logs, Quanah World Bosses 22:00:23-22:03:31. */
public class BattlesimGoldenTest {

    /** 22:00:23.025: the run's 30-minute clock and its potions. */
    @Test
    public void theRunStartsWithItsClockAndPotions() {
        assertBytes("3C030208070000", FieldPacket.clock(ClockPacket.secondsClock(BattlesimInstanceHelper.RUN_SECONDS)));
        assertBytes("7C09D7E7C40405000000", BattlesimPacket.fieldSkillCount(BattlesimInstanceHelper.POTION_SKILL,
                BattlesimInstanceHelper.POTIONS));
    }

    /** 22:00:28.464 and 22:00:58.447: a floor to survive for 30 seconds, then survived. */
    @Test
    public void aFloorToSurviveHasItsTimer() {
        assertBytes("AA09030130750000", BattlesimPacket.objectiveTimer(true, BattlesimInstanceHelper.SURVIVE_MS));
        assertBytes("AA090300", BattlesimPacket.objectiveTimer(false, 0));
    }

    /** 22:00:58.447 and 22:01:13.747: a cleared floor stops the clock, the next floor starts it again. */
    @Test
    public void aClearPausesTheRunClock() {
        assertBytes("3C030701E50600003C000000", FieldPacket.clock(ClockPacket.pauseTimer(true, 1765,
                BattlesimInstanceHelper.CLEAR_PAUSE)));
        assertBytes("3C030700E506000000000000", FieldPacket.clock(ClockPacket.pauseTimer(false, 1765, 0)));
    }

    /** 22:00:58.447 and 22:02:57.026: I-BA's notice of the first and second clear. */
    @Test
    public void theClearNoticeAsGmsShowsIt() {
        assertBytes("A00200000000D5688C0000008813000034002362466C6F6F7220636C656172656421236B0D0A236932383333353739232042797465202B32300D0A4558503A202B31373530300000000000000000640000000000000000000000",
                NpcNoticePacket.show(new NpcNoticePacket.Notice(BattlesimInstanceHelper.I_BA, "",
                        BattlesimInstanceHelper.NOTICE_MS, BattlesimInstanceHelper.clearNotice(17500, 100), 0, false)));
        assertBytes("A00200000000D5688C000000881300003B002362466C6F6F7220636C656172656421236B0D0A236932383333353739232042797465202B32300D0A4558503A202B3138343030202831303525290000000000000000640000000000000000000000",
                NpcNoticePacket.show(new NpcNoticePacket.Notice(BattlesimInstanceHelper.I_BA, "",
                        BattlesimInstanceHelper.NOTICE_MS, BattlesimInstanceHelper.clearNotice(18400, 105), 0, false)));
    }

    /** 22:00:58.447: the clear effect and its sound. */
    @Test
    public void theClearEffectAndSound() {
        assertBytes("2E031727004566666563742F486967684D6F756E7461696E2E696D672F6566666563742F636C65617245666600000000FFFFFFFF",
                FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz("Effect/HighMountain.img/effect/clearEff", 0)));
        assertBytes("2E03072B00536F756E642F536F756E644566662E696D672F486967684D6F756E7461696E4566662F636C6561724566666400000000000000000000000000000000000000",
                FieldPacket.fieldEffect(FieldEffect.playSound(BattlesimInstanceHelper.CLEAR_SOUND, BattlesimInstanceHelper.CLEAR_SOUND_VOLUME)));
    }

    /** 22:00:58.447, 22:02:57.026 and 22:03:31.842: 17,500, then 105% and 110% of it, up to the next 100. */
    @Test
    public void eachClearGivesMoreInspectorExp() {
        assertEquals(17500, BattlesimInstanceHelper.clearExp(1));
        assertEquals(18400, BattlesimInstanceHelper.clearExp(2));
        assertEquals(19300, BattlesimInstanceHelper.clearExp(3));
        assertEquals(105, BattlesimInstanceHelper.clearPercent(2));
    }

    /** The maps of the run: a battle floor with its pool, the boss floor, the console's room, and the five-floor rule. */
    @Test
    public void theRunsMapsAreInTheTable() {
        assertEquals(BattlesimInstanceHelper.Kind.BATTLE, BattlesimInstanceHelper.row(693109500).kind());
        assertEquals(4, BattlesimInstanceHelper.row(693109500).pool().size());
        assertEquals(BattlesimInstanceHelper.Kind.BATTLE, BattlesimInstanceHelper.row(693110000).kind());
        assertEquals(BattlesimInstanceHelper.Kind.BOSS, BattlesimInstanceHelper.row(693111000).kind());
        assertEquals(BattlesimInstanceHelper.Kind.CONSOLE, BattlesimInstanceHelper.row(693125000).kind());
        assertEquals(true, BattlesimInstanceHelper.isField(693110506));
        assertEquals(false, BattlesimInstanceHelper.isField(BattlesimInstanceHelper.HOLOGRAM_ROOM));
        assertEquals("QuanahDungeon_", MobEnterTags.forField(693109500));
        assertEquals("QuanahDungeon_", MobEnterTags.forField(693111000));
    }

    private static final String PERMANENT = "008005BB46E61702";
    /** GMS fills a bundle's 13-byte owner field with leftover bytes (00 00 00 17 2F 00 ...); ours is empty */
    private static final String NO_OWNER = "00".repeat(13);

    private static Item bundle(int itemId, InvType invType, int quantity) {
        Item item = new Item(itemId, -1, 0, FileTime.fromType(FileTime.Type.MAX_TIME), invType, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        return item;
    }

    private static String stored(int itemIdHex, int quantity) {
        return "0201" + "02" + String.format("%08X", Integer.reverseBytes(itemIdHex)) + "00" + PERMANENT + "FFFFFFFF" + "01"
                + String.format("%08X", Integer.reverseBytes(quantity)) + NO_OWNER + "0000" + "00" + "00000000";
    }

    /** 22:00:58.643: the first Quanah Crystal in the training-ground inventory (Use, the third group). */
    @Test
    public void theFirstCrystalInTheStorage() {
        assertBytes("A200" + "00000000" + "00000000" + "01000000" + stored(2833562, 1) + "00000000" + "00000000"
                + "00000000", WvsContext.bossRewardStorage(List.of(bundle(2833562, InvType.CONSUME, 1))));
    }

    /** 22:01:01.579: three crystals and a Nodestone in Use, two Sol Erda Fragments (stacked) in Etc. */
    @Test
    public void theStorageGroupsItsItemsByTab() {
        assertBytes("A200" + "00000000" + "00000000" + "02000000" + stored(2833562, 3) + stored(2435719, 1)
                        + "01000000" + stored(4009548, 2) + "00000000" + "00000000",
                WvsContext.bossRewardStorage(List.of(bundle(2833562, InvType.CONSUME, 3),
                        bundle(4009548, InvType.ETC, 2), bundle(2435719, InvType.CONSUME, 1))));
    }

    /** 22:37:52.138: I-BA's window after a lost run starts with the empty storage. */
    @Test
    public void theWindowsStorageIsEmptyAfterALostRun() {
        assertBytes("A200" + "00000000".repeat(6), WvsContext.emptyBossRewardStorage());
    }

    /** 22:00:58.611: a Byte used as it is picked up (GMS has the pickup request's tick and 1 where ours has 0s). */
    @Test
    public void aByteIsUsedAsItIsPickedUp() {
        assertBytes("B500" + "00" + "00000000" + "00" + "02" + "AB3C2B00" + "0000000000000000",
                WvsContext.message(MessagePacket.usedOnPickupMessage(BattlesimInstanceHelper.BYTE_ITEM)));
    }

    /** 22:03:43.502: I-BA's notice of the Program chosen (Broken Heart, code 32). */
    @Test
    public void theProgramObtainedNotice() {
        assertBytes("A00200000000D5688C000000B80B00002D0050726F6772616D206F627461696E65640D0A23733830303133323835232023622371383030313332383523236B0000000000000000640000000000000000000000",
                NpcNoticePacket.show(new NpcNoticePacket.Notice(BattlesimInstanceHelper.I_BA, "",
                        BattlesimInstanceHelper.SHORT_NOTICE_MS, BattlesimInstanceHelper.programNotice(80013285), 0, false)));
    }

    /** 22:01:13.747: encounter 5 takes 15 Bytes as the console's room is entered. */
    @Test
    public void theTheftNotice() {
        assertBytes("A00200000000D5688C000000B80B000032002372536F6D656F6E652073746F6C6520796F757220427974657321236B0D0A236932383333353739232042797465202D31350000000000000000640000000000000000000000",
                NpcNoticePacket.show(new NpcNoticePacket.Notice(BattlesimInstanceHelper.I_BA, "",
                        BattlesimInstanceHelper.SHORT_NOTICE_MS, BattlesimInstanceHelper.theftNotice(15), 0, false)));
    }

    /** 22:01:22.935: the chase chosen: 25 Bytes back, a tenth of max HP lost. */
    @Test
    public void theReclaimNotice() {
        assertBytes("A00200000000D5688C00000088130000390023624279746573207265636C61696D656421236B0D0A237248502081C2C8D2313025236B0D0A236932383333353739232042797465202B32350000000000000000640000000000000000000000",
                NpcNoticePacket.show(new NpcNoticePacket.Notice(BattlesimInstanceHelper.I_BA, "",
                        BattlesimInstanceHelper.NOTICE_MS, BattlesimInstanceHelper.choiceNotice(
                                new BattlesimPrograms.Choice(9, 25, 10, "Bytes reclaimed!")), 0, false)));
    }

    /** 22:00:23.025: the Battlesim's bar entering the lobby, all 70 skills, byte for byte (3,881 bytes). */
    @Test
    public void theLobbySkillBar() throws Exception {
        String gms = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
                BattlesimGoldenTest.class.getResource("/battlesim/skill-bar-lobby.hex").toURI()))).trim();
        assertBytes(gms, BattlesimPacket.skillBar(BattlesimInstanceHelper.LOADOUT_BAR,
                BattlesimInstanceHelper.LOADOUT_RECORD, BattlesimInstanceHelper.barSkills()));
    }

    /** 22:03:43.502: Broken Heart (80013285) shown on the bar once taken (GMS's update also carries the floor's effects). */
    @Test
    public void aProgramTakenIsShownOnTheBar() {
        assertBytes("77098B000000" + "01" + "00E5E7C40401" + "00".repeat(49) + "00",
                BattlesimPacket.skillBarRecords(BattlesimInstanceHelper.LOADOUT_BAR,
                        List.of(BattlesimInstanceHelper.barSkill(80013285).shown())));
    }

    /** 21:59:59.573: no bar. */
    @Test
    public void noSkillBar() {
        assertBytes("740900000000", BattlesimPacket.skillBar(BattlesimPacket.NO_BAR, 0, List.of()));
    }
}
