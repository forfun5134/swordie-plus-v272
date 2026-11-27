package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.quest.QuietQuests;
import net.swordie.ms.client.jobs.common.HexaSkillHandler;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Sol Hecate skins: the Skin tab of the HEXA window's Sol Hecate page (272.3).
 * <p>
 * The client keeps its catalog itself (Etc/SolHekateSkin.img: "skin" = 9 families, 0 the default, 1-5 bought with
 * mesos, 6-8 with a coupon item; "SkinID" = 40 skins, each a family and a colour). What a character owns comes only
 * from CharacterData section F80 (client 0x1407e2e10): count, then (4 skin id, 4, 8 expiry, 4 state); a family is
 * owned when its colour-0 skin is listed with state 0 or more, and the skin listed with state 1 is the one worn.
 * <p>
 * Request 673 (client 0x14195bb80 / 0x14195bc10): 4 type, 4 value. Type 2 = unlock a family (the confirm window's OK,
 * after the client checked the price, town and death), type 1 = wear a skin. The window's lists only change with a new
 * CharacterData, so the changed rows go out first in Out 495 (a CharacterData of F80 alone, on the live character),
 * then 702 (4 1, 4 mode, 4 family id, the name taken from the family list: mode 0 "The %s skin has been equipped." in
 * chat, 1 "The %s skin has been enabled." in chat and the "You obtained the %s skin." pop-up, 2 the pop-up alone).
 * Wearing answers mode 0, unlocking mode 1. Either for a skin is not known on GMS, so the order is built from the
 * client code. A worn skin also re-makes the Sol Hecate spirit, which keeps the skin it was made in.
 * <p>
 * Other players see the skin through Out 1247 (4 char id, 4 skin id): the client starts every other player on the
 * default skin and USER_ENTER_FIELD carries none, so it goes out after each enter of a player wearing one, and to the
 * whole field when a player wears another (the default included).
 * <p>
 * Stored per character in a server-only record: "owned=1,3;equip=7".
 */
public final class SolHecateSkins {

    private static final Logger log = LogManager.getLogger(SolHecateSkins.class);

    public static final int RECORD = 89999981; // server-only record: owned families, worn skin
    /** What every family costs: the client's default price (UNK_LIMIT_MAP_617, 1,000,000,000, no per-family prices). */
    public static final long PRICE = 1_000_000_000L;
    public static final int REQUEST_EQUIP = 1;
    public static final int REQUEST_UNLOCK = 2;
    /**
     * SKIN_EQUIP_MESSAGE modes: the "equipped" chat line alone, the "enabled" chat line and the "You obtained" pop-up,
     * the pop-up alone
     */
    public static final int SHOW_EQUIPPED = 0;
    public static final int SHOW_ENABLED = 1;
    public static final int SHOW_OBTAINED = 2;
    static final int TYPE_MESOS = 0;
    static final int STATE_OWNED = 0;
    static final int STATE_WORN = 1;
    /** No skin chosen: the default Sol Hecate (skin 0, family 0) */
    static final int DEFAULT_SKIN = 0;

    private SolHecateSkins() {
    }

    public record Family(int id, int type, boolean hidden) {
    }

    public record Skin(int id, int family, int color) {
    }

    /** The game data's catalog: families by id, skins by id. */
    public record Catalog(Map<Integer, Family> families, Map<Integer, Skin> skins) {

        static final Catalog EMPTY = new Catalog(Map.of(), Map.of());

        /** @return the colour-0 skin of a family (the one that stands for owning it), or -1 */
        public int baseSkin(int family) {
            for (Skin s : skins.values()) {
                if (s.family() == family && s.color() == 0) {
                    return s.id();
                }
            }
            return -1;
        }
    }

    /** What one character owns and wears. */
    public record State(SortedSet<Integer> owned, int equipped) {

