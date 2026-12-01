package net.swordie.ms.handlers.user;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.WorldMapTravel;
import net.swordie.ms.client.character.avatar.ItemEffectSetting;
import net.swordie.ms.client.character.avatar.WeaponMotion;
import net.swordie.ms.client.character.keys.CustomKeyRecords;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.OpenUrlType;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.QuestData;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.swordie.ms.connection.OutPacket;

/**
 * Client requests GMS answers with a quest-ex record (MESSAGE type 13), as GMS v271.
 */
public class ClientRecordHandler {

    private static final Pattern NAVIGATION_VALUE = Pattern.compile("targetMapID=([0-9]+)(?:;questID=([0-9]+))?;?");
    private static final DateTimeFormatter NOTICE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    /** The quest-ex record In 1991 fills. */
    static final int UI_OPTION_RECORD = 102702;
    /** The world-share record of the gachapon reveal window's Skip box, one key per box id. */
    public static final int CASH_GACHAPON_SKIP_RECORD = 685;
    public static final int[] CASH_GACHAPON_SKIP_RECORDS = {CASH_GACHAPON_SKIP_RECORD};

    /** Sets a whole quest-ex record and sends it, as GMS does. */
    public static void setQuestEx(Char chr, int questId, String value) {
        var qm = chr.getQuestManager();
        Quest quest = qm.getQuestById(questId);
        if (quest == null) {
            quest = qm.newExOnlyRecord(questId);
        }
        if (quest == null) {
            quest = QuestData.createQuestFromId(questId);
            qm.addQuest(quest);
        }
        quest.setQrValue(value);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    // The client sends it when the quest it was told about in quest-ex 1099 ("qid=") is the one now shown;
    // GMS clears the record.
    @Handler(op = InHeader.QUEST_ALERT_SEEN)
    public static void handleQuestAlertSeen(Char chr, InPacket inPacket) {
        setQuestEx(chr, QuestConstants.QUEST_ALERT, "");
    }

    // v272.3 opcode 204, one byte: 1 when the quest alert bubble over the character is clicked (2026-11-22, a stuck
    // qid=17931 bubble), 0 seen at other times. QUEST_ALERT_SEEN (1177) never arrived, so the alert stayed forever; a
    // 1 clears it as QUEST_ALERT_SEEN does (inferred: what 0 means isn't known).
    @Handler(op = InHeader.UNKNOWN_OPCODE_202_SINK)
    public static void handleQuestAlertClick(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() >= 1 && inPacket.decodeByte() == 1) {
            setQuestEx(chr, QuestConstants.QUEST_ALERT, "");
        }
    }

    // The client starts navigating to a quest's target (QuestInfo startNavi/targetMapID) and tells us the map and quest;
    // GMS keeps them in quest-ex 1951.
    @Handler(op = InHeader.QUEST_NAVIGATION_TARGET)
    public static void handleQuestNavigationTarget(Char chr, InPacket inPacket) {
        boolean on = inPacket.decodeByte() != 0;
        int map = inPacket.decodeInt();
        int questId = inPacket.decodeInt();
        if (on) {
            navigateTo(chr, map, questId);
        }
    }

    public static boolean isNavigatedQuest(Char chr, int questId) {
        Quest last = chr.getQuestManager().getQuestById(QuestConstants.QUEST_NAVIGATION);
        if (last == null) {
            return false;
        }
        Matcher m = NAVIGATION_VALUE.matcher(last.getQRValue());
        return m.matches() && m.group(2) != null && Integer.parseInt(m.group(2)) == questId;
    }

    /**
     * GMS sends nothing when the map and quest are the recorded ones; a new map first goes out with the recorded quest
     * (the map alone when none is recorded), then the new quest when it differs.
     */
    static void navigateTo(Char chr, int map, int questId) {
        Quest last = chr.getQuestManager().getQuestById(QuestConstants.QUEST_NAVIGATION);
        String target = navigationValue(map, questId);
        Matcher m = NAVIGATION_VALUE.matcher(last == null || last.getQRValue() == null ? "" : last.getQRValue());
        boolean recorded = m.matches();
        if (recorded && target.equals(navigationValue(Integer.parseInt(m.group(1)), m.group(2)))) {
            return;
        }
        if (!recorded || Integer.parseInt(m.group(1)) != map) {
            String moved = navigationValue(map, recorded ? m.group(2) : null);
            setQuestEx(chr, QuestConstants.QUEST_NAVIGATION, moved);
            if (moved.equals(target)) {
                return;
            }
        }
        setQuestEx(chr, QuestConstants.QUEST_NAVIGATION, target);
    }

    private static String navigationValue(int map, String questId) {
        return questId == null ? "targetMapID=" + map : "targetMapID=" + map + ";questID=" + questId;
    }

    private static String navigationValue(int map, int questId) {
        return "targetMapID=" + map + ";questID=" + questId;
    }

    @Handler(op = InHeader.QUEST_EX_7966_CLEAR)
    public static void handleQuestEx7966Clear(Char chr, InPacket inPacket) {
        setQuestEx(chr, 7966, "");
    }

