package net.swordie.ms.client.character;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.commands.PlayerCommands;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.ApiRequestHandler;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.settings.WorldFeatureService;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.sql.Connection;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static net.swordie.ms.world.settings.WorldFeatureSaveIntegrationTest.*;
import static org.junit.Assert.*;

/**
 * Bera (Interactive) and Kronos (Heroic) on one server: each character plays by its own world's menus, burn allowance
 * and rewards, before it has a map and in the game, also while both worlds are busy at once. Saving a world's
 * settings, a whole preset included, never touches what a character earned, and a character that logs in again plays
 * by what was saved.
 */
public class WorldCharacterSettingsTest {
    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    private static final int USER = FIXTURE_ACCOUNT + 1;
    private static final int BERA_ACCOUNT = FIXTURE_ACCOUNT + 1;
    private static final int KRONOS_ACCOUNT = FIXTURE_ACCOUNT + 2;
    private static final int BERA_CHARACTER = FIXTURE_CHARACTER + 1;
    private static final int KRONOS_CHARACTER = FIXTURE_CHARACTER + 2;
    private static final int KRONOS_QUESTS = FIXTURE_CHARACTER + 2;
    private static final int KRONOS_ETC = FIXTURE_CHARACTER + 2;
    private static final long NOW = Instant.parse("2026-11-06T02:00:00Z").toEpochMilli(); // 18:00 Pacific: Golden Time
    private static final int LEVEL = 200;
    private static final long KILL_EXP = 1_000;
    private static final long RESTED_POOL = 1_000_000;
    private static final long START_MESOS = 75_000_000_000L;
    private static final int KRONOS_LEAF_KEEP = 70;
    private static final String ACTOR = "admin";
    private static final String NEW_LOGIN = "slotTestNew";

    private static final Map<Feature, Object> BERA_SETTINGS = Map.of(REMOTE_SELL, true, BURNING, true,
            BURNING_FREE_HYPER, 3, BURNING_FREE_BEYOND, 2, RESTED_EXP, true, GOLDEN_LEAVES, false);
    private static final Map<Feature, Object> KRONOS_SETTINGS = Map.of(REMOTE_SELL, false,
            BURNING, true, BURNING_FREE_HYPER, 1, BURNING_FREE_BEYOND, 0, RESTED_EXP, false, GOLDEN_LEAVES, true,
            GOLDEN_LEAF_KEEP, KRONOS_LEAF_KEEP);

    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private File worlds;
    private WorldFeatureService service;
    private double previousMesoRate;
    private ItemInfo previousLeaf;
    private final List<EmbeddedChannel> channels = new ArrayList<>();