        public static State parse(String value) {
            SortedSet<Integer> owned = new TreeSet<>();
            int equipped = DEFAULT_SKIN;
            if (value != null) {
                for (String part : value.split(";")) {
                    int eq = part.indexOf('=');
                    if (eq < 0) {
                        continue;
                    }
                    String key = part.substring(0, eq).trim();
                    String val = part.substring(eq + 1).trim();
                    try {
                        if (key.equals("owned")) {
                            for (String f : val.split(",")) {
                                if (!f.isBlank()) {
                                    owned.add(Integer.parseInt(f.trim()));
                                }
                            }
                        } else if (key.equals("equip")) {
                            equipped = Integer.parseInt(val);
                        }
                    } catch (NumberFormatException e) {
                        log.warn("Sol Hecate skin record has a bad {} value '{}'; it counts as nothing owned", key, val);
                    }
                }
            }
            return new State(owned, equipped);
        }

        public String format() {
            StringBuilder sb = new StringBuilder("owned=");
            boolean first = true;
            for (int f : owned) {
                if (!first) {
                    sb.append(',');
                }
                sb.append(f);
                first = false;
            }
            return sb.append(";equip=").append(equipped).toString();
        }

        /** Family 0 (the default Sol Hecate) is everyone's, as in the client (0x1410ab4d0). */
        public boolean owns(int family) {
            return family == 0 || owned.contains(family);
        }

        State withOwned(int family) {
            SortedSet<Integer> more = new TreeSet<>(owned);
            more.add(family);
            return new State(more, equipped);
        }

        State withEquipped(int skin) {
            return new State(owned, skin);
        }
    }

    /** One F80 row: skin id and state (0 owned, 1 worn). */
    public record Entry(int skin, int state) {
    }

    /**
     * The F80 rows of a character: the colour-0 skin of every owned family (state 0, or 1 when it is the worn one),
     * and the worn skin when it is another colour. Nothing for the default family.
     */
    public static List<Entry> entries(State state, Catalog catalog) {
        List<Entry> res = new ArrayList<>();
        Skin worn = catalog.skins().get(state.equipped());
        boolean wornListed = worn == null || worn.family() == 0 || !state.owns(worn.family());
        for (int family : state.owned()) {
            if (family == 0 || !catalog.families().containsKey(family)) {
                continue;
            }
            int base = catalog.baseSkin(family);
            if (base < 0) {
                continue;
            }
            boolean isWorn = base == state.equipped() && !wornListed;
            res.add(new Entry(base, isWorn ? STATE_WORN : STATE_OWNED));
            wornListed |= isWorn;
        }
        if (!wornListed) {
            res.add(new Entry(worn.id(), STATE_WORN));
        }
        return res;
    }

    /**
     * The rows Out 495 sends after a change: every row of the new state, and each row the client still holds from the
     * old state with state 0, since the client adds or updates rows by skin id and never drops one.
     */
    public static List<Entry> update(State before, State after, Catalog catalog) {
        List<Entry> res = new ArrayList<>(entries(after, catalog));
        Set<Integer> sent = new HashSet<>();
        for (Entry e : res) {
            sent.add(e.skin());
        }
        for (Entry e : entries(before, catalog)) {
            if (sent.add(e.skin())) {
                res.add(new Entry(e.skin(), STATE_OWNED));
            }
        }
        return res;
    }

    public enum Refusal {
        NONE, UNKNOWN, NOT_FOR_MESOS, OWNED, NOT_OWNED, NO_MESOS
    }

    /** @return why unlocking this family can't be done, or NONE */
    public static Refusal checkUnlock(State state, Catalog catalog, int family, long mesos) {
        Family f = catalog.families().get(family);
        if (f == null || family == 0 || f.hidden() || catalog.baseSkin(family) < 0) {
            return Refusal.UNKNOWN;
        }
        if (f.type() != TYPE_MESOS) {
            return Refusal.NOT_FOR_MESOS;
        }
        if (state.owns(family)) {
            return Refusal.OWNED;
        }
        return mesos < PRICE ? Refusal.NO_MESOS : Refusal.NONE;
    }

    /** @return why wearing this skin can't be done, or NONE */
    public static Refusal checkEquip(State state, Catalog catalog, int skin) {
        Skin s = catalog.skins().get(skin);
        if (s == null) {
            return Refusal.UNKNOWN;
        }
        return state.owns(s.family()) ? Refusal.NONE : Refusal.NOT_OWNED;
    }

