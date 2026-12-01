package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharState;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import net.swordie.ms.util.ResetClock;

/**
 * The Operation Ultima Shadow Supplies (window 1804; UI.wz UIWindowEvent5.img/2606materialSupport, from the window list
 * in UI.wz/UIMake.img uiNum 1804). Gen's dialog is scripts/npc/open_materialSupport1.py.
 *
 * <p>The record values are GMS and the window's own bindings:
 * <ul>
 *   <li>{@code 103113:feverCnt} — "Supply Drops Available", {@code label:0} prints {@code #R103113ExfeverCnt#} and
 *       {@code label:1} prints the "/50" beside it; the window's {@code data} block names the same key and
 *       {@code maxFeverCount 10} / {@code maxKillCount 500}.</li>
 *   <li>{@code 103113:mobCnt} — the 0..500 gauge: {@code gaugeBar:0} reads {@code questID 103113}, {@code key
 *       mobCnt}, {@code max 500}.</li>
 *   <li>{@code 103113:OnOff}, {@code chargeBef} and {@code lastDate} — the record's other keys (
 *       {@code feverCnt=49;OnOff=1;lastDate=26/11/26;mobCnt=105;chargeBef=1}). The client binds none of them on this
 *       window and GMS's toggle does not write them, so they are left as they are.</li>
 *   <li>{@code 103125:canFever} — the HUD toggle: {@code layer:on}/ {@code button:on} show at {@code 1},
 *       {@code layer:off}/ {@code button:off} at {@code 0}. The record's other keys ({@code incExp},
 *       {@code lastActDate}, {@code firstDayCnt}, {@code todayActCnt}) belong to the skill, not to this window.</li>
 * </ul>
 *
 * <p><b>The window itself is never opened by a packet.</b> In a whole GMS session (with
 * the gauge running 107 -> 500) GMS sends no {@code OPEN_UI} or {@code CLOSE_UI} for 1804. What it does send is the
 * event skill as a temporary stat: {@code TEMPORARY_STAT_SET}, three seconds after {@code SET_FIELD},
 * with skill {@code 80004175} in the Indie entry at client index 82 (the window's {@code data/skillID}). The client
 * builds the floating HUD from that stat and closes it on a field change ({@code fieldMoveClose 1}), which is why it
 * only shows while hunting and never needs an open packet. A forced {@code OPEN_UI 1804} sent during the field load is
 * dropped by the client; sent later it shows the window in town too, so this class does not send one at all.
 *
 * <p>Clicking {@code button:on} (id 1301, drawn while canFever is 1) turns the skill off and {@code button:off} (id
 * 1302, drawn while it is 0) turns it on; each click writes canFever and sends the line GMS sent in the same burst
 * "The Shadow Supplies skill has been disabled." / "The Shadow Supplies skill has been
 * enabled."
 *
 * <p>With the skill on, every near-level monster killed increments {@code mobCnt}. At 500 GMS writes {@code FL=0}
 * then spends one supply, resets the gauge and summons a Shadowdealers' Box (template 9834787,
 * {@code MOB_ENTER_FIELD}, {@code feverCnt 49 -> 48}). Kills while the box is up do not count toward
 * the next gauge; killing the box itself is what ends that wave.
 */
public final class ShadowSupplies {

    /** 1804 (UI.wz/UIMake.img uiNum 1804 = UIWindowEvent5.img/2606materialSupport). */
    public static final int WINDOW = 1804;

    /** The window's buttons. */
    static final int BUTTON_ON = 1301;  // button:on, shown while 103125:canFever == 1; the click turns supplies off
    static final int BUTTON_OFF = 1302; // button:off, shown while 103125:canFever == 0; the click turns them on

    /** 103113: the drop count and the gauge (the key the HUD's label reads). */
    public static final int SUPPLY_RECORD = 103113;
    /** 103125: the HUD's toggle state. */
    public static final int SKILL_RECORD = 103125;

