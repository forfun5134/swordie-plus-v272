package net.swordie.ms.client.character.home;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ActorPacket;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.field.instance.Instance;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Homes (My Home), step 2: going home. Housing_RequestTransferTo with the user's own id puts the character in an
 * instance of their house's map (Etc/myHome.img Construction templateMapID); the house map's onUserEnter
 * (myHomeOnUserEnter) then sends the Housing actors on the field's actor channel. Every house is the Little Mushroom
 * House (template 001) with its DefaultFurnitureInitialization until Homes are saved (step 3).
 * See easy-setup/quest-status/evidence/home-protocol.md.
 */
public final class Home {
    private static final Logger log = LogManager.getLogger(Home.class);

    public static final int FIRST_TEMPLATE = 1;
    /**
     * Construction's InstanceStart: Map 871200000, the one map with fieldType 500, for which the client makes its Home
     * field (CField subclass, ctor 0x1460ad790, made by the field factory 0x14344ae60 for type 500). The house itself
     * comes from the controller's TemplateID; entering a template map (871100000-) gives a plain field, and the
     * controller's BeginPlay then reads the Home field's grid list (+0x838) from it and crashes.
     */
    public static final int HOME_FIELD = 871200000;
    /** The house map's returnMap / forcedReturn: Querencia Town Square. */
    public static final int RETURN_MAP = 871000000;
    private static final String OWNER = "homeOwner";
    private static final String TEMPLATE = "homeTemplate";
    /** Diagnostic only: override the tutorial Little Mushroom House with a client-data Construction template. */
    private static final String TEST_TEMPLATE = "test.homeTemplate";
    private static final String ACTOR_BLOCK = "homeActorBlock";
    private static final int ACTOR_ID_BASE = 0x50000000;
    private static final int ACTORS_PER_HOME = 0x100;
    private static final int USER_CONTROLLER_OFFSET = 0xF0;
    /**
     * GMS 272.3 sends the house's actors (field state, controller, furniture) in the same burst as SET_FIELD (packet
     * captures 2026-11-21, every house entry); waiting left the house empty for a moment. "delay=N" still delays.
     */
    private static final long ACTOR_CREATE_DELAY = 0;
    private static final AtomicInteger NEXT_ACTOR_BLOCK = new AtomicInteger();

    private record Template(int number, int mapId) {
    }

    private record Part(String part, int option, int item, String object, int state) {
    }

    /**
     * A character's house: its Construction template, per part group the chosen option's item (SetConstructionInfo's
     * pairs, keyed by the group name's grid key; 0 = the first option), the templates they can build (blueprints)
     * and when a rebuild ends (they wait at the Construction Site until then). Saved in the homes table.
     */
    private static final class House {
        volatile int template;
        volatile Map<Integer, Integer> picks;
        final java.util.Set<Integer> unlocked;
        /** Building customizations (Construction part items) unlocked beyond each template's free first options. */
        final java.util.Set<Integer> parts;
        volatile long rebuildUntil;

        House(int template, Map<Integer, Integer> picks, java.util.Set<Integer> unlocked, java.util.Set<Integer> parts,
              long rebuildUntil) {
            this.template = template;
            this.picks = picks;
            this.unlocked = unlocked;
            this.parts = parts;
            this.rebuildUntil = rebuildUntil;
        }
    }

    private static final Map<Integer, House> HOUSES = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Which character's saved Home a character uses: GMS shares one Home between all of an account's characters on a
     * world ("Your home is shared between all of your characters on the same world", the Settings help). The server
     * kept one per character, so each character of an account now uses the account's Home: the saved one with the
     * most furnishings (then the oldest), or its own when the account has none yet. Accounts are per world here.
     */
    private static final Map<Integer, Integer> HOME_KEYS = new java.util.concurrent.ConcurrentHashMap<>();

    private static int key(int charId) {
        return HOME_KEYS.computeIfAbsent(charId, HomeStore::accountHomeOf);
    }

    /** A character's house, read from the database the first time (a new one is the Little Mushroom House). */
    private static House house(int charId) {
        return HOUSES.computeIfAbsent(key(charId), id -> {
            HomeStore.SavedHouse saved = HomeStore.loadHouse(id);
            java.util.Set<Integer> unlocked = java.util.concurrent.ConcurrentHashMap.newKeySet();
            java.util.Set<Integer> parts = java.util.concurrent.ConcurrentHashMap.newKeySet();
            if (saved == null) {
                return new House(configuredTemplate(ServerSettings.getInt(TEST_TEMPLATE, FIRST_TEMPLATE)), Map.of(),
                        unlocked, parts, 0);
            }
            unlocked.addAll(saved.unlocked());
            parts.addAll(saved.parts());
            return new House(configuredTemplate(saved.template()), Map.copyOf(saved.picks()), unlocked, parts,
                    saved.rebuildUntil());
        });
    }

    private static void saveHouse(int charId) {
        House h = house(charId);
        HomeStore.saveHouse(key(charId), h.template, h.picks, h.unlocked, h.parts, h.rebuildUntil);
    }

    /**
     * Unlocks Construction templates for a character (a blueprint's use: "#cDouble-click# to add the design to your
     * collection"). Returns how many weren't unlocked yet. In their own Home the Build window gets them at once.
     */
    public static int unlockTemplates(Char chr, int... templates) {
        House house = house(chr.getId());
        int added = 0;
        for (int t : templates) {
            if (TEMPLATES.get().containsKey(t) && t != FIRST_TEMPLATE && house.unlocked.add(t)) {
                added++;
            }
        }
        if (added > 0) {
            saveHouse(chr.getId());
            sendUnlockInventory(chr, house);
        }
        return added;
    }

    /**
     * Unlocks every Construction template and building customization at once (the testing script
     * "!script npc homeUnlockAll"), saved once when anything changed. In the owner's
     * Home the Build window gets the updated inventory at once.
     * Returns {templates, parts} newly unlocked.
     */
    public static int[] unlockEverything(Char chr) {
        return unlockEverything(chr, true);
    }

    /** As above; send false while the Home's actors aren't sent yet (house entry: they carry the list). */
    public static int[] unlockEverything(Char chr, boolean send) {
        House house = house(chr.getId());
        int templates = 0;
        int newParts = 0;
        for (int t : TEMPLATES.get().keySet()) {
            if (t != FIRST_TEMPLATE && house.unlocked.add(t)) {
                templates++;
            }
        }
        for (List<Part> list : PARTS.get().values()) {
            for (Part part : list) {
                if (part.item() > 0 && house.parts.add(part.item())) {
                    newParts++;
                }
            }
        }
        if (templates == 0 && newParts == 0) {
            return new int[]{0, 0};
        }
        saveHouse(chr.getId());
        if (send) {
            sendUnlockInventory(chr, house);
        }
        log.info(String.format("[Home] %s: unlocked %d templates and %d building customizations", chr.getName(),
                templates, newParts));
        return new int[]{templates, newParts};
    }