    // Sent when the notice window closes; GMS stores the time in quest-ex 100603.
    @Handler(op = InHeader.NOTICE_SEEN)
    public static void handleNoticeSeen(Char chr, InPacket inPacket) {
        setQuestEx(chr, 100603, "noticeTime=" + LocalDateTime.now().format(NOTICE_TIME));
    }

    // GMS: 1 day 5.2m, 7 days 25m, 31 days 100m mesos
    private static final int[][] HYPER_ROCK_OPTIONS = {{1440, 5_200_000}, {10080, 25_000_000}, {44640, 100_000_000}};

    @Handler(op = InHeader.HYPER_ROCK_PRICE_REQUEST)
    public static void handleHyperRockPriceRequest(Char chr, InPacket inPacket) {
        chr.write(UserLocal.hyperRockPriceList(HYPER_ROCK_OPTIONS));
    }

    // GMS answers quest-ex 1953 "can=<now>;time=<new end>", the mesos, then the result
    @Handler(op = InHeader.HYPER_ROCK_BUY_REQUEST)
    public static void handleHyperRockBuyRequest(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 4) {
            chr.write(UserLocal.hyperRockBuyResult(false, 0));
            return;
        }
        int idx = inPacket.decodeInt();
        int minutes = idx >= 0 && idx < HYPER_ROCK_OPTIONS.length ? HYPER_ROCK_OPTIONS[idx][0] : -1;
        var result = WorldMapTravel.purchaseRental(chr, minutes);
        boolean bought = result == WorldMapTravel.RentalResult.PURCHASED;
        chr.write(UserLocal.hyperRockBuyResult(bought, bought ? minutes : 0));
    }

    @Handler(op = InHeader.SCENE_SKIP_REQUEST)
    public static void handleSceneSkip(Char chr, InPacket inPacket) {
        inPacket.decodeString();
        chr.getScriptManager().skipScene();
    }

    @Handler(op = InHeader.BOSS_INTRO_SKIP_REQUEST)
    public static void handleBossIntroSkip(Char chr, InPacket inPacket) {
        chr.getScriptManager().skipBossIntro();
    }

    /** The page GMS opens for the Maple Guides button. */
    static final String MAPLE_GUIDES_URL = "https://maplestory.nexon.net/news/59803/maple-guides";

    @Handler(op = InHeader.MAPLE_GUIDES_REQUEST)
    public static void handleMapleGuidesRequest(Char chr, InPacket inPacket) {
        chr.write(UserLocal.openUrl(OpenUrlType.Guide, ServerSettings.getString("ui.mapleGuidesUrl", MAPLE_GUIDES_URL)));
    }

    // GMS answers with the quest-ex record set to "RunAct=1" (tutorial and quest scene triggers)
    @Handler(op = InHeader.QUEST_EX_RUN_ACT)
    public static void handleQuestExRunAct(Char chr, InPacket inPacket) {
        int questId = inPacket.decodeInt();
        if (questId > 0) {
            setQuestEx(chr, questId, "RunAct=1");
            chr.write(net.swordie.ms.connection.packet.UserLocal.questExRunActResult(questId));
        }
    }

    // GMS: the boss-selection window remembers the highlighted row in quest-ex 68317
    @Handler(op = InHeader.CHANNEL_ENTER_FLAG_ACK)
    public static void handleChannelEnterFlagAck(Char chr, InPacket inPacket) {
    }

    @Handler(op = InHeader.PROTECTED_TICK_REQUEST)
    public static void handleProtectedTickRequest(Char chr, InPacket inPacket) {
        chr.write(new OutPacket(net.swordie.ms.handlers.header.OutHeader.PROTECTED_TICK_REPLY));
    }

    // character info window background: GMS stores the id as quest 7295's record
    @Handler(op = InHeader.CHARACTER_INFO_BACKGROUND_SET)
    public static void handleCharacterInfoBackgroundSet(Char chr, InPacket inPacket) {
        int background = inPacket.decodeInt();
        if (background < 0) {
            return;
        }
        var qm = chr.getQuestManager();
        Quest quest = qm.getQuestById(7295);
        if (quest == null) {
            quest = QuestData.createQuestFromId(7295);
            qm.addQuest(quest);
        }
        quest.setStatus(net.swordie.ms.enums.QuestStatus.Started);
        quest.setQrValue(String.valueOf(background));
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
    }

    // the client's list of menu entries already opened this period; GMS answers only when the record changes
    @Handler(op = InHeader.OPENED_RECORD_UPDATE)
    public static void handleOpenedRecordUpdate(Char chr, InPacket inPacket) {
        if (inPacket.decodeInt() != 1) {
            return;
        }
        String resetTime = inPacket.decodeString();
        String opened = inPacket.decodeString();
        String value = "resetTime=" + resetTime + ("-1".equals(opened) ? "" : ";opened=" + opened);
        Quest quest = chr.getQuestManager().getQuestById(102810);
        if (quest == null || !value.equals(quest.getQRValue())) {
            setQuestEx(chr, 102810, value);
        }
    }

    @Handler(op = InHeader.BOSS_UI_CURSOR_MOVE)
    public static void handleBossUiCursorMove(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // boss UI npc
        int row = inPacket.decodeInt();
        setQuestEx(chr, 68317, "cursor=" + row);
    }

    // GMS's reply is unconfirmed: the empty stat change releases the request lock the sender sets
    @Handler(op = InHeader.USER_WEAPON_MOTION_CHANGE_REQUEST)
    public static void handleWeaponMotionChange(Char chr, InPacket inPacket) {
        int motion = inPacket.decodeInt();
        inPacket.decodeInt(); // previous motion
        if (WeaponMotion.isValid(motion) && motion != chr.getAvatarData().getAvatarLook().getWeaponMotion()) {
            setQuestEx(chr, WeaponMotion.QUEST_EX, WeaponMotion.recordValue(motion));
            chr.getAvatarData().getAvatarLook().setWeaponMotion(motion);
            chr.broadcastRemoteAvatarModified();
        }
        chr.dispose();
    }

    // The reveal window reads its Skip box from world-share 685 under the box's key, not its id (272.3 0x14608e930)
    @Handler(op = InHeader.CASH_GACHAPON_SKIP_REQUEST)
    public static void handleCashGachaponSkip(Char chr, InPacket inPacket) {
        int boxId = inPacket.decodeInt();
        boolean skip = inPacket.decodeByte() != 0;
        Quest record = setCashGachaponSkip(chr, boxId, skip);
        if (record != null) {
            chr.write(WvsContext.message(MessagePacket.worldShareRecordMessage(record)));
        }
        chr.dispose();
    }

    /** resources/data/gachapon-skip-keys.tsv: box item id -> its key in record 685 (272.3 0x1409b3fe0). */
    private static final Supplier<Map<Integer, String>> CASH_GACHAPON_SKIP_KEYS = DataTable.cached(
            "gachapon-skip-keys", t -> {
                Map<Integer, String> m = new HashMap<>();
                for (var r : t.rows()) {
                    m.put(r.i("item"), r.str("key"));
                }
                return Map.copyOf(m);
            });

    static String cashGachaponSkipKey(int boxId) {
        return CASH_GACHAPON_SKIP_KEYS.get().get(boxId);
    }

    static Quest setCashGachaponSkip(Char chr, int boxId, boolean skip) {
        String key = cashGachaponSkipKey(boxId);
        if (key == null) {
            return null;
        }
        CustomKeyRecords.forWorldShare(chr, CASH_GACHAPON_SKIP_RECORDS);
        Quest record = chr.getQuestManager().getOrCreateQuestById(CASH_GACHAPON_SKIP_RECORD);
        if (record == null) {
            return null;
        }
        record.convertQRValueToProperties();
        record.setProperty(key, skip ? 1 : 0);
        return record;
    }

    @Handler(op = InHeader.USER_ITEM_EFFECT_SETTING_REQUEST)
    public static void handleItemEffectSetting(Char chr, InPacket inPacket) {
        int mask = decodeItemEffectSetting(inPacket);
        setQuestEx(chr, ItemEffectSetting.QUEST_EX, ItemEffectSetting.recordValue(mask));
        chr.changeItemEffectSetting(mask);
    }

    public static int decodeItemEffectSetting(InPacket inPacket) {
        int mask = 0;
        for (int i = 0; i < ItemEffectSetting.FLAGS; i++) {
            mask = ItemEffectSetting.withFlag(mask, i, inPacket.decodeByte() != 0);
        }
        return mask;
    }

    @Handler(op = InHeader.UI_OPTION_RECORD_SAVE)
    public static void handleUiOptionRecordSave(Char chr, InPacket inPacket) {
        int first = inPacket.decodeByte() & 0xFF;
        int second = inPacket.decodeByte() & 0xFF;
        int third = inPacket.decodeInt();
        Quest record = chr.getQuestManager().getQuestById(UI_OPTION_RECORD);
        boolean isNew = record == null || record.getQRValue().isEmpty();
        for (String value : uiOptionValues(isNew, first, second, third)) {
            setQuestEx(chr, UI_OPTION_RECORD, value);
        }
    }

    /** The values GMS sends for In 1991: a new record grows key by key, one message each; an existing one is sent whole. */
    static List<String> uiOptionValues(boolean isNew, int first, int second, int third) {
        List<String> values = new ArrayList<>();
        String value = "0=" + first;
        if (isNew) {
            values.add(value);
        }
        value += ";1=" + second;
        if (isNew) {
            values.add(value);
        }
        values.add(value + ";2=" + third);
        return values;
    }

    // Screen Crack timers run server-side (MobSkillModule), so the client's timer-up notices need no answer
    // the client reports a Zero stat on field entry and when it changes; GMS doesn't answer
    @Handler(op = InHeader.ZERO_STAT_REPORT)
    public static void handleZeroStatReport(Char chr, InPacket inPacket) {
    }

    @Handler(op = InHeader.ARKARIUM_SCREEN_CRACK_ACK)
    public static void handleArkariumScreenCrackAck(Char chr, InPacket inPacket) {
    }
}
