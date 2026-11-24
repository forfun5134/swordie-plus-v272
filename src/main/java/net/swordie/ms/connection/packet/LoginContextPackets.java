package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.ClaimReports;
import net.swordie.ms.client.character.challenger.ChallengerLeap;
import net.swordie.ms.client.character.emoticons.ChatEmoticons;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The client-context records GMS sends with every login, read by the client's CWvsContext handlers. {@link #write}
 * sends the ones of one place in GMS's login order ({@link Slot}), with the GMS tables of that place ({@link GmsLoginTables}).
 */
public final class LoginContextPackets {
    private static final int NONE = 0;
    private static final int CHECK_VALUE_MODE_COMPARE = 3;
    private static final int CHECK_VALUE = 0x0C3F32A8;
    private static final int[] REPORT_SEEDS = {0x75E39165, 0x48E7DA7C, 0x2FBDCA6D, 0x8B10DC87, 0xB614979E,
            0x01BDF7A8, 0xB35F613A, 0x1E704CBE, 0x9D5F5CFF, 0xE083015C};
    private static final int SKILL_SLOTS = 100;
    private static final double CONTEXT_RATE = 1.0;
    private static final int LIMIT_MAP_VALUE = 1_000_000_000;
    private static final int[] GLOBALS_639 = {30, 10, 5};
    private static final int GLOBALS_639_LAST_A = 100;
    private static final int MODE_697_REFRESH = 9;
    private static final int MODE_539_LIST = 102;
    private static final DateTimeFormatter SESSION_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final int SESSION_TAIL_BYTES = 4;
    private static final int IGNORED_3009_BYTES = 3;

    /** Where a group of these records goes in GMS's login order, named by the GMS packet next to it. */
    public enum Slot {
        AFTER_EVENT_NAME_TAG,
        AFTER_GUILD_RESULT,
        BEFORE_CHARACTER_CREATE_TIME,
        AFTER_SET_QUEST_CLEAR,
        AFTER_CLAIM_SVR_AVAILABLE_TIME,
        AFTER_CONTENTS_GUIDE_REWARD_LIST,
        AFTER_CTX_RATIO_SYNC,
        AFTER_SHOP_COLLECTOR_INIT,
        BEFORE_UNK_372,
        AFTER_UNK_372,
        BEFORE_LOGIN_MESSAGES,
        BETWEEN_LOGIN_MESSAGES,
        BEFORE_DAILY_GIFT_INIT,
        BEFORE_FIELD_ATTACK_PUSH_ACT,
        BEFORE_SET_COORDINATION_CONTEST_INFO,
        AFTER_SET_ACCOUNT_INFO,
        BEFORE_TRUNK_DLG,
        BEFORE_EXTRA_SYSTEM_RESULT,
        AFTER_FIRST_PING_CHECK,
        LOGIN_SERVER_AFTER_SECURITY_CODE
    }

    private LoginContextPackets() {
    }

    /** The slots a channel login writes; the chat command list goes out on the login connection only, as GMS sends it. */
    public static List<Slot> channelSlots() {
        return Arrays.stream(Slot.values()).filter(s -> s != Slot.LOGIN_SERVER_AFTER_SECURITY_CODE).toList();
    }

