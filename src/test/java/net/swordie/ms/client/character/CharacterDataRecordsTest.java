package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.client.character.items.DressUpInfo;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.ChosenSkill;
import net.swordie.ms.client.character.skills.StolenSkill;
import net.swordie.ms.client.soulcollection.BossSoulType;
import net.swordie.ms.client.soulcollection.SoulCollectionEntry;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** v271 CharacterData record sections (client 0x1407c9950), each against the bytes GMS sends. */
public class CharacterDataRecordsTest {
    @Rule public StandInDatabase database = new StandInDatabase();

    @Before
    public void bera() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    @Test
    public void zeroInfoAsGmsSendsItForANewZero() {
        // Zero Create 2 21:11:47.453, F40 after the F41 list
        byte[] gms = hex("ff ff 00 55 19 00 00 64 00 00 00 00 00 00 00 00 f7 92 00 00 2a 53 00 00 55 19 00 00 64 00 00 00"
                + " 00 00 00 00 00 00 00 00");
        ZeroInfo zeroInfo = new ZeroInfo();
        zeroInfo.setSubHP(6485);
        zeroInfo.setSubMHP(6485);
        zeroInfo.setSubMP(100);
        zeroInfo.setSubMMP(100);
        zeroInfo.setSubHair(37623);
        zeroInfo.setSubFace(21290);
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setZeroInfo(zeroInfo);
        OutPacket outPacket = new OutPacket();
        CharEncoder.encodeZeroInfoV271(chr, outPacket);
        assertArrayEquals(gms, outPacket.getData());
    }

    @Test
    public void accountRowAsGmsSendsIt() {
        // Angelic Buster 2 18:57:19.388: F41 = one row, the account id then -1
        byte[] gms = hex("01 00 00 00 c9 00 00 00 ff ff ff ff");
        OutPacket outPacket = new OutPacket();
        CharEncoder.encodeAccountRows(player(4110), outPacket);
        assertArrayEquals(gms, outPacket.getData());
    }

    @Test
    public void onlyZeroJobsCarryZeroInfo() {
        assertTrue(CharEncoder.readsZeroInfo(10000));
        assertTrue(CharEncoder.readsZeroInfo(10100));
        assertTrue(CharEncoder.readsZeroInfo(10112));
        assertFalse(CharEncoder.readsZeroInfo(10200));
        assertFalse(CharEncoder.readsZeroInfo(6512));
        assertFalse(CharEncoder.readsZeroInfo(1000));
    }

    @Test
    public void zeroInfoFollowsTheNxRecordsInTheCharacterData() {
        GameDataAssume.wz();
        Char chr = player(10112);
        ZeroInfo zeroInfo = new ZeroInfo();
        zeroInfo.setSubHP(6485);
        zeroInfo.setSubMHP(6485);
        zeroInfo.setSubHair(37623);
        chr.getAvatarData().setZeroInfo(zeroInfo);
        OutPacket zero = new OutPacket();
        CharEncoder.encodeZeroInfoV271(chr, zero);
        byte[] data = characterData(chr);
        int at = indexOf(data, concat(ACCOUNT_RECORD_GATES, zero.getData()), 0);
        assertTrue("ZeroInfo right after the NX records", at >= 0);
        assertEquals(-1, indexOf(data, concat(ACCOUNT_RECORD_GATES, zero.getData()), at + 1));
    }

    @Test
    public void teleportRockMapsAsGmsSendsThemWithNoneSaved() {
        // Zero Create 2 21:11:47.453 (and Hayato, Kanna, Angelic Buster logins): 41 x 999999999
        Char chr = new Char();
        OutPacket outPacket = new OutPacket();
        CharEncoder.encodeTeleportRockFieldsV271(chr, outPacket);
        byte[] gms = hex(String.join(" ", Collections.nCopies(41, "ff c9 9a 3b")));
        assertArrayEquals(gms, outPacket.getData());
    }

