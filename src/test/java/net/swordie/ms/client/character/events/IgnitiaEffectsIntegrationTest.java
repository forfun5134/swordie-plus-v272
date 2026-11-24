package net.swordie.ms.client.character.events;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.EventContext;
import org.junit.After;
import org.junit.Before;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static net.swordie.ms.client.character.events.ItemBurningFixture.HEROIC;
import static net.swordie.ms.client.character.events.ItemBurningFixture.INTERACTIVE;
import static net.swordie.ms.world.events.BurningEventTestProfile.*;
import static org.junit.Assert.*;

/**
 * Ignitia on the burning test schema: keys a stage gave, the lit body part, the excluded sets and slots, one
 * key per slot, the client's quest-ex record, the set count through the ordinary set-stat path, persistence across a
 * reload, the end with the equipment, and Zero's NPC route with its restoration.
 */
public class IgnitiaEffectsIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int FIRST_ID = 2_000_013_000;
    private static final int FIRST_INVENTORY = 2_000_014_000;
    private static final int RANGE = 999;
    private static final int USER = FIRST_ID;
    private static final int HERO = JobEnum.HERO.getJobId();
    private static final int ZERO = JobEnum.ZERO.getJobId();
    private static final int HAT = 1;
    private static final int PENDANT = 17;
    private static final int HORNTAIL_NECKLACE = 1122000;
    /** Zakum Helmet: a hat of no set */
    private static final int SETLESS_HAT = 1002357;
    private static final int ZERO_RANK = 7;
    private static final int LAPIS_SLOT = 10;
    /** the Ignitia set's one-piece attack (Etc.wz SetItemInfo 1112/Effect/1) */
    private static final int ONE_PIECE_ATTACK = 30;
    private static final String HAT_FLAG = "p1";
    private static final String WEAPON_FLAG = "p7";

    private ItemBurningFixture f;
    private Instant clock;

    @BeforeClass
    public static void needsGameData() {
        if (!Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "strings", "items.dat"))) {
            Assume.assumeTrue("No game data in " + ServerConstants.DAT_DIR + "", false);
        }
        EtcData.loadSetItemInfos(new File(ServerConstants.DAT_DIR, "setItemInfos.dat"), true);
    }

    @Before
    public void setUp() throws Exception {
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        f = new ItemBurningFixture(db, FIRST_ID, FIRST_INVENTORY, RANGE);
        f.schedule(BurningEventTestProfile.writeForMissions(folder.getRoot().toPath(), false));
    }

    @After
    public void tearDown() throws Exception {
        f.clear();
    }

    private IgnitiaEffects ignitia() {
        return new IgnitiaEffects(ItemBurningFixture::open, ItemBurningEquipment.NO_FAULTS, () -> clock,
                () -> f.profile);
    }

    private EventContext ctx(Char chr) {
        return f.context(chr, clock);
    }

    /** An enrolled character with its equipment and the two keys a stage gives, stored as a claim would leave them. */
    private Char keyed(Char chr) throws Exception {
        f.issued(chr, f.at());
        clock = f.at().plus(Duration.ofHours(1));
        Item keys = ItemBurningFixture.hold(chr, CHALLENGER_KEY, 1);
        keys.setQuantity(KEYS_PER_STAGE);
        ItemBurningFixture.save(keys);
        assertEquals(KEYS_PER_STAGE, keys(chr));
        return chr;
    }

    private Item key(Char chr) {
        return chr.getConsumeInventory().getItemByItemID(CHALLENGER_KEY);
    }

    private static int keys(Char chr) {
        return chr.getConsumeInventory().getItems().stream().filter(i -> i.getItemId() == CHALLENGER_KEY)
                .mapToInt(Item::getQuantity).sum();
    }

    private Equip wearNew(Char chr, int itemId, int slot) throws Exception {
        Equip e = (Equip) ItemBurningFixture.hold(chr, itemId, 1);
        ItemBurningFixture.wear(chr, e, slot);
        return e;
    }

    private static String flag(Char chr, String key) {
        Quest q = chr.getQuestManager().getQuestById(IGNITIA_RECORD);
        return q == null ? null : q.getProperty(key);
    }

    private static double attack(Char chr) {
        chr.getEquippedInventory().recalcBaseStats(chr);
        return chr.getEquippedInventory().getBaseStats().getOrDefault(BaseStat.pad, 0D);
    }

    @Test
    public void aKeyLightsTheWornItemsBodyPartAndTheSetCountsThroughTheOrdinaryPath() throws Exception {
        for (WorldId world : new WorldId[]{HEROIC, INTERACTIVE}) {
            Char chr = keyed(f.character(USER + world.getVal(), world, HERO, 280));
            Equip hat = wearNew(chr, SETLESS_HAT, HAT);
            double before = attack(chr);

            assertEquals(ActionResult.APPLIED, ignitia().applyNow(chr, ctx(chr), key(chr).getId(), hat.getId(), 0));

            assertEquals("one key used", KEYS_PER_STAGE - 1, keys(chr));
            assertEquals(KEYS_PER_STAGE - 1, db.scalar("SELECT SUM(quantity) FROM items WHERE itemId = "
                    + CHALLENGER_KEY + " AND inventoryid = " + chr.getConsumeInventory().getId()));
            assertEquals(Set.of(HAT), chr.getItemBurning().ignitia(f.run.id()));
            assertEquals("1", flag(chr, "start"));
            assertEquals("the client's season (Etc.wz GL_ItemBurningChallenge)", "2606", flag(chr, "season"));
            assertEquals("1", flag(chr, HAT_FLAG));
            assertNull(flag(chr, WEAPON_FLAG));
            assertEquals(IGNITIA_SET, IgnitiaEffects.setFor(chr, hat, 0));
            assertEquals("the Ignitia set's one-piece effect", before + ONE_PIECE_ATTACK, attack(chr), 0.001);
        }
    }

    @Test
    public void excludedSetsSlotsOutsideTheTableAndALitSlotKeepTheKey() throws Exception {
        Char chr = keyed(f.character(USER, HEROIC, HERO, 280));
        Equip challengerHat = (Equip) chr.getEquipInventory().getItems().stream()
                .filter(i -> ItemConstants.getBodyPartFromItem(i.getItemId(), 0) == HAT).findFirst().orElseThrow();
        ItemBurningFixture.wear(chr, challengerHat, HAT);

        assertEquals("a Challenger piece takes no Ignitia", ActionResult.INELIGIBLE,
                ignitia().applyNow(chr, ctx(chr), key(chr).getId(), challengerHat.getId(), 0));
        assertEquals("the Challenger hat counts toward its own set", challengerHat.getInfo().getSetItemID(),
                IgnitiaEffects.setFor(chr, challengerHat, challengerHat.getInfo().getSetItemID()));
        Equip pendant = wearNew(chr, HORNTAIL_NECKLACE, PENDANT);
        assertEquals("a pendant slot takes no key", ActionResult.INELIGIBLE,
                ignitia().applyNow(chr, ctx(chr), key(chr).getId(), pendant.getId(), 0));
        assertEquals(KEYS_PER_STAGE, keys(chr));

        chr.getEquippedInventory().removeItem(challengerHat, false);
        Equip hat = wearNew(chr, SETLESS_HAT, HAT);
        assertEquals(ActionResult.APPLIED, ignitia().applyNow(chr, ctx(chr), key(chr).getId(), hat.getId(), 0));
        assertEquals("the slot is lit already", ActionResult.ALREADY_APPLIED,
                ignitia().applyNow(chr, ctx(chr), key(chr).getId(), hat.getId(), 0));
        assertEquals(KEYS_PER_STAGE - 1, keys(chr));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.KEYS_TABLE));
    }

    @Test
    public void theLitSlotSurvivesAReloadAndEndsWithTheEquipment() throws Exception {
        Char chr = keyed(f.character(USER, HEROIC, HERO, 280));
        Equip hat = wearNew(chr, SETLESS_HAT, HAT);
        assertEquals(ActionResult.APPLIED, ignitia().applyNow(chr, ctx(chr), key(chr).getId(), hat.getId(), 0));

        ItemBurningProgress reloaded = new ItemBurningProgress(chr.getId());
        assertEquals("the ledger is the record", Set.of(HAT), reloaded.ignitia(f.run.id()));
        chr.getQuestManager().getQuests().remove(IGNITIA_RECORD);
        IgnitiaEffects.project(chr, f.profile, false);
        assertEquals("written again at entry", "1", flag(chr, HAT_FLAG));

        f.equipment(() -> f.itemsExpire.plusSeconds(1)).expireNow(chr, f.itemsExpire.plusSeconds(1));
        assertNull("the flag goes with the equipment", flag(chr, HAT_FLAG));
        assertNull(flag(chr, "start"));
        assertEquals(0, IgnitiaEffects.setFor(chr, hat, 0));
    }

    @Test
    public void equipmentThatExpiredOfflineTakesTheIgnitiaEffectAtTheNextLogin() throws Exception {
        Char chr = keyed(f.character(USER, INTERACTIVE, HERO, 280));
        Equip hat = wearNew(chr, SETLESS_HAT, HAT);
        double without = attack(chr);
        assertEquals(ActionResult.APPLIED, ignitia().applyNow(chr, ctx(chr), key(chr).getId(), hat.getId(), 0));
        assertEquals(without + ONE_PIECE_ATTACK, attack(chr), 0.001);

        // the run's equipment expiry passes while the character is offline: its next login reads the committed state
        Instant login = f.itemsExpire.plus(Duration.ofHours(2));
        chr.getItemBurning().forget();
        f.equipment(() -> login).enter(chr);

        assertEquals(List.of(List.of("EXPIRED")), rows("SELECT state FROM " + ItemBurningProgress.PROGRESS_TABLE));
        assertNull("the effect ends with the equipment, not the key's own 120 days", flag(chr, HAT_FLAG));
        assertNull(flag(chr, "start"));
        assertEquals(0, IgnitiaEffects.setFor(chr, hat, 0));
        assertEquals("the set effect is gone", without, attack(chr), 0.001);
    }

    /** a Challenger hat v272's 11-stage Item Burning Plus gives (challenger-gear.tsv row 1, set 1015) */
    private static final int V272_CHALLENGER_HAT = 1006531;

    @Test
    public void v272BoxPieceInALitSlotKeepsItsOwnSet() throws Exception {
        Char chr = keyed(f.character(USER, INTERACTIVE, HERO, 280));
        Equip hat = wearNew(chr, SETLESS_HAT, HAT);
        assertEquals(ActionResult.APPLIED, ignitia().applyNow(chr, ctx(chr), key(chr).getId(), hat.getId(), 0));
        chr.getEquippedInventory().removeItem(hat, false);
        Equip v272 = wearNew(chr, V272_CHALLENGER_HAT, HAT);
        assertFalse(ItemBurningEquipment.isBound(v272));
        int own = v272.getInfo().getSetItemID();
        assertEquals("the Challenger sets are excluded", own, IgnitiaEffects.setFor(chr, v272, own));
    }

    private List<List<Object>> rows(String sql) throws Exception {
        try (var con = db.open()) {
            return HeroicTestDatabase.rows(con, sql);
        }
    }

    private Char zero() throws Exception {
        Char chr = f.character(USER, HEROIC, ZERO, 280);
        chr.getAvatarData().setZeroAvatarLook(new AvatarLook(true));
        chr.getQuestManager().getQuests().put(ZERO_PREREQUISITE_QUEST,
                new Quest(ZERO_PREREQUISITE_QUEST, QuestStatus.Completed));
        for (int[] w : new int[][]{{ItemConstants.SHARP_SHADOW + ZERO_RANK, ItemBurningProfile.WEAPON_SLOT},
                {ItemConstants.MASSIVE_SHADOW + ZERO_RANK, LAPIS_SLOT}}) {
            Equip weapon = (Equip) ItemData.getItemDeepCopy(w[0]);
            weapon.setInventory(chr.getEquippedInventory());
            weapon.setBagIndex(w[1]);
            weapon.assignId();
            ItemBurningFixture.save(weapon);
            chr.getEquippedInventory().addItem(weapon);
        }
        return chr;
    }

    @Test
    public void zerosWeaponTakesIgnitiaOnlyThroughItsNpcAndTheNpcRestoresIt() throws Exception {
        Char chr = keyed(zero());
        Equip lazuli = (Equip) chr.getEquippedInventory().getItemBySlot(ItemBurningProfile.WEAPON_SLOT);

        assertEquals("the key refuses Zero's weapons", ActionResult.INELIGIBLE,
                ignitia().applyNow(chr, ctx(chr), key(chr).getId(), lazuli.getId(), 0));
        assertEquals("no NPC in the shipped data", ActionResult.INELIGIBLE,
                ignitia().applyZeroNow(chr, ctx(chr), ZERO_IGNITIA_NPC));

        BurningEventData withNpc = BurningEventTestProfile.writeForMissions(folder.newFolder("npc").toPath(), true);
        EventContext npcCtx = new EventContext(f.run, withNpc, ctx(chr).track(), chr.getUserId(), chr.getId(),
                HEROIC.getVal(), clock);
        IgnitiaEffects viaNpc = new IgnitiaEffects(ItemBurningFixture::open, ItemBurningEquipment.NO_FAULTS,
                () -> clock, () -> withNpc);
        assertEquals("another NPC", ActionResult.INELIGIBLE, viaNpc.applyZeroNow(chr, npcCtx, ZERO_IGNITIA_NPC + 1));
        assertEquals("no offer without the NPC", IgnitiaEffects.ZeroOffer.NONE,
                ignitia().zeroOfferNow(chr, ctx(chr), ZERO_IGNITIA_NPC));
        assertEquals("no offer at another NPC", IgnitiaEffects.ZeroOffer.NONE,
                viaNpc.zeroOfferNow(chr, npcCtx, ZERO_IGNITIA_NPC + 1));
        assertEquals(IgnitiaEffects.ZeroOffer.APPLY, viaNpc.zeroOfferNow(chr, npcCtx, ZERO_IGNITIA_NPC));
        assertEquals(KEYS_PER_STAGE, keys(chr));
        assertEquals(ActionResult.APPLIED, viaNpc.applyZeroNow(chr, npcCtx, ZERO_IGNITIA_NPC));
        assertEquals("lit: the NPC offers the restore", IgnitiaEffects.ZeroOffer.RESTORE,
                viaNpc.zeroOfferNow(chr, npcCtx, ZERO_IGNITIA_NPC));
        assertEquals(KEYS_PER_STAGE - 1, keys(chr));
        assertEquals("1", flag(chr, WEAPON_FLAG));
        assertEquals(IGNITIA_SET, IgnitiaEffects.setFor(chr, lazuli, 0));

        chr.getQuestManager().getQuests().remove(IGNITIA_RECORD);
        IgnitiaEffects.restore(chr);
        assertEquals("the NPC writes the record again from the ledger", "1", flag(chr, WEAPON_FLAG));
    }

    @Test
    public void theNpcOffersZerosIgnitiaToNoOneElse() throws Exception {
        BurningEventData withNpc = BurningEventTestProfile.writeForMissions(folder.newFolder("npc").toPath(), true);
        IgnitiaEffects viaNpc = new IgnitiaEffects(ItemBurningFixture::open, ItemBurningEquipment.NO_FAULTS,
                () -> clock, () -> withNpc);
        // another login: one character per login takes part in a run
        Char hero = keyed(f.character(USER + 1, HEROIC, HERO, 280));
        EventContext heroCtx = new EventContext(f.run, withNpc, ctx(hero).track(), hero.getUserId(), hero.getId(),
                HEROIC.getVal(), clock);
        assertEquals("not a Zero", IgnitiaEffects.ZeroOffer.NONE, viaNpc.zeroOfferNow(hero, heroCtx, ZERO_IGNITIA_NPC));

        Char chr = zero();
        f.issued(chr, f.at());
        EventContext npcCtx = new EventContext(f.run, withNpc, ctx(chr).track(), chr.getUserId(), chr.getId(),
                HEROIC.getVal(), clock);
        assertEquals("a Zero without a key", IgnitiaEffects.ZeroOffer.NONE,
                viaNpc.zeroOfferNow(chr, npcCtx, ZERO_IGNITIA_NPC));
    }
}