    /**
     * Adds a Construction option's item ID to the owned unlocks, as GMS 272.3 does when a house pack is used (capture
     * SenaMeushi-first-rebuild, 2026-11-23): the controller's m_UnlockInventory, EXTRA_SYSTEM_RESULT HousingUnlock
     * (type 15) with the item, record 64612's housing count, then "The <part> building is now available!".
     */
    public static boolean unlockPart(Char chr, int itemId) {
        House house = house(chr.getId());
        if (!house.parts.add(itemId)) {
            return false;
        }
        saveHouse(chr.getId());
        int controllerId = ownControllerId(chr);
        if (controllerId >= 0) {
            OutPacket objects = new OutPacket();
            HomeActors.encodeUnlockInventory(objects, controllerId, unlockInventory(chr.getId(), house.template));
            chr.write(HomeActors.fieldActors(objects.getData()));
        }
        if (STORAGE_SENT.contains(chr)) {
            chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingUnlock(itemId));
        }
        updateCountRecord(chr);
        String name = net.swordie.ms.loaders.StringData.getItemStringById(itemId);
        chr.write(net.swordie.ms.connection.packet.UserPacket.scriptProgressMessage(
                String.format("The %s building is now available!", name)));
        return true;
    }

    /** The controller actor of the Home the character is in, when it's their own; else -1. */
    private static int ownControllerId(Char chr) {
        Instance instance = chr.getInstance();
        if (instance != null && instance.getProperty(ACTOR_BLOCK) instanceof Integer block
                && instance.getProperty(OWNER) instanceof Integer ownerId && ownerId == chr.getId()) {
            return ACTOR_ID_BASE + block * ACTORS_PER_HOME + 2;
        }
        return -1;
    }

    /**
     * Record 64612 as GMS 272.3 keeps it (captures 2026-11-22/23): furniture = the Home's furnishings (stored and
     * placed), housing = its building customizations, the free first options of its templates included (8 with the
     * four starting templates). GMS updates it as either changes.
     */
    public static final int COUNT_RECORD = 64612;

    public static void updateCountRecord(Char chr) {
        long furniture;
        List<Piece> pieces = furnishings(chr.getId());
        synchronized (pieces) {
            furniture = pieces.stream().filter(p -> !p.deleted).count();
        }
        House house = house(chr.getId());
        java.util.Set<Integer> owned = new java.util.HashSet<>(house.parts);
        for (int t : unlockedTemplates(chr.getId(), house.template)) {
            for (Part part : PARTS.get().getOrDefault(t, List.of())) {
                if (part.option() == 0 && part.item() > 0) {
                    owned.add(part.item());
                }
            }
        }
        String value = "furniture=" + furniture + ";housing=" + owned.size();
        var sm = chr.getScriptManager();
        for (String flag : HomeEpisodes.flags()) {
            // the story episodes' keys (Quest.wz: 500765 needs EP1=1, 501024 EP2=1) stay with the counts
            if ("1".equals(sm.getQRValue(COUNT_RECORD, flag))) {
                value += ";" + flag + "=1";
            }
        }
        if (!value.equals(sm.getQRValue(COUNT_RECORD))) {
            sm.setQRValue(COUNT_RECORD, value, true);
        }
    }

    /**
     * A house pack (a Use box whose contents are all building customizations, e.g. the Sunny Mushroom House Pack from
     * the Henesys collection): GMS 272.3 unlocks each part at once instead of giving them as items (capture
     * SenaMeushi-first-rebuild, 2026-11-23), then takes the pack.
     */
    public static boolean isPartPack(int itemId) {
        var box = net.swordie.ms.client.character.items.ItemBoxRewards.get(itemId);
        return box != null && !box.isChoice() && !box.isRandom() && !box.rewards().isEmpty()
                && box.rewards().stream().allMatch(r -> r.itemId() >= 2670000 && r.itemId() < 2671000);
    }

    public static void usePartPack(Char chr, net.swordie.ms.client.character.items.Item item) {
        chr.dispose();
        chr.write(net.swordie.ms.connection.packet.UserLocal.itemUseUnlock());
        var box = net.swordie.ms.client.character.items.ItemBoxRewards.get(item.getItemId());
        House house = house(chr.getId());
        List<Integer> parts = box.rewards().stream().map(r -> r.itemId()).filter(id -> !house.parts.contains(id))
                .distinct().toList();
        if (parts.isEmpty()) {
            // not captured: what GMS does when every part is already unlocked
            chr.chatMessage("You already have every building customization in this pack.");
            return;
        }
        boolean locked = CharacterMutation.lockMutable(chr);
        try {
            int itemId = item.getItemId();
            for (int part : parts) {
                unlockPart(chr, part);
            }
            chr.consumeItem(item, 1, false);
            chr.write(net.swordie.ms.connection.packet.UserPacket.effect(
                    net.swordie.ms.connection.packet.Effect.gainQuestItem(itemId, -1)));
            log.info(String.format("[Home] %s used house pack %d: unlocked %s", chr.getName(), itemId, parts));
        } finally {
            CharacterMutation.unlock(locked);
        }
    }

    /** Home Coin: what selling a furnishing pays (its info/refundPrice). */
    public static final int HOME_COIN = 4310273;

    /**
     * The furnishings registered in a Home's Collection tab (GMS 272.3 capture SenaMeushi-first-rebuild, 2026-11-23):
     * one is registered the first time it comes into the Home (a furnishing item used), and stays after it's sold.
     * A Home saved before this has its furnishings at the time registered (not GMS: what it had before isn't known).
     */
    private static final Map<Integer, java.util.Set<Integer>> COLLECTED = new java.util.concurrent.ConcurrentHashMap<>();

    static java.util.Set<Integer> collected(int charId) {
        return COLLECTED.computeIfAbsent(key(charId), id -> {
            java.util.Set<Integer> set = java.util.Collections.synchronizedSet(new java.util.LinkedHashSet<>());
            List<Integer> saved = HomeStore.loadCollected(id);
            if (saved != null) {
                set.addAll(saved);
                return set;
            }
            List<Piece> pieces = furnishings(id);
            synchronized (pieces) {
                for (Piece piece : pieces) {
                    if (!piece.deleted && HomeShopping.collectionOf(piece.itemId) != null && set.add(piece.itemId)) {
                        HomeStore.saveCollected(id, piece.itemId, set.size());
                    }
                }
            }
            return set;
        });
    }

    /** A furnishing that came into the Home: registered in its collection, and the owner's controller told (RPC 63). */
    private static void registerCollected(Char chr, int itemId) {
        HomeShopping.Collection collection = HomeShopping.collectionOf(itemId);
        if (collection == null) {
            return;
        }
        java.util.Set<Integer> set = collected(chr.getId());
        int seq;
        synchronized (set) {
            if (!set.add(itemId)) {
                return;
            }
            seq = set.size();
        }
        HomeStore.saveCollected(key(chr.getId()), itemId, seq);
        int controllerId = ownControllerId(chr);
        if (controllerId >= 0) {
            chr.write(HomeActors.fieldActorRpc(controllerId, HomeActors.RPC_COLLECTION_ADDED,
                    HomeShopping.collectionAddedArgs(collection.name(), itemId)));
        }
    }

    /**
     * A Collection tab reward (controller RPC 62: the collection's wide name, int reward index; GMS 272.3 capture
     * SenaMeushi-first-rebuild, 2026-11-23, "Henesys" 0): the reward item and the collection's record, the reward's
     * index = 1 (501439 "0=1"), once it has enough furnishings registered.
     */
    private static void claimCollectionReward(Char chr, byte[] args) {
        java.nio.ByteBuffer in = java.nio.ByteBuffer.wrap(args).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        String name;
        int index;
        try {
            int length = in.getShort() & 0xFFFF;
            byte[] wide = new byte[length * 2];
            in.get(wide);
            name = new String(wide, java.nio.charset.StandardCharsets.UTF_16LE);
            index = in.getInt();
        } catch (java.nio.BufferUnderflowException e) {
            log.warn(String.format("[Home] %s: collection reward request too short: %s", chr.getName(),
                    net.swordie.ms.util.Util.readableByteArray(args)));
            return;
        }
        HomeShopping.Collection collection = HomeShopping.collection(name);
        if (collection == null || index < 0 || index >= collection.rewards().size()) {
            log.warn(String.format("[Home] %s: no %s collection reward %d", chr.getName(), name, index));
            return;
        }
        java.util.Set<Integer> set = collected(chr.getId());
        long have;
        synchronized (set) {
            have = java.util.Arrays.stream(collection.items()).filter(set::contains).count();
        }
        var sm = chr.getScriptManager();
        HomeShopping.Reward reward = collection.rewards().get(index);
        if ("1".equals(sm.getQRValue(collection.record(), String.valueOf(index))) || reward.needed() > have) {
            log.info(String.format("[Home] %s: %s collection reward %d not claimable (%d furnishings)", chr.getName(),
                    collection.name(), index, have));
            return;
        }
        if (!chr.canHoldItem(reward.itemId(), reward.count())) {
            chr.chatMessage("Please make room in your inventory."); // not captured
            return;
        }
        sm.giveItem(reward.itemId(), reward.count());
        sm.setQRValue(collection.record(), String.valueOf(index), "1");
        log.info(String.format("[Home] %s: %s collection reward %d (%d furnishings): item %d", chr.getName(),
                collection.name(), index, have, reward.itemId()));
    }

    /**
     * The v272.3 Build window searches the controller's m_UnlockInventory for the item's full ID
     * before drawing its 0267.img preview (0x1466cac0b). Blueprints use the same int array.
     */
    private static List<Integer> unlockInventory(int charId, int template) {
        List<Integer> inventory = new ArrayList<>(unlockedTemplates(charId, template));
        inventory.addAll(new java.util.TreeSet<>(house(charId).parts));
        return inventory;
    }

    private static void sendUnlockInventory(Char chr, House house) {
        List<Integer> inventory = unlockInventory(chr.getId(), house.template);
        if (STORAGE_SENT.contains(chr)) {
            OutPacket data = new OutPacket();
            net.swordie.ms.connection.packet.WvsContext.encodeHousingIntList(data, 10, inventory);
            data.encodeShort(0);
            data.encodeShort(0);
            chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageData(data.getData()));
        }
        Instance instance = chr.getInstance();
        if (instance != null && instance.getProperty(ACTOR_BLOCK) instanceof Integer block
                && instance.getProperty(OWNER) instanceof Integer ownerId && ownerId == chr.getId()) {
            OutPacket objects = new OutPacket();
            HomeActors.encodeUnlockInventory(objects, ACTOR_ID_BASE + block * ACTORS_PER_HOME + 2, inventory);
            chr.write(HomeActors.fieldActors(objects.getData()));
        }
    }

    /** !homeparts: the candidate layouts for the Build window's customization list (test only, not GMS-verified). */
    public static final String[] PART_FORMATS = {
            "furnishing storage items (type 16, temporary)",
            "storage property 12, item ids",
            "storage property 11, item ids",
            "storage property 13, item ids",
            "type 15 per item",
            "storage property 12, option numbers",
    };

    /**
     * Sends this house template's customization options (option 1 and up) in one candidate layout, to find the one
     * the Build window reads. Nothing is saved. Returns how many items were sent, or -1 for an unknown format.
     */
    public static int testPartsFormat(Char chr, int format) {
        House house = house(chr.getId());
        java.util.TreeSet<Integer> items = new java.util.TreeSet<>();
        java.util.TreeSet<Integer> options = new java.util.TreeSet<>();
        for (Part p : PARTS.get().getOrDefault(house.template, List.of())) {
            if (p.option() > 0 && p.item() > 0) {
                items.add(p.item());
                options.add(p.option());
            }
        }
        switch (format) {
            case 1 -> {
                long sn = 9_000_000_000L;
                for (int item : items) {
                    chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageAdd(sn++, item));
                }
            }
            case 2, 3, 4, 6 -> {
                int key = format == 3 ? 11 : format == 4 ? 13 : 12;
                OutPacket data = new OutPacket();
                net.swordie.ms.connection.packet.WvsContext.encodeHousingIntList(data, key,
                        format == 6 ? options : items);
                data.encodeShort(0);
                data.encodeShort(0);
                chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageData(data.getData()));
            }
            case 5 -> {
                for (int item : items) {
                    chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingUnlock(item));
                }
            }
            default -> {
                return -1;
            }
        }
        log.info(String.format("[Home] %s: !homeparts %d (%s) on template %d: %s", chr.getName(), format,
                PART_FORMATS[format - 1], house.template, format == 6 ? options : items));
        return format == 6 ? options.size() : items.size();
    }

    /** Querencia: Construction Site, where a rebuild is waited out (GMS footage: 1:00 timer). */
    public static final int CONSTRUCTION_SITE = 871000100;
    private static final int REBUILD_SECONDS = 60;

    private record DefaultFurniture(int itemId, String grid, boolean flip, int x, int y) {
    }

    private static final Supplier<Map<Integer, Template>> TEMPLATES = DataTable.cached("home-templates", t -> {
        Map<Integer, Template> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("template"), new Template(r.i("template"), r.i("map")));
        }
        return m;
    });

    private static final Supplier<Map<Integer, List<Part>>> PARTS = DataTable.cached("home-template-parts", t -> {
        Map<Integer, List<Part>> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.computeIfAbsent(r.i("template"), k -> new ArrayList<>())
                    .add(new Part(r.str("part"), r.i("option"), r.i("item"), r.str("object"), r.i("state")));
        }
        return m;
    });

    private static final Supplier<Map<Integer, List<DefaultFurniture>>> DEFAULT_FURNITURE =
            DataTable.cached("home-default-furniture", t -> {
                Map<Integer, List<DefaultFurniture>> m = new HashMap<>();
                for (DataTable.Row r : t.rows()) {
                    m.computeIfAbsent(r.i("template"), k -> new ArrayList<>()).add(new DefaultFurniture(r.i("item"),
                            r.str("grid"), r.i("flip") == 1, r.i("x"), r.i("y")));
                }
                return m;
            });

    private Home() {
    }

    /** GameUser Housing_RequestTransferTo: the [Go Home] key and button send the user's own id. */
    public static void requestTransferTo(Char chr, int target) {
        // Some client paths use 0 for the current player's own house.
        // No player has id 0, so it is safe to interpret that sentinel as self.
        if (target == 0 || target == chr.getId() || target == chr.getUserId()) {
            log.info("[HomeTransfer] {}: accepting self transfer (target={})", chr.getName(), target);
            boolean atRebuild = chr.getFieldID() == CONSTRUCTION_SITE
                    && house(chr.getId()).rebuildUntil > System.currentTimeMillis();
            if ((chr.getQuestManager().hasQuestInProgress(QUEST_HOME_SWEET_HOME) || atRebuild)
                    && !chr.isTalkingToNpc()) {
                // GMS (footage 2026-11-21): the first [Go Home] asks "Do you want to go home?" (Maple Administrator);
                // so does Go Home on the Construction Site while the house is being built (packet capture 2026-11-21,
                // recording-05), which then puts you on the site again
                chr.setTalkingToNpc(true);
                chr.getScriptManager().startScript(9010000, "homeGoHomeAsk",
                        net.swordie.ms.scripts.ScriptType.Npc);
                return;
            }
            if (!hasHome(chr)) {
                // GMS 272.3 capture Go-Home-But-Homeless (2026-11-24): HousingTargetID (the account id), then this
                // system message, and nothing else
                chr.write(net.swordie.ms.connection.packet.field.FieldPacket.sessionValue("HousingTargetID",
                        String.valueOf(chr.getUserId())));
                chr.write(net.swordie.ms.connection.packet.WvsContext.message(
                        net.swordie.ms.connection.packet.model.MessagePacket.systemMessage(
                                "You can't enter your Home. Make sure you have completed the prerequisite quests.")));
                log.info("[HomeTransfer] {}: no Home yet", chr.getName());
                return;
            }
            int manager = caretakerOf(chr);
            if (manager != 0 && !isHomeMap(chr.getFieldID()) && !chr.isTalkingToNpc()) {
                // GMS 272.3 (packet capture gms-20261122-094643): with a caretaker, Go Home sets the session value
                // HousingTargetID (the account id) and the caretaker asks first
                chr.write(net.swordie.ms.connection.packet.field.FieldPacket.sessionValue("HousingTargetID",
                        String.valueOf(chr.getUserId())));
                chr.setTalkingToNpc(true);
                chr.getScriptManager().startScript(manager, "homeGoHomeAsk", net.swordie.ms.scripts.ScriptType.Npc);
                return;
            }
            goHome(chr);
        } else {
            log.info("[HomeTransfer] {}: target={} is not self; visiting another house isn't implemented",
                    chr.getName(), target);
        }
    }

    /**
     * Whether the character may go home: the account has a saved Home, or the character is on or past [Home] Home Sweet
     * Home (the first trip home). Which quests GMS requires isn't known beyond its message ("Make sure you have
     * completed the prerequisite quests").
     */
    static boolean hasHome(Char chr) {
        var qm = chr.getQuestManager();
        return qm.hasQuestInProgress(QUEST_HOME_SWEET_HOME) || qm.hasQuestCompleted(QUEST_HOME_SWEET_HOME)
                || HomeStore.loadHouse(key(chr.getId())) != null;
    }

    /** [Home] Home Sweet Home: the first trip home plays the Little Mushroom House scene (871000011) instead. */
    public static final int QUEST_HOME_SWEET_HOME = 64591;
    public static final int QUEST_SUNNY_SPACE = 64592;
    public static final int QUEST_NICE_PLACE_TO_SIT = 64594;
    /** [Home] Decorating the House: place the table Alvin brings (2672016) and the clock from Miranda (2671002). */
    public static final int QUEST_DECORATING = 64599;
    public static final int QUEST_INVITATIONS = 64600;
    public static final int QUEST_BRAND_NEW_HOME = 64605;
    public static final int DECORATING_TABLE = 2672016;
    public static final int DECORATING_CLOCK = 2671002;
    /** Alvin's housewarming gift (Fabric Armchair: [Home] A Nice Place to Sit). */
    public static final int FABRIC_ARMCHAIR = 2672015;
    private static final int FIRST_VISIT_SCENE = 871000011;
    /** Where each character was before going home ("Exit my home" at the house door goes back there). */
    private static final Map<Integer, Integer> CAME_FROM = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * GMS keeps where you went home from in quest-ex records: rMap in 64613 (and 64590), e.g. rMap=450001000 (GMS 272.3
     * login data, 2026-11-22), so it survives logging out. Which of the two GMS updates on each trip home isn't known;
     * both are written here.
     */
    private static final int[] RETURN_MAP_RECORDS = {64613, 64590};

    /** The map a character came home from, or Querencia Town Square. */
    public static int cameFrom(Char chr) {
        Integer from = CAME_FROM.get(chr.getId());
        if (from != null) {
            return from;
        }
        for (int record : RETURN_MAP_RECORDS) {
            String rMap = chr.getScriptManager().getQRValue(record, "rMap");
            if (rMap != null && rMap.matches("\\d{9}")) {
                return Integer.parseInt(rMap);
            }
        }
        return 871000000;
    }

    /**
     * The tutorial's furniture steps (move the bed, place the armchair), kept where the quest end scripts read them
     * (GameConstants.HOME_QR). GMS doesn't hand in its placing quests until the furniture is placed.
     */
    private static void tutorialStep(Char chr, int quest, String key) {
        if (chr.getQuestManager().hasQuestInProgress(quest)) {
            chr.getScriptManager().setQRValue(net.swordie.ms.constants.GameConstants.HOME_QR, key, "1");
        }
    }

    public static void goHome(Char chr) {
        if (chr.getInstance() == null || !(chr.getInstance().getProperty(OWNER) instanceof Integer)) {
            int from = chr.getFieldID();
            // Querencia's own maps aren't kept (inferred: "Exit my home" in the square would lead back to it)
            if (from / 100000 != 8712 && from / 100000 != 8710 && from != FIRST_VISIT_SCENE) {
                CAME_FROM.put(chr.getId(), from);
                for (int record : RETURN_MAP_RECORDS) {
                    chr.getScriptManager().setQRValue(record, "rMap", String.valueOf(from));
                }
            }
        }
        if (chr.getQuestManager().hasQuestInProgress(QUEST_HOME_SWEET_HOME)) {
            // Go Home is also invoked by a GameUser RPC outside any script. ScriptManager.warp()
            // defers until a script finishes, so the hotkey silently did nothing here.
            // Use the immediate character warp for the first-visit tutorial scene.
            log.info("[HomeTransfer] {}: entering first-visit scene {} immediately",
                    chr.getName(), FIRST_VISIT_SCENE);
            chr.warp(FIRST_VISIT_SCENE, 0);
            return;
        }
        Template template = TEMPLATES.get().get(FIRST_TEMPLATE);
        if (template == null) {
            log.error("[Home] resources/data/home-templates.tsv has no template " + FIRST_TEMPLATE);
            return;
        }
        House house = house(chr.getId());
        if (house.rebuildUntil > System.currentTimeMillis()) {
            // GMS 272.3 (packet capture 2026-11-21, recording-05): while the house is being built, going home puts you
            // on the Construction Site again, its timer still running
            if (chr.getInstance() != null) {
                chr.getScriptManager().warpInstanceOut(CONSTRUCTION_SITE, 0);
            } else {
                chr.warp(CONSTRUCTION_SITE, 0); // at once: the [Go Home] button runs outside any script
            }
            sendConstructionClock(chr, house.rebuildUntil);
            return;
        }
        int selectedTemplate = house.template;
        if (ServerSettings.getBoolean("test.homeProbeWz", false)) {
            HomeMapProbe.report(selectedTemplate, TEMPLATES.get().get(selectedTemplate).mapId());
        }
        var sm = chr.getScriptManager();
        sm.setNextInstanceProperty(OWNER, chr.getId());
        sm.setNextInstanceProperty(TEMPLATE, selectedTemplate);
        sm.setNextInstanceProperty(ACTOR_BLOCK, NEXT_ACTOR_BLOCK.incrementAndGet());
        log.info("[Home] {} entering Home field {} with Construction template {} (template map {})",
                chr.getName(), HOME_FIELD, selectedTemplate, TEMPLATES.get().get(selectedTemplate).mapId());
        sm.warpInstanceIn(HOME_FIELD, 0);
    }

    /** The house map's onUserEnter (myHomeOnUserEnter): the house's actors for the character entering. */
    public static void onUserEnter(Char chr) {
        onUserEnter(chr, "");
    }

    /**
     * As {@link #onUserEnter(Char)}, with test options from the field script: "yx" sends GridPosition as (y, x);
     * "nofieldstate", "nocontroller" and "nofurniture" leave those actors out; "simulated" makes the owner's controller
     * simulated instead of autonomous; "usercontroller" first creates the user's AUserController on their channel (as
     * Lynn's controller comes with one); "delay=N" waits N ms after the field loads (GMS: none); "userchannel"
     * sends the controller on the user's actor channel (USER_ACTOR_REPLICATION) instead of the field's; "ctrl=20+22"
     * sends only those controller slots ("ctrl=" none of them), "fs=20" the same for the field state (20, 28);
     * "emptylist" sends the field state's ObjectStateList empty; "ol=N" and "cn=N" write its ObjectStateList and
     * CharacterName at slot N (tests of the slot numbering); "cshift=N" and
     * "fshift=N" write the controller's and the furniture's slots N higher; "frefs" adds the furniture's references to
     * the controller and field state.
     */
    public static void onUserEnter(Char chr, String options) {
        boolean yx = options != null && options.contains("yx");
        Instance instance = chr.getInstance();
        if (instance == null || !(instance.getProperty(ACTOR_BLOCK) instanceof Integer block)) {
            log.info(String.format("[Home] %s entered house map %d outside a Home", chr.getName(),
                    chr.getField() == null ? 0 : chr.getField().getId()));
            return;
        }
        Object ownerId = instance.getProperty(OWNER);
        Char owner = ownerId instanceof Integer id && chr.getId() != id && chr.getField() != null
                ? chr.getField().getCharByID(id) : chr;
        if (owner == null) {
            owner = chr;
        }
        if (owner == chr) {
            unlockMenu(chr);
            sendStorage(chr);
        }
        HomeJukebox.onEnter(chr, owner.getId());
        Object selected = instance.getProperty(TEMPLATE);
        int template = configuredTemplate(selected instanceof Integer number ? number : FIRST_TEMPLATE);
        spawnTemplateNpcs(chr, template);
        House house = house(owner.getId());
        Map<Integer, Integer> picks = house.template == template ? house.picks : Map.of();
        int base = ACTOR_ID_BASE + block * ACTORS_PER_HOME;
        int fieldStateId = base + 1;
        int controllerId = base + 2;
        String opts = options == null ? "" : options;
        byte role = owner == chr && !opts.contains("simulated") ? ActorPacket.ROLE_AUTONOMOUS
                : ActorPacket.ROLE_SIMULATED;

        // one packet per actor (test.homeActorGapMs sets a gap between them, to see which one a client rejects)
        List<OutPacket> packets = new ArrayList<>();
        boolean fullState = ServerSettings.getBoolean("test.homeFullInitialState", false);
        if (fullState) {
            log.info("[Home] {}: test.homeFullInitialState enabled for Construction template {}",
                    chr.getName(), template);
        }
        OutPacket objects = new OutPacket();
        HomeActors.encodeFieldState(objects, fieldStateId, owner.getUserId(), owner.getId(),
                opts.contains("emptylist") ? List.of() : objectStates(template, picks), owner.getName(),
                slotOption(opts, "fs"), intOption(opts, "ol", 20), intOption(opts, "cn", 28), fullState,
                litCount(owner.getId(), template));
        packets.add(HomeActors.fieldActors(objects.getData()));
        objects = new OutPacket();
        HomeActors.encodeController(objects, controllerId, owner.getUserId(), owner.getId(), role, template,
                fieldStateId, slotOption(opts, "ctrl"), intOption(opts, "cshift", 0), fullState, owner.getName(),
                unlockInventory(owner.getId(), template), intOption(opts, "ul", HomeActors.UNLOCK_INVENTORY_SLOT),
                opts.contains("nofurniturelist") ? List.of() : furnitureList(owner.getId(), template, yx),
                constructionPicks(template, picks));
        if (opts.contains("userchannel")) {
            OutPacket onUser = new OutPacket(OutHeader.USER_ACTOR_REPLICATION);
            onUser.encodeInt(chr.getId());
            onUser.encodeByte(0x0B);
            onUser.encodeArr(objects.getData());
            packets.add(onUser);
        } else {
            packets.add(HomeActors.fieldActors(objects.getData()));
        }
        List<Piece> pieces = furnishings(owner.getId(), template, yx);
        synchronized (pieces) {
            for (int k = 0; k < pieces.size(); k++) {
                Piece piece = pieces.get(k);
                if (!piece.placed || piece.template != template) {
                    continue;
                }
                objects = new OutPacket();
                HomeActors.encodeFurniture(objects, piece.actor(base + PIECE_OFFSET + k), owner.getUserId(),
                        owner.getId(), role, controllerId, fieldStateId, intOption(opts, "fshift", 0),
                        opts.contains("frefs"));
                packets.add(HomeActors.fieldActors(objects.getData()));
            }
        }
        var field = chr.getField();
        long delay = ACTOR_CREATE_DELAY;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("delay=(\\d{1,6})").matcher(opts);
        if (m.find()) {
            delay = Long.parseLong(m.group(1));
        }
        long start = delay;
        long gap = Long.parseLong(ServerSettings.getString("test.homeActorGapMs", "0"));
        String[] names = {"field state", "controller"};
        int sent = 0;
        if (opts.contains("usercontroller")) {
            OutPacket user = new OutPacket(OutHeader.USER_ACTOR_REPLICATION);
            user.encodeInt(chr.getId());
            user.encodeByte(0x0B);
            ActorPacket.encodeUserController(user, base + USER_CONTROLLER_OFFSET, chr.getUserId(), chr.getId(), true);
            EventManager.addEvent(() -> {
                if (chr.getClient() != null && chr.getField() == field) {
                    log.info(String.format("[Home] %s: sending the user controller", chr.getName()));
                    chr.write(user);
                }
            }, start / 2);
        }
        List<OutPacket> toSend = new ArrayList<>();
        List<String> whats = new ArrayList<>();
        for (int k = 0; k < packets.size(); k++) {
            String what = k < names.length ? names[k] : "furniture " + (k - 1);
            if (k == 0 && opts.contains("nofieldstate") || k == 1 && opts.contains("nocontroller")
                    || k >= 2 && opts.contains("nofurniture")) {
                log.info(String.format("[Home] %s: test option, not sending the %s", chr.getName(), what));
                continue;
            }
            toSend.add(packets.get(k));
            whats.add(what);
        }
        if (start <= 0 && gap <= 0) {
            // GMS: right after the field, in order
            for (int n = 0; n < toSend.size(); n++) {
                log.info(String.format("[Home] %s: sending the %s", chr.getName(), whats.get(n)));
                chr.write(toSend.get(n));
            }
            toSend.clear();
        }
        // with a delay (test option): once the field has loaded; in order, in one go unless a gap is set
        for (int k = 0; k < toSend.size(); k++) {
            int from = k;
            int to = gap > 0 ? k + 1 : toSend.size();
            EventManager.addEvent(() -> {
                if (chr.getClient() != null && chr.getField() == field) {
                    for (int n = from; n < to; n++) {
                        log.info(String.format("[Home] %s: sending the %s", chr.getName(), whats.get(n)));
                        chr.write(toSend.get(n));
                    }
                }
            }, start + sent++ * gap);
            if (gap <= 0) {
                break;
            }
        }
        if (start <= 0 && gap <= 0) {
            sendHomeName(chr, homeName(owner)); // a renamed Home: the name on its actors (homeSettings.py)
            sendLightsOn(chr, pieces, base, template, owner.getId());
        }
        log.info(String.format("[Home] %s entered %s's house (template %d): field state %d, controller %d, "
                + "%d furniture, grid position %s", chr.getName(), owner.getName(), template, fieldStateId,
                controllerId, packets.size() - 2, yx ? "(y, x)" : "(x, y)") + (opts.isEmpty() ? "" : ", test options " + opts));
    }

    private record FurnitureInfo(String type, String interact, int sitSlots, String onInteract, int states,
                                 int gridX, int refund) {
    }

    private static final Supplier<Map<Integer, FurnitureInfo>> FURNITURE = DataTable.cached("home-furniture", t -> {
        Map<Integer, FurnitureInfo> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("item"), new FurnitureInfo(r.str("type"), r.str("interact"),
                    r.i("sitSlots", 0), r.str("onInteract"), r.i("states", 1), r.i("gridX", 1),
                    r.i("refund", 0)));
        }
        return m;
    });

    /**
     * The house's NPCs: the Home field (871200000) has none of its own, the template map it draws has them (the
     * caretakers Amy and Alvin in every house: 9400920 / 9400921 in 871100000 ...). Spawned once per Home.
     */
    /** "Caretaker" (9400930), the NPC of the caretaker's quests ([Home] A Caretaker's Duties starts with it). */
    private static final int CARETAKER_SPOT = 9400930;

    /**
     * GMS 272.3 summons the Caretaker NPC (9400930) on every house entry at (100, 100), facing right, with its
     * "summon" action, on the house's floor below that spot (packet captures 2026-11-21: foothold 3 in the Little
     * Mushroom House, 4 in the Cozy Mushroom House). The template map has no such NPC of its own.
     */
    private static void spawnCaretakerSpot(Char chr, net.swordie.ms.loaders.containerclasses.FieldInfo info) {
        if (chr.getField().getLifeByTemplateId(CARETAKER_SPOT) instanceof net.swordie.ms.life.npc.Npc) {
            return;
        }
        var spot = net.swordie.ms.loaders.NpcData.getNpcDeepCopyById(CARETAKER_SPOT);
        if (spot == null) {
            return;
        }
        int x = caretakerCoordinate(chr, "managerXpos");
        int y = caretakerCoordinate(chr, "managerYpos");
        var fh = info.findFootHoldBelow(new net.swordie.ms.util.Position(x, y - 2));
        if (fh == null || Math.abs(fh.getYFromX(x) - y) > CARETAKER_FLOOR_SLACK) {
            // the spot isn't on a floor of this house: the default (100, 100) or a spot moved to in another house
            // type can be inside a wall or under the ground there. Stand at the house's own caretaker place instead
            // (where the template map has Amy, else Alvin); the record keeps the chosen spot for the house it was
            // chosen in. Not GMS-captured: what GMS does on another house type isn't known.
            var home = templateCaretakerPosition(info);
            if (home != null) {
                x = home.getX();
                y = home.getY();
                fh = info.findFootHoldBelow(new net.swordie.ms.util.Position(x, y - 2));
            }
        }
        spot.setPosition(new net.swordie.ms.util.Position(x, y));
        spot.setCy(y);
        spot.setRx0(x - 50);
        spot.setRx1(x + 50);
        if (fh != null) {
            spot.setFh(fh.getId());
        }
        spot.setFlip("1".equals(chr.getScriptManager().getQRValue(MENU_RECORD, "managerFlip")));
        spot.setNotRespawnable(true);
        spot.setField(chr.getField());
        chr.getField().spawnLife(spot, chr);
        chr.getScriptManager().showNpcSpecialActionByTemplateId(CARETAKER_SPOT, "summon");
    }

    /** How far (px) a caretaker spot may be from the floor below it and still count as standing on it. */
    private static final int CARETAKER_FLOOR_SLACK = 10;

    /** The template map's caretaker place: its Amy (9400920), else its Alvin, on their floor (x, cy), else its sp portal. */
    private static net.swordie.ms.util.Position templateCaretakerPosition(
            net.swordie.ms.loaders.containerclasses.FieldInfo info) {
        net.swordie.ms.util.Position alvin = null;
        for (var life : info.getLifes().values()) {
            if (life instanceof net.swordie.ms.life.npc.Npc npc) {
                var pos = new net.swordie.ms.util.Position(npc.getPosition().getX(), npc.getCy());
                if (npc.getTemplateId() == AMY) {
                    return pos;
                }
                if (npc.getTemplateId() == ALVIN) {
                    alvin = pos;
                }
            }
        }
        if (alvin != null) {
            return alvin;
        }
        var sp = info.getPortalByName("sp"); // no caretaker in the template map: where characters arrive
        return sp == null ? null : new net.swordie.ms.util.Position(sp.getX(), sp.getY());
    }

    private static int caretakerCoordinate(Char chr, String key) {
        try {
            return Short.parseShort(chr.getScriptManager().getQRValue(MENU_RECORD, key));
        } catch (NumberFormatException ignored) {
            return 100;
        }
    }

    public static boolean canManageCaretaker(Char chr) {
        var instance = chr.getInstance();
        return chr.getFieldID() == HOME_FIELD && instance != null
                && Integer.valueOf(chr.getId()).equals(instance.getProperty(OWNER))
                && caretakerOf(chr) != 0 && menusFor(chr).contains(6);
    }

    public static void openCaretakerPanel(Char chr) {
        if (canManageCaretaker(chr)) {
            OutPacket packet = new OutPacket(net.swordie.ms.handlers.header.OutHeader.OPEN_NAMED_UI);
            packet.encodeByte(1);
            packet.encodeString("UIHousingManager");
            chr.write(packet);
        }
    }

    public static void moveCaretaker(Char chr, int facing) {
        if (!canManageCaretaker(chr) || (facing != 0 && facing != 1)) {
            return;
        }
        var fieldInfo = net.swordie.ms.loaders.FieldData.getFieldInfoById(templateMapFor(chr));
        if (fieldInfo == null) {
            return;
        }
        var pos = chr.getPosition();
        chr.getScriptManager().setQuestEx(MENU_RECORD, Map.of("managerXpos", String.valueOf(pos.getX()),
                "managerYpos", String.valueOf(pos.getY()), "managerFlip", String.valueOf(facing)));
        var old = chr.getField().getLifeByTemplateId(CARETAKER_SPOT);
        if (old != null) {
            chr.getField().removeLife(old.getObjectId(), false);
        }
        spawnCaretakerSpot(chr, fieldInfo);
    }

    /** The Home field and the house maps (871100000-871100039): where a logout returns you to the town square. */
    public static boolean isHomeMap(int fieldId) {
        return fieldId == HOME_FIELD || (fieldId >= 871100000 && fieldId < 871100100);
    }

    /** The town square's portal to your Home (goHome), where GMS puts you after logging out in your Home. */
    public static int returnPortalId() {
        var info = net.swordie.ms.loaders.FieldData.getFieldInfoById(RETURN_MAP);
        var portal = info == null ? null : info.getPortalByName("goHome");
        return portal == null ? 0 : portal.getId();
    }

    /** The portal to log in at: the house portal after a logout in the Home (saved by leaveForcedReturnMap). */
    public static net.swordie.ms.world.field.Portal loginPortal(Char chr, net.swordie.ms.world.field.Field field) {
        if (field == null || field.getId() != RETURN_MAP || field.getInfo() == null) {
            return null;
        }
        var portal = field.getInfo().getPortalByName("goHome");
        return portal != null && portal.getId() == chr.getAvatarData().getCharacterStat().getPortal() ? portal : null;
    }

    /**
     * The Home's own settings (home name, visitor permissions), kept in a server-only record: GMS's own store isn't
     * known. Visitor permission values are GMS's AuthorityFlag (packet capture 2026-11-22, recording-settings-01):
     * 12 all visitors, 11 no random visits, 10 nor while offline, 9 nor while out of the house, 8 none.
     */
    public static final int SETTINGS_RECORD = 89999911; // (89999943 is StorySkipModule.STORY_QR)
    public static final int VISITS_ALL = 12;

    /** the custom home name, or "" for the default (the owner's name + "'s Home") */
    public static String homeName(Char chr) {
        String name = chr.getScriptManager().getQRValue(SETTINGS_RECORD, "name");
        return name == null ? "" : name;
    }

    public static int visitorFlag(Char chr) {
        try {
            return Integer.parseInt(chr.getScriptManager().getQRValue(SETTINGS_RECORD, "visit"));
        } catch (NumberFormatException e) {
            return VISITS_ALL;
        }
    }

    /**
     * Renames the Home as GMS 272.3 does (packet capture 2026-11-22): the field state (slot 27) and the controller
     * (slot 21) get the name, then the storage's property 3 (EXTRA_SYSTEM_RESULT 14).
     */
    public static void setHomeName(Char chr, String name) {
        chr.getScriptManager().setQRValue(SETTINGS_RECORD, "name", name);
        sendHomeName(chr, name);
        OutPacket data = new OutPacket();
        data.encodeShort(3);
        HomeActors.encodeVarInt(data, name.length());
        for (int i = 0; i < name.length(); i++) {
            data.encodeShort(name.charAt(i));
        }
        data.encodeShort(0);
        data.encodeShort(0);
        chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageData(data.getData()));
    }

    /** the name on the Home's field state and controller (after a rename, and on entering a renamed Home) */
    private static void sendHomeName(Char chr, String name) {
        Instance instance = chr.getInstance();
        if (name == null || name.isEmpty() || instance == null
                || !(instance.getProperty(ACTOR_BLOCK) instanceof Integer block)) {
            return;
        }
        int base = ACTOR_ID_BASE + block * ACTORS_PER_HOME;
        chr.write(HomeActors.fieldActors(HomeActors.nameUpdate(base + 1, HomeActors.FIELD_STATE_HASH, 27, name)));
        chr.write(HomeActors.fieldActors(HomeActors.nameUpdate(base + 2, HomeActors.CONTROLLER_HASH, 21, name)));
    }

    /** Visitor permissions as GMS 272.3 sends them: the storage's property 22 (AuthorityFlag). */
    public static void setVisitorFlag(Char chr, int flag) {
        chr.getScriptManager().setQRValue(SETTINGS_RECORD, "visit", String.valueOf(flag));
        OutPacket data = new OutPacket();
        data.encodeShort(22);
        data.encodeLong(flag);
        data.encodeShort(0);
        data.encodeShort(0);
        chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageData(data.getData()));
    }

    /**
     * "Zooming In/Out while viewing your home" (GMS 272.3 capture 2026-11-22): each step stands the character up,
     * locks the UI and zooms the camera over 500 ms (CAMERA_SWITCH 15, scale in thousandths), waits 500 ms, then
     * unlocks. These are the first packets; homeSettings.py waits and calls zoomEnd.
     */
    public static void zoomBegin(Char chr, int scale) {
        chr.write(rawPacket(net.swordie.ms.handlers.header.OutHeader.GROUP_CHAIR_SIT_RESULT, new byte[11]));
        chr.write(net.swordie.ms.connection.packet.field.FieldPacket.curNodeEventEnd(true));
        chr.write(rawPacket(net.swordie.ms.handlers.header.OutHeader.UPDATE_TEMPORARY_SKILL_BAR, new byte[4]));
        chr.write(rawPacket(net.swordie.ms.handlers.header.OutHeader.SET_IN_GAME_DIRECTION_MODE,
                new byte[]{1, 0, 0, 0, 0, 0, 0}));
        OutPacket camera = new OutPacket(net.swordie.ms.handlers.header.OutHeader.CAMERA_SWITCH);
        camera.encodeByte(15);
        camera.encodeByte(1);
        camera.encodeInt(500);
        camera.encodeInt(scale);
        chr.write(camera);
    }

    public static void zoomEnd(Char chr) {
        chr.write(net.swordie.ms.connection.packet.UserLocal.inGameDirectionEvent(
                net.swordie.ms.connection.packet.InGameDirectionEvent.sceneEnd()));
        chr.write(rawPacket(net.swordie.ms.handlers.header.OutHeader.UPDATE_TEMPORARY_SKILL_BAR, new byte[4]));
        chr.write(rawPacket(net.swordie.ms.handlers.header.OutHeader.SET_IN_GAME_DIRECTION_MODE, new byte[]{0, 0}));
    }

    /** CAMERA_SWITCH 2, which GMS sends as the zoom menu opens */
    public static void zoomMenuOpened(Char chr) {
        chr.write(rawPacket(net.swordie.ms.handlers.header.OutHeader.CAMERA_SWITCH, new byte[]{2}));
    }

    private static OutPacket rawPacket(net.swordie.ms.handlers.header.OutHeader header, byte[] body) {
        OutPacket out = new OutPacket(header);
        out.encodeArr(body);
        return out;
    }

    /** Home shopping record (GMS quest-ex 500778): lotteryName, last, reward, t (scripts/npc/homeShopping.py). */
    public static final int SHOPPING_RECORD = 500778;

    /**
     * Start Shopping on a pack (controller RPC 56, the pack key as a zigzag-length ASCII string): GMS 272.3 sets the
     * session value LotteryName and the caretaker offers to go (packet capture 2026-11-22; homeShopping.py). While a
     * trip is running nothing starts (what GMS does then, and collecting, aren't captured yet).
     */
    private static void startShopping(Char chr, byte[] args) {
        String key = null;
        if (args.length > 0) {
            int length = (args[0] & 0xff) >> 1;
            if (args.length >= 1 + length) {
                key = new String(args, 1, length, java.nio.charset.StandardCharsets.US_ASCII);
            }
        }
        if (key == null || HomeShopping.pack(key) == null || !canManageCaretaker(chr)) {
            log.info(String.format("[Home] %s: RequestShopping %s ignored", chr.getName(), key));
            return;
        }
        String running = chr.getScriptManager().getQRValue(SHOPPING_RECORD, "t");
        if (running != null && !running.isEmpty() && shoppingFinished(chr)) {
            collectShopping(chr);
            return;
        }
        if (running != null && !running.isEmpty()) {
            log.info(String.format("[Home] %s: RequestShopping %s while shopping (until %s), record %s", chr.getName(),
                    key, running, chr.getScriptManager().getQRValue(SHOPPING_RECORD)));
            return;
        }
        chr.write(net.swordie.ms.connection.packet.field.FieldPacket.sessionValue("LotteryName", key));
        chr.getScriptManager().startScript(caretakerOf(chr), 0, "homeShopping",
                net.swordie.ms.scripts.ScriptType.Npc, "lotteryName", key);
    }

    /**
     * Sends the shopping record the way GMS 272.3 does when the caretaker heads out (packet capture 2026-11-22): the
     * quest-ex record built up key by key (t; lotteryName; bonusCoin; reward), then record 500778 as started (empty
     * value), then the whole record with last (the start). The client crashed when the started record came first.
     * Times are yy/MM/dd/HH/mm UTC.
     */
    public static void beginShoppingTrip(Char chr, String key, int reward, String start, String end) {
        String t = "t=" + end;
        String[] steps = {t, "lotteryName=" + key + ";" + t, "bonusCoin=0;lotteryName=" + key + ";" + t,
                "bonusCoin=0;lotteryName=" + key + ";reward=" + reward + ",Count:1;" + t};
        for (String step : steps) {
            chr.write(net.swordie.ms.connection.packet.WvsContext.message(
                    net.swordie.ms.connection.packet.model.MessagePacket.questRecordExMessage(SHOPPING_RECORD, step)));
        }
        String trip = "bonusCoin=0;lotteryName=" + key + ";last=" + start
                + ";reward=" + reward + ",Count:1;" + t;
        saveShoppingRecord(chr, QuestStatus.Started, trip);
    }

    /** GMS keeps the started record empty and carries the trip details in a separate quest-ex record. */
    private static void saveShoppingRecord(Char chr, QuestStatus status, String details) {
        var quest = chr.getQuestManager().getOrCreateQuestById(SHOPPING_RECORD);
        synchronized (quest) {
            quest.resetRecord("");
            quest.clearPropertiesEx();
            quest.setQrValueEx(details);
            quest.setStatus(status);
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        }
    }

    private static final java.time.format.DateTimeFormatter RECORD_TIME =
            java.time.format.DateTimeFormatter.ofPattern("yy/MM/dd/HH/mm");

    /**
     * A time in the Home records' format (yy/MM/dd/HH/mm: shopping t / last, caretaker lTime), on the client's clock
     * (FileTime.clientZone): the client counts down against the time the server gives it, so a UTC string on a
     * server whose reset zone isn't UTC shows hours off.
     */
    public static String recordTime(long epochMillis) {
        return java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(epochMillis),
                net.swordie.ms.util.FileTime.clientZone()).format(RECORD_TIME);
    }

    /** The epoch millis of a Home record time (recordTime), or 0 when it isn't one. */
    public static long recordMillis(String recordTime) {
        try {
            return java.time.LocalDateTime.parse(recordTime, RECORD_TIME)
                    .atZone(net.swordie.ms.util.FileTime.clientZone()).toInstant().toEpochMilli();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** Caretaker record (GMS quest-ex 500773): manager=1 Alvin, manager=0 Amy, set when one takes the job. */
    public static final int CARETAKER_RECORD = 500773;
    private static final int AMY = 9400920;
    private static final int ALVIN = 9400921;
    /**
     * Jenny, the third caretaker (Etc/myHome.img Manager/2, stats record 501467; manager=2 in 500773 is inferred from
     * Amy 0 and Alvin 1). GMS makes her available with [Home] My Neighbor Jenny (65444, "Jenny is now available as a
     * caretaker"). Which of the Jenny NPCs is the caretaker isn't captured: 9401160, the one after the episode's.
     */
    public static final int JENNY = 9401160;
    public static final int JENNY_QUEST = 65444;
    /** Jenny's attribute record (Etc/myHome.img Manager/2/statsQuestID) */
    public static final int JENNY_STATS = 501467;

    /** A caretaker's attribute record (s1 Housework ... s5 Closeness): Amy 501465, Alvin 501466, Jenny 501467. */
    public static int caretakerStatsRecord(int manager) {
        return manager == ALVIN ? 501466 : manager == JENNY ? JENNY_STATS : 501465;
    }
    /** The record the caretaker panel's Jenny tab needs (UImyHome.img manager/$tab2 condition: man=1). */
    public static final int JENNY_TAB_RECORD = 501024;

    /** The character's caretaker NPC (9400920 Amy, 9400921 Alvin), or 0 before one is chosen. */
    public static int caretakerOf(Char chr) {
        String manager = chr.getScriptManager().getQRValue(CARETAKER_RECORD, "manager");
        if (manager == null || manager.isEmpty()) {
            // chosen before the record was kept: GMS completes 64609 when Alvin takes the job, 64608 for Amy
            var qm = chr.getQuestManager();
            return qm.hasQuestCompleted(64609) ? ALVIN : qm.hasQuestCompleted(64608) ? AMY : 0;
        }
        return "1".equals(manager) ? ALVIN : "0".equals(manager) ? AMY : "2".equals(manager) ? JENNY : 0;
    }

    private static void spawnTemplateNpcs(Char chr, int template) {
        Template t = TEMPLATES.get().get(template);
        var info = t == null ? null : net.swordie.ms.loaders.FieldData.getFieldInfoById(t.mapId());
        if (info == null || chr.getField() == null) {
            return;
        }
        var sm = chr.getScriptManager();
        spawnCaretakerSpot(chr, info);
        // Once a caretaker is chosen (record 500773, GMS 272.3 packet captures 2026-11-21) neither Amy nor Alvin stands
        // in the house any more (GMS, Sena's screenshots 2026-11-22): the caretaker is drawn at the Caretaker spot
        // (9400930). They aren't spawned then, and ones left in the field from the tutorial are removed (hiding them
        // left them visible).
        boolean chosen = caretakerOf(chr) != 0;
        for (var life : info.getLifes().values()) {
            if (chosen && life instanceof net.swordie.ms.life.npc.Npc npc
                    && (npc.getTemplateId() == AMY || npc.getTemplateId() == ALVIN)) {
                var left = chr.getField().getLifeByTemplateId(npc.getTemplateId());
                if (left instanceof net.swordie.ms.life.npc.Npc) {
                    chr.getField().removeLife(left.getObjectId(), false);
                }
                continue;
            }
            if (life instanceof net.swordie.ms.life.npc.Npc npc
                    && !(chr.getField().getLifeByTemplateId(npc.getTemplateId()) instanceof net.swordie.ms.life.npc.Npc)) {
                // GMS (packet capture 2026-11-21): the template map's own foothold, cy and range (Alvin on the house
                // floor, fh 3 at y 116); the Home field's own footholds are only the ground below the house
                var spawned = net.swordie.ms.loaders.NpcData.getNpcDeepCopyById(npc.getTemplateId());
                if (spawned == null) {
                    continue;
                }
                spawned.setPosition(new net.swordie.ms.util.Position(npc.getPosition().getX(), npc.getCy()));
                spawned.setCy(npc.getCy());
                spawned.setRx0(npc.getRx0());
                spawned.setRx1(npc.getRx1());
                spawned.setFh(npc.getFh());
                spawned.setFlip(npc.isFlip());
                spawned.setNotRespawnable(true);
                spawned.setField(chr.getField());
                chr.getField().spawnLife(spawned, chr);
                // the caretakers (9400920 / 9400921) carry Npc.wz info/hide = 1, so the client keeps them hidden
                // until told otherwise; GMS shows them in the house during the tutorial
                sm.hideNpcByTemplateId(npc.getTemplateId(), false, false);
            }
        }
    }

    /** Caretaker's Support skills (String/Skill.img): EXP, Boss Attack Power, Attack Power & Magic ATT, Critical Rate. */
    public static final int[] CARETAKER_SUPPORT = {80011827, 80011830, 80011831, 80011832};
    /**
     * Each buff by level (MapleStory Wiki, Home: Caretaker's Support): level 1 at 0 Closeness, one level per 20 up
     * to level 6 at 100. EXP %, Boss Damage %, Attack Power and Magic ATT, Critical Rate %.
     */
    private static final int[][] CARETAKER_VALUES = {
            {5, 6, 7, 8, 9, 10},
            {10, 11, 12, 13, 14, 15},
            {15, 18, 21, 24, 27, 30},
            {10, 12, 14, 16, 18, 20},
    };

    /**
     * Gives Caretaker's Support {@code choice} (0-3). 10 minutes, one more per 5 Housework up to 30 at 100 (Wiki).
     * Closeness and Housework aren't kept yet (how talks and gifts raise them isn't known), so both count as 0:
     * level 1 for 10 minutes.
     */
    public static void caretakerSupport(Char chr, int choice, int closeness, int housework) {
        if (choice < 0 || choice >= CARETAKER_SUPPORT.length) {
            return;
        }
        applyCaretakerSupport(chr, choice, closeness, 10 + Math.min(100, Math.max(0, housework)) / 5);
    }

    public static void applyCaretakerSupport(Char chr, int choice, int closeness, int minutes) {
        if (choice < 0 || choice >= CARETAKER_SUPPORT.length) {
            return;
        }
        int level = Math.min(5, Math.max(0, closeness) / 20);
        int value = CARETAKER_VALUES[choice][level];
        int seconds = minutes * 60;
        int skill = CARETAKER_SUPPORT[choice];
        var tsm = chr.getTemporaryStatManager();
        for (int i = 0; i < CARETAKER_SUPPORT.length; i++) {
            tsm.removeStatsBySkill(CARETAKER_SUPPORT[i]);
        }
        java.util.List<net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat> stats = switch (choice) {
            case 0 -> List.of(net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieEXP);
            case 1 -> List.of(net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBDR);
            case 2 -> List.of(net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndiePAD,
                    net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieMAD);
            default -> List.of(net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieCr);
        };
        for (var cts : stats) {
            tsm.putCharacterStatValue(cts, new net.swordie.ms.client.character.skills.Option(value, skill, seconds),
                    true);
        }
        tsm.sendSetStatPacket();
        log.info(String.format("[Home] %s got Caretaker's Support %d (%d for %d s)", chr.getName(), skill, value,
                seconds));
    }


    /** A furniture item's info/type, info/onInteract and state count (for HomeFurniture). */
    static String furnitureType(int itemId) {
        FurnitureInfo info = FURNITURE.get().get(itemId);
        return info == null || info.type() == null ? "" : info.type();
    }

    static String furnitureOnInteract(int itemId) {
        FurnitureInfo info = FURNITURE.get().get(itemId);
        return info == null || info.onInteract() == null ? "" : info.onInteract();
    }

    static int furnitureStates(int itemId) {
        FurnitureInfo info = FURNITURE.get().get(itemId);
        return info == null ? 1 : Math.max(1, info.states());
    }

    /** Puts a placed furniture in the given state and shows it to everyone in the house. */
    static void setState(Char chr, long sn, int objectId, int state) {
        Instance instance = chr.getInstance();
        Object ownerId = instance == null ? null : instance.getProperty(OWNER);
        List<Piece> pieces = ownerId instanceof Integer id ? FURNISHINGS.get(key(id)) : null;
        if (pieces == null) {
            return;
        }
        for (Piece p : pieces) {
            if (p.sn == sn && p.placed && !p.deleted) {
                p.state = Math.floorMod(state, furnitureStates(p.itemId));
                OutPacket objects = new OutPacket();
                HomeActors.encodeFurnitureState(objects, objectId, furnitureClass(p.itemId), p.state);
                chr.getField().broadcastPacket(HomeActors.fieldActors(objects.getData()));
                return;
            }
        }
    }

    /** Moves a placed furniture to its next state and shows it to everyone in the house; the new state. */
    /**
     * A light switched on or off, as GMS 272.3 does for the Crystal Chandelier (packet capture 2026-11-22,
     * recording-lighting): the furniture's light properties (slot 26 "B=1;G=1;Radius=..;Power=..;R=1", 30 power, 31
     * radius), the field state's LightMode (slot 24: 1 darkens the house), the furniture's light RPC 53 (r, g, b,
     * power, radius, 100), then its state (slot 21). On: power 30000, radius 3000; off: 0, 300. Each light's own
     * script (onInteract furniture_<item>) sets these in GMS; the other lights' values aren't captured, so they all use
     * the chandelier's. LightMode is 1 while any light in the house is on (one light was captured).
     */
    static boolean isScriptLight(int itemId) {
        return "light".equals(furnitureType(itemId)) && !furnitureOnInteract(itemId).startsWith("furniture_animationOnOff")
                && furnitureStates(itemId) > 1;
    }

    static int toggleLight(Char chr, long sn, int objectId) {
        Instance instance = chr.getInstance();
        Object ownerId = instance == null ? null : instance.getProperty(OWNER);
        List<Piece> pieces = ownerId instanceof Integer id ? FURNISHINGS.get(key(id)) : null;
        if (pieces == null || !(instance.getProperty(ACTOR_BLOCK) instanceof Integer block)) {
            return -1;
        }
        Piece piece = null;
        boolean otherOn = false;
        synchronized (pieces) {
            for (Piece p : pieces) {
                if (p.sn == sn && p.placed && !p.deleted) {
                    piece = p;
                } else if (p.placed && !p.deleted && p.state == 1 && isScriptLight(p.itemId)) {
                    otherOn = true;
                }
            }
        }
        if (piece == null) {
            return -1;
        }
        boolean on = piece.state == 0;
        var field = chr.getField();
        int lit = litCount((Integer) ownerId, piece.template) + (on ? 1 : -1);
        for (OutPacket packet : lightPackets(objectId, furnitureClass(piece.itemId),
                ACTOR_ID_BASE + block * ACTORS_PER_HOME + 1, on, Math.max(0, lit))) {
            field.broadcastPacket(packet);
        }
        return nextState(chr, sn, objectId);
    }

    /** The lights switched on among the furniture placed in this house (the field state's slot 24). */
    private static int litCount(int ownerId, int template) {
        List<Piece> pieces = FURNISHINGS.get(key(ownerId));
        if (pieces == null) {
            return 0;
        }
        int n = 0;
        synchronized (pieces) {
            for (Piece p : pieces) {
                if (p.placed && !p.deleted && p.template == template && p.state == 1 && isScriptLight(p.itemId)) {
                    n++;
                }
            }
        }
        return n;
    }

    private static List<OutPacket> lightPackets(int objectId, int classHash, int fieldStateId, boolean on,
                                                int litCount) {
        float power = on ? 30000f : 0f;
        float radius = on ? 3000f : 300f;
        List<OutPacket> out = new ArrayList<>();
        OutPacket light = new OutPacket();
        ActorPacket.beginObject(light, objectId, classHash);
        light.encodeShort(26);
        String props = String.format("B=1;G=1;Radius=%d;Power=%d;R=1", (int) radius, (int) power);
        HomeActors.encodeVarInt(light, props.length());
        light.encodeArr(props.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        light.encodeShort(30);
        light.encodeInt(Float.floatToIntBits(power));
        light.encodeShort(31);
        light.encodeInt(Float.floatToIntBits(radius));
        ActorPacket.endObject(light);
        out.add(HomeActors.fieldActors(light.getData()));
        OutPacket mode = new OutPacket();
        ActorPacket.beginObject(mode, fieldStateId, HomeActors.FIELD_STATE_HASH);
        mode.encodeShort(24); // the lit furniture count
        mode.encodeInt(litCount);
        ActorPacket.endObject(mode);
        out.add(HomeActors.fieldActors(mode.getData()));
        java.nio.ByteBuffer args = java.nio.ByteBuffer.allocate(24).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        args.putFloat(1f).putFloat(1f).putFloat(1f).putFloat(power).putFloat(radius).putInt(100);
        out.add(HomeActors.fieldActorRpc(objectId, 53, args.array()));
        return out;
    }

    /** On entering a Home: the lights left on, so the house is dark around them again (as toggleLight). */
    private static void sendLightsOn(Char chr, List<Piece> pieces, int base, int template, int ownerId) {
        if (pieces == null) {
            return;
        }
        synchronized (pieces) {
            for (int k = 0; k < pieces.size(); k++) {
                Piece p = pieces.get(k);
                if (p.placed && !p.deleted && p.template == template && p.state == 1 && isScriptLight(p.itemId)) {
                    for (OutPacket packet : lightPackets(base + PIECE_OFFSET + k, furnitureClass(p.itemId),
                            base + 1, true, litCount(ownerId, template))) {
                        chr.write(packet);
                    }
                }
            }
        }
    }

    static int nextState(Char chr, long sn, int objectId) {
        Instance instance = chr.getInstance();
        Object ownerId = instance == null ? null : instance.getProperty(OWNER);
        List<Piece> pieces = ownerId instanceof Integer id ? FURNISHINGS.get(key(id)) : null;
        if (pieces == null) {
            return -1;
        }
        for (Piece p : pieces) {
            if (p.sn == sn && p.placed && !p.deleted) {
                p.state = (p.state + 1) % furnitureStates(p.itemId);
                OutPacket objects = new OutPacket();
                HomeActors.encodeFurnitureState(objects, objectId, furnitureClass(p.itemId), p.state);
                chr.getField().broadcastPacket(HomeActors.fieldActors(objects.getData()));
                return p.state;
            }
        }
        return -1;
    }

    /** How many people can sit on a furniture item at once (its info/sitSlots). */
    static int sitSlots(int itemId) {
        FurnitureInfo info = FURNITURE.get().get(itemId);
        return info == null ? 0 : info.sitSlots();
    }

    /**
     * The actor class for a furniture item, from its Item.wz info: interact = chair (beds, sofas ...) is an
     * AHousingChair, type mannequin / punchingGame / passwordGame / vending the matching class, the rest
     * AHousingFurniture.
     */
    static int furnitureClass(int itemId) {
        FurnitureInfo info = FURNITURE.get().get(itemId);
        if (info == null) {
            return HomeActors.FURNITURE_HASH;
        }
        // Diagnostic only. If a bed renders under AHousingFurniture but not AHousingChair,
        // its missing appearance is in the chair actor's initialization, not its item data.
        if (ServerSettings.getBoolean("test.homeGenericFurniture", false)) {
            return HomeActors.FURNITURE_HASH;
        }
        if ("chair".equals(info.interact())) {
            return HomeActors.CHAIR_HASH;
        }
        return switch (info.type()) {
            case "mannequin" -> HomeActors.MANNEQUIN_HASH;
            case "punchingGame" -> HomeActors.PUNCHING_GAME_HASH;
            case "passwordGame" -> HomeActors.PWD_GAME_HASH;
            case "vending" -> HomeActors.VENDING_MACHINE_HASH;
            default -> HomeActors.FURNITURE_HASH;
        };
    }

    /** A test option's slot list ("ctrl=20+22"), or null (all slots) when the option isn't there. */
    private static java.util.Set<Integer> slotOption(String opts, String name) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?<![a-z])" + name + "=([0-9+]*)").matcher(opts);
        if (!m.find()) {
            return null;
        }
        java.util.Set<Integer> slots = new java.util.HashSet<>();
        for (String n : m.group(1).split("\\+")) {
            if (!n.isEmpty()) {
                slots.add(Integer.parseInt(n));
            }
        }
        return slots;
    }

    /** A test option's number ("cn=28"), or the default. */
    private static int intOption(String opts, String name, int def) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?<![a-z])" + name + "=(\\d{1,3})").matcher(opts);
        return m.find() ? Integer.parseInt(m.group(1)) : def;
    }

    /**
     * A server RPC the client called on a Home actor. RequestShoppingAndCollectionInfo (sent on the controller once the
     * house has loaded) is answered with GMS's SetShoppingInfo and SetCollectionInfo (HomeShopping).
     */
    public static void handleRpc(Char chr, int objectId, int rpc, byte[] args) {
        int local = (objectId - ACTOR_ID_BASE) % ACTORS_PER_HOME;
        if (local == 2 && rpc == HomeActors.RPC_SET_CONSTRUCTION_INFO) {
            setConstructionInfo(chr, args);
            return;
        }
        if (local == 2 && rpc == HomeActors.RPC_REQUEST_SHOPPING_AND_COLLECTION_INFO) {
            // GMS 272.3 (packet capture 2026-11-22): every shopping pack and collection (HomeShopping)
            log.info(String.format("[Home] %s: RequestShoppingAndCollectionInfo", chr.getName()));
            chr.write(HomeActors.fieldActorRpc(objectId, HomeActors.RPC_SET_SHOPPING_INFO,
                    HomeShopping.shoppingInfoArgs()));
            java.util.Set<Integer> set = collected(chr.getId());
            List<Integer> items;
            synchronized (set) {
                items = new ArrayList<>(set);
            }
            chr.write(HomeActors.fieldActorRpc(objectId, HomeActors.RPC_SET_COLLECTION_INFO,
                    HomeShopping.collectionInfoArgs(items)));
            return;
        }
        if (rpc == HomeActors.RPC_COLLECT_SHOPPING) {
            if (args.length == 0 && local == 2 && objectId == ownControllerId(chr)) {
                collectShopping(chr);
            }
            return;
        }
        if (local == 2 && rpc == HomeActors.RPC_REQUEST_SHOPPING) {
            startShopping(chr, args);
            return;
        }
        if (local >= PIECE_OFFSET && rpc == HomeActors.RPC_UPDATE_FURNITURE_STATUS) {
            updateFurnitureStatus(chr, objectId, args);
            return;
        }
        if (local >= PIECE_OFFSET && rpc == HomeActors.RPC_MOVE_TO_INVENTORY) {
            moveToInventory(chr, objectId);
            return;
        }
        if (local == 2 && rpc == HomeActors.RPC_STORE_ALL_FURNITURE) {
            storeAllPlaced(chr);
            return;
        }
        if (local == 2 && rpc == HomeActors.RPC_DELETE_FURNITURE && args.length >= Long.BYTES) {
            deleteFurniture(chr, java.nio.ByteBuffer.wrap(args).order(java.nio.ByteOrder.LITTLE_ENDIAN).getLong());
            return;
        }
        if (local == 2 && rpc == HomeActors.RPC_INSTALL_FURNITURE) {
            installFurniture(chr, args);
            return;
        }
        if (local == 2 && rpc == HomeActors.RPC_REQUEST_COLLECTION_REWARD) {
            claimCollectionReward(chr, args);
            return;
        }
        log.info(String.format("[Home] %s: RPC %d on Home actor %d (not implemented yet), args %s", chr.getName(),
                rpc, objectId, net.swordie.ms.util.Util.readableByteArray(args)));
    }

    private static void collectShopping(Char chr) {
        if (shoppingFinished(chr)) {
            chr.getScriptManager().startScript(caretakerOf(chr), 0, "homeShoppingCollect",
                    net.swordie.ms.scripts.ScriptType.Npc);
        }
    }

    /** Whether a shopping trip has ended and its furnishing hasn't been collected (record 500778's t has passed). */
    public static boolean shoppingFinished(Char chr) {
        return shoppingDeadlinePassed(chr) && canManageCaretaker(chr);
    }

    private static boolean shoppingDeadlinePassed(Char chr) {
        String t = chr.getScriptManager().getQRValue(SHOPPING_RECORD, "t");
        long end = t == null || t.isEmpty() ? 0 : recordMillis(t);
        return end > 0 && end <= System.currentTimeMillis();
    }

    /** GMS initializes the owner's storage while still in town on the completed-trip login (2026-11-30). */
    /** The owner of the Home the character is in (its instance's owner), or the character's own id. */
    public static int ownerOf(Char chr) {
        Instance instance = chr.getInstance();
        return instance != null && instance.getProperty(OWNER) instanceof Integer id ? id : chr.getId();
    }

    public static void notifyFinishedShoppingOnLogin(Char chr) {
        // GMS 272.3 sends the storage (EXTRA_SYSTEM_RESULT 14) at every login, before the first SET_FIELD, wherever the
        // character is (every login in the captures, Stone Colossus and Princess No included). Without it the Home
        // bar's Furniture Storage opened outside the Home crashes the client (Sena, 2026-12-01): sent once the
        // character has a Home (64590 done at Mushroom Park).
        if (chr.getQuestManager().hasQuestCompleted(QUEST_PLACE_OF_YOUR_OWN)) {
            sendStorage(chr);
        }
        if (shoppingDeadlinePassed(chr)) {
            sendStorage(chr);
            chr.write(WvsContext.extraSystemHousingShoppingComplete());
        }
    }

    /**
     * The furnishing a finished trip brought back (record 500778's reward, "item,Count:n"), or {0, 0}.
     */
    public static int[] shoppingReward(Char chr) {
        String reward = chr.getScriptManager().getQRValue(SHOPPING_RECORD, "reward");
        try {
            String[] p = reward.split(",Count:");
            return new int[]{Integer.parseInt(p[0].trim()), p.length > 1 ? Integer.parseInt(p[1].trim()) : 1};
        } catch (RuntimeException e) {
            return new int[]{0, 0};
        }
    }

    /**
     * Closes a finished trip's record as GMS 272.3 does when the furnishing is handed over (capture
     * gms-20261122-091333): the ex record loses t, lotteryName and bonusCoin one at a time, record 500778 goes back to
     * not started, then the ex record is last (now) and reward. The item itself is given before (homeShoppingCollect).
     */
    public static void closeShoppingTrip(Char chr) {
        var sm = chr.getScriptManager();
        String key = sm.getQRValue(SHOPPING_RECORD, "lotteryName");
        String last = sm.getQRValue(SHOPPING_RECORD, "last");
        String reward = sm.getQRValue(SHOPPING_RECORD, "reward");
        String tail = "last=" + last + ";reward=" + reward;
        String[] steps = {"bonusCoin=0;lotteryName=" + key + ";" + tail, "bonusCoin=0;" + tail, tail};
        for (String step : steps) {
            chr.write(net.swordie.ms.connection.packet.WvsContext.message(
                    net.swordie.ms.connection.packet.model.MessagePacket.questRecordExMessage(SHOPPING_RECORD, step)));
        }
        saveShoppingRecord(chr, QuestStatus.NotStarted, "last=" + recordTime(System.currentTimeMillis())
                + ";reward=" + reward);
        log.info(String.format("[Home] %s collected shopping %s (%s)", chr.getName(), key, reward));
    }

    /**
     * Quest-ex 500767 holds which Home bar menus are open: the client enables a button only when its key is "1".
     * The bar (0x1461022c0) builds its buttons in this order, each with its own check: 1 construction (Build),
     * 2 furniture (Furnishing Storage), 3 install (Place Furnishings), 4 community (invite), 5 randomvisit,
     * 6 management, 7 config (0x1460e3390 key 1, 0x1460dab50 key 2, 0x1460da450 key 3, ..., 0x1460e5c90 key 6,
     * 0x1460e2310 key 7). Quest.wz never sets it; GMS opens them as the [Home] tutorial (500763) goes. Footage
     * (2026-11-20/21): Place Furnishings and config (the light bulb) are on from the first time in the house
     * (64591 done), Furnishing Storage from [Home] A Nice Place to Sit (64594), the other four still off at
     * [Home] Housewarming Party Prep (64597); packet captures: invite (4) with [Home] Housewarming Party Invitations
     * (64600), Build (1) after [Home] A Brand New Home (64605); after the last tutorial quest (64610) 1-4, 6 and 7, as GMS's
     * record has them, and 5 once [Home] A Neighborly Competition (500766) is done. A character that never started
     * the tutorial (64590) has every menu.
     */
    public static final int MENU_RECORD = 500767;
    private static final int MENU_KEYS = 7;
    private static final int QUEST_PLACE_OF_YOUR_OWN = 64590;
    private static final int QUEST_TUTORIAL_LAST = 64610;
    private static final int QUEST_NEIGHBORLY_COMPETITION = 500766;

    /** The menu keys the character should have now. */
    private static java.util.Set<Integer> menusFor(Char chr) {
        var qm = chr.getQuestManager();
        // GMS completes 500763 already at Mushroom Park (packet capture 2026-11-21); the tutorial runs from 64590
        // until its last quest (64610) is done
        boolean inTutorial = qm.hasQuestInProgress(QUEST_PLACE_OF_YOUR_OWN)
                || (qm.hasQuestCompleted(QUEST_PLACE_OF_YOUR_OWN) && !qm.hasQuestCompleted(QUEST_TUTORIAL_LAST));
        if (qm.hasQuestCompleted(QUEST_TUTORIAL_LAST)) {
            // GMS 272.3 packet captures (2026-11-21, recordings 04 and 05): after [Home] A Caretaker's Duties the
            // record has 1, 2, 3, 4, 6 and 7; random visit (5) with [Home] A Neighborly Competition (500766) done
            // (packet capture 2026-11-26, questamy-what_doing_today-vitamin_d)
            java.util.Set<Integer> open = new java.util.TreeSet<>(List.of(1, 2, 3, 4, 6, 7));
            if (qm.hasQuestCompleted(QUEST_NEIGHBORLY_COMPETITION)) {
                open.add(5);
            }
            return open;
        }
        if (!inTutorial) {
            java.util.Set<Integer> all = new java.util.TreeSet<>();
            for (int k = 1; k <= MENU_KEYS; k++) {
                all.add(k);
            }
            return all;
        }
        java.util.Set<Integer> open = new java.util.TreeSet<>();
        if (qm.hasQuestCompleted(QUEST_HOME_SWEET_HOME)) {
            open.add(3);
            open.add(7);
        }
        if (qm.hasQuestInProgress(QUEST_NICE_PLACE_TO_SIT) || qm.hasQuestCompleted(QUEST_NICE_PLACE_TO_SIT)) {
            open.add(2);
        }
        // GMS 272.3 packet captures (2026-11-21): 4 (invite) when [Home] Housewarming Party Invitations (64600)
        // starts, 1 (Build) when [Home] A Brand New Home (64605) is done
        if (qm.hasQuestInProgress(QUEST_INVITATIONS) || qm.hasQuestCompleted(QUEST_INVITATIONS)) {
            open.add(4);
        }
        if (qm.hasQuestCompleted(QUEST_BRAND_NEW_HOME)) {
            open.add(1);
        }
        return open;
    }

    /**
     * Undoes the whole [Home] tutorial for the character (!resethome, !homescene): A Place of Your Own (500763), every
     * tutorial quest (64590-64610) with their records (rMap, cid), the tutorial's own record (HOME_QR: bed, armchair
     * ...) and the house itself, then sends the Home bar again. The flyer (500763, selfStart) can be started again.
     */
    public static String resetTutorial(Char chr) {
        var qm = chr.getQuestManager();
        qm.removeQuest(500763);
        for (int q = QUEST_PLACE_OF_YOUR_OWN; q <= QUEST_TUTORIAL_LAST; q++) {
            qm.removeQuest(q);
        }
        qm.removeQuest(net.swordie.ms.constants.GameConstants.HOME_QR);
        // everything else the Home keeps on the character: the count and return-map records (64611-64613), shopping
        // (500778), the caretaker (500773) and their stats (501465-501467), Jenny's tab (501024) and quest (65444),
        // the daily records (501416), the collection rewards (501439-501446), the Home name / visitor settings and
        // [Home] A Neighborly Competition (500766)
        for (int q : new int[]{64611, COUNT_RECORD, 64613, SHOPPING_RECORD, CARETAKER_RECORD, 501465, 501466,
                JENNY_STATS, JENNY_TAB_RECORD, JENNY_QUEST, 501416, SETTINGS_RECORD, QUEST_NEIGHBORLY_COMPETITION}) {
            qm.removeQuest(q);
        }
        for (HomeShopping.Collection c : HomeShopping.COLLECTIONS.get()) {
            qm.removeQuest(c.record());
        }
        CAME_FROM.remove(chr.getId());
        String result = resetHome(chr);
        refreshMenu(chr);
        return result;
    }

    /**
     * GMS: the [Home] tutorial is done once per account per world, and then every character of the account on that
     * world has the Home (Quest.wz 64590: "Upon completing the tutorial, all of your characters on this account will
     * gain access to the [Home] function"; a GMS player, 2026-11-28: the flyer doesn't come up on the others). A
     * character that hasn't started the tutorial, logging in after another character of the account finished it,
     * gets the flyer (500763) and the tutorial quests (64590-64610) completed, so the flyer's quest icon doesn't show
     * and the Home bar has the finished tutorial's menus. How GMS marks the other characters isn't known (inferred).
     */
    public static void shareFinishedTutorial(Char chr) {
        var qm = chr.getQuestManager();
        if (qm.hasQuestCompleted(QUEST_TUTORIAL_LAST) || qm.hasQuestInProgress(500763)
                || qm.hasQuestCompleted(500763)) {
            return;
        }
        for (int q = QUEST_PLACE_OF_YOUR_OWN; q <= QUEST_TUTORIAL_LAST; q++) {
            if (qm.hasQuestInProgress(q) || qm.hasQuestCompleted(q)) {
                return; // this character is doing the tutorial itself
            }
        }
        if (!HomeStore.accountFinishedTutorial(chr.getId(), QUEST_TUTORIAL_LAST)) {
            return;
        }
        completeSilently(chr, 500763);
        for (int q = QUEST_PLACE_OF_YOUR_OWN; q <= QUEST_TUTORIAL_LAST; q++) {
            completeSilently(chr, q);
        }
        refreshMenu(chr);
        log.info(String.format("[Home] %s: the account's Home tutorial is done on another character; its quests "
                + "completed here too", chr.getName()));
    }

    /** As ScriptManager.completeQuestNoRewards: completed, no rewards, no scripts. */
    private static void completeSilently(Char chr, int questId) {
        var qm = chr.getQuestManager();
        var quest = qm.getQuestById(questId);
        boolean fresh = quest == null;
        if (fresh) {
            quest = net.swordie.ms.loaders.QuestData.createQuestFromId(questId);
            if (quest == null) {
                return;
            }
        }
        quest.setCompletedTime(net.swordie.ms.util.FileTime.currentTime());
        quest.setStatus(net.swordie.ms.enums.QuestStatus.Completed);
        qm.addQuest(quest);
        boolean recordSentByAdd = fresh && (quest.getProperties() == null || quest.getProperties().isEmpty())
                && !net.swordie.ms.constants.QuestConstants.EX_ONLY_RECORDS.contains(questId);
        if (!recordSentByAdd) {
            qm.sendRecord(quest);
        }
    }

    /** Sends the Home bar menus the character should have (scripts call this after a tutorial quest changes). */
    public static void refreshMenu(Char chr) {
        unlockMenu(chr);
    }

    private static void unlockMenu(Char chr) {
        var quest = chr.getQuestManager().getQuestById(MENU_RECORD);
        String value = quest == null || quest.getQRValue() == null ? "" : quest.getQRValue();
        java.util.Map<String, String> kv = new java.util.LinkedHashMap<>();
        for (String part : value.split(";")) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                kv.put(part.substring(0, eq), part.substring(eq + 1));
            }
        }
        java.util.Set<Integer> open = menusFor(chr);
        boolean changed = false;
        for (int k = 1; k <= MENU_KEYS; k++) {
            String want = open.contains(k) ? "1" : "0";
            String key = String.valueOf(k);
            if (!want.equals(kv.getOrDefault(key, "0")) || !kv.containsKey(key)) {
                kv.put(key, want);
                changed = true;
            }
        }
        if (changed) {
            StringBuilder sb = new StringBuilder();
            kv.forEach((k, v) -> sb.append(sb.length() == 0 ? "" : ";").append(k).append('=').append(v));
            net.swordie.ms.handlers.user.ClientRecordHandler.setQuestEx(chr, MENU_RECORD, sb.toString());
            log.info(String.format("[Home] %s: Home menus (quest-ex %d = %s)", chr.getName(), MENU_RECORD, sb));
        }
    }

    /**
     * The override is only for comparing known client-data templates. Reject unknown IDs
     * instead of sending a TemplateID the client cannot resolve during BeginPlay.
     */
    static int configuredTemplate(int requested) {
        return TEMPLATES.get().containsKey(requested) && !PARTS.get().getOrDefault(requested, List.of()).isEmpty()
                ? requested : FIRST_TEMPLATE;
    }

    /**
     * The WZ template map associated with this Home instance. Unlike HOME_FIELD
     * this contains the Construction visuals and housingGrid. This mapping is
     * useful for opt-in SET_FIELD background-override experiments.
     */
    public static int templateMapFor(Char chr) {
        Instance instance = chr.getInstance();
        if (instance == null || !(instance.getProperty(ACTOR_BLOCK) instanceof Integer)) {
            return 0;
        }
        Object selected = instance.getProperty(TEMPLATE);
        int templateId = configuredTemplate(selected instanceof Integer id ? id : FIRST_TEMPLATE);
        Template template = TEMPLATES.get().get(templateId);
        return template == null ? 0 : template.mapId();
    }

    /**
     * SET_FIELD's map image for a field: a Home field is drawn from its Construction template's map (templateMapID),
     * as Etc/myHome.img pairs them; every other field from its own (0).
     */
    public static int mapImageFor(Char chr, net.swordie.ms.world.field.Field field) {
        if (field == null || field.getId() != HOME_FIELD
                || ServerSettings.getBoolean("test.homeNoMapImage", false)) {
            return 0;
        }
        return templateMapFor(chr);
    }

    /**
     * The Construction templates the owner can build (the controller's m_UnlockInventory): the Little Mushroom House
     * (GMS footage lists it beside the bigger house), the one they live in, the ones their blueprints unlocked, plus
     * test.homeUnlockTemplates.
     */
    static List<Integer> unlockedTemplates(int charId, int current) {
        List<Integer> out = new ArrayList<>();
        out.add(FIRST_TEMPLATE);
        if (current != FIRST_TEMPLATE) {
            out.add(current);
        }
        house(charId).unlocked.stream().sorted().filter(t -> !out.contains(t) && TEMPLATES.get().containsKey(t))
                .forEach(out::add);
        for (String part : ServerSettings.getString("test.homeUnlockTemplates", "").split(",")) {
            try {
                int id = Integer.parseInt(part.trim());
                if (!out.contains(id) && TEMPLATES.get().containsKey(id)) {
                    out.add(id);
                }
            } catch (NumberFormatException ignored) {
                // blank or not a number
            }
        }
        return out;
    }

    private static final String SEATS = "homeSeats";

    /** Who sits where, and where the character stood when they sat down. */
    private record Sitting(long sn, net.swordie.ms.util.Position at) {
    }

    private static final Map<Integer, Sitting> SITTING = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * USER_MOVE in a Home. GMS 272.3 (packet capture 2026-11-22, recording-sitting) puts the character on the seat
     * with a TELEPORT and answers the use (GameUserRpcHandler.replyIfAsked); getting up comes as the client's
     * stand-up request (USER_SIT_REQUEST -1, standUp).
     */
    public static void onUserMove(Char chr) {
        // Getting up is the client's own stand-up request (standUp); a seated character doesn't move in GMS, so
        // movement no longer frees the seat.
    }

    /**
     * USER_SIT_REQUEST -1 in a Home while on a chair: GMS 272.3 (recording-sitting) answers GROUP_CHAIR_SIT_RESULT (all
     * 0), the chair's seat list without the character, then SIT_RESULT (Char.getUp). False when not on a Home chair.
     */
    public static boolean standUp(Char chr) {
        return freeSeat(chr, true);
    }

    private static boolean freeSeat(Char chr, boolean gmsStandUp) {
        Sitting sitting = SITTING.remove(chr.getId());
        if (sitting == null) {
            return false;
        }
        Instance instance = chr.getInstance();
        if (instance == null || !(instance.getProperty(SEATS) instanceof Map<?, ?> seats)
                || !(seats.get(sitting.sn()) instanceof int[] chairSeats)
                || !(instance.getProperty(ACTOR_BLOCK) instanceof Integer block)
                || !(instance.getProperty(OWNER) instanceof Integer ownerId)) {
            return true;
        }
        boolean freed = false;
        for (int i = 0; i < chairSeats.length; i++) {
            if (chairSeats[i] == chr.getId()) {
                chairSeats[i] = 0;
                freed = true;
            }
        }
        if (gmsStandUp) {
            chr.write(rawPacket(OutHeader.GROUP_CHAIR_SIT_RESULT, new byte[11]));
        }
        List<Piece> pieces = FURNISHINGS.get(key(ownerId));
        if (!freed || pieces == null) {
            return true;
        }
        for (int k = 0; k < pieces.size(); k++) {
            if (pieces.get(k).sn == sitting.sn()) {
                OutPacket objects = new OutPacket();
                HomeActors.encodeChairSeats(objects, ACTOR_ID_BASE + block * ACTORS_PER_HOME + PIECE_OFFSET + k,
                        chairSeats);
                chr.getField().broadcastPacket(HomeActors.fieldActors(objects.getData()));
                log.info(String.format("[Home] %s got up from chair %d", chr.getName(), sitting.sn()));
                break;
            }
        }
        return true;
    }

    /** Map.wz housingGrid per template map and floor (grid key): left, top (resources/data/home-grids.tsv). */
    private static final Supplier<Map<String, int[]>> GRIDS = DataTable.cached("home-grids", t -> {
        Map<String, int[]> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("map") + ":" + HomeActors.gridKey(r.str("floor")), new int[]{r.i("left"), r.i("top")});
        }
        return m;
    });
    private static final int GRID_CELL = 30;

    /**
     * Where GMS 272.3 puts a character sitting on a furniture (packet capture 2026-11-22, recording-sitting: grid
     * (5, 5) and (12, 5) of the Cozy Mushroom House's 1stFloor, left -336, top -73, went to (-156, 106) and (54, 106)):
     * x the middle of the furniture (left + 30 * gridX + 15 * its width in cells), y the bottom of its row
     * (top + 30 * (row + 1) - 1). Null when the floor's grid isn't known.
     */
    private static net.swordie.ms.util.Position seatPosition(int templateMap, Piece piece) {
        int[] grid = GRIDS.get().get(templateMap + ":" + piece.gridKey);
        if (grid == null) {
            return null;
        }
        FurnitureInfo info = FURNITURE.get().get(piece.itemId);
        int width = info == null ? 1 : Math.max(1, info.gridX());
        // a piece's grid x is the cell under its middle: 3 cells wide (Cream Fabric Sectional Endcap) the client drew
        // it from x - 1 (2026-11-22 screenshots with the grid shown); 2 wide, from x itself (GMS capture)
        int leftCell = piece.x - (width - 1) / 2;
        return new net.swordie.ms.util.Position(grid[0] + GRID_CELL * leftCell + GRID_CELL * width / 2,
                grid[1] + GRID_CELL * (piece.y + 1) - 1);
    }

    /** TELEPORT as GMS 272.3 sends it to put a character on a Home chair: exclusive, type 5, the chair's position. */
    /**
     * Where the myHome_roofTop zone (a touch portal above the top floor) puts you back, per template map: GMS 272.3
     * (capture top-floor-gms-20261122-122123, Cozy Mushroom House 871100001) answers each touch with TELEPORT type 3
     * (not exclusive) to your own x at y -400, inside the top floor. 871100002/3 have the same zone and walls (assumed
     * the same); the other templates' heights, and the Colonial-Style Home's 3rdMove zones, aren't captured.
     */
    private static final Map<Integer, Integer> ROOF_TOP_RETURN_Y = Map.of(871100001, -400, 871100002, -400,
            871100003, -400);

    /** myHome_roofTop: false when this template's return height isn't known. */
    public static boolean roofTopReturn(Char chr) {
        Integer y = ROOF_TOP_RETURN_Y.get(templateMapFor(chr));
        if (y == null) {
            log.info(String.format("[Home] %s: myHome_roofTop on template map %d (not captured)", chr.getName(),
                    templateMapFor(chr)));
            return false;
        }
        OutPacket out = new OutPacket(OutHeader.TELEPORT);
        out.encodeByte(0);
        out.encodeByte(3);
        out.encodeInt(chr.getId());
        out.encodeShort(chr.getPosition().getX());
        out.encodeShort(y);
        out.encodeByte(0);
        out.encodeInt(0);
        chr.write(out);
        return true;
    }

    private static OutPacket seatTeleport(Char chr, int x, int y) {
        OutPacket out = new OutPacket(OutHeader.TELEPORT);
        out.encodeByte(1);
        out.encodeByte(5);
        out.encodeInt(chr.getId());
        out.encodeShort(x);
        out.encodeShort(y);
        out.encodeByte(0);
        out.encodeInt(0);
        return out;
    }

    /** The first furniture actor's offset in a Home's actor id block (after the field state and controller). */
    private static final int PIECE_OFFSET = 3;

    /**
     * One of a character's furnishings: placed in a house (its template, grid and position) or in the furnishing
     * storage. FurnitureSNs are per character.
     */
    private static final class Piece {
        final long sn;
        final int itemId;
        boolean placed;
        /** Sold or discarded: kept in the list (actor ids follow list positions) but no longer saved or shown. */
        boolean deleted;
        int template;
        int gridKey;
        int x;
        int y;
        boolean flip;
        /** The state it shows (info states/N: a lamp on or off), kept while the server runs. */
        int state;

        Piece(long sn, int itemId) {
            this.sn = sn;
            this.itemId = itemId;
        }

        HomeActors.Furniture actor(int objectId) {
            return new HomeActors.Furniture(objectId, furnitureClass(itemId), sn, itemId, gridKey, x, y, flip,
                    sitSlots(itemId), state);
        }
    }

    /** Each character's furnishings, in memory until Homes are saved. */
    private static final Map<Integer, List<Piece>> FURNISHINGS = new java.util.concurrent.ConcurrentHashMap<>();
    /** Characters (this login) whose client already has their furnishing storage. */
    private static final java.util.Set<Char> STORAGE_SENT =
            java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

    /**
     * A character's furnishings: the saved ones, or for a new Home the template's DefaultFurnitureInitialization,
     * placed.
     */
    private static List<Piece> furnishings(int charId, int template, boolean yx) {
        return FURNISHINGS.computeIfAbsent(key(charId), k -> {
            List<Piece> list = java.util.Collections.synchronizedList(new ArrayList<>());
            List<HomeStore.SavedPiece> saved = HomeStore.loadFurniture(k);
            if (saved != null) {
                for (HomeStore.SavedPiece sp : saved) {
                    Piece piece = new Piece(sp.sn(), sp.itemId());
                    piece.placed = sp.placed();
                    piece.template = sp.template();
                    piece.gridKey = sp.gridKey();
                    piece.x = sp.x();
                    piece.y = sp.y();
                    piece.flip = sp.flip();
                    list.add(piece);
                }
                return list;
            }
            for (DefaultFurniture d : DEFAULT_FURNITURE.get().getOrDefault(template, List.of())) {
                Piece piece = new Piece(list.size() + 1, d.itemId());
                piece.placed = true;
                piece.template = template;
                piece.gridKey = HomeActors.gridKey(d.grid());
                piece.x = yx ? d.y() : d.x();
                piece.y = yx ? d.x() : d.y();
                piece.flip = d.flip();
                list.add(piece);
            }
            save(charId, list);
            return list;
        });
    }

    /** The character's furnishings as the controller's m_FurnitureList (placed ones in other houses count as stored). */
    private static List<HomeActors.Instance> furnitureList(int charId, int template, boolean yx) {
        List<Piece> pieces = furnishings(charId, template, yx);
        List<HomeActors.Instance> out = new ArrayList<>();
        synchronized (pieces) {
            for (Piece p : pieces) {
                if (!p.deleted) {
                    out.add(new HomeActors.Instance(p.sn, p.itemId, p.placed && p.template == template, p.template,
                            p.gridKey, p.x, p.y, p.flip));
                }
            }
        }
        return out;
    }

    /** Sends the owner's m_FurnitureList again, after a furniture was placed, moved or stored. */
    private static void refreshFurnitureList(Char chr) {
        Instance instance = chr.getInstance();
        if (instance == null || !(instance.getProperty(ACTOR_BLOCK) instanceof Integer block)
                || !(instance.getProperty(OWNER) instanceof Integer ownerId) || ownerId != chr.getId()
                || ServerSettings.getString("test.homeOptions", "").contains("nofurniturelist")) {
            return;
        }
        Object selected = instance.getProperty(TEMPLATE);
        int template = configuredTemplate(selected instanceof Integer number ? number : FIRST_TEMPLATE);
        OutPacket objects = new OutPacket();
        HomeActors.encodeFurnitureListUpdate(objects, ACTOR_ID_BASE + block * ACTORS_PER_HOME + 2,
                furnitureList(chr.getId(), template, false));
        chr.write(HomeActors.fieldActors(objects.getData()));
    }

    /**
     * A new house for the character (!homescene): the template's default furniture (the bed and window) placed again,
     * as a character starting the tutorial has in GMS.
     */
    public static String resetHome(Char chr) {
        HOUSES.remove(key(chr.getId()));
        FURNISHINGS.remove(key(chr.getId()));
        COLLECTED.remove(key(chr.getId()));
        STORAGE_SENT.remove(chr);
        String result = HomeStore.deleteHome(key(chr.getId()));
        HOME_KEYS.remove(chr.getId()); // the account's Home is looked up again
        List<HomeStore.SavedPiece> left = HomeStore.loadFurniture(key(chr.getId()));
        result += String.format("; %d furniture row(s) left", left == null ? 0 : left.size());
        log.info("[Home] {}: house reset ({})", chr.getName(), result);
        return result;
    }

    /** The furnishings of a character, read from the database if not yet (for storage and item use). */
    private static List<Piece> furnishings(int charId) {
        return furnishings(charId, house(charId).template, false);
    }

    private static void saveFurniture(int charId) {
        List<Piece> pieces = FURNISHINGS.get(key(charId));
        if (pieces != null) {
            save(charId, pieces);
        }
    }

    private static void save(int charId, List<Piece> pieces) {
        List<HomeStore.SavedPiece> out = new ArrayList<>();
        synchronized (pieces) {
            for (Piece p : pieces) {
                if (p.deleted) {
                    continue;
                }
                out.add(new HomeStore.SavedPiece(p.sn, p.itemId, p.placed, p.template, p.gridKey, p.x, p.y, p.flip));
            }
        }
        HomeStore.saveFurniture(key(charId), out);
    }

    /**
     * Whether the furniture item is placed in the character's house right now (GMS's [Home] Decorating the House checks
     * what is out when you talk to Alvin: putting a piece back away undoes it, tested by Sena).
     */
    public static boolean isPlaced(Char chr, int itemId) {
        List<Piece> pieces = furnishings(chr.getId());
        synchronized (pieces) {
            return pieces.stream().anyMatch(p -> p.itemId == itemId && p.placed && !p.deleted);
        }
    }

    /** Whether the character has the furniture item in their Home: in the furnishing storage or placed. */
    public static boolean hasFurnishing(Char chr, int itemId) {
        List<Piece> pieces = furnishings(chr.getId());
        synchronized (pieces) {
            return pieces.stream().anyMatch(p -> p.itemId == itemId && !p.deleted);
        }
    }

    /**
     * Puts a furniture item into a character's furnishing storage (as using a furniture item does: "%s has been moved
     * to your furnishing storage box."). Returns false when the storage is full (info: FurnitureMaxSlotCount, 72).
     */
    public static boolean addToStorage(Char chr, int itemId) {
        List<Piece> pieces = furnishings(chr.getId());
        Piece piece;
        synchronized (pieces) {
            long stored = pieces.stream().filter(p -> !p.placed && !p.deleted).count();
            if (stored >= STORAGE_SLOTS) {
                return false;
            }
            long sn = pieces.stream().mapToLong(p -> p.sn).max().orElse(0) + 1;
            piece = new Piece(sn, itemId);
            pieces.add(piece);
        }
        saveFurniture(chr.getId());
        // GMS 272.3 (capture SenaMeushi-first-rebuild): the collection RPC, the furniture list, the storage add, then
        // record 64612's furniture count
        registerCollected(chr, itemId);
        refreshFurnitureList(chr);
        if (STORAGE_SENT.contains(chr)) {
            chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageAdd(piece.sn, itemId));
        }
        updateCountRecord(chr);
        return true;
    }

    /** Housing_ConsumeItem carries the Use inventory slot as one little-endian int (GMS v272.3). */
    public static void consumeItem(Char chr, int slot) {
        var inv = chr.getInventoryByType(InvType.CONSUME);
        if (slot < 1 || slot > inv.getSlots()) {
            return;
        }
        boolean locked = CharacterMutation.lockMutable(chr);
        try {
            var item = inv.getItemBySlot(slot);
            if (item == null || item.getItemId() / 10000 != 267 || item.getQuantity() < 1) {
                return;
            }
            int itemId = item.getItemId();
            String name = net.swordie.ms.loaders.StringData.getItemStringById(itemId);
            if (itemId < 2671000) {
                if (!unlockPart(chr, itemId)) {
                    chr.chatMessage("You already own that building customization.");
                    return;
                }
                chr.consumeItem(item, 1, false);
            } else if (addToStorage(chr, itemId)) {
                // GMS 272.3 sends no chat line (capture SenaMeushi-first-rebuild): the item goes, the storage gets it
                chr.consumeItem(item, 1, false);
            } else {
                chr.chatMessage("Your furnishing slots are full.");
            }
        } finally {
            CharacterMutation.unlock(locked);
        }
    }

    /** The client's default furnishing slot count (storage +0x1a8 = 72). */
    private static final int STORAGE_SLOTS = 72;

    /**
     * Initialize the owner's v272.3 storage, then send the saved contents as individual updates.
     */
    private static void sendStorage(Char chr) {
        if (!STORAGE_SENT.add(chr)) {
            return;
        }
        House house = house(chr.getId());
        chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageOwner(chr.getUserId(), chr.getId(),
                visitorFlag(chr), unlockInventory(chr.getId(), house.template)));
        List<Piece> pieces = furnishings(chr.getId());
        if (pieces != null) {
            synchronized (pieces) {
                for (Piece piece : pieces) {
                    if (!piece.placed && !piece.deleted) {
                        chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageAdd(piece.sn,
                                piece.itemId));
                    }
                }
            }
        }
        updateCountRecord(chr); // so a Home from before keeps record 64612 right (GMS has it from the start)
    }

    /** As GMS warns on a rebuild: "all furnishings will be moved to your storage box". */
    private static void storeAll(Char chr) {
        List<Piece> pieces = furnishings(chr.getId());
        synchronized (pieces) {
            for (Piece piece : pieces) {
                if (piece.placed) {
                    piece.placed = false;
                    if (STORAGE_SENT.contains(chr)) {
                        chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageAdd(piece.sn,
                                piece.itemId));
                    }
                }
            }
        }
        saveFurniture(chr.getId());
    }

    /**
     * AHousingController RPC 54, StoreAllFurniture (Place Furnishing's "store all", String/myHome.img
     * furniture/StoreAll): every furnishing placed in the house the owner is in goes back to storage.
     */
    private static void storeAllPlaced(Char chr) {
        Instance instance = chr.getInstance();
        if (instance == null || !(instance.getProperty(ACTOR_BLOCK) instanceof Integer block)
                || !(instance.getProperty(OWNER) instanceof Integer ownerId) || ownerId != chr.getId()) {
            return;
        }
        List<Piece> pieces = furnishings(chr.getId());
        int base = ACTOR_ID_BASE + block * ACTORS_PER_HOME;
        OutPacket objects = new OutPacket();
        int stored = 0;
        synchronized (pieces) {
            for (int k = 0; k < pieces.size(); k++) {
                Piece piece = pieces.get(k);
                if (!piece.placed) {
                    continue;
                }
                piece.placed = false;
                ActorPacket.destroyObject(objects, base + PIECE_OFFSET + k, furnitureClass(piece.itemId));
                chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageAdd(piece.sn,
                        piece.itemId));
                stored++;
            }
        }
        if (stored > 0) {
            chr.getField().broadcastPacket(HomeActors.fieldActors(objects.getData()));
            saveFurniture(chr.getId());
        }
        refreshFurnitureList(chr);
        log.info(String.format("[Home] %s stored all %d placed furnishings", chr.getName(), stored));
    }

    /**
     * AHousingController RPC 52, DeleteFurniture: a stored furnishing sold or discarded (String/myHome.img
     * furniture/ConfirmDelete, ConfirmDeleteNoRefund), paying its info/refundPrice in Home Coins.
     */
    private static void deleteFurniture(Char chr, long sn) {
        List<Piece> pieces = furnishings(chr.getId());
        Piece found = null;
        int refund;
        synchronized (pieces) {
            for (Piece piece : pieces) {
                if (piece.sn == sn && !piece.placed && !piece.deleted) {
                    found = piece;
                }
            }
            if (found == null) {
                log.info(String.format("[Home] %s: DeleteFurniture of %d, which isn't in storage", chr.getName(), sn));
                return;
            }
            FurnitureInfo info = FURNITURE.get().get(found.itemId);
            refund = info == null ? 0 : info.refund();
            if (refund > 0 && !chr.canHoldItem(HOME_COIN, refund)) {
                chr.chatMessage("Please make room in your Etc inventory."); // not captured
                return;
            }
            found.deleted = true;
        }
        saveFurniture(chr.getId());
        // GMS 272.3 (capture SenaMeushi-first-rebuild, 2026-11-23, a Large Mushroom House furnishing sold for its
        // refundPrice 1): the storage remove, record 64612, the Home Coins (no effect), then the furniture list
        chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageRemove(sn));
        updateCountRecord(chr);
        if (refund > 0) {
            chr.addItemToInventory(HOME_COIN, refund, net.swordie.ms.util.FileTime.MAX_TIME(), false);
        }
        refreshFurnitureList(chr);
        log.info(String.format("[Home] %s sold furniture %d (item %d) for %d Home Coin(s)", chr.getName(), sn,
                found.itemId, refund));
    }

    /** The piece behind a furniture actor in the character's own Home, or null. */
    private static Piece pieceForActor(Char chr, int objectId) {
        Instance instance = chr.getInstance();
        if (instance == null || !(instance.getProperty(ACTOR_BLOCK) instanceof Integer block)
                || !(instance.getProperty(OWNER) instanceof Integer ownerId) || ownerId != chr.getId()) {
            return null;
        }
        int k = objectId - (ACTOR_ID_BASE + block * ACTORS_PER_HOME) - PIECE_OFFSET;
        List<Piece> pieces = FURNISHINGS.get(key(chr.getId()));
        return pieces == null || k < 0 || k >= pieces.size() ? null : pieces.get(k);
    }

    /**
     * AHousingObject RPC 52, UpdateFurnitureStatus_Server: the owner moved or flipped a furniture in Place Furnishing
     * (int grid key, int x, int y, bool flip). The server keeps it and sends the furniture's new GridKey,
     * GridPosition and bFlip.
     */
    private static void updateFurnitureStatus(Char chr, int objectId, byte[] args) {
        Piece piece = pieceForActor(chr, objectId);
        if (piece == null || !piece.placed || args.length < 13) {
            return;
        }
        var buf = java.nio.ByteBuffer.wrap(args).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        piece.gridKey = buf.getInt();
        piece.x = buf.getInt();
        piece.y = buf.getInt();
        piece.flip = buf.get() != 0;
        saveFurniture(chr.getId());
        OutPacket objects = new OutPacket();
        HomeActors.encodeFurnitureStatus(objects, objectId, furnitureClass(piece.itemId), piece.gridKey, piece.x,
                piece.y, piece.flip);
        chr.getField().broadcastPacket(HomeActors.fieldActors(objects.getData()));
        chr.getField().broadcastPacket(HomeActors.fieldActorRpc(objectId, HomeActors.RPC_ON_UPDATE_FURNITURE_STATUS,
                HomeActors.furnitureStatusArgs(piece.gridKey, piece.x, piece.y, piece.flip)));
        refreshFurnitureList(chr);
        if (furnitureClass(piece.itemId) == HomeActors.CHAIR_HASH && "rest".equals(furnitureType(piece.itemId))) {
            tutorialStep(chr, QUEST_SUNNY_SPACE, "bed");
        }
        log.info(String.format("[Home] %s moved furniture %d to grid %08x (%d, %d)%s", chr.getName(), piece.sn,
                piece.gridKey, piece.x, piece.y, piece.flip ? " flipped" : ""));
    }

    /** AHousingObject RPC 50, MoveToInventory: the furniture goes back into the furnishing storage. */
    private static void moveToInventory(Char chr, int objectId) {
        Piece piece = pieceForActor(chr, objectId);
        if (piece == null || !piece.placed) {
            return;
        }
        piece.placed = false;
        saveFurniture(chr.getId());
        OutPacket objects = new OutPacket();
        ActorPacket.destroyObject(objects, objectId, furnitureClass(piece.itemId));
        chr.getField().broadcastPacket(HomeActors.fieldActors(objects.getData()));
        chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageAdd(piece.sn, piece.itemId));
        refreshFurnitureList(chr);
        log.info(String.format("[Home] %s stored furniture %d (item %d)", chr.getName(), piece.sn, piece.itemId));
    }

    /**
     * AHousingController RPC 50, InstallFurniture: a furniture from the storage placed in the house (long
     * FurnitureSN, int grid key, int x, int y, bool flip).
     */
    private static void installFurniture(Char chr, byte[] args) {
        Instance instance = chr.getInstance();
        if (args.length < 21 || instance == null || !(instance.getProperty(ACTOR_BLOCK) instanceof Integer block)
                || !(instance.getProperty(OWNER) instanceof Integer ownerId) || ownerId != chr.getId()) {
            return;
        }
        var buf = java.nio.ByteBuffer.wrap(args).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        long sn = buf.getLong();
        List<Piece> pieces = FURNISHINGS.get(key(chr.getId()));
        if (pieces == null) {
            return;
        }
        int k = -1;
        synchronized (pieces) {
            for (int i = 0; i < pieces.size(); i++) {
                if (pieces.get(i).sn == sn && !pieces.get(i).placed && !pieces.get(i).deleted) {
                    k = i;
                }
            }
        }
        if (k < 0) {
            log.info(String.format("[Home] %s: InstallFurniture of %d, which isn't in storage", chr.getName(), sn));
            return;
        }
        Object selected = instance.getProperty(TEMPLATE);
        Piece piece = pieces.get(k);
        piece.placed = true;
        piece.template = configuredTemplate(selected instanceof Integer number ? number : FIRST_TEMPLATE);
        piece.gridKey = buf.getInt();
        piece.x = buf.getInt();
        piece.y = buf.getInt();
        piece.flip = buf.get() != 0;
        saveFurniture(chr.getId());
        int base = ACTOR_ID_BASE + block * ACTORS_PER_HOME;
        chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingStorageRemove(sn));
        OutPacket objects = new OutPacket();
        HomeActors.encodeFurniture(objects, piece.actor(base + PIECE_OFFSET + k), chr.getUserId(), chr.getId(),
                ActorPacket.ROLE_AUTONOMOUS, base + 2, base + 1, 0, false);
        chr.write(HomeActors.fieldActors(objects.getData()));
        refreshFurnitureList(chr);
        if (piece.itemId == FABRIC_ARMCHAIR) {
            tutorialStep(chr, QUEST_NICE_PLACE_TO_SIT, "armchair");
        } else if (piece.itemId == DECORATING_TABLE) {
            tutorialStep(chr, QUEST_DECORATING, "table");
        } else if (piece.itemId == DECORATING_CLOCK) {
            tutorialStep(chr, QUEST_DECORATING, "clock");
        }
        log.info(String.format("[Home] %s placed furniture %d (item %d) at grid %08x (%d, %d)", chr.getName(), sn,
                piece.itemId, piece.gridKey, piece.x, piece.y));
    }

    /**
     * GameUser Housing_ActivateFurniture, sent when using a furniture (a bed, a sofa): long FurnitureSN, then 8 bytes
     * not read yet. For an AHousingChair the server puts the character in its first free seat (the seat list is the
     * chair's slot 29, (int character id, int) per seat; the client's OnRep 0x146140f50 sits the avatar there), or
     * frees their seat when they use it again.
     */
    public static void activateFurniture(Char chr, byte[] args) {
        Instance instance = chr.getInstance();
        if (instance == null || !(instance.getProperty(ACTOR_BLOCK) instanceof Integer block)) {
            return;
        }
        long sn = java.nio.ByteBuffer.wrap(args, 0, Long.BYTES).order(java.nio.ByteOrder.LITTLE_ENDIAN).getLong();
        Object ownerId = instance.getProperty(OWNER);
        List<Piece> pieces = ownerId instanceof Integer id ? FURNISHINGS.get(key(id)) : null;
        int index = -1;
        if (pieces != null) {
            for (int k = 0; k < pieces.size(); k++) {
                if (pieces.get(k).sn == sn && pieces.get(k).placed) {
                    index = k;
                }
            }
        }
        if (index < 0) {
            log.info(String.format("[Home] %s: furniture SN %d isn't in this house", chr.getName(), sn));
            return;
        }
        int itemId = pieces.get(index).itemId;
        int seatCount = sitSlots(itemId);
        if (furnitureClass(itemId) != HomeActors.CHAIR_HASH || seatCount == 0) {
            HomeFurniture.interact(chr, pieces.get(index).sn, itemId, ACTOR_ID_BASE + block * ACTORS_PER_HOME
                    + PIECE_OFFSET + index);
            return;
        }
        @SuppressWarnings("unchecked")
        Map<Long, int[]> seats = (Map<Long, int[]>) instance.getProperty(SEATS);
        if (seats == null) {
            seats = new java.util.concurrent.ConcurrentHashMap<>();
            instance.addProperty(SEATS, seats);
        }
        int[] chairSeats = seats.computeIfAbsent(sn, k -> new int[seatCount]);
        int mine = -1, free = -1;
        for (int i = 0; i < chairSeats.length; i++) {
            if (chairSeats[i] == chr.getId()) {
                mine = i;
            } else if (chairSeats[i] == 0 && free < 0) {
                free = i;
            }
        }
        if (mine >= 0) {
            chairSeats[mine] = 0;
            SITTING.remove(chr.getId());
        } else if (free >= 0) {
            chairSeats[free] = chr.getId();
            chr.write(net.swordie.ms.connection.packet.WvsContext.extraSystemHousingSit(itemId));
            // GMS: the character is moved onto the chair first (TELEPORT type 5 to its position)
            var seat = seatPosition(templateMapFor(chr), pieces.get(index));
            if (seat != null) {
                chr.write(seatTeleport(chr, seat.getX(), seat.getY()));
                chr.setPosition(seat);
            } else {
                seat = new net.swordie.ms.util.Position(chr.getPosition().getX(), chr.getPosition().getY());
            }
            SITTING.put(chr.getId(), new Sitting(sn, seat));
        } else {
            return;
        }
        int objectId = ACTOR_ID_BASE + block * ACTORS_PER_HOME + PIECE_OFFSET + index;
        OutPacket objects = new OutPacket();
        HomeActors.encodeChairSeats(objects, objectId, chairSeats);
        chr.getField().broadcastPacket(HomeActors.fieldActors(objects.getData()));
        log.info(String.format("[Home] %s %s chair %d", chr.getName(), mine >= 0 ? "got up from" : "sat on", sn));
    }

    /** Whether an actor id is one of a Home's (for ActorRpcHandler). */
    public static boolean isHomeActor(int objectId) {
        return objectId >= ACTOR_ID_BASE + ACTORS_PER_HOME
                && objectId < ACTOR_ID_BASE + (NEXT_ACTOR_BLOCK.get() + 1) * ACTORS_PER_HOME;
    }

    /**
     * The house's named objects in their chosen options' states: per part group the option whose item was picked
     * (keyed by the group name's grid key), else option 0.
     */
    private static List<HomeActors.ObjectState> objectStates(int template, Map<Integer, Integer> picks) {
        List<Part> parts = PARTS.get().getOrDefault(template, List.of());
        List<HomeActors.ObjectState> states = new ArrayList<>();
        for (Part p : parts) {
            Integer item = picks.get(HomeActors.gridKey(p.part()));
            boolean picked = item != null && item != 0
                    && parts.stream().anyMatch(o -> o.part().equals(p.part()) && o.item() == item);
            if (picked ? p.item() == item : p.option() == 0) {
                states.add(new HomeActors.ObjectState(p.object(), p.state()));
            }
        }
        return states;
    }

    /**
     * The controller's Construction picks: per part group in the template's order, its grid key and the option shown
     * (the picked one, else the first).
     */
    private static List<int[]> constructionPicks(int template, Map<Integer, Integer> picks) {
        List<Part> parts = PARTS.get().getOrDefault(template, List.of());
        Map<String, Integer> shown = new java.util.LinkedHashMap<>();
        for (Part p : parts) {
            if (p.option() == 0 && p.item() > 0) {
                shown.putIfAbsent(p.part(), p.item());
            }
        }
        List<int[]> out = new ArrayList<>();
        for (var e : shown.entrySet()) {
            int key = HomeActors.gridKey(e.getKey());
            Integer item = picks.get(key);
            boolean picked = item != null && item != 0
                    && parts.stream().anyMatch(o -> o.part().equals(e.getKey()) && o.item() == item);
            out.add(new int[]{key, picked ? item : e.getValue()});
        }
        return out;
    }

    /**
     * The Build window's Apply on the same template: GMS 272.3 changes the house in place (capture
     * SenaMeushi-first-rebuild, 2026-11-23): the field state's object states, then the controller's picks.
     */
    private static void sendConstruction(Char chr, int template, Map<Integer, Integer> picks) {
        Instance instance = chr.getInstance();
        if (!(instance != null && instance.getProperty(ACTOR_BLOCK) instanceof Integer block
                && instance.getProperty(OWNER) instanceof Integer ownerId && ownerId == chr.getId()
                && instance.getProperty(TEMPLATE) instanceof Integer shown
                && configuredTemplate(shown) == template)) {
            goHome(chr); // not in the house it changed: as before, the house is built on entry
            return;
        }
        int base = ACTOR_ID_BASE + block * ACTORS_PER_HOME;
        OutPacket states = new OutPacket();
        HomeActors.encodeObjectStatesUpdate(states, base + 1, objectStates(template, picks));
        chr.getField().broadcastPacket(HomeActors.fieldActors(states.getData()));
        OutPacket controller = new OutPacket();
        HomeActors.encodeConstructionPicksUpdate(controller, base + 2, constructionPicks(template, picks));
        chr.getField().broadcastPacket(HomeActors.fieldActors(controller.getData()));
    }

    /**
     * The Construction Site's "Time Left" countdown, once the client is on the site (a clock sent with the field change
     * itself reaches no field: the client crashed at 0x143204a4d).
     */
    private static void sendConstructionClock(Char chr, long end) {
        EventManager.addEvent(() -> {
            if (chr.getField() != null && chr.getField().getId() == CONSTRUCTION_SITE) {
                int left = (int) Math.max(1, (end - System.currentTimeMillis()) / 1000);
                chr.write(net.swordie.ms.connection.packet.field.FieldPacket.clock(
                        net.swordie.ms.world.field.ClockPacket.secondsClock(left)));
            }
        }, 1, java.util.concurrent.TimeUnit.SECONDS);
    }

    private static final int MAPLE_ADMINISTRATOR = 9010000;
    /** Construction Site entries since the build started (field/map_871000100): more than one means you left. */
    private static final Map<Integer, Integer> SITE_ENTRIES = new java.util.concurrent.ConcurrentHashMap<>();

    /** The Construction Site's onUserEnter (map_871000100) counts entries while the house is being built. */
    public static void onConstructionSiteEnter(Char chr) {
        if (isRebuilding(chr)) {
            SITE_ENTRIES.merge(chr.getId(), 1, Integer::sum);
        }
    }

    private static boolean leftConstructionSite(Char chr) {
        return SITE_ENTRIES.getOrDefault(chr.getId(), 0) > 1;
    }

    /** Whether the character's new house is still being built (the Construction Site's timer is running). */
    public static boolean isRebuilding(Char chr) {
        return house(chr.getId()).rebuildUntil > System.currentTimeMillis();
    }

    /**
     * SetConstructionInfo (controller RPC 51), the Build window's Apply: int template, then a varint count of
     * (int part group key, int item) pairs, the key being the group name's grid key (roof, wall, tile, window) and
     * the item the option chosen (0 = the first). A new template is a rebuild: as GMS footage shows, the owner waits
     * out a 1:00 timer at the Construction Site and is then taken to the new house. The same template only changes
     * parts, in place (sendConstruction).
     */
    private static void setConstructionInfo(Char chr, byte[] args) {
        var in = new net.swordie.ms.connection.InPacket(args);
        try {
            int template = in.decodeInt();
            int count = in.decodeCompactInt();
            Map<Integer, Integer> picks = new HashMap<>();
            for (int i = 0; i < count; i++) {
                int key = in.decodeInt();
                picks.put(key, in.decodeInt());
            }
            House current = house(chr.getId());
            int currentTemplate = current.template;
            if (!unlockedTemplates(chr.getId(), currentTemplate).contains(template)
                    || PARTS.get().getOrDefault(template, List.of()).isEmpty()) {
                log.warn(String.format("[Home] %s: SetConstructionInfo for template %d, which isn't unlocked",
                        chr.getName(), template));
                return;
            }
            current.template = template;
            current.picks = Map.copyOf(picks);
            log.info(String.format("[Home] %s: construction set to template %d, parts %s", chr.getName(), template,
                    picks));
            var sm = chr.getScriptManager();
            if (template != currentTemplate) {
                storeAll(chr);
                current.rebuildUntil = System.currentTimeMillis() + REBUILD_SECONDS * 1000L;
                SITE_ENTRIES.put(chr.getId(), 0);
                sm.warpInstanceOut(CONSTRUCTION_SITE, 0);
                sendConstructionClock(chr, current.rebuildUntil);
                // GMS 272.3 (packet captures 2026-11-21, recordings 04 and 05): once you've left the site and come
                // back, the Maple Administrator pops up at about half way and 10 seconds before the end; if you never
                // left, Amy pops up as it ends. You go home about 3 seconds after the end.
                EventManager.addEvent(() -> {
                    if (leftConstructionSite(chr)) {
                        chr.write(net.swordie.ms.connection.packet.UserLocal.addPopupSay(MAPLE_ADMINISTRATOR, 5000,
                                "#face0# I think construction's already half done! I can't wait to see the new place.",
                                ""));
                    }
                }, REBUILD_SECONDS / 2, java.util.concurrent.TimeUnit.SECONDS);
                EventManager.addEvent(() -> {
                    if (leftConstructionSite(chr)) {
                        chr.write(net.swordie.ms.connection.packet.UserLocal.addPopupSay(MAPLE_ADMINISTRATOR, 5000,
                                "#face0# They're just finishing the final inspections. We're about 10 seconds away "
                                        + "from your new home!", ""));
                    }
                }, REBUILD_SECONDS - 10, java.util.concurrent.TimeUnit.SECONDS);
                EventManager.addEvent(() -> {
                    current.rebuildUntil = 0;
                    saveHouse(chr.getId());
                    if (chr.getField() != null && chr.getField().getId() == CONSTRUCTION_SITE) {
                        if (!leftConstructionSite(chr)) {
                            chr.write(net.swordie.ms.connection.packet.UserLocal.addPopupSay(AMY, 5000,
                                    "#face2# A new home! How exciting! Construction should be done soon!", ""));
                        }
                        EventManager.addEvent(() -> {
                            if (chr.getField() != null && chr.getField().getId() == CONSTRUCTION_SITE) {
                                goHome(chr);
                            }
                        }, 3, java.util.concurrent.TimeUnit.SECONDS);
                    }
                    SITE_ENTRIES.remove(chr.getId());
                }, REBUILD_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
            }
            saveHouse(chr.getId());
            if (template == currentTemplate) {
                sendConstruction(chr, template, current.picks);
            }
        } finally {
            in.release();
        }
    }
}
