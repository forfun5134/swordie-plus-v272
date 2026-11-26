package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.life.mob.Mob;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Operation Ultima Shadow Supplies (window 1804; UI.wz UIWindowEvent5.img/2606materialSupport, from the window list
 * in UI.wz/UIMake.img uiNum 1804). Gen's dialog is scripts/npc/open_materialSupport1.py.
 *
 * <p>The record values are the 2026-11-26 GMS capture (12:45:42.493 bundle) and the window's own bindings:
 * <ul>
 *   <li>{@code 103113:feverCnt} — "Supply Drops Available", {@code label:0} prints {@code #R103113ExfeverCnt#} and
 *       {@code label:1} prints the "/50" beside it; the window's {@code data} block names the same key and
 *       {@code maxFeverCount 10} / {@code maxKillCount 500}.</li>
 *   <li>{@code 103113:mobCnt} — the 0..500 gauge: {@code gaugeBar:0} reads {@code questID 103113}, {@code key
 *       mobCnt}, {@code max 500}.</li>
 *   <li>{@code 103113:OnOff}, {@code chargeBef} and {@code lastDate} — the record's other keys (capture:
 *       {@code feverCnt=49;OnOff=1;lastDate=26/11/26;mobCnt=105;chargeBef=1}). The client binds none of them on this
 *       window and the capture's toggle does not write them, so they are left as they are.</li>
 *   <li>{@code 103125:canFever} — the HUD toggle: {@code layer:on}/ {@code button:on} show at {@code 1},
 *       {@code layer:off}/ {@code button:off} at {@code 0}. The record's other keys ({@code incExp},
 *       {@code lastActDate}, {@code firstDayCnt}, {@code todayActCnt}) belong to the skill, not to this window.</li>
 * </ul>
 *
 * <p>Clicking {@code button:on} (id 1301, drawn while canFever is 1) turns the skill off and {@code button:off} (id
 * 1302, drawn while it is 0) turns it on; each click writes canFever and sends the line GMS sent in the same burst
 * (12:49:54.941 and 12:50:00.940): "The Shadow Supplies skill has been disabled." / "The Shadow Supplies skill has been
 * enabled."
 *
 * <p>With the skill on, every near-level monster killed increments {@code mobCnt}; at 500 the gauge resets to 0 and one
 * available supply is spent ({@code feverCnt 49 -> 48} in the same 12:49:39.232 packet, then {@code mobCnt=0}).
 * <b>A full gauge summons a Shadowdealers' Box in GMS; the box is not modelled here, so nothing is summoned.</b> The
 * record's daily grant (10 a day, up to 50) is not modelled either: a fresh record starts at the window's 50, which is
 * what the old script assumed when the counter was missing.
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

    /** The window's own "/50" (label:1 and the tooltip's "Up to 50 per character"). */
    public static final int MAX_SUPPLIES = 50;
    /** gaugeBar:0 max and data/maxKillCount. */
    static final int GAUGE = 500;
    /** The same near-level band as the neighbouring Operation Ultima modules. */
    private static final int NEAR_LEVEL = 20;

    /** Event List 4/5 (Shadow Supplies), whose period is its own: 202611110000..202612152359. */
    private static final int EVENT_CATEGORY = 4;
    private static final int EVENT_ENTRY = 5;

    /** GMS's own lines, from the capture's type-11 messages. */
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
     * and they still have supplies. A full gauge spends one supply and starts the next gauge; the box is not modelled.
     */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        for (Char chr : credited) {
            if (!eligible(chr) || Math.abs(chr.getLevel() - mob.getLevel()) > NEAR_LEVEL || !enabled(chr)) {
                continue;
            }
            int supplies = supplies(chr);
            if (supplies <= 0) {
                continue;
            }
            int gauge = gauge(chr) + 1;
            if (gauge >= GAUGE) {
                // the capture's order: feverCnt 49 -> 48 while mobCnt is still 500, then mobCnt -> 0
                setIfChanged(chr, SUPPLY_RECORD, KEY_SUPPLIES, String.valueOf(supplies - 1));
                setIfChanged(chr, SUPPLY_RECORD, KEY_GAUGE, "0");
                // nothing is summoned: GMS drops a Shadowdealers' Box here and this server does not model it
            } else {
                setIfChanged(chr, SUPPLY_RECORD, KEY_GAUGE, String.valueOf(gauge));
            }
        }
    }

    /** Creates the keys a fresh character lacks and re-sends both records at login and on a channel change. */
    public static void sync(Char chr) {
        if (chr == null || chr.getQuestManager() == null || chr.getScriptManager() == null || !UltimaEvent.started(chr)) {
            return;
        }
        ensure(chr);
        resend(chr, SUPPLY_RECORD);
        resend(chr, SKILL_RECORD);
    }

    /** Pushes the HUD's own skill (80004175) to the client; the window asks for it when it opens. */
    public static void sendSkill(Char chr) {
        var skill = chr.getSkill(SKILL);
        if (skill != null) {
            chr.write(WvsContext.changeSkillRecordResult(skill));
        }
    }

    /**
     * The HUD belongs to hunting maps: GMS shows it in a field with enemies near your level and closes it elsewhere
     * (UIMake 1804 marks the window fieldMoveClose 1). Called on every field enter, so it also stops following the
     * character into town when the client keeps a docked window open.
     */
    public static void onFieldEnter(Char chr) {
        if (!eligible(chr)) {
            return;
        }
        if (huntingField(chr)) {
            chr.write(net.swordie.ms.connection.packet.field.FieldPacket.openUI(WINDOW));
            sendSkill(chr);
        } else {
            chr.write(net.swordie.ms.connection.packet.field.FieldPacket.closeUI(WINDOW));
        }
    }

    private static boolean huntingField(Char chr) {
        var field = chr.getField();
        if (field == null) {
            return false;
        }
        for (Mob mob : field.getMobs()) {
            if (Math.abs(mob.getLevel() - chr.getLevel()) <= NEAR_LEVEL) {
                return true;
            }
        }
        return false;
    }

    /** @return the supplies still available, as label:0 reads them */
    public static int supplies(Char chr) {        return intValue(chr, SUPPLY_RECORD, KEY_SUPPLIES);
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
     * (OnOff, chargeBef, lastDate, the skill record's incExp and dates) survive every write.
     */
    private static void ensure(Char chr) {
        Map<String, String> supplies = new LinkedHashMap<>();
        if (isEmpty(key(chr, SUPPLY_RECORD, KEY_SUPPLIES))) {
            supplies.put(KEY_SUPPLIES, String.valueOf(MAX_SUPPLIES));
        }
        if (isEmpty(key(chr, SUPPLY_RECORD, KEY_GAUGE))) {
            supplies.put(KEY_GAUGE, "0");
        }
        if (!supplies.isEmpty()) {
            chr.getScriptManager().setQuestEx(SUPPLY_RECORD, supplies);
        }
        if (isEmpty(key(chr, SKILL_RECORD, KEY_ENABLED))) {
            // GMS's own state after a login is on; the capture's toggle only ever moves it between 1 and 0
            setIfChanged(chr, SKILL_RECORD, KEY_ENABLED, "1");
        }
        // the HUD (window 1804) binds data/skillID 80004175 ("Shadow Supplies"); with no such skill the client has
        // nothing to build the floating window from, which is why OPEN_UI 1804 drew nothing
        if (chr.getSkill(SKILL) == null) {
            var skill = net.swordie.ms.loaders.SkillData.getSkillDeepCopyById(SKILL);
            if (skill != null) {
                skill.setCurrentLevel(1);
                chr.addSkill(skill, true);
            }
        }
    }

    /** The event's own Beginner skill (Skill.wz 800041.img 80004175, bound by the HUD's data/skillID). */
    private static final int SKILL = 80004175;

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

    private static void setIfChanged(Char chr, int record, String key, String value) {
        if (!value.equals(key(chr, record, key))) {
            chr.getScriptManager().setQRValue(record, key, value);
        }
    }

    private static void resend(Char chr, int record) {
        String value = chr.getScriptManager().getQRValue(record);
        if (value != null && !value.isEmpty()) {
            chr.getScriptManager().setQRValue(record, value, true);
        }
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