    private static volatile Catalog catalog;

    /** Reads the catalog ahead of time, so the first login after a start doesn't wait for Etc.wz. */
    public static void warmUp() {
        catalog();
    }

    public static Catalog catalog() {
        Catalog c = catalog;
        if (c == null) {
            synchronized (SolHecateSkins.class) {
                c = catalog;
                if (c == null) {
                    c = load();
                    catalog = c;
                }
            }
        }
        return c;
    }

    private static Catalog load() {
        try {
            WzObject<?, ?> root = new WzFile(ServerConstants.WZ_DIR + "/Etc.wz").getChild("SolHekateSkin.img");
            if (root == null) {
                log.warn("Etc.wz has no SolHekateSkin.img: Sol Hecate skins can't be unlocked");
                return Catalog.EMPTY;
            }
            Map<Integer, Family> families = new HashMap<>();
            WzObject<?, ?> skinNode = root.getChild("skin");
            if (skinNode != null) {
                for (WzObject<?, ?> row : skinNode) {
                    Integer id = intName(row);
                    if (id != null) {
                        families.put(id, new Family(id, intOf(row.getChild("type")), intOf(row.getChild("hide")) != 0));
                    }
                }
            }
            Map<Integer, Skin> skins = new HashMap<>();
            WzObject<?, ?> idNode = root.getChild("SkinID");
            if (idNode != null) {
                for (WzObject<?, ?> row : idNode) {
                    Integer id = intName(row);
                    if (id != null) {
                        skins.put(id, new Skin(id, intOf(row.getChild("SolHekateSkinID")), intOf(row.getChild("colorID"))));
                    }
                }
            }
            return new Catalog(Map.copyOf(families), Map.copyOf(skins));
        } catch (RuntimeException e) {
            log.error("Could not read Etc.wz/SolHekateSkin.img", e);
            return Catalog.EMPTY;
        }
    }