    @Test
    public void aSavedHyperTeleportRockMapGoesInTheLastList() {
        Char chr = new Char();
        chr.setHyperRockFields(new ArrayList<>(List.of(100000000)));
        OutPacket outPacket = new OutPacket();
        CharEncoder.encodeTeleportRockFieldsV271(chr, outPacket);
        byte[] data = outPacket.getData();
        assertEquals(41 * 4, data.length);
        assertArrayEquals(hex("00 e1 f5 05 ff c9 9a 3b"), Arrays.copyOfRange(data, 28 * 4, 30 * 4));
    }

    @Test
    public void teleportRockMapsComeRightBeforeTheFamiliars() {
        GameDataAssume.wz();
        Char chr = player(100);
        OutPacket rocks = new OutPacket();
        CharEncoder.encodeTeleportRockFieldsV271(chr, rocks);
        byte[] data = characterData(chr);
        int at = indexOf(data, concat(concat(RECORDS_BEFORE_ROCKS, rocks.getData()), FAMILIAR_BLOCK_FLAGS), 0);
        assertTrue("F10, F11 and F12 right before F85", at >= 0);
    }

    // F10: no minigame records; F11: no couple, friendship or marriage rings (all GMS samples)
    private static final byte[] RECORDS_BEFORE_ROCKS = hex("00 00 00 00 00 00 00 00");

    // F85: codex record, familiar list, badge pages, presets
    private static final byte[] FAMILIAR_BLOCK_FLAGS = hex("0f 00 00 00");

    @Test
    public void shopBuyLimitsComeAfterZeroInfoEmpty() {
        GameDataAssume.wz();
        Char chr = player(10112);
        chr.getAvatarData().setZeroInfo(new ZeroInfo());
        OutPacket zero = new OutPacket();
        CharEncoder.encodeZeroInfoV271(chr, zero);
        OutPacket limits = new OutPacket();
        CharEncoder.encodeShopBuyLimitsV271(limits);
        // 271 Hayato Login 12:10:33.801: F23, F52, F68 = 00 00 each for a character with no limited purchases
        assertArrayEquals(hex("00 00 00 00 00 00"), limits.getData());
        byte[] data = characterData(chr);
        assertTrue(indexOf(data, concat(concat(ACCOUNT_RECORD_GATES, zero.getData()), limits.getData()), 0) >= 0);
    }

    @Test
    public void phantomSkillListsAreEmptyForOtherJobsAsGmsSendsThem() {
        // 271 Hayato Login 12:10:33.801: F26 = 16 x 0, F25 = 5 x 0
        Char chr = player(4110);
        OutPacket outPacket = new OutPacket();
        CharEncoder.encodeStolenSkillsV271(chr, outPacket);
        CharEncoder.encodeChosenSkillsV271(chr, outPacket);
        assertArrayEquals(new byte[21 * 4], outPacket.getData());
    }

    @Test
    public void phantomStolenSkillsGoBySlotAndChosenOnesByTab() {
        Char chr = player(2412);
        chr.setStolenSkills(new HashSet<>(List.of(
                new StolenSkill(chr, 0, 1001005, 0, 20),
                new StolenSkill(chr, 0, 1101006, 4, 20))));
        chr.setChosenSkills(new HashSet<>(List.of(
                new ChosenSkill(chr, 0, 1101006, 2),
                new ChosenSkill(chr, 0, 1201007, 3))));
        OutPacket stolen = new OutPacket();
        CharEncoder.encodeStolenSkillsV271(chr, stolen);
        int[] slots = ints(stolen.getData());
        assertEquals(16, slots.length);
        assertEquals(1001005, slots[0]);
        assertEquals(1101006, slots[4]);
        assertEquals(0, slots[1]);
        OutPacket chosen = new OutPacket();
        CharEncoder.encodeChosenSkillsV271(chr, chosen);
        assertArrayEquals(new int[]{0, 1101006, 0, 0, 0}, ints(chosen.getData()));
    }

