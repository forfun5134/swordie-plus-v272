package net.swordie.ms.handlers;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CombatPower;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.handlers.header.InHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client packets that need no reply: login/field-entry syncs and client-side reports.
 */
public class ClientReportHandler {
    private static final Logger log = LogManager.getLogger(ClientReportHandler.class);
    private static final int MAX_RESOURCE_ERRORS = 200;
    private static final Set<String> seenResourceErrors = ConcurrentHashMap.newKeySet();

    @Handler(ops = {
            InHeader.UNK232_195, InHeader.UNK232_197, InHeader.LOGIN_BASIC_INFO, InHeader.CHECK_SPW_EXIST_REQUEST,
            InHeader.DONE_LOADING, InHeader.UNK232_629, InHeader.UNK232_927, InHeader.UNK232_931,
            InHeader.UNK232_1031, InHeader.UNK232_1624, InHeader.CANCEL_INVITE_PARTY_MATCH,
            InHeader.E_N_D__F_I_S_H_I_N_G_Z_O_N_E_P_O_O_L, InHeader.REQUEST_FARM_FRIEND_RECOMMEND,
            InHeader.ITEM_COLLECTION_SET_FLAG, InHeader.ITEM_COLLECTION_CHECK_COMPLETE,
            InHeader.SELF_STAT_CHANGE_REQUEST, InHeader.MIRROR_STUDY_COMPLETE, InHeader.WVS_SET_UP_STEP,
            InHeader.USE_AUTH_SERVER, InHeader.MOB_CRC_DATA_RESULT, InHeader.UNKNOWN_OPCODE_202_SINK,
            InHeader.MOB_STATE_RESET_NOTICE, InHeader.UNKNOWN_OPCODE_760_SINK, InHeader.UNKNOWN_OPCODE_678_SINK,
            InHeader.UNKNOWN_OPCODE_1026_SINK, InHeader.UNKNOWN_OPCODE_506_SINK,
            InHeader.UNKNOWN_OPCODE_507_SINK, InHeader.UNKNOWN_OPCODE_1109_SINK,
            InHeader.UNKNOWN_OPCODE_212_SINK, InHeader.UNKNOWN_OPCODE_1930_SINK,
            InHeader.TELEMETRY_CHAR_NAME_SINK, InHeader.TELEMETRY_HARDWARE_SINK, InHeader.TELEMETRY_DISPLAY_SINK,
            InHeader.TELEMETRY_FIELD_ENTER_SINK, InHeader.TELEMETRY_FIELD_POS_SINK, InHeader.TELEMETRY_895_SINK,
            InHeader.TELEMETRY_CLIENT_REPORT_SINK, InHeader.TELEMETRY_RPCTEST_SINK,
            InHeader.TELEMETRY_SNAPSHOT_START, InHeader.TELEMETRY_SNAPSHOT_1892, InHeader.TELEMETRY_SNAPSHOT_1893,
            InHeader.TELEMETRY_SNAPSHOT_1894, InHeader.TELEMETRY_SNAPSHOT_1896, InHeader.TELEMETRY_SNAPSHOT_1897,
            InHeader.TELEMETRY_SNAPSHOT_1898, InHeader.TELEMETRY_SNAPSHOT_1899, InHeader.TELEMETRY_SNAPSHOT_1901,
            InHeader.TELEMETRY_SNAPSHOT_1904, InHeader.TELEMETRY_SNAPSHOT_1905,
            InHeader.CLIENT_LOAD_DONE_NOTICE, InHeader.SELECT_WORLD_RESULT_ACK,
            InHeader.FIELD_INIT_NOTICE_789, InHeader.FIELD_INIT_NOTICE_846, InHeader.UNION_OPEN_NOTICE,
            InHeader.ARAN_SKILL_AREA_NOTICE, InHeader.WEAPON_AURA_READY_NOTICE, InHeader.WEAPON_AURA_TRIGGER_NOTICE,
            InHeader.RIOTOUS_HEART_USE_NOTICE, InHeader.USER_SKILL_USE_PRE_NOTICE,
            InHeader.USER_CALC_DAMAGE_STAT_SET_REQUEST, InHeader.USER_COMPLETE_COMBO_KILL_COUNT_CHECK,
            InHeader.USER_COMPLETE_MULTI_KILL_CHECK_LIST, InHeader.USER_COMPLETE_MULTI_KILL_CHECK,
            InHeader.UNKNOWN_OPCODE_1855_SINK, InHeader.UNKNOWN_OPCODE_1871_SINK, InHeader.UNKNOWN_OPCODE_1915_SINK,
            InHeader.UNKNOWN_OPCODE_1917_SINK, InHeader.UNKNOWN_OPCODE_1147_SINK,
            InHeader.UNKNOWN_OPCODE_464_SINK, InHeader.UNKNOWN_OPCODE_1017_SINK, InHeader.UNKNOWN_OPCODE_1957_SINK,
            InHeader.UNKNOWN_OPCODE_2022_SINK, InHeader.BONUS_ATTACK_FAILED,
            InHeader.MOB_FREEZE_EFFECT_ACK, InHeader.LUCID_UNK212_1302, InHeader.USER_AFFECTED_AREA_CREATED,
            InHeader.USER_AFFECTED_AREA_REMOVED, InHeader.UNKNOWN_OPCODE_662_SINK,
            InHeader.UNKNOWN_OPCODE_1007_SINK, InHeader.UNKNOWN_OPCODE_1063_SINK,
            InHeader.UNKNOWN_OPCODE_1098_SINK, InHeader.UNKNOWN_OPCODE_1241_SINK,
            InHeader.UNKNOWN_OPCODE_1831_SINK, InHeader.MOB_PATTERN_AREA_HIT_NOTICE,
            InHeader.UNKNOWN_OPCODE_1832_SINK, InHeader.UNKNOWN_OPCODE_2006_SINK,
            InHeader.CLIENT_STATE_CHECK_REPLY, InHeader.CLIENT_SESSION_TOKEN_REPORT, InHeader.CLIENT_VERSION_REPORT,
            InHeader.CLIENT_INTEGRITY_REPORT, InHeader.SECURITY_MODULE_REPORT, InHeader.CLIENT_OPTION_REPORT,
            InHeader.STACK_OVER_TIME_SKILL_NOTICE, InHeader.LOGIN_FILE_CHECK_REPORT_SINK,
            InHeader.CLIENT_FIELD_STATE_REPORT_SINK,
            InHeader.BOSS_DEBUFF_WINDOW_REQUEST, InHeader.USER_STATE_REFRESH_REQUEST,
            InHeader.CLIENT_ITEM_LIST_STATE_REPORT_1084, InHeader.MOB_STATUS_EXPIRY_REQUEST,
            InHeader.FIELD_ENTER_STATE_REPORT, InHeader.USER_DEBUFF_OBJ_COLLISION,
            InHeader.UNKNOWN_OPCODE_941_SINK, InHeader.AUTH_CODE_CHANGED_REPLY, InHeader.UNKNOWN_OPCODE_572_SINK, InHeader.UNKNOWN_OPCODE_438_SINK, InHeader.UNKNOWN_OPCODE_298_SINK, InHeader.UNKNOWN_OPCODE_299_SINK, InHeader.RAISE_UI_STATE,
            InHeader.LOGIN_FILE_LIST_REPORT_SINK, InHeader.LOGIN_SCREEN_REPORT_SINK, InHeader.LOGIN_LOCALE_REPORT_SINK,
            InHeader.CREATE_SECURITY_HANDLE, InHeader.UNKNOWN_OPCODE_848_SINK
    })
    public static void handleIgnoredClientPacket(Client c, InPacket inPacket) {
        // sent on login, field entry or as a periodic client report; the client expects no reply
    }