    private static Integer intName(WzObject<?, ?> node) {
        try {
            return Integer.parseInt(node.getName());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int intOf(WzObject<?, ?> node) {
        return node instanceof WzProperty<?> prop ? prop.getIntValue() : 0;
    }

    public static State stateOf(Char chr) {
        return State.parse(chr.getQuestManager().getHiddenRecord(RECORD));
    }

    private static void save(Char chr, State state) {
        chr.getQuestManager().setHiddenRecord(RECORD, state.format());
    }

    /** CharacterData F80 */
    public static void encodeCharData(Char chr, OutPacket out) {
        State state = chr == null || chr.getQuestManager() == null ? null : stateOf(chr);
        boolean none = state == null || state.owned().isEmpty() && state.equipped() == DEFAULT_SKIN;
        encodeRows(out, none ? List.of() : entries(state, catalog()));
    }

    /** F80 rows: count, then (4 skin id, 4, 8 expiry, 4 state) each */
    public static void encodeRows(OutPacket out, List<Entry> rows) {
        out.encodeInt(rows.size());
        for (Entry e : rows) {
            out.encodeInt(e.skin());
            out.encodeInt(0); // unknown; never read by the skin code
            out.encodeFT(FileTime.MAX_TIME());
            out.encodeInt(e.state());
        }
    }

    /** Request 673: type (REQUEST_EQUIP / REQUEST_UNLOCK) and the skin id / family */
    public static void handleRequest(Char chr, int type, int value) {
        Field field = chr.getField();
        if (field == null || field.getInfo() == null || !field.getInfo().isTown() || chr.isDead()
                || chr.getInstance() != null) {
            chr.chatMessage("Sol Hecate skins can only be changed in a town.");
            chr.dispose();
            return;
        }
        if (chr.getQuestManager() == null || QuietQuests.busy(chr)) {
            chr.chatMessage("Finish what you're doing first, then change your Sol Hecate skin.");
            chr.dispose();
            return;
        }
        Catalog cat = catalog();
        switch (type) {
            case REQUEST_UNLOCK -> {
                // the check, the mesos and the record in one mutation: a concurrent spend can't make it free
                Refusal why;
                State before = null;
                boolean locked = CharacterMutation.lockMutable(chr);
                try {
                    before = stateOf(chr);
                    why = checkUnlock(before, cat, value, chr.getMoney());
                    if (why == Refusal.NONE) {
                        chr.deductMoney(PRICE, ProgressionLog.Sink.OTHER);
                        save(chr, before.withOwned(value));
                    }
                } finally {
                    CharacterMutation.unlock(locked);
                }
                if (why != Refusal.NONE) {
                    refuse(chr, why);
                    return;
                }
                chr.write(WvsContext.solHecateSkinsUpdate(chr, update(before, before.withOwned(value), cat)));
                chr.write(WvsContext.skinEquipMessage(SHOW_ENABLED, value));
            }
            case REQUEST_EQUIP -> {
                State state = stateOf(chr);
                Refusal why = checkEquip(state, cat, value);
                if (why != Refusal.NONE) {
                    refuse(chr, why);
                    return;
                }
                boolean changed = state.equipped() != value;
                State after = state.withEquipped(value);
                if (changed) {
                    save(chr, after);
                    chr.write(WvsContext.solHecateSkinsUpdate(chr, update(state, after, cat)));
                }
                chr.write(wornMessage(cat, value));
                if (changed) {
                    // the others first (the default too, to undo the old one), then the spirit they see is re-made
                    field.broadcastPacket(UserRemote.solHecateSkin(chr.getId(), shownSkin(after, cat)), chr);
                    HexaSkillHandler.refreshHecateSpirit(chr);
                }
            }
            default -> chr.dispose();
        }
    }

    /**
     * The id SKIN_EQUIP_MESSAGE names a worn skin by: its family. The client looks the name up in the family list
     * (272.1 0x1419591e0), so a skin id showed another family's name (Zephyr's first colour, skin 6, read as
     * Mimica) or none at all (skin 11 and up).
     */
    static int wornMessageFamily(Catalog catalog, int skin) {
        Skin s = catalog.skins().get(skin);
        return s == null ? DEFAULT_SKIN : s.family();
    }

    /**
     * The skin others see: the worn one when the client would take it (a skin of the game data whose family is owned,
     * as the local check 0x1410a9a60 asks), else the default, 0.
     */
    static int shownSkin(State state, Catalog catalog) {
        Skin worn = catalog.skins().get(state.equipped());
        return worn != null && state.owns(worn.family()) ? worn.id() : DEFAULT_SKIN;
    }

    /**
     * What others in the field get when this character comes into view: the worn skin, or null for the default,
     * which the client starts every other player on.
     */
    public static OutPacket remoteSkinPacket(Char chr) {
        return remoteSkinPacket(chr, catalog());
    }

    static OutPacket remoteSkinPacket(Char chr, Catalog catalog) {
        if (chr == null || chr.getQuestManager() == null) {
            return null;
        }
        int skin = shownSkin(stateOf(chr), catalog);
        return skin == DEFAULT_SKIN ? null : UserRemote.solHecateSkin(chr.getId(), skin);
    }

    /**
     * What wearing a skin answers: the "equipped" chat line alone. Modes 1 and 2 show the "You obtained the %s skin."
     * pop-up, which belongs to unlocking.
     */
    static OutPacket wornMessage(Catalog catalog, int skin) {
        return WvsContext.skinEquipMessage(SHOW_EQUIPPED, wornMessageFamily(catalog, skin));
    }

    private static void refuse(Char chr, Refusal why) {
        switch (why) {
            case NO_MESOS -> chr.chatMessage("You don't have enough Mesos to enable the skin.");
            case OWNED -> chr.chatMessage("You already have that skin.");
            case NOT_OWNED -> chr.chatMessage("Unlock that skin first.");
            case NOT_FOR_MESOS -> chr.chatMessage("That skin can't be bought with Mesos.");
            default -> chr.chatMessage("That skin can't be unlocked.");
        }
        chr.dispose();
    }
}