    public static void write(Char chr, Slot slot) {
        switch (slot) {
            case AFTER_EVENT_NAME_TAG -> chr.write(localInt1565());
            case AFTER_GUILD_RESULT -> chr.write(empty59());
            case BEFORE_CHARACTER_CREATE_TIME -> {
                chr.write(sessionKey(chr.getClient().getChannelInstance().getWorldId().getVal(), chr.getId(),
                        ResetClock.now().toLocalDateTime()));
                chr.write(ignored3009());
            }
            case AFTER_SET_QUEST_CLEAR -> chr.write(gender(chr.getAvatarData().getCharacterStat().getGender()));
            case AFTER_CLAIM_SVR_AVAILABLE_TIME -> chr.write(claimAvailable(true));
            case AFTER_CONTENTS_GUIDE_REWARD_LIST -> {
                chr.write(checkValue());
                chr.write(reportSeed(REPORT_SEEDS[ThreadLocalRandom.current().nextInt(REPORT_SEEDS.length)]));
                chr.write(contextInt719(ThreadLocalRandom.current().nextInt()));
                chr.write(skillSlots());
            }
            case AFTER_CTX_RATIO_SYNC -> {
                chr.write(serverFileTime(FileTime.currentTime().toClientFileTime()));
                chr.write(contextRate());
            }
            case AFTER_SHOP_COLLECTOR_INIT -> chr.write(intList599());
            case BEFORE_UNK_372 -> chr.write(limitMap617());
            case AFTER_UNK_372 -> chr.write(globals639());
            case BEFORE_LOGIN_MESSAGES -> chr.write(empty662());
            case BETWEEN_LOGIN_MESSAGES -> chr.write(mode697());
            case BEFORE_FIELD_ATTACK_PUSH_ACT -> {
                ChatEmoticons.grantDefaults(chr);
                chr.write(flag3036());
            }
            case BEFORE_SET_COORDINATION_CONTEST_INFO -> {
                chr.write(claimCount(ClaimReports.PER_DAY, ClaimReports.usedToday(chr)));
                chr.write(string303());
            }
            case AFTER_SET_ACCOUNT_INFO -> {
                chr.write(timeWindowOff());
                chr.write(fileTime106(FileTime.currentTime().toClientFileTime()));
                chr.write(leapWorlds423(ChallengerLeap.leapWorlds(chr)));
                chr.write(int424());
            }
            case BEFORE_TRUNK_DLG -> chr.write(flagList682());
            case BEFORE_EXTRA_SYSTEM_RESULT -> chr.write(mode539());
            case AFTER_FIRST_PING_CHECK -> {
                // GMS: the vessel (voyage info type 12) right before this packet, after the first ping check
                chr.getVessel().updateToChar(chr);
                chr.write(localInt1664());
            }
        }
        GmsLoginTables.packets(slot).forEach(chr::write);
    }