    /**
     * Sent by about 90 client functions: int type, then a body per type. Types 1 to 4 are id lists with checksums,
     * 43 is four ints; other types are taken as one block. GMS answers none.
     */
    @Handler(op = InHeader.CLIENT_LOG_REPORT)
    public static void handleClientLogReport(Client c, InPacket inPacket) {
        decodeClientLogReport(inPacket);
    }

    public static int decodeClientLogReport(InPacket inPacket) {
        int type = inPacket.decodeInt();
        switch (type) {
            case 1 -> skipEntries(inPacket, inPacket.decodeInt(), 12);
            case 2 -> skipEntries(inPacket, inPacket.decodeInt(), 8);
            case 3 -> {
                for (int i = inPacket.decodeInt(); i > 0; i--) {
                    inPacket.decodeInt();
                    skipEntries(inPacket, inPacket.decodeInt(), 4);
                }
            }
            case 4 -> {
                inPacket.decodeInt();
                for (int i = inPacket.decodeInt(); i > 0; i--) {
                    inPacket.decodeInt();
                    skipEntries(inPacket, inPacket.decodeInt(), 8);
                }
            }
            case 43 -> inPacket.decodeArr(16);
            default -> inPacket.decodeArr(inPacket.getUnreadAmount());
        }
        return type;
    }