    @Before
    public void twoRunningWorlds() throws Exception {
        worlds = prepareWorlds(db, folder);
        service = runningServer();
        save(BERA, BERA_SETTINGS);
        save(KRONOS, KRONOS_SETTINGS);
        previousMesoRate = ServerRates.get(ServerRates.Rate.MESO);
        ServerRates.putActive(ServerRates.Rate.MESO, 2);
        db.migrate("V254_Heroic_Economic_Transactions.sql", "V265_Heroic_Ursus_Rewards.sql");
        clearCharacters();
        // the burn ledger (coin_rewards): both accounts counted, and Bera's already used one of its free Hyper Burns
        String ever = SwordieCoinRewards.EVER;
        db.sql("INSERT INTO coin_rewards (accid, kind, rkey, period, amount) VALUES (" + BERA_ACCOUNT
                + ", 'burn_seeded', 'seed', '" + ever + "', 1), (" + BERA_ACCOUNT + ", 'burn_used', 'hyper_free', '"
                + ever + "', 1), (" + KRONOS_ACCOUNT + ", 'burn_seeded', 'seed', '" + ever + "', 1)");
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC));
        ItemInfo leaf = new ItemInfo();
        leaf.setItemId(GoldenLeafModule.LEAF);
        leaf.setInvType(InvType.ETC);
        leaf.setSlotMax(9999);
        previousLeaf = ItemData.items.put(leaf.getItemId(), leaf);
    }

    @After
    public void restore() throws Exception {
        channels.forEach(EmbeddedChannel::finishAndReleaseAll);
        if (previousLeaf == null) {
            ItemData.items.remove(GoldenLeafModule.LEAF);
        } else {
            ItemData.items.put(GoldenLeafModule.LEAF, previousLeaf);
        }
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        ServerRates.putActive(ServerRates.Rate.MESO, previousMesoRate);
        FeatureOverrides.clear();
        clearCharacters();
        clearWorlds(db);
    }

    @Test
    public void twoWorldsKeepProgressionIndependent() throws Exception {
        GameDataAssume.wz();
        Char preFieldBera = bera();
        Char preFieldKronos = kronos();
        Char bera = inGame(bera(), WorldId.Bera);
        Char kronos = inGame(kronos(), WorldId.Kronos);

        Map<Feature, Object> beraValues = service.state(BERA).runtime().values();
        assertEquals(beraValues, ServerFeatures.forCharacter(preFieldBera).values());
        assertEquals(beraValues, ServerFeatures.forCharacter(bera).values());
        assertEquals(service.state(KRONOS).runtime().values(), ServerFeatures.forCharacter(preFieldKronos).values());
        assertEquals(service.state(KRONOS).runtime().values(), ServerFeatures.forCharacter(kronos).values());

        // menus, commands and burn allowances: the same answer before and after entering a map
        for (Char chr : List.of(preFieldBera, bera)) {
            assertEquals(beraAnswers(), answers(chr));
        }
        for (Char chr : List.of(preFieldKronos, kronos)) {
            assertEquals(kronosAnswers(), answers(chr));
        }
        List<Set<List<Object>>> seen = interleaved(preFieldBera, kronos);
        assertEquals("every answer Bera's character got while Kronos's asked", Set.of(beraAnswers()), seen.get(0));
        assertEquals("every answer Kronos's character got while Bera's asked", Set.of(kronosAnswers()), seen.get(1));

        // rewards: a kill's rested EXP bonus follows each world's rested_exp; the Heroic payout combines the shared
        // meso rate with Kronos's own Golden Leaf keep
        long killExp = KILL_EXP;
        long expectedInteractiveReward = Math.min(RESTED_POOL, killExp);
        long interactiveReward = NewPlayerModule.getKillBonus(preFieldBera, killExp, null);
        assertEquals(expectedInteractiveReward, interactiveReward);
        assertEquals("Kronos has rested EXP off: no bonus, and its pool is kept", 0,
                NewPlayerModule.getKillBonus(kronos, killExp, null));
        assertEquals(RESTED_POOL, NewPlayerModule.getRestedPool(kronos));

        assertEquals(UrsusRewards.Result.PAID, UrsusRewards.recordClear(kronos, UUID.randomUUID(), 0, NOW));
        long quote = UrsusRewards.quote(LEVEL, 0, true, ServerRates.get(ServerRates.Rate.MESO));
        long total = START_MESOS + quote;
        long leaves = (total - KRONOS_LEAF_KEEP * GoldenLeafModule.LEAF_MESOS) / GoldenLeafModule.LEAF_MESOS;
        List<Long> expectedHeroicReward = List.of(total - leaves * GoldenLeafModule.LEAF_MESOS, leaves);
        List<Long> heroicReward = List.of(kronos.getMoney(), (long) kronos.getEtcInventory().getQuantity(GoldenLeafModule.LEAF));
        assertEquals(expectedHeroicReward, heroicReward);

        // a preset saved over each world: everything earned stays as it is
        List<Object> earnedBeforePreset = earned(preFieldBera, kronos);
        applyPreset(BERA, Preset.CASUAL, WorldType.Normal);
        applyPreset(KRONOS, Preset.HEROIC, WorldType.Reboot);
        List<Object> earnedAfterPreset = earned(preFieldBera, kronos);
        assertEquals(earnedBeforePreset, earnedAfterPreset);

        // log in again after a save, also after the server started again: the saved settings
        FeatureValues savedBeraValues = save(BERA, Map.of(BURNING_FREE_HYPER, 4, REMOTE_SELL, false)).profile().saved();
        // in the running server the live settings apply now; the preset's restart-only ones wait for the next start
        FeatureValues runningBera = ServerFeatures.forCharacter(inGame(bera(), WorldId.Bera));
        assertEquals(service.state(BERA).runtime(), runningBera);
        assertEquals(List.of(4, false), List.of(runningBera.getInt(BURNING_FREE_HYPER), runningBera.on(REMOTE_SELL)));
        service = runningServer();
        Char relogged = bera();
        FeatureValues valuesAfterRelog = ServerFeatures.forCharacter(relogged);
        assertEquals(savedBeraValues, valuesAfterRelog);
        assertEquals(answers(valuesAfterRelog, 1), answers(inGame(relogged, WorldId.Bera)));
        assertEquals(answers(service.state(KRONOS).runtime(), 0), answers(kronos));
    }

    /** A login belongs to no world, so it starts with the default character slots whatever the worlds' character slots. */
    @Test
    public void aNewLoginStartsWithTheDefaultCharacterSlots() throws Exception {
        save(BERA, Map.of(CHARACTER_SLOTS, ServerConstants.MAX_CHARACTERS));
        save(KRONOS, Map.of(CHARACTER_SLOTS, ServerConstants.MAX_CHARACTERS));
        OutPacket request = new OutPacket();
        request.encodeString(NEW_LOGIN);
        request.encodeString("slotTestPassword");
        request.encodeString("");

        ApiRequestHandler.handleCreateAccountRequest(new Client(null, new byte[4], new byte[4]) {
            @Override
            public String getIP() {
                return "10.66.0.6";
            }

            @Override
            public void write(Packet packet) {
            }
        }, new InPacket(request.getData()));

        assertEquals(MaxSlotsModule.START_CHARACTERS,
                db.scalar("SELECT characterslots FROM users WHERE name = '" + NEW_LOGIN + "'"));
    }

    // ------------------------------------------------------------------------------------------------- answers

    /** Selling from the menu, @sell, and what @burning says the account has left. */
    private static List<Object> beraAnswers() {
        return List.of(true, true, burnRules(2, 2));
    }

    private static List<Object> kronosAnswers() {
        return List.of(false, false, burnRules(1, 0));
    }

    /** The answers a world's settings give, with this many free Hyper Burns used. */
    private static List<Object> answers(FeatureValues settings, int hyperUsed) {
        return List.of(settings.on(REMOTE_SELL), settings.on(REMOTE_SELL),
                burnRules(settings.getInt(BURNING_FREE_HYPER) - hyperUsed, settings.getInt(BURNING_FREE_BEYOND)));
    }

    private static String burnRules(int hyper, int beyond) {
        return BurningModule.getRules() + " " + BurnAllowance.describeLeft(hyper, beyond);
    }

    private static List<Object> answers(Char chr) {
        return List.of(MenuModule.isServiceOn(chr, "sell"), PlayerCommands.isOn(chr, "sell"), BurningModule.getRules(chr));
    }

    /** Both worlds' characters ask at the same moment, many times over: what each saw. */
    private List<Set<List<Object>>> interleaved(Char bera, Char kronos) throws Exception {
        CyclicBarrier together = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Set<List<Object>>> beraSeen = pool.submit(() -> askRepeatedly(bera, together));
            Future<Set<List<Object>>> kronosSeen = pool.submit(() -> askRepeatedly(kronos, together));
            return List.of(beraSeen.get(60, TimeUnit.SECONDS), kronosSeen.get(60, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    private static Set<List<Object>> askRepeatedly(Char chr, CyclicBarrier together) throws Exception {
        Set<List<Object>> seen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            together.await(10, TimeUnit.SECONDS);
            seen.add(answers(chr));
        }
        return seen;
    }

    // ------------------------------------------------------------------------------------------------- settings

    /** The settings part of a server start, installed as the start installs it. */
    private WorldFeatureService runningServer() throws Exception {
        WorldFeatureService started = new WorldFeatureService(db::open);
        started.load(startServer(db, worlds), enabledIds(db, worlds));
        FeatureOverrides.installWorldFeatures(started);
        return started;
    }

    private WorldFeatureService.State save(int worldId, Map<Feature, Object> changes) throws Exception {
        return service.save(worldId, service.state(worldId).profile().revision(), changes, ACTOR);
    }

    /** Every world setting the preset gives that applies to the world's type, saved at once as the editor saves. */
    private void applyPreset(int worldId, Preset preset, WorldType type) throws Exception {
        Map<Feature, Object> staged = new EnumMap<>(Feature.class);
        preset.getValues().forEach((feature, value) -> {
            if (feature.getScope() == Scope.WORLD && feature.isApplicableTo(type)) {
                staged.put(feature, value);
            }
        });
        save(worldId, staged);
    }

    // ------------------------------------------------------------------------------------------------- earned

    /** What the two characters and their accounts earned: in memory and as stored. */
    private List<Object> earned(Char bera, Char kronos) throws Exception {
        List<Object> earned = new ArrayList<>();
        for (Char chr : List.of(bera, kronos)) {
            earned.add(List.of(chr.getLevel(), chr.getMoney(), chr.getEtcInventory().getQuantity(GoldenLeafModule.LEAF),
                    String.valueOf(chr.getQuestManager().getHiddenRecord(NewPlayerModule.RESTED_QR)),
                    String.valueOf(chr.getQuestManager().getHiddenRecord(33562))));
        }
        try (Connection con = db.open()) {
            earned.add(HeroicTestDatabase.rows(con, "SELECT accid, kind, rkey, period, amount FROM coin_rewards WHERE "
                    + "accid IN (" + BERA_ACCOUNT + ", " + KRONOS_ACCOUNT + ") ORDER BY accid, kind, rkey"));
            earned.add(HeroicTestDatabase.rows(con, "SELECT * FROM heroic_ursus_rewards WHERE character_id = "
                    + KRONOS_CHARACTER));
            earned.add(HeroicTestDatabase.rows(con, "SELECT id, money, level FROM characterstats WHERE id IN ("
                    + BERA_CHARACTER + ", " + KRONOS_CHARACTER + ") ORDER BY id"));
            earned.add(HeroicTestDatabase.rows(con, "SELECT itemid, quantity FROM items WHERE inventoryid = "
                    + KRONOS_ETC + " ORDER BY id"));
            earned.add(HeroicTestDatabase.rows(con, "SELECT qrkey, qrvalue, status FROM quests WHERE questmanager_id = "
                    + KRONOS_QUESTS + " ORDER BY qrkey"));
        }
        return earned;
    }

    // ------------------------------------------------------------------------------------------------- characters

    /** Bera's character as loaded at login: its account says the world; no client or map yet. */
    private Char bera() throws Exception {
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,money,level,posMap) VALUES(" + BERA_CHARACTER + ",0," + LEVEL + ",100000000)",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + BERA_CHARACTER + "," + BERA_CHARACTER + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + BERA_ACCOUNT + "," + USER + "," + BERA + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata) VALUES(" + BERA_CHARACTER + "," + USER + ","
                        + BERA_ACCOUNT + "," + BERA_CHARACTER + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        Char chr = character(WorldType.Normal, WorldId.Bera, BERA_CHARACTER, BERA_ACCOUNT);
        chr.getQuestManager().setHiddenRecord(NewPlayerModule.RESTED_QR, "pool=" + RESTED_POOL + ";");
        return chr;
    }

    /** Kronos's character as loaded at login, with its Golden Leaf inventory and quest records stored. */
    private Char kronos() throws Exception {
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,money,level,posMap) VALUES(" + KRONOS_CHARACTER + "," + START_MESOS + ","
                        + LEVEL + ",100000000)",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + KRONOS_CHARACTER + "," + KRONOS_CHARACTER + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + KRONOS_ACCOUNT + "," + USER + "," + KRONOS + ")",
                "REPLACE INTO inventories(id,type,slots) VALUES(" + KRONOS_ETC + ",4,24)",
                "INSERT IGNORE INTO questmanagers(id) VALUES(" + KRONOS_QUESTS + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,etcinventory,questmanager) VALUES("
                        + KRONOS_CHARACTER + "," + USER + "," + KRONOS_ACCOUNT + "," + KRONOS_CHARACTER + ","
                        + KRONOS_ETC + "," + KRONOS_QUESTS + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        Char chr = character(WorldType.Reboot, WorldId.Kronos, KRONOS_CHARACTER, KRONOS_ACCOUNT);
        chr.getAvatarData().getCharacterStat().setMoney(START_MESOS);
        chr.getEtcInventory().setId(KRONOS_ETC);
        chr.getEtcInventory().setSlots(24);
        chr.getQuestManager().setId(KRONOS_QUESTS);
        chr.getQuestManager().setHiddenRecord(NewPlayerModule.RESTED_QR, "pool=" + RESTED_POOL + ";");
        return chr;
    }

    private static Char character(WorldType type, WorldId world, int id, int account) {
        Char chr = WorldTestUtil.player(type, world);
        chr.setId(id);
        chr.setUserId(USER);
        chr.getAccount().setId(account);
        chr.getAvatarData().getCharacterStat().setId(id);
        chr.getAvatarData().getCharacterStat().setLevel(LEVEL);
        return chr;
    }

    /** The same character after it entered a map of its world: it has a client and a field. */
    private Char inGame(Char chr, WorldId world) {
        EmbeddedChannel channel = new EmbeddedChannel(new PacketEncoder());
        channels.add(channel);
        Client client = new Client(channel, new byte[4], new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setFieldTestGate(true);
        client.setWorldId((byte) world.getVal());
        client.setChr(chr);
        chr.setClient(client);
        Field field = new Field(100000000);
        field.setChannelInstance(new Channel(world, 1));
        chr.setField(field);
        return chr;
    }

    private void clearCharacters() throws Exception {
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "DELETE FROM heroic_ursus_rewards WHERE character_id = " + KRONOS_CHARACTER,
                "DELETE FROM heroic_economic_receipts WHERE scope_key = 'ursus:" + KRONOS_CHARACTER + "'",
                "DELETE FROM heroic_economic_locks WHERE scope_key = 'ursus:" + KRONOS_CHARACTER + "'",
                "DELETE FROM items WHERE inventoryid = " + KRONOS_ETC,
                "DELETE FROM inventories WHERE id = " + KRONOS_ETC,
                "DELETE FROM quests WHERE questmanager_id = " + KRONOS_QUESTS,
                "DELETE FROM questmanagers WHERE id = " + KRONOS_QUESTS,
                "DELETE FROM users WHERE name = '" + NEW_LOGIN + "'",
                "DELETE FROM coin_rewards WHERE accid IN (" + BERA_ACCOUNT + ", " + KRONOS_ACCOUNT + ")",
                "SET FOREIGN_KEY_CHECKS=1");
    }
}
