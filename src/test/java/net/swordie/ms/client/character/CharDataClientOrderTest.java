package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class CharDataClientOrderTest {

    private static final Path GMS = Path.of("src/test/resources/v272-chardata-gms.tsv");
    private static final Path GMS_V271 = Path.of("src/test/resources/v271-chardata-gms.tsv");
    private static final int HERO = 112;
    private static final int DEMON_SLAYER = 3112;
    private static final int BEAST_TAMER = 11212;
    private static final int ZERO = 10112;
    private static final int HAT = 1002000;
    private static final int ARCANE_SYMBOL = 1712001;
    private static final int ANDROID = 1662000;
    private static final int CASH_HAT = 1002186;
    private static final int POTION = 2000000;
    private static final int THROWING_STAR = 2070000;
    private static final int FAMILIAR_CARD = 2870000;
    private static final int POWER_CRYSTAL = 4001886;
    private static final int PET = 5000000;
    private static final int FOURTH_JOB_SKILL = 1121008;
    private static final int FIFTH_JOB_SKILL = 400011000;
    private static final int BEGINNER_SKILL = 1001;
    private static final int[] SHORT_SP_JOBS = {800, 900, 910, 11000, 11200, 11210, 11211, 11212, 13000, 13100, 13001, 13500};
    private static final int[] EXTENDED_SP_JOBS = {0, 100, 112, 434, 2218, 3112, 3612, 6512, 10112, 15512, 16412, 17212, 18212};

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
    public void gmsLoginPacketsReadToTheirExactEnd() throws IOException {
        int[] read = readGmsSamples(CharDataGrammar.load(), GMS);
        assertTrue("samples", read[0] >= 1);
        assertTrue("items in the samples", read[1] > 100);
    }

    @Test
    public void v271GmsLoginPacketsStillReadWithTheV271Grammar() throws IOException {
        int[] read = readGmsSamples(CharDataGrammar.load(CharDataGrammar.V271_FILE), GMS_V271);
        assertTrue("samples", read[0] >= 5);
        assertTrue("items in the samples", read[1] > 500);
    }

    @Test
    public void aV272GmsPacketDoesNotReadWithTheV271Grammar() throws IOException {
        CharDataGrammar old = CharDataGrammar.load(CharDataGrammar.V271_FILE);
        String[] cols = Files.readAllLines(GMS, StandardCharsets.UTF_8).stream()
                .filter(l -> !l.isEmpty() && !l.startsWith("#")).findFirst().orElseThrow().split("	");
        assertRejected(old, gunzip(cols[2]));
    }

    private static int[] readGmsSamples(CharDataGrammar grammar, Path samples) throws IOException {
        int packets = 0;
        int items = 0;
        for (String line : Files.readAllLines(samples, StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] cols = line.split("\t");
            byte[] data = gunzip(cols[2]);
            assertEquals(cols[0], Integer.parseInt(cols[1]), data.length);
            CharDataGrammar.Walk walk = grammar.walk(data);
            try {
                walk.setField();
            } catch (CharDataGrammar.Bad e) {
                fail(cols[0] + ": " + e.getMessage());
            }
            for (byte flag : walk.mask) {
                assertEquals(cols[0] + " sets every section flag", 1, flag);
            }
            items += walk.items;
            packets++;
        }
        return new int[]{packets, items};
    }

    @Test
    public void aCutOrPaddedGmsPacketIsRejected() throws IOException {
        CharDataGrammar grammar = CharDataGrammar.load();
        String[] cols = Files.readAllLines(GMS, StandardCharsets.UTF_8).stream()
                .filter(l -> !l.isEmpty() && !l.startsWith("#")).findFirst().orElseThrow().split("\t");
        byte[] data = gunzip(cols[2]);
        assertRejected(grammar, java.util.Arrays.copyOf(data, data.length - 1));
        assertRejected(grammar, java.util.Arrays.copyOf(data, data.length + 1));
    }

    @Test
    public void everySectionTheServerSendsIsInTheClientOrder() throws IOException {
        GameDataAssume.wz();
        CharDataGrammar grammar = CharDataGrammar.load();
        for (int job : new int[]{0, HERO, DEMON_SLAYER, BEAST_TAMER, ZERO}) {
            Char chr = player(job);
            OutPacket out = new OutPacket();
            CharEncoder.encodeV271Minimal(chr, out);
            walkOurs(grammar, out.getData(), "empty character of job " + job);
        }
    }

    @Test
    public void itemsSkillsAndPetsAreInTheClientOrder() throws IOException {
        GameDataAssume.wz();
        CharDataGrammar grammar = CharDataGrammar.load();
        Char chr = player(HERO);
        wear(chr, HAT, 1, false);
        wear(chr, CASH_HAT, 101, true);
        wear(chr, ARCANE_SYMBOL, 1600, false);
        wear(chr, ANDROID, 53, false);
        chr.getEquipInventory().getItems().add(equip(HAT, 1, false));
        chr.getEquipInventory().getItems().add(equip(ARCANE_SYMBOL, 2, false));
        chr.getDecInventory().getItems().add(equip(CASH_HAT, 1, true));
        chr.getConsumeInventory().getItems().add(bundle(POTION, 1, InvType.CONSUME));
        chr.getConsumeInventory().getItems().add(bundle(THROWING_STAR, 2, InvType.CONSUME));
        chr.getConsumeInventory().getItems().add(bundle(FAMILIAR_CARD, 3, InvType.CONSUME));
        chr.getEtcInventory().getItems().add(bundle(POWER_CRYSTAL, 1, InvType.ETC));
        chr.getCashInventory().getItems().add(pet());
        for (int id : new int[]{BEGINNER_SKILL, FOURTH_JOB_SKILL, FIFTH_JOB_SKILL}) {
            Skill skill = new Skill();
            skill.setSkillId(id);
            skill.setCurrentLevel(1);
            skill.setMasterLevel(10);
            chr.getSkills().add(skill);
        }
        OutPacket out = new OutPacket();
        CharEncoder.encodeV271Minimal(chr, out);
        CharDataGrammar.Walk walk = walkOurs(grammar, out.getData(), "character with items");
        assertEquals("items read", 12, walk.items);
        assertTrue("equips", walk.span("equips").end - walk.span("equips").start > 400);
        assertTrue("pet", walk.span("cash").end - walk.span("cash").start > 60);
    }

    @Test
    public void eachKindOfItemAloneIsInTheClientOrder() throws IOException {
        CharDataGrammar grammar = CharDataGrammar.load();
        Map<String, Item> kinds = new java.util.LinkedHashMap<>();
        kinds.put("equip", equip(HAT, 1, false));
        kinds.put("cash equip without a serial", equip(CASH_HAT, 1, true));
        Equip cashHat = equip(CASH_HAT, 1, true);
        cashHat.setId(CASH_HAT);
        kinds.put("cash equip", cashHat);
        kinds.put("symbol", equip(ARCANE_SYMBOL, 1, false));
        kinds.put("android", equip(ANDROID, 1, false));
        kinds.put("potion", bundle(POTION, 1, InvType.CONSUME));
        kinds.put("throwing star", bundle(THROWING_STAR, 1, InvType.CONSUME));
        kinds.put("familiar card", bundle(FAMILIAR_CARD, 1, InvType.CONSUME));
        kinds.put("power crystal", bundle(POWER_CRYSTAL, 1, InvType.ETC));
        kinds.put("pet", pet());
        for (Map.Entry<String, Item> kind : kinds.entrySet()) {
            OutPacket out = new OutPacket();
            kind.getValue().encode(out);
            try {
                grammar.readRule("item", out.getData());
            } catch (CharDataGrammar.Bad e) {
                fail(kind.getKey() + " (" + out.getData().length + " bytes): " + e.getMessage());
            }
        }
    }

    @Test
    public void theGrammarsJobSetsMatchTheServersRules() throws IOException {
        CharDataGrammar grammar = CharDataGrammar.load();
        long[][] shortSp = grammar.sets.get("$shortsp");
        for (int job : SHORT_SP_JOBS) {
            assertTrue("short SP job " + job, in(shortSp, job));
            assertFalse("server writes a short SP for " + job, JobConstants.isExtendSpJob(job));
        }
        for (int job : EXTENDED_SP_JOBS) {
            assertFalse("extended SP job " + job, in(shortSp, job));
            assertTrue("server writes extended SP for " + job, JobConstants.isExtendSpJob(job));
        }
        long[][] faceAcc = grammar.sets.get("$faceacc");
        for (int job = 0; job < 20000; job++) {
            boolean ours = JobConstants.isDemon(job) || JobConstants.isXenon(job) || JobConstants.isArk(job)
                    || JobConstants.isHoYoung(job);
            if (ours) {
                assertTrue("face accessory int for job " + job, in(faceAcc, job));
            }
        }
    }

    @Test
    public void everySectionFlagTheServerSetsHasASection() throws IOException {
        GameDataAssume.wz();
        CharDataGrammar grammar = CharDataGrammar.load();
        OutPacket out = new OutPacket();
        CharEncoder.encodeV271Minimal(player(HERO), out);
        byte[] data = out.getData();
        List<Integer> known = new ArrayList<>();
        for (CharDataGrammar.Section s : grammar.sections) {
            if (s.flags != null) {
                for (int f : s.flags) {
                    known.add(f);
                }
            }
        }
        for (int f = 0; f < CharDataGrammar.MASK_BYTES; f++) {
            if (data[f] != 0) {
                assertTrue("flag " + f + " is read by a section of the grammar", known.contains(f));
            }
        }
    }

    private static CharDataGrammar.Walk walkOurs(CharDataGrammar grammar, byte[] data, String what) {
        CharDataGrammar.Walk walk = grammar.walk(data);
        try {
            walk.characterData();
            walk.end();
        } catch (CharDataGrammar.Bad e) {
            StringBuilder spans = new StringBuilder();
            for (CharDataGrammar.Span s : walk.trace) {
                if (s.read) {
                    spans.append(' ').append(s.name).append('=').append(s.end - s.start);
                }
            }
            fail(what + ": " + e.getMessage() + " after" + spans);
        }
        return walk;
    }

    private static void assertRejected(CharDataGrammar grammar, byte[] data) {
        try {
            grammar.walk(data).setField();
        } catch (CharDataGrammar.Bad e) {
            return;
        }
        fail("a packet of the wrong size read clean");
    }

    private static boolean in(long[][] ranges, int value) {
        for (long[] r : ranges) {
            if (r[0] <= value && value <= r[1]) {
                return true;
            }
        }
        return false;
    }

    private static byte[] gunzip(String base64) throws IOException {
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(base64)))) {
            return in.readAllBytes();
        }
    }

    private static Equip equip(int itemId, int pos, boolean cash) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(itemId);
        equip.setCash(cash);
        equip.setBagIndex(pos);
        return equip;
    }

    private static void wear(Char chr, int itemId, int pos, boolean cash) {
        chr.getEquippedInventory().getItems().add(equip(itemId, pos, cash));
    }

    private static PetItem pet() {
        PetItem pet = new PetItem();
        pet.setType(Item.Type.PET);
        pet.setItemId(PET);
        pet.setId(PET);
        pet.setCash(true);
        pet.setQuantity(1);
        pet.setInvType(InvType.CASH);
        pet.setBagIndex(1);
        pet.setName("Pet");
        return pet;
    }

    private static Item bundle(int itemId, int pos, InvType type) {
        Item item = new Item();
        item.setType(Item.Type.ITEM);
        item.setItemId(itemId);
        item.setQuantity(1);
        item.setInvType(type);
        item.setBagIndex(pos);
        return item;
    }

    private static Char player(int job) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.getAvatarData().getCharacterStat().setName("OrderTest");
        chr.getAvatarData().getCharacterStat().setJob(job);
        if (JobConstants.isZero((short) job)) {
            chr.getAvatarData().setZeroInfo(new ZeroInfo());
        }
        chr.setAccount(new Account(201, WorldId.Bera.getVal()));
        return chr;
    }
}