    /**
     * 272 0x1460eb8d0, every 30 s: byte reset, then per attack or skill-use In opcode the skills sent with it and how
     * often, then the counts above the last report's (empty in GMS) and an int -1. GMS answers none.
     */
    @Handler(op = InHeader.USER_SKILL_USE_STAT_REPORT)
    public static void handleSkillUseStatReport(Client c, InPacket inPacket) {
        decodeSkillUseStatReport(inPacket);
    }

    public static Map<Integer, Map<Integer, Integer>> decodeSkillUseStatReport(InPacket inPacket) {
        inPacket.decodeByte();
        Map<Integer, Map<Integer, Integer>> uses = new LinkedHashMap<>();
        for (int i = inPacket.decodeInt(); i > 0; i--) {
            Map<Integer, Integer> skills = uses.computeIfAbsent(inPacket.decodeInt(), op -> new LinkedHashMap<>());
            for (int j = inPacket.decodeInt(); j > 0; j--) {
                skills.put(inPacket.decodeInt(), inPacket.decodeInt());
            }
        }
        skipEntries(inPacket, inPacket.decodeInt(), 8);
        inPacket.decodeInt();
        return uses;
    }

    private static void skipEntries(InPacket inPacket, int count, int size) {
        inPacket.decodeArr(Math.multiplyExact(count, size));
    }

    /** 272 0x145a11c10: the client's own Combat Power (long), the answer to COMBAT_POWER_REQUEST */
    @Handler(op = InHeader.COMBAT_POWER_REPORT)
    public static void handleCombatPowerReport(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (chr != null && inPacket.getUnreadAmount() >= 8) {
            CombatPower.onClientReport(chr, inPacket.decodeLong());
        }
    }

    private static volatile long lastDebugReport;

    /** Client-side debug strings (force atom position errors and the like), logged at most once a minute */
    @Handler(op = InHeader.CLIENT_DEBUG_REPORT)
    public static void handleClientDebugReport(Client c, InPacket inPacket) {
        long now = System.currentTimeMillis();
        if (now - lastDebugReport < 60_000 || inPacket.getUnreadAmount() < 2) {
            return;
        }
        lastDebugReport = now;
        String chr = c.getChr() == null ? "?" : c.getChr().getName() + " job " + c.getChr().getJob();
        log.info("[ClientDebug] " + chr + ": " + inPacket.decodeString());
    }

    @Handler(op = InHeader.USER_CHARACTER_INFO_SELF_REQUEST)
    public static void handleUserCharacterInfoSelfRequest(Client c, InPacket inPacket) {
        c.write(WvsContext.characterInfoLocal());
    }

    @Handler(op = InHeader.REQUEST_STATUS_CHECK)
    public static void handleRequestStatusCheck(Client c, InPacket inPacket) {
        // int request id, int type, byte; the client matches the answer by id (60 s timeout, retried)
        int requestId = inPacket.decodeInt();
        inPacket.decodeInt();
        boolean action = inPacket.getUnreadAmount() > 0 && inPacket.decodeByte() != 0;
        c.write(WvsContext.requestStatusCheck(requestId, action));
    }

    @Handler(ops = {InHeader.USER_ACTIVATE_DAMAGE_SKIN_UNIT, InHeader.USER_ACTIVATE_DAMAGE_SKIN_UNK})
    public static void handleUserActivateDamageSkinExtra(Client c, InPacket inPacket) {
        // the client syncs these with 0 on field entry; a non-zero value means a UI action we don't support yet
        int value = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;
        if (value != 0) {
            log.info("Damage skin request {} from {}", value,
                    c.getChr() == null ? "not in game" : c.getChr().getName());
        }
    }

    @Handler(op = InHeader.CLIENT_RESOURCE_ERROR)
    public static void handleClientResourceError(Client c, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 2) {
            return;
        }
        String report = inPacket.decodeString();
        if (seenResourceErrors.size() < MAX_RESOURCE_ERRORS && seenResourceErrors.add(report)) {
            log.info("Client resource error: {}", report);
        }
    }
}