    @Test
    public void soulCollectionAsGmsSendsItWithNoSouls() {
        // 271 Hayato Login 12:10:33.801, Angelic Buster 19:08:38.380: F45 = 00 00 between F28 and F29
        Char chr = player(4110);
        chr.getAccount().setSoulCollectionEntries(new ArrayList<>());
        OutPacket outPacket = new OutPacket();
        CharEncoder.encodeSoulCollectionV271(chr, outPacket);
        assertArrayEquals(hex("00 00"), outPacket.getData());
        chr.getAccount().getSoulCollectionEntries().add(new SoulCollectionEntry(
                BossSoulType.VonLeon.getVal(), 3));
        outPacket = new OutPacket();
        CharEncoder.encodeSoulCollectionV271(chr, outPacket);
        assertArrayEquals(hex("01 00 01 00 00 00 03 00 00 00"), outPacket.getData());
    }

    @Test
    public void soulCollectionSitsBetweenTheAbilityPresetsAndHonor() {
        GameDataAssume.wz();
        Char chr = player(4110);
        chr.getAccount().setSoulCollectionEntries(new ArrayList<>());
        byte[] data = characterData(chr);
        // no Inner Ability lines in 3 presets, no souls, honor level 1, honor EXP 0
        byte[] tail = hex("00 00 00 00 00 00 00 00 01 00 00 00 00 00 00 00");
        int at = indexOf(data, concat(new byte[21 * 4], tail), 0);
        assertTrue("F26 F25, F28, F45, F29 in order", at >= 0);
    }

    @Test
    public void dressUpInfoAsGmsSendsItForAnAngelicBuster() {
        // Angelic Buster 19:08:38.380: F32 = face, hair, outfit, skin, 0, dressed up, 0
        byte[] gms = hex("b5 52 00 00 15 91 00 00 9b 0a 10 00 00 00 00 00 00 01 00 00 00 00");
        DressUpInfo info = new DressUpInfo();
        info.setFace(21173);
        info.setHair(37141);
        info.setClothe(1051291);
        info.setDressedUp(true);
        OutPacket outPacket = new OutPacket();
        info.encode(outPacket);
        assertArrayEquals(gms, outPacket.getData());
    }

    @Test
    public void angelicBusterDressesUpInTheDressUpSuit() {
        DressUpInfo info = BeautyModule.dressUpInfo(player(6512));
        assertEquals(1051291, info.getClothe());
        assertEquals(0, BeautyModule.dressUpInfo(player(4110)).getClothe());
    }

    @Test
    public void dressUpInfoFollowsHonorEmptyForOtherJobs() {
        GameDataAssume.wz();
        Char chr = player(4110);
        chr.getAccount().setSoulCollectionEntries(new ArrayList<>());
        byte[] data = characterData(chr);
        // 271 Hayato Login 12:10:33.801: honor (1, 0) then F32 = 22 zero bytes
        byte[] honorThenDressUp = concat(hex("01 00 00 00 00 00 00 00"), new byte[22]);
        assertTrue(indexOf(data, honorThenDressUp, 0) >= 0);
    }

    private static int[] ints(byte[] data) {
        ByteBuffer buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int[] out = new int[data.length / 4];
        for (int i = 0; i < out.length; i++) {
            out[i] = buffer.getInt();
        }
        return out;
    }

    // F78 gate, no ISN records, F37 gate, no NX records (no Daily Gift below its level)
    // the ISN and NX record gates with empty lists, then F41's row for account 201
    private static final byte[] ACCOUNT_RECORD_GATES = hex("01 00 00 00 00 01 00 00 00 00 01 00 00 00 c9 00 00 00 ff ff ff ff");

    static Char player(int job) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.getAvatarData().getCharacterStat().setName("CharData" + job);
        chr.getAvatarData().getCharacterStat().setJob(job);
        chr.setAccount(new Account(201, WorldId.Bera.getVal()));
        return chr;
    }

    static byte[] characterData(Char chr) {
        OutPacket outPacket = new OutPacket();
        CharEncoder.encodeV271Minimal(chr, outPacket);
        return outPacket.getData();
    }

    static byte[] concat(byte[] a, byte[] b) {
        byte[] out = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    static int indexOf(byte[] data, byte[] part, int from) {
        for (int i = from; i + part.length <= data.length; i++) {
            if (Arrays.equals(data, i, i + part.length, part, 0, part.length)) {
                return i;
            }
        }
        return -1;
    }

    static byte[] hex(String text) {
        String[] parts = text.trim().split(" +");
        byte[] out = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            out[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return out;
    }
}