    private static final String KEY_SUPPLIES = "feverCnt";
    private static final String KEY_GAUGE = "mobCnt";
    private static final String KEY_ENABLED = "canFever";
    /** Written as 0 when the gauge reaches 500. */
    private static final String KEY_FULL_FLAG = "FL";
    /** 103125's running total of the EXP the boxes have paid. */
    private static final String KEY_INC_EXP = "incExp";
    /**
     * The box's EXP at level 275 ("You received EXP (+1596523110)" and the matching stat
     * change). GMS caps a box at one level, so a grant is min(this, the EXP left to the next level).
     */
    private static final long BOX_EXP = 1_596_523_110L;

    /** The window's own "/50" (label:1 and the tooltip's "Up to 50 per character"). */
    public static final int MAX_SUPPLIES = 50;
    /** The event page's daily grant: 10 a day, never beyond MAX_SUPPLIES. */
    private static final int DAILY_SUPPLIES = 10;
    private static final String KEY_LAST_DATE = "lastDate";
    /** gaugeBar:0 max and data/maxKillCount. */
    static final int GAUGE = 500;
    /** The same near-level band as the neighbouring Operation Ultima modules. */
    private static final int NEAR_LEVEL = 20;

    /** The event skill the HUD is drawn from (Skill.wz 800041.img, the window's {@code data/skillID}). */
    static final int SKILL = 80004175;
    /**
     * The stat that carries the skill: GMS's packet has mask bit 82 and an Indie entry at index 82 whose
     * option is {@code rOption 80004175, nOption 1}, with indie values {1=2, 2=feverCnt, 3=0}. resources/
     * v271-cts-local.tsv maps client index 82 to IndiePartyDrop, so that is the stat to send.
     */
    private static final CharacterTemporaryStat HUD_STAT = CharacterTemporaryStat.IndiePartyDrop;

    /** The box GMS summons at a full gauge (String.wz "Shadowdealers' Box"). */
    static final int BOX = 9834787;
    /** How long the box stays in the field before it leaves on its own. */
    private static final long BOX_LIFETIME_MS = 30_000;
    /** The map is still loading while Field.addChar runs; GMS sends the skill stat about a second after SET_FIELD. */
    private static final long FIELD_LOAD_MS = 1_200;

    private static final CharState.Key<Boolean> BOX_UP = CharState.key();
    private static final CharState.Key<Mob> BOX_MOB = CharState.key();
    // the gauge-full effect is playing; the client's EVENT_SKILL_START_REQUEST after it summons the box
    private static final CharState.Key<Field> BOX_PENDING = CharState.key();
    // GMS: the gauge-full effect runs 3920 ms, the cast after the box 3000 ms
    private static final int EFFECT_MS = 3_920;
    private static final int CAST_MS = 3_000;
    private static final String START_EFFECT = "Effect/EventEffect3.img/2606materialSupport/startEff";
    private static final String START_EFFECT_NAME = "2606materialSupport/startEff";
    // the box still comes if the client never answers the effect (it left the field, or lost the packet)
    private static final long EFFECT_FALLBACK_MS = 8_000;

    private static final Logger log = LogManager.getLogger(ShadowSupplies.class);

    /** The wave's state key, exposed so a test can see that a box is up without needing the mob's data. */
    static CharState.Key<Boolean> boxUpKey() {
        return BOX_UP;
    }

    /** Event List tab 4, row 5 (Shadow Supplies), whose period is its own: 202611110000..202612152359. */
    private static final int EVENT_CATEGORY = 4;
    private static final int EVENT_ENTRY = 5;

    /** GMS's own lines, from GMS's type-11 messages. */
    static final String ENABLED_LINE = "The Shadow Supplies skill has been enabled.";
    static final String DISABLED_LINE = "The Shadow Supplies skill has been disabled.";

    private ShadowSupplies() {
    }