    public static OutPacket localInt1565() {
        OutPacket out = new OutPacket(OutHeader.UNK_LOCAL_INT_1565);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket empty59() {
        return new OutPacket(OutHeader.UNK_EMPTY_59);
    }

    /** World, character id and the login time, each followed by '_'. */
    public static OutPacket sessionKey(int worldId, int charId, LocalDateTime time) {
        OutPacket out = new OutPacket(OutHeader.UNK_SESSION_KEY_630);
        out.encodeString(worldId + "_" + charId + "_" + SESSION_TIME.format(time) + "_");
        out.encodeArr(new byte[SESSION_TAIL_BYTES]);
        return out;
    }

    public static OutPacket ignored3009() {
        OutPacket out = new OutPacket(OutHeader.UNK_IGNORED_3009);
        out.encodeArr(new byte[IGNORED_3009_BYTES]);
        return out;
    }

    public static OutPacket gender(int gender) {
        OutPacket out = new OutPacket(OutHeader.SET_GENDER);
        out.encodeByte(gender);
        return out;
    }

    public static OutPacket claimAvailable(boolean available) {
        OutPacket out = new OutPacket(OutHeader.SET_CLAIM_AVAILABLE);
        out.encodeByte(available);
        return out;
    }

    public static OutPacket claimCount(int perDay, int usedToday) {
        OutPacket out = new OutPacket(OutHeader.SET_CLAIM_COUNT);
        out.encodeInt(perDay);
        out.encodeInt(usedToday);
        return out;
    }

    public static OutPacket checkValue() {
        OutPacket out = new OutPacket(OutHeader.UNK_CHECK_VALUE_738);
        out.encodeInt(CHECK_VALUE_MODE_COMPARE);
        out.encodeInt(CHECK_VALUE);
        return out;
    }

    public static OutPacket reportSeed(int seed) {
        OutPacket out = new OutPacket(OutHeader.UNK_REPORT_SEED_604);
        out.encodeInt(seed);
        return out;
    }

    public static OutPacket contextInt719(int value) {
        OutPacket out = new OutPacket(OutHeader.UNK_CTX_INT_719);
        out.encodeInt(value);
        return out;
    }

    /** A character with no skill in any of the 100 slots. */
    public static OutPacket skillSlots() {
        OutPacket out = new OutPacket(OutHeader.UNK_SKILL_SLOTS_3008);
        out.encodeInt(SKILL_SLOTS);
        for (int i = 0; i < SKILL_SLOTS; i++) {
            out.encodeByte(NONE);
            out.encodeByte(NONE);
            out.encodeInt(NONE);
        }
        return out;
    }

    public static OutPacket npcFlag(int npcTemplateId, boolean on) {
        OutPacket out = new OutPacket(OutHeader.UNK_NPC_FLAG_529);
        out.encodeInt(npcTemplateId);
        out.encodeByte(on);
        return out;
    }

    public static OutPacket serverFileTime(long fileTime) {
        OutPacket out = new OutPacket(OutHeader.SET_SERVER_FILETIME);
        out.encodeLong(fileTime);
        return out;
    }

    public static OutPacket contextRate() {
        OutPacket out = new OutPacket(OutHeader.UNK_DOUBLE_540);
        out.encodeDouble(CONTEXT_RATE);
        return out;
    }

    public static OutPacket intList599() {
        OutPacket out = new OutPacket(OutHeader.UNK_INT_LIST_599);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket limitMap617() {
        OutPacket out = new OutPacket(OutHeader.UNK_LIMIT_MAP_617);
        out.encodeInt(LIMIT_MAP_VALUE);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket globals639() {
        OutPacket out = new OutPacket(OutHeader.UNK_GLOBALS_639);
        for (int value : GLOBALS_639) {
            out.encodeInt(value);
        }
        out.encodeByte(true);
        out.encodeInt(GLOBALS_639_LAST_A);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket empty662() {
        return new OutPacket(OutHeader.UNK_EMPTY_662);
    }

    public static OutPacket mode697() {
        OutPacket out = new OutPacket(OutHeader.UNK_MODE_697);
        out.encodeShort(MODE_697_REFRESH);
        return out;
    }

    public static OutPacket flag3036() {
        OutPacket out = new OutPacket(OutHeader.UNK_FLAG_3036);
        out.encodeByte(false);
        return out;
    }

    public static OutPacket string303() {
        OutPacket out = new OutPacket(OutHeader.UNK_STRING_303);
        out.encodeString("");
        return out;
    }

    public static OutPacket timeWindowOff() {
        OutPacket out = new OutPacket(OutHeader.UNK_TIME_WINDOW_741);
        out.encodeByte(false);
        return out;
    }

    /** A FILETIME sent as its high half, then its low half. */
    public static OutPacket fileTime106(long fileTime) {
        OutPacket out = new OutPacket(OutHeader.UNK_FILETIME_106);
        out.encodeInt((int) (fileTime >>> 32));
        out.encodeInt((int) fileTime);
        return out;
    }

    /**
     * The worlds of the World Transfer window (client 0x1460fafa0 fills the window's lists; the window refuses to open
     * while the first is empty). GMS v272 sends 40, 45, 70 in its Challenger World and empty lists elsewhere.
     */
    public static OutPacket leapWorlds423(List<Integer> leapWorlds) {
        OutPacket out = new OutPacket(OutHeader.UNK_LIST_423);
        out.encodeByte(false); // true: "The World Leap service will be ready soon."
        out.encodeInt(leapWorlds.size());
        leapWorlds.forEach(out::encodeInt);
        out.encodeInt(NONE);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket int424() {
        OutPacket out = new OutPacket(OutHeader.UNK_INT_424);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket flagList682() {
        OutPacket out = new OutPacket(OutHeader.UNK_FLAG_LIST_682);
        out.encodeByte(true);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket mode539() {
        OutPacket out = new OutPacket(OutHeader.UNK_MODE_539);
        out.encodeByte(MODE_539_LIST);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket localInt1664() {
        OutPacket out = new OutPacket(OutHeader.UNK_LOCAL_INT_1664);
        out.encodeInt(NONE);
        return out;
    }
}