    /** A click in the HUD: either of the two toggle buttons. The tooltip (8000) and close (1000) never reach us. */
    public static void onButton(Char chr, int ui, int button) {
        if (ui != WINDOW) {
            return;
        }
        if (!eligible(chr)) {
            chr.chatMessage("The Operation Ultima Shadow Supplies are not available to you.");
            return;
        }
        switch (button) {
            case BUTTON_ON -> toggle(chr, false);
            case BUTTON_OFF -> toggle(chr, true);
            default -> {
            }
        }
    }

    /** Writes the HUD's toggle state and sends the client's own line, as GMS does. */
    static void toggle(Char chr, boolean on) {
        ensure(chr);
        if (on == enabled(chr)) {
            return;
        }
        setIfChanged(chr, SKILL_RECORD, KEY_ENABLED, on ? "1" : "0");
        chr.write(WvsContext.message(MessagePacket.systemMessage(on ? ENABLED_LINE : DISABLED_LINE)));
    }

    /**
     * A monster died: every near-level character the kill is credited to fills their own gauge while their skill is on
     * and they still have supplies. The kill that reaches 500 spawns a Shadowdealers' Box; the box's own death ends the
     * wave and is not counted.
     */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        if (mob.getTemplateId() == BOX) {
            // the box is the wave: its death pays the event EXP, frees the gauge for the next one, and the box
            // itself never fills it
            for (Char chr : credited) {
                chr.getSession().remove(BOX_UP);
                chr.getSession().remove(BOX_MOB);
                grantBoxExp(chr);
            }
            return;
        }
        for (Char chr : credited) {
            if (!eligible(chr) || Math.abs(chr.getLevel() - mob.getLevel()) > NEAR_LEVEL || !enabled(chr)) {
                continue;
            }
            if (chr.getSession().has(BOX_UP)) {
                // an active box takes the field: kills do not fill the next gauge until it is gone
                continue;
            }
            int supplies = supplies(chr);
            if (supplies <= 0) {
                continue;
            }
            int gauge = gauge(chr) + 1;
            if (gauge >= GAUGE) {
                // GMS's order: mobCnt -> 500 with FL=0, then the box, then feverCnt-1 and mobCnt=0
                setIfChanged(chr, SUPPLY_RECORD, KEY_GAUGE, String.valueOf(GAUGE));
                setIfChanged(chr, SUPPLY_RECORD, KEY_FULL_FLAG, "0");
                startEffect(chr);
            } else {
                setIfChanged(chr, SUPPLY_RECORD, KEY_GAUGE, String.valueOf(gauge));
            }
        }
    }

    /**
     * Pays the box's EXP. GMS's value at level 275 was 1,596,523,110 and the event caps one box at a single level,
     * so the grant is min(GMS's value, the EXP left to the next level). The running total goes to 103125's
     * {@code incExp}, which GMS keeps there (21,479,075,730 at GMS's login).
     */
    private static void grantBoxExp(Char chr) {
        int level = chr.getLevel();
        if (level < 0 || level >= GameConstants.charExp.length) {
            return;
        }
        long remaining = Math.max(0, GameConstants.charExp[level]
                - chr.getAvatarData().getCharacterStat().getExp());
        long exp = Math.min(BOX_EXP, remaining);
        if (exp <= 0) {
            return;
        }
        chr.addExactExp(exp, true);
        chr.chatMessage(String.format("You received EXP (%,d) from the Shadowdealers' Box.", exp));
        long total = longValue(chr, SKILL_RECORD, KEY_INC_EXP) + exp;
        setIfChanged(chr, SKILL_RECORD, KEY_INC_EXP, String.valueOf(total));
        log.debug("Shadow Supplies: box paid {} EXP to {}, incExp now {}", exp, chr.getName(), total);
    }

    /**
     * The gauge is full: GMS plays the 2606materialSupport start effect first, and the box comes when the client
     * answers it (EVENT_SKILL_START_REQUEST with the skill, about four seconds later). Kills in between are already
     * held back, as while the box is up.
     */
    private static void startEffect(Char chr) {
        if (chr.getSession().has(BOX_UP)) {
            return;
        }
        chr.getSession().put(BOX_UP, true);
        chr.getSession().put(BOX_PENDING, chr.getField());
        chr.write(FieldPacket.eventSkillEffect(SKILL, EFFECT_MS, START_EFFECT, START_EFFECT_NAME));
        EventManager.addEvent(() -> {
            if (chr.getSession().has(BOX_PENDING)) {
                onSkillStartRequest(chr, SKILL);
            }
        }, EFFECT_FALLBACK_MS);
    }

    /** The client's answer to the start effect: the box comes, with GMS's 3 s cast on the event skill. */
    public static void onSkillStartRequest(Char chr, int skillId) {
        if (skillId != SKILL) {
            return;
        }
        Field field = chr.getSession().remove(BOX_PENDING);
        if (field == null) {
            return;
        }
        if (chr.getField() != field) {
            // left the hunting field during the effect: the gauge stays full and the next kill there starts it again
            chr.getSession().remove(BOX_UP);
            return;
        }
        spawnBox(chr);
        chr.write(FieldPacket.eventSkillStart(SKILL, CAST_MS));
    }

    /** The cast ran out on the client; GMS closes it. */
    public static void onSkillEndRequest(Char chr, int skillId) {
        if (skillId == SKILL) {
            chr.write(FieldPacket.eventSkillEnd(SKILL));
        }
    }

    /** Spends the full gauge's supply and summons the Shadowdealers' Box at the character. */
    static void spawnBox(Char chr) {
        if (chr == null || chr.getField() == null || chr.getSession().has(BOX_MOB)) {
            return;
        }
        chr.getSession().put(BOX_UP, true);
        setIfChanged(chr, SUPPLY_RECORD, KEY_SUPPLIES, String.valueOf(Math.max(0, supplies(chr) - 1)));
        setIfChanged(chr, SUPPLY_RECORD, KEY_GAUGE, "0");
        Mob box = null;
        var boxInfo = MobData.getMobInfoById(BOX);
        Position pos = chr.getPosition();
        if (boxInfo != null && pos != null) {
            // hp 0 keeps the template's own HP (9834787 has 51,973,800 and 10,000 base EXP)
            box = chr.getField().spawnMob(BOX, pos.getX(), pos.getY(), false, 0);
        }
        if (box == null) {
            log.warn("Shadow Supplies: could not spawn box {} in field {} for {} (mob data {})",
                    BOX, chr.getFieldID(), chr.getName(), boxInfo != null);
        } else {
            log.debug("Shadow Supplies: spawned box {} as oid {} for {}", BOX, box.getObjectId(), chr.getName());
        }
        if (box != null) {
            chr.getSession().put(BOX_MOB, box);
        }
        Mob spawned = box;
        EventManager.addEvent(() -> expireBox(chr, spawned), BOX_LIFETIME_MS);
    }

    /** Takes the box out of the field when nobody killed it in time, freeing the gauge. */
    private static void expireBox(Char chr, Mob box) {
        if (box != null) {
            if (chr.getSession().get(BOX_MOB) != box) {
                return; // the box died and a later wave already owns the gauge
            }
            if (box.getField() != null && box.isAlive()) {
                box.getField().removeLife(box);
            }
            chr.getSession().remove(BOX_MOB);
        }
        chr.getSession().remove(BOX_UP);
    }

    /** Creates the keys a fresh character lacks and re-sends both records at login and on a channel change. */
    public static void sync(Char chr) {
        if (chr == null || chr.getQuestManager() == null || chr.getScriptManager() == null || !UltimaEvent.started(chr)) {
            return;
        }
        ensure(chr);
        sendEx(chr, SUPPLY_RECORD);
        sendEx(chr, SKILL_RECORD);
        // GMS never sends 80004175 as a skill record (no CHANGE_SKILL_RECORD_RESULT carries it); it is only a stat.
        // Drop a grant left by the first build so the client stops seeing it in the skill list.
        if (chr.getSkill(SKILL) != null) {
            chr.removeSkillAndSendPacket(SKILL);
        }
    }

    /**
     * The HUD belongs to hunting maps. GMS decides that from the map, not from the monsters that are up: in GMS
     * the skill stat goes out right after the field load (just after SET_FIELD) and before the first
     * kill, and the town load never gets it. A map with a spawn list that is not a town is a hunting map;
     * its stat is removed in every other field so the window cannot follow the character into town.
     *
     * <p>Called from {@code Field.addChar}, while the client is still loading the map, so the packet goes out a moment
     * later; a warp that already happened is detected and skipped.
     */
    public static void onFieldEnter(Char chr) {
        if (chr == null) {
            return;
        }
        if (!eligible(chr)) {
            removeStat(chr);
            return;
        }
        Field field = chr.getField();
        if (field == null) {
            return;
        }
        EventManager.addEvent(() -> {
            if (chr.getClient() == null || chr.getField() != field) {
                return;
            }
            Mob box = chr.getSession().get(BOX_MOB);
            if (box != null && box.getField() != field) {
                // the box belongs to the field it was summoned in and disappears when the character leaves it
                if (box.getField() != null && box.isAlive()) {
                    box.getField().removeLife(box);
                }
                chr.getSession().remove(BOX_MOB);
                chr.getSession().remove(BOX_UP);
            }
            boolean hunting = huntingField(chr);
            log.debug("Shadow Supplies: field {} spawns {}, town={}, hunting={} for {}",
                    field.getId(), field.getMobGens().size(), field.getInfo().isTown(), hunting, chr.getName());
            if (hunting) {
                applyStat(chr);
                // the stat is what makes GMS's client draw the HUD (GMS sends no OPEN_UI); the open is kept as a
                // fallback for a client that keeps the window closed until told, and is sent after the map load
                chr.write(FieldPacket.openUI(WINDOW));
                return;
            }
            removeStat(chr);
            chr.write(FieldPacket.closeUI(WINDOW));
        }, FIELD_LOAD_MS);
    }

    /** Sends the event skill as the temporary stat the HUD is built from; a stat already up is left alone. */
    static void applyStat(Char chr) {
        if (chr == null || chr.getTemporaryStatManager() == null) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(HUD_STAT)) {
            return;
        }
        Option option = new Option(1, SKILL, 0);
        option.indieValues.put(1, 2);
        option.indieValues.put(2, supplies(chr));
        option.indieValues.put(3, 0);
        tsm.putCharacterStatValue(HUD_STAT, option);
        tsm.sendSetStatPacket();
        log.debug("Shadow Supplies: sent the HUD's skill stat {} to {}", SKILL, chr.getName());
    }

    /** Re-sends both records so an opening window re-evaluates its qrex content, as GMS's post-open writes do. */
    public static void refresh(Char chr) {
        sendEx(chr, SUPPLY_RECORD);
        sendEx(chr, SKILL_RECORD);
        applyStat(chr);
    }

    /** Takes the HUD's skill stat away, which closes the window in fields where it does not belong. */
    static void removeStat(Char chr) {
        if (chr == null || chr.getTemporaryStatManager() == null) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(HUD_STAT)) {
            return;
        }
        tsm.removeStat(HUD_STAT);
        tsm.sendResetStatPacket();
    }

    private static boolean huntingField(Char chr) {
        Field field = chr.getField();
        // GMS decides from the map, not from the monsters that happen to be spawned: GMS's stat goes out right
        // after the field load, before the first kill, and never in the town load. A town, or a map without a spawn
        // list, is not a hunting map.
        return field != null && field.isChannelField() && !field.getInfo().isTown()
                && !field.getMobGens().isEmpty();
    }

    /** @return the supplies still available, as label:0 reads them */
    public static int supplies(Char chr) {
        return intValue(chr, SUPPLY_RECORD, KEY_SUPPLIES);
    }

    /** @return the gauge toward the next box, 0..500, as gaugeBar:0 reads it */
    static int gauge(Char chr) {
        return intValue(chr, SUPPLY_RECORD, KEY_GAUGE);
    }

    /** @return whether the HUD's toggle is on, which draws layer:on/button:on */
    static boolean enabled(Char chr) {
        return "1".equals(key(chr, SKILL_RECORD, KEY_ENABLED));
    }

    /**
     * Creates the keys a fresh record lacks; a key that already exists is left alone, so the record's other values
     * (OnOff, chargeBef, lastDate, FL, the skill record's incExp and dates) survive every write.
     */
    private static void ensure(Char chr) {
        if (isEmpty(key(chr, SUPPLY_RECORD, KEY_SUPPLIES))) {
            setIfChanged(chr, SUPPLY_RECORD, KEY_SUPPLIES, String.valueOf(MAX_SUPPLIES));
        }
        if (isEmpty(key(chr, SUPPLY_RECORD, KEY_GAUGE))) {
            setIfChanged(chr, SUPPLY_RECORD, KEY_GAUGE, "0");
        }
        if (isEmpty(key(chr, SKILL_RECORD, KEY_ENABLED))) {
            // GMS's own state after a login is on; GMS's toggle only ever moves it between 1 and 0
            setIfChanged(chr, SKILL_RECORD, KEY_ENABLED, "1");
        }
        grantDailySupplies(chr);
    }

    /**
     * The event page: "Each character receives 10 Shadow Supplies activations upon daily login, up to a maximum of
     * 50 stored activations. Activations beyond the maximum are not granted." The 103113 record carries the day the
     * grant was last made in {@code lastDate}.
     */
    private static void grantDailySupplies(Char chr) {
        String today = ResetClock.todayYYMMDD();
        if (today.equals(key(chr, SUPPLY_RECORD, KEY_LAST_DATE))) {
            return;
        }
        int current = supplies(chr);
        int granted = Math.min(MAX_SUPPLIES, current + DAILY_SUPPLIES);
        if (granted > current) {
            setIfChanged(chr, SUPPLY_RECORD, KEY_SUPPLIES, String.valueOf(granted));
        }
        setIfChanged(chr, SUPPLY_RECORD, KEY_LAST_DATE, today);
    }

    private static boolean eligible(Char chr) {
        return chr != null && chr.getQuestManager() != null && chr.getScriptManager() != null
                && UltimaEvent.inPeriod(EVENT_CATEGORY, EVENT_ENTRY) && UltimaEvent.started(chr)
                && chr.getLevel() >= UltimaEvent.MIN_LEVEL;
    }

    private static String key(Char chr, int record, String key) {
        return chr.getScriptManager().getQRValue(record, key);
    }

    private static int intValue(Char chr, int record, String key) {
        String value = key(chr, record, key);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static long longValue(Char chr, int record, String key) {
        String value = key(chr, record, key);
        try {
            return value == null || value.isEmpty() ? 0 : Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void setIfChanged(Char chr, int record, String key, String value) {
        if (value.equals(key(chr, record, key))) {
            return;
        }
        Quest quest = chr.getQuestManager().getQuestById(record);
        if (quest == null) {
            chr.getScriptManager().setQRValue(record, key, value);
            quest = chr.getQuestManager().getQuestById(record);
        } else {
            quest.setProperty(key, value);
        }
        // the HUD's labels and conditions are qrex: GMS writes 103113 as the quest-ex message (0x0D), one per kill
        sendEx(chr, quest);
    }

    private static void sendEx(Char chr, int record) {
        sendEx(chr, chr.getQuestManager().getQuestById(record));
    }

    private static void sendEx(Char chr, Quest quest) {
        if (quest == null) {
            return;
        }
        if (quest.getQRValue() == null || quest.getQRValue().isEmpty()) {
            return;
        }
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
