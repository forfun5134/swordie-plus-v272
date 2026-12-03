package net.swordie.ms.handlers.header

import net.swordie.ms.ServerConstants.UNVERIFIED_OP

/**
 * Created on 2/18/2017.
 * Values are GMS v265.3. UNVERIFIED_OP marks entries with no known v265 value yet (the old v232 value is in the
 * trailing comment); packets with that header are dropped before sending.
 */
enum class OutHeader(v: Int) {

    // CLogin::OnPacket        v223.1
    CHECK_PASSWORD_RESULT(0), // v271: login, unshifted below 41; sent at login
    WORLD_INFORMATION(11), // v271: login, unshifted below 41; sent at login
    LATEST_CONNECTED_WORLD(12), // 272 0x143dea1a0: int world, selected in the world list; GMS sends it after the list end
    SET_CLIENT_KEY(16), // v271: login, unshifted below 41; sent at login
    SET_PHYSICAL_WORLD_ID(17), // v271: login, unshifted below 41; sent at login
    SET_PHYSICAL_WORLD_ATTACH(624), // v271 (v265 600): the field-stage switch base moved from 0x90 to 0x94
    SELECT_WORLD_BUTTON(18), // v271: login, unshifted below 41; sent at login
    SELECT_WORLD_RESULT(19), // v271: login, unshifted below 41; sent at login
    SELECT_CHARACTER_RESULT(20), // v271: login, unshifted below 41; sent at login
    ACCOUNT_INFO_RESULT(21), // v271: login, unshifted below 41; sent at login
    CREATE_MAPLE_ACCOUNT_RESULT(22),
    CHECK_DUPLICATED_ID_RESULT(23), // v271: login, unshifted below 41; sent at login
    CUSTOM_KEY_SETTING(24), // v271 0x1439c90f0: the account's Custom key layout, for character creation
    CREATE_NEW_CHARACTER_RESULT(25), // v271: login, unshifted below 41; sent at login
    DELETE_CHARACTER_RESULT(26), // v271: login, unshifted below 41; sent at login
    BURNING_COUNTS(27), // 272 0x143de6910: the account's Burning block (0x1407d97b0), before CHARACTER_BURNING
    RESERVED_DELETE_CHARACTER_RESULT(28),
    RESERVED_DELETE_CHARACTER_CANCEL_RESULT(29),
    SET_CHARACTER_ID(UNVERIFIED_OP.toInt()), // v271: 29 is RESERVED_DELETE_CHARACTER_CANCEL_RESULT
    MIGRATE_COMMAND(31), // v271: unshifted below 41 (socket dispatcher is VM code); handler 0x1431f6180 reads 1 4 2 4
    ALIVE_REQ(32), // v271: login, unshifted below 41; sent at login
    PING_CHECK_RESULT(33), // in-game keepalive, empty; answered by In PING_CHECK_ACK
    AUTH_CODE_CHANGED(35),
    AUTH_MESSAGE(36),
    SECURITY_PACKET(38), // v271: login, unshifted below 41; sent at login
    PRIVATE_SERVER_PACKET(37),
    RECOMMENDED_WORLD_MESSAGE(15),
    IN_GAME_PING_REQ(34),
    SECURITY_PACKET_CODE(39), // v271: login, unshifted below 41; sent at login
    SECURITY_PACKET_CODE_ATTACH(42), // 272 login: empty, after SECURITY_PACKET_CODE and CHAT_COMMAND_LIST on GMS v272 (v265 42); not on the channel connection
    LOGIN_ACCOUNT_ID(43), // 272 CLogin 0x143dea320: 4 account id (stored at +0x244c), S (empty); GMS sends it right after the login result with the id ACCOUNT_INFO_RESULT carries
    CHAT_COMMAND_LIST(3021), // 272 login, protected socket code (no CLogin case): 4 n, n x (S "/command", 4, S CP949 help); 1,092 commands, the same for every account, between SECURITY_PACKET_CODE and SECURITY_PACKET_CODE_ATTACH
    UNK_LOGIN_CLEAR_92(92), // 272 CLogin 0x143dead50: 4 (ignored), clears +0x24c0; GMS sends 0 right before the login result of a long-form CHECK_LOGIN_AUTH_INFO login only; not sent: our hook login has no such split
    UNK_LOGIN_TOKEN_96(96), // 272 login, no CLogin case: 1 (2), 1 (1), S hex token "hash:hash:..." of 256 chars, a new one each login; held: a per-login token of GMS's services
    UNK_LOGIN_INT_3042(3043), // 272 CLogin 0x143dd6dd0: 4 (GMS: 0x3E91B405) handed to 0x145e6e4f0; held with WEB_API_URLS
    WEB_API_URLS(3044), // 272 CLogin 0x143dd6e20: S api url, S in-game auction url (GMS: https://api-dev.ms.nexon.com/, https://maple-auction-ingame-dev.ms.nexon.com); held: they point the client at Nexon's services
    // v271: a new CLogin case 43 shifts v265 43..110 by +1 (CLogin table; v265 95 stays 95, 111 and 126 are +4)
    WZ_CHECK_LIST(56), // 272 login, protected socket code (no CLogin case): 4 n, n x S client file; GMS sends the 391 files of ClientFileLists.wzCheckNames after SERVER_ENVIRONMENT; not on the channel connection
    FILE_CHECK_LIST(UNVERIFIED_OP.toInt()), // v265 62; handled in the protected dispatcher, v271 number unknown (63 closed the client in test 10)
    SERVER_VALUE(70), // v265 69; the v232 UI_PERMISSIONS list (index, key, value, "All"); v271 reader 0x14060ab50
    SERVER_ENVIRONMENT(71), // v265 70; v271 reader 0x14060ac90
    CLIENT_ALIVE(82), // v271 (v265 81): CLogin, empty at login
    LOGIN_JOB_VALUES(101), // v271 (v265 99): CLogin, 38 entries
    UNK_FILETIME_106(106), // 272 no exported handler (socket-level): a FILETIME as high int, low int; GMS sends the current time at login
    USER_GET_TIME_RESULT(107), // v271 (v265 105): CLogin, FT
    UNK_RECORDS_113(113), // 272 no exported handler (socket level): records with FILETIMEs, the same for every account
    GAME_KICK(UNVERIFIED_OP.toInt()), // v265 106; 271.5 107, 272 number not verified
    CREATE_NEW_CHARACTER_CHECKER_RESULT(2941), // v271 CLogin case 0xb44 -> 0x1439cccf0 (v265 2789): 1 0, then the 38-race job list
    ALLOW_LOGIN(2930),
    QUICK_LOGIN(3022), // v271 handler 0x1439b9ba0 (v265 2874)
    CHANNEL_TEN_MINUTE_TICK(3024), // 272 no handler in CField 0x143863540 (default branch) or its overrides: empty; GMS sends it to everyone on a channel every 600 s on one channel-wide clock (phase fixed per channel server)
    CACHE_RESET_TICK(2695), // 272 0x143cb31d0 (via 0x143cb32b0): empty; clears the client tables at 0x149572590 and 0x1495725a0 and restarts their timer; GMS sends it to everyone on a channel every 1260 s on one channel-wide clock (the same phase every day)
    ILLUMINANT_CLUSTER_RESULT(2604), // 272 0x1438e3de0 -> 0x1431f39f0: 4 result (0 launches the character along the object's Map.wz start-end line, -9999 shows the cooldown notice), 4 char id, S object name; GMS sends it to the whole map 50 ms after the launcher's ILLUMINANT_CLUSTER_REQUEST (with charIds of other players)
    CHANNEL_ENTER_FLAG(3015), // v271 protected socket code (cmp at 0x141968d03); GMS sends 01 on channel entry before SET_FIELD, the client answers In 1966 01
    CHANGE_SPW_RESULT(UNVERIFIED_OP.toInt()), // v232 26
    UNK218_27(UNVERIFIED_OP.toInt()), // v232 27
    UNK218_28(UNVERIFIED_OP.toInt()), // v232 28
    UNK218_29(UNVERIFIED_OP.toInt()), // v232 29
    ALBA_RESULT(UNVERIFIED_OP.toInt()), // v232 30
    UNK218_32(UNVERIFIED_OP.toInt()), // v232 31
    UNK218_33(UNVERIFIED_OP.toInt()), // v232 32
    UNK218_34(UNVERIFIED_OP.toInt()), // v232 33
    ILLEGAL_PROGRAM(UNVERIFIED_OP.toInt()), // v232 34
    SET_AUTO_SELECTED_WORLD(UNVERIFIED_OP.toInt()), // v232 35
    WORLD_INFO_FOR_SHINING_RESULT(UNVERIFIED_OP.toInt()), // v232 36
    UNK212_38(UNVERIFIED_OP.toInt()), // v232 37
    UNK212_39(UNVERIFIED_OP.toInt()), // v232 38
    UNK212_40(UNVERIFIED_OP.toInt()), // v232 39
    UNK212_41(UNVERIFIED_OP.toInt()), // v232 40
    UNK212_42(UNVERIFIED_OP.toInt()), // v232 41
    HOTFIX(62), // v271: receiver 0x1431fef20: packed size, D4 SHA-1[0:4] of the file, then 0x10000 bytes per packet (later packets bytes only) -> Data.wz; size -1 = none (deletes Data.wz), 0 = apply the one on disk
    UNK_ENCRYPTED_63(63), // 272 no exported handler (socket level): 4 length, then high-entropy bytes, different at every channel, Cash Shop and 8789 entry
    MOB_PATTERN_SYSTEM_HOTFIX(690), // v271 CWvsContext case 679 -> 0x14193aee0: D4 write offset (0 = first: + packed size), bytes; blob = WZ image of version-named overlays for Mob/BossPattern/PatternSystem.img, client answers In 1204; sent by PatternHotfixHandler when test.patternFile is set
    OPCODE_ENCRYPTION(44), // v265 43
    UNK_EMPTY_59(59), // 272 no exported handler (socket-level): empty; GMS sends it on every channel, Cash Shop and auction entry
    IDK_BUT_CRASHES(UNVERIFIED_OP.toInt()), // v232 44
    UNK212_47(UNVERIFIED_OP.toInt()), // v232 45
    SOME_CHANNEL_REQUEST_RESULT(UNVERIFIED_OP.toInt()), // v232 46
    UNK212_48(UNVERIFIED_OP.toInt()), // v232 47
    UNK212_49(UNVERIFIED_OP.toInt()), // v232 48
    UNK212_50(UNVERIFIED_OP.toInt()), // v232 49
    UI_PERMISSIONS(UNVERIFIED_OP.toInt()), // v232 50
    UNK212_51(UNVERIFIED_OP.toInt()), // v232 51
    UNK212_53(UNVERIFIED_OP.toInt()), // v232 52
    UNK212_54(UNVERIFIED_OP.toInt()), // v232 53
    UNK212_55(UNVERIFIED_OP.toInt()), // v232 54
    UNK218_56(UNVERIFIED_OP.toInt()), // v232 55
    UNK212_57(UNVERIFIED_OP.toInt()), // v232 56
    UNK218_57(UNVERIFIED_OP.toInt()), // v232 57
    UNK218_58(UNVERIFIED_OP.toInt()), // v232 58
    UNK218_59(UNVERIFIED_OP.toInt()), // v232 59
    UNK218_60(UNVERIFIED_OP.toInt()), // v232 60
    SERVER_STATUS(UNVERIFIED_OP.toInt()), // v232 61
    TRY_AGAIN(UNVERIFIED_OP.toInt()), // v232 62
    FREEZE_CLIENT_ON_BLACK_SCREEN(UNVERIFIED_OP.toInt()), // v232 63
    UNK212_61(UNVERIFIED_OP.toInt()), // v232 64
    SPW_SET_RESULT(UNVERIFIED_OP.toInt()), // v232 65
    SPW_DESET_RESULT(UNVERIFIED_OP.toInt()), // v232 66

    AUTH_SERVER(UNVERIFIED_OP.toInt()), // v232 69
    AUTH_INFO_REQUEST(UNVERIFIED_OP.toInt()), // v232 71
    UNK212_68(UNVERIFIED_OP.toInt()), // v232 72
    UNK212_69(UNVERIFIED_OP.toInt()), // v232 73
    SOME_DATE_RESPONSE(UNVERIFIED_OP.toInt()), // v232 74

    // CMapLoadable::OnPacket        v223.1
    SET_BACK_EFFECT(UNVERIFIED_OP.toInt()), // 271.5 113, 272 number not verified
    SET_MAP_TAGGED_OBJECT_VISISBLE(130), // v271 (v265 124): map-loadable table 0x143aa7860 (base 116, v265 112) -> 0x143ad52d0: 4 n, n x (S 1 4 4); 271.5 128, 272 0x82 from the client
    SET_MAP_TAGGED_OBJECT_SMOOTH_VISIBLE(129), // v271 (v265 123): stage virtual +0x70; GMS: 1 n, n x (S 1 4 4), used for most tag toggles
    SET_MAP_TAGGED_OBJECT_ANIMATION(131), // v271 (v265 125): 0x143aecb60, 4 n, n x (S 4); 271.5 129, 272 0x83 from the client
    SET_MAP_TAGGED_OBJECT_VISIBLE_LOGIN(132), // v265 126 (v271 CLogin case 130)
    SET_MAP_OBJECT_ANIMATION(133), // v271 (v265 127): 0x143aec660, S 4
    SET_MAP_OBJECT_VISIBLE(134), // v271 (v265 128): 0x143aecca0, S 4
    SET_MAP_OBJECT_MOVE(135), // v271 (v265 129): 0x143aed340, S 4 4 4
    SET_MAP_OBJECT_CREATE_LAYER(136), // v271 (v265 130): map-loadable table, +4 as the whole table
    SET_SPINE_BACK_EFFECT(137), // v271 (v265 131): map-loadable table, +4 as the whole table
    SET_SPINE_OBJECT_EFFECT(138), // v271 (v265 132): map-loadable table, +4 as the whole table
    CREATE_SPINE_RECT_EVENT(139), // v271 (v265 133): map-loadable table, +4 as the whole table
    REMOVE_SPINE_RECT_EVENT(140), // v271 (v265 134): map-loadable table, +4 as the whole table
    SPINE_RE_ADD_BACK_EVENT(141), // v271 (v265 135): map-loadable table, +4 as the whole table
    SPINE_RE_ADD_OBJECT_EVENT(142), // v271 (v265 136): map-loadable table, +4 as the whole table
    CREATE_CAMERA_CTRL_ZONE(143), // v271 (v265 137): map-loadable table, +4 as the whole table
    REMOVE_CAMERA_CTRL_ZONE(144), // v271 (v265 138): map-loadable table, +4 as the whole table
    FIELD_TAG_FADE(146), // 272 0x143f0d200: S tag, 4 visible (0 fades the tagged objects to alpha 0, else 255), 4 ms
    FIELD_TAG_GROUPS(147), // 272 0x143f0dc50: 2 n, n x S tag (field +0x500), 2 m, m x S tag (field +0x518)
    UNK69(UNVERIFIED_OP.toInt()), // v232 91
    RELOAD_BACK(149), // v271 (v265 143): map-loadable table, +4 as the whole table
    UNK212_97(UNVERIFIED_OP.toInt()), // v232 93

    // CWvsContext::OnPacket        v223.1
    INVENTORY_OPERATION(150), // v271 (v265 144): op1/op8 quantity 4 bytes (ported); reads otherwise as v265
    INVENTORY_GROW(161), // v265 155
    STAT_CHANGED(164), // v271 (v265 158): money is read after every other stat (WvsContext.statChanged)
    TEMPORARY_STAT_SET(165), // v271 (v265 159, Codex): 160-byte mask; not ported, held by the field test
    TEMPORARY_STAT_RESET(166), // v271 (v265 160, Codex): 160-byte mask; not ported, held by the field test
    FORCED_STAT_SET(167), // v271 (v265 161): ctx 0x145a71c90 -> forced-stat decode 0x1410cdf20 (4 mask, fields by bit)
    FORCED_STAT_RESET(168), // v271 (v265 162): ctx 0x145a71ce0, no body; GMS sends it on every field entry
    CHANGE_SKILL_RECORD_RESULT(169), // v271 (v265 163): handler 0x145b4b180 reads as v265: 1 1 2 n {4 4 4 B8} 1
    CHANGE_STEAL_MEMORY_RESULT(170), // v271 (v265 164): ctx 0x145b4c0e0; encoder matches (emulated, all six types)
    USER_DAMAGE_ON_FALLING_CHECK(UNVERIFIED_OP.toInt()), // v232 104
    MOB_DROP_MESO_PICKUP(172), // v271 (v265 166): ctx 0x145a7c4c0, 4 mesos picked up (meso trackers / quests); GMS sends it after each meso pickup
    BREAK_TIME_FIELD_ENTER(UNVERIFIED_OP.toInt()), // v265 167; v271 167 is CHANGE_SKILL_RECORD_RESULT
    RUNE_ACT_SUCCESS(174), // v271 (v265 168): ctx table, reads 4 as v265
    RESULT_STEAL_SKILL_LIST(175), // v271 (v265 169): ctx table, reads as v265
    SKILL_USE_RESULT(176), // v271 (v265 170): ctx table, reads as v265
    EXCL_REQUEST(177), // 272: GMS sends it with one int, -1; v271 (v265 171): handler 0x145a71d30 = v265 0x145471410 (xor edx; jmp), bracket 174/177
    EXCL_REQUEST_2(178), // 272 0x145ff3040: empty; clears the lock In 422 sets (0x145f1fa00, ctx+0x2568) as EXCL_REQUEST does for In 421
    GIVE_POPULARITY_RESULT(179), // v271 (v265 173): ctx table, reads as v265
    UNK218_114(UNVERIFIED_OP.toInt()), // v232 113
    MESSAGE(181), // v271 (v265 175): sub-types 1 (quest record) and 13 (quest ex) read as v265; others unchecked; 0 (drop pickup) and 3 (EXP, new mask bit 43 unused) as v265; a new type 32 moves v265 32-49 up by one (MessageType)
    MEMO_RESULT(182), // v271 (v265 176): ctx table, read sequence equal
    MAP_TRANSFER_RESULT(183), // v271 (v265 177): ctx table, 1 1 4 4
    UNK203_111(UNVERIFIED_OP.toInt()), // v232 117
    ANTI_MACRO_RESULT(185), // 272 0x146002230 ("%s has used the Lie Detector Test."; result texts 0x142ed55a0): 1 flag (non-zero: two 128-byte blocks first), secure buffer 4 key 4 len n (4 result, 4 anti-macro type, 4 sub type, S name); result 8 then 1 4 n image + secure buffer (4 test id), as on GMS
    ANTI_MACRO_BOMB_RESULT(UNVERIFIED_OP.toInt()), // v232 119
    // blank
    UNK_218_122(UNVERIFIED_OP.toInt()), // v232 121
    UNK_200_114(UNVERIFIED_OP.toInt()), // v232 122
    UNK_200_115(UNVERIFIED_OP.toInt()), // v232 123
    // blank
    CLAIM_RESULT(191), // v265 185
    SET_CLAIM_SVR_AVAILABLE_TIME(192), // v265 186
    CLAIM_SVR_STATUS_CHANGED(193), // v271 (v265 187): ctx table, reads as v265
    SET_CLAIM_AVAILABLE(194), // 272 0x1460296e0: 1 -> ctx+0x27ac; 0 makes the report request (0x145fea040) show StringPool 8494 "reporting system ... maintenance"
    SET_CLAIM_COUNT(195), // 272 0x146029710: 4 4 -> the setter 0x145f7d810 CLAIM_RESULT 2 uses (reports per day, used today; 8491 shows the difference)
    UNK227_129(UNVERIFIED_OP.toInt()), // v232 128
    UNK203_122(UNVERIFIED_OP.toInt()), // v232 129
    SET_TAMING_MOB_INFO(196), // v271 (v265 190): ctx table, reads as v265
    QUEST_CLEAR(UNVERIFIED_OP.toInt()), // v265 191; v271 191 is CLAIM_SVR_STATUS_CHANGED
    ENTRUSTED_SHOP_CHECK_RESULT(UNVERIFIED_OP.toInt()), // v232 132
    SKILL_LEARN_ITEM_RESULT(198), // v265 192
    SKILL_RESET_ITEM_RESULT(199), // v271 (v265 193): ctx table, reads as v265
    ABILITY_RESET_ITEM_RESULT(200), // v271 (v265 194): ctx table, reads as v265
    EXP_CONSUME_ITEM_RESULT(201), // v265 195
    EXP_ITEM_GET_RESULT(UNVERIFIED_OP.toInt()), // v232 137
    CHAR_SLOT_INC_RESULT(202), // 271.5 0x145aa9ad0: int result (CharSlotIncResult), int quiet; quiet below 1 shows the result message, result 1 adds a slot either way
    GATHER_ITEM_RESULT(204), // v271 (v265 198): context table, reads 1
    SORT_ITEM_RESULT(205), // v271 (v265 199): context table, reads 1
    ITEM_POSITION_LOCK_RESULT(206), // 272 0x14602b580: 4 inventory type, 4 slot, 1 locked, handed to the client's event 45 (0x14605a700), whose one listener (0x1450e4c20) never sets the item's pin bit; the answer to In 387 is inferred from the fields, either is not known on GMS
    // blank
    CHARACTER_INFO_LOCAL(209), // v271 (v265 202): answer to In USER_CHARACTER_INFO_SELF_REQUEST; reads as v265
    STAT_WINDOW_GUIDE(210), // v271 ctx 0x145b15110: 4 type (1 open, 2 open + tutorial bubble named by the string, 3, 5, 6), S name; GMS 2 "apInstantTutorial" after the job-advancement auto-assign
    CHARACTER_INFO(211), // v271 (v265 204): ctx 0x145b151b0, B4 4 + CharacterData (210 is a new sibling)
    PARTY_RESULT(215), // v271 (v265 206): 0x142dc6fd0; result types renumbered (PartyResult.v271Type)
    PARTY_MEMBER_CANDIDATE_RESULT(216), // v271 0x142dca2a0 (case 0xd5, shared with 216); GMS answers In 1410 with it
    URSUS_PARTY_MEMBER_CANDIDATE_RESULT(UNVERIFIED_OP.toInt()), // v232 145
    PARTY_CANDIDATE_RESULT(219), // v271 (v265 210): ctx, shares 0x142dca2a0 with 213
    UNK212_155(UNVERIFIED_OP.toInt()), // v232 147
    URSUS_PARTY_RESULT(220), // v265 211
    EPIC_DUNGEON_CLEAR_REWARD(221), // 272: router 0x145f13cd0 case 0xdd -> 0x145f3d2d0 -> decoder 0x14302f460, UI 0x14302fe30; EXP tier table first, then the item table, each tier int + two item maps (EpicDungeonPacket.rewardWindow). v271 (v265 212): 0x1459c8dd0 -> 0x142c37a40
    EPIC_DUNGEON_BONUS_REWARD(222), // 272: router case 0xde -> 0x145f3d4a0 -> decoder 0x143027530, UI 0x1430280a0; same tables as 221 after one more int. v271 (v265 213): 0x1459c8fa0 -> 0x142c30480
    BOSS_UI_OPEN(223), // v271: handler 0x145b06db0 (boss window with the per-difficulty entry states, then the fixed tables)
    BOSS_UI_RESULT(224), // v271: handler 0x145b06f20, 4 code; clears the window's request-pending flag
    BOSS_UI_NOTICE(225), // v271: handler 0x145b06fc0, the window's message box (the answer is In 710)
    // blank
    EXPEDITION_RESULT(UNVERIFIED_OP.toInt()), // v232 152
    FRIEND_RESULT(227), // v271 (v265 218): ctx 145b6fc30, types renumbered (FriendResult)
    GUILD_REQUEST(228), // v271 (v265 219): only the alliance invitation is left (type 50)
    GUILD_RESULT(229), // v271 (v265 220): ctx 145b260b0, types renumbered (GuildType.v271)
    UNK_232_156(UNVERIFIED_OP.toInt()), // v232 156
    ALLIANCE_RESULT(UNVERIFIED_OP.toInt()), // v271 (v265 221): 0x1408767e0, int type, guild-data events (1 = 4, GuildData; 0x22/0x25/0x2c 4 4; 0x74 4 4 4 skill; 0x81 4 4 S), as v265 0x14073e430; AllianceResult's v232 layout is not it: not sent on login/join; 271.5 227. Unused on 272: no such opcode, GUILD_RESULT 229 is followed by TOWN_PORTAL 230, and alliance events are GUILD_RESULT types (0x1460a8fa0 holds "'%s' became %s Alliance Leader.", AlliancePacket)
    TOWN_PORTAL(230), // v271 (v265 222): ctx table, reads as v265
    BROADCAST_MSG(232), // v271 (v265 224): ctx 0x145a7ca10, types 0-0x17 read as v265 (0x18 balloon B480), 0x22 gachapon winner 272 0x145ffdcf0
    INCUBATOR_RESULT(233), // v271 (v265 225): ctx table, reads as v265; encoder matches the v271 handler 0x145acd3c0 (emulated); 271.5 231, 272 0xe9 from the client
    INCUBATOR_HOT_ITEM_RESULT(UNVERIFIED_OP.toInt()), // v265 226; v271 226 is GUILD_RESULT
    MARRIAGE_REQUEST(UNVERIFIED_OP.toInt()), // v265 227; v271 227 is ALLIANCE_RESULT
    MARRIAGE_RESULT(237), // v265 228
    WEDDING_GIFT_RESULT(231),
    UNK200_158(UNVERIFIED_OP.toInt()), // v232 165
    NOTIFY_MARRIED_PARTNER_MAP_TRANSFER(UNVERIFIED_OP.toInt()), // v265 230; v271 230 is BROADCAST_MSG
    CASH_PET_FOOD_RESULT(246), // v265 238
    CASH_PET_PICK_UP_ON_OFF_RESULT(247), // v271 (v265 239): context table, reads 1 1
    CASH_PET_SKILL_SETTING_RESULT(248), // v271 (v265 240)
    CASH_LOOK_CHANGE_RESULT(UNVERIFIED_OP.toInt()), // v232 170
    CASH_PET_DYEING_RESULT(251), // v265 242
    SET_WEEK_EVENT_MESSAGE(252), // v265 243
    SET_POTION_DISCOUNT_RATE(253), // v271 (v265 244): ctx, CWvsContext::OnSetPotionDiscountRate, 1; GMS byte 0 at login
    BRIDLE_MOB_CATCH_FAIL(254), // v265 245
    IMITATED_NPC_RESULT(249),
    UNK_232_176(UNVERIFIED_OP.toInt()), // v232 176
    // Blank
    IMITATED_NPC_DATA(250), // *
    NPC_TEMPLATE_LIST(256), // 272 0x145f3fcf0 / NPC pool 0x1441db3b0: 1 n, n x 4 NPC template (set +0x40, read by the minimap 0x144dbce20)
    MONSTER_BOOK_SET_CARD(257), // v271 (v265 248): ctx table, reads as v265
    MONSTER_BOOK_SET_COVER(258), // v265 249
    HOUR_CHANGED(259), // v271 (v265 250): ctx table, reads as v265; T value (HOUR_CHANGE): short day of week, short hour
    MINIMAP_ON_OFF(260), // v265 251
    CONSULT_AUTH_KEY_UPDATE(261), // v265 252
    CLASS_COMPETITION_AUTH_KEY_UPDATE(262), // v265 253
    WEB_BOARD_AUTH_KEY_UPDATE(263), // v265 254
    // v271 255..266 -> 261..272 (ctx table, read sequences equal; 260 / 266 read nothing)
    SESSION_VALUE(264), // v271 (v265 255): ctx table, reads as v265; S S
    PARTY_VALUE(265), // S S
    FIELD_SET_VARIABLE(266), // v271 (v265 257): ctx table, reads as v265; S S
    FIELD_VALUE(267), // v271 (v265 258): ctx table, reads as v265; S S
    BONUS_EXP_RATE_CHANGED(268), // 4 4 4 8 1 1
    NOTIFY_LEVEL_UP(UNVERIFIED_OP.toInt()), // v232 191
    NOTIFY_WEDDING(UNVERIFIED_OP.toInt()), // v232 192
    NOTIFY_JOB_CHANGE(UNVERIFIED_OP.toInt()), // v232 193
    SET_BUY_EQUIP_EXT(269), // v271 (v265 260): ctx 0x1459cd0e0
    CHARACTER_POTENTIAL_CHANGE_PRESET(320), // v271 (v265 311): send-site/ctx alignment; T value, sent at login
    UNK_372(385), // v271 (v265 372): ctx 0x1459f0a40, no body; T value, empty, sent at login
    ACHIEVEMENT_UPDATE(576), // v271 ctx 0x145a10730: the boss field block (WvsContext.bossFieldInfo), 0 outside boss runs; GMS sends it after every SET_FIELD
    ACHIEVEMENT_RESULT(239), // v271 (v265 231): ctx 0x145af38b0, reads as v265; 0x1454efe70: int type; 6 = int yyyymmdd, int n, n x (int achievement, int completions); 7 = int (update done). 0-3 never: client integrity checks
    PASS_WINDOW_244(244), // 272 0x1460283d0: int index of an UNK_PASS_ITEM_245 entry, opens its window (0x142afb720, UI 0x67d); nothing without that list; GMS sends 0 after the Genesis Pass is used
    UNK_PASS_ITEM_245(245), // 272 0x145ddcde0: int n, n x (0x141463870: int index, int item, int commodity SN, int record quest, str key, 8 end time); GMS: the Genesis Pass at index 0, the same for every account
    SKILL_SEQUENCE_SKILLS(645), // v271 (v265 621): ctx 0x1459cb5f0, reads as v265; T value, sent at login
    SKILL_SEQUENCE_BUFFS(646), // v271 (v265 622): ctx 0x1459cb630, reads as v265; T value, sent at login
    UNK_CATEGORY_LIST_647(647), // 272 0x145f3fdd0: (B4 B4 S) records named Common Skills, Guild, Combat Potion, Boss Rewards, Elixirs, Legion, Monster Park; the same for every account
    UNK_SHOP_ENTRIES_648(648), // 272 0x145f3ff00: shop entries with "qState" and the Hero's Potion text; sent after a shop opens (not at login)
    // Contributed by Arixal (from GitLab).
    SKILL_CHAIN_RESULT(665), // v271: ctx 0x145b64c70: int type; 0 = byte ok, int skill (ok clears the next step's pending flag, 0 rolls back a step); 1 = int root skill (resets the chain)
    EVENT_SKILL_START(1542), // 272 0x145a5ad80: 4 ms, 4 skill, 1 (1 adds 1, 4); GMS: Shadow Supplies 3000 ms when the box spawns
    EVENT_SKILL_END(1543), // 272 0x145a5b2c0: 4 skill, 1
    EVENT_SKILL_EFFECT(1558), // 272 0x145a4a450: 4 skill, 4 ms, str effect path, str, 1; the client answers with EVENT_SKILL_START_REQUEST when it ends
    SET_MONSTER_DEBUFF_MARK(1544), // v271 (v265 1463): local table
    SET_PASSENGER_REQUEST(270), // v271 (v265 261): 4
    SCRIPT_PROGRESS_MESSAGE_BY_SOUL(271), // v271 (v265 262): S 4
    SCRIPT_PROGRESS_MESSAGE(272), // v271 (v265 263); reads S, as v265
    SCRIPT_PROGRESS_ITEM_MESSAGE(273), // v271 (v265 264): 4 S
    STATIC_SCREEN_MESSAGE(274), // v271 (v265 265): 1 S 1
    OFF_STATIC_SCREEN_MESSAGE(275),
    WEATHER_EFFECT_NOTICE(276), // v271 (v265 267): ctx table 0x1459cd590, S 4 4 1 as v265
    WEATHER_EFFECT_NOTICE_Y(277), // v271 (v265 268): ctx table 0x1459cd9a0, S 4 4 4 as v265
    UNK212_213(UNVERIFIED_OP.toInt()), // v232 204
    UNK223_203(UNVERIFIED_OP.toInt()), // v232 205
    UNK228_205(UNVERIFIED_OP.toInt()), // v232 206
    PROGRESS_MESSAGE_FONT(282), // v271 (v265 273): ctx 0x1459ce290, 4 4 4 4 1 S; GMS sends 279, never the twin handler 280 (0x1459ce3b0)
    UNK209_209(UNVERIFIED_OP.toInt()), // v232 208
    DATA_CRC_CHECK_FAILED(UNVERIFIED_OP.toInt()), // v265 274; v271 274 is WEATHER_EFFECT_NOTICE_Y
    UNK212_217(UNVERIFIED_OP.toInt()), // v232 210
    WILD_HUNTER_INFO(UNVERIFIED_OP.toInt()), // v265 279; v265 279 has no v271 case (v271 279 is the v265 272 message)
    WILD_HUNTER_INFO_REMOVED(UNVERIFIED_OP.toInt()), // v232 212
    ZERO_INFO(289), // v271 (v265 281): ctx 0x145a5d950 -> ZeroInfo decoder; v265 279/280 have no v271 case
    ZERO_WP(290), // v271 (v265 282): ctx 0x145a5dc60, 4 (WP) as v265 0x14545d8d0
    ZERO_INFO_SUB_HP(291), // v271 (v265 283): ctx 0x145a5dcd0, 1 4
    CLEAR_ANNOUNCED_QUEST(292), // v271 (v265 284): ctx 0x1459cf0e0, no body
    RESULT_INSTANCE_TABLE(297), // v271 (v265 288): S 4 4 1 4, reads as v265
    PROBABILITY_TABLES(298), // 272 0x1460b7830: 4 n, n x (S name, table via 0x14090c250: 4 4, rows of 4 n ints ...); 13 tables abilitySet_skillProp, dropArmorOptionWeight, dropWeaponOptionWeight, hyperEnchant_normal..superior, optionVarProb, skill_levelProp; the same for every account
    COOL_TIME_SET(UNVERIFIED_OP.toInt()), // v265-era 289; v271 289 is CLEAR_ANNOUNCED_QUEST
    ITEM_POT_CHANGE(299), // v265 290
    SET_ITEM_COOL_TIME(300), // 272 0x145f58070: 1 mode (0 start, 1 end), 4 item, 8 serial (0: keyed by item); Quanah only
    SET_AD_DISPLAY_INFO(295),
    SET_AD_DISPLAY_STATUS(302), // v265 293
    UNK_STRING_303(303), // 272 0x14602d240: S into ctx+0x3a90 (more reads only after a non-empty string); GMS sends an empty string at login
    // somewhere below, something is removed.
    SET_SON_OF_LINKED_SKILL_RESULT(UNVERIFIED_OP.toInt()), // v232 223
    LINK_SKILL_RESULT(571), // v271 (v265 557): ctx table, 0x145b39e30 reads B4 as v265 0x145530760
    UNLINKED_SKILL_INFO(310), // v271 (v265 301): send-site/ctx alignment; v232 225, IDB medium
    LINKED_SKILL_INFO(570), // v271 (v265 556): 0x145b39820, types 0-4 read as v265 0x1455302d0
    UNK228_226(UNVERIFIED_OP.toInt()), // v232 227
    SET_MAPLE_STYLE_INFO(UNVERIFIED_OP.toInt()), // v265 294; v271 294 is RESULT_INSTANCE_TABLE
    SET_BUY_LIMIT_COUNT(304), // v265 295
    RESET_BUY_LIMIT_COUNT(UNVERIFIED_OP.toInt()), // v265 296; v271 296 is ITEM_POT_CHANGE
    UNK_200_218(UNVERIFIED_OP.toInt()), // v232 231
    UNK_200_219(UNVERIFIED_OP.toInt()), // v232 232
    UPDATE_UI_EVENT_LIST_INFO(306), // v265 297
    DOJANG_RANKING_RESULT(307), // v271 (v265 298): ctx table, reads as v265; v265 RE 0x1453c6460: Mu Lung Dojo ranking window (UIWindow4.img/muruengRank)
    GHOST_PARK_RANKING_RESULT(308), // v265 299 // v265 RE 0x1453c67d0: Ghost Park ranking window (UIGhostPark.img/Rank), not sent
    // blank
    // blank
    SHUTDOWN_MESSAGE(UNVERIFIED_OP.toInt()), // v232 238
    RESULT_SET_STEAL_SKILL(312), // v271 (v265 303): ctx table, reads as v265
    SLASH_COMMAND(314), // v265 305
    START_NAVIGATION(315), // v265 306
    UNK205_234(UNVERIFIED_OP.toInt()), // v232 242
    UNK211_250(UNVERIFIED_OP.toInt()), // v232 243
    FUNCKEY_SET_BY_SCRIPT(317), // v271 (v265 308): ctx 0x145ab4f40
    CHARACTER_POTENTIAL_SET(318), // v271 (v265 309): send-site/ctx alignment
    CHARACTER_POTENTIAL_RESET(319), // v271 (v265 310): send-site/ctx alignment
    HONOR_ITEM_USE_RESULT(633), // 272 0x145f13cd0: result and gained Honor EXP
    CHARACTER_HONOR_EXP(322), // v271 (v265 312): send-site/ctx alignment
    QUEST_NAVIGATION_CLEAR(316), // v271 CWvsContext 0x145ab4410: 4 quest id; ends the quest guide arrow and closes its two windows
    READY_FOR_RESPAWN_BY_POINT(324), // v265 314
    OPEN_READY_FOR_RESPAWN_UI(325), // v271 (v265 315): send-site/ctx alignment
    CHARACTER_HONOR_GIFT(326), // v271 (v265 316): send-site/ctx alignment
    CROSS_HUNTER_COMPLETE_RESULT(UNVERIFIED_OP.toInt()), // v232 252
    CROSS_HUNTER_SHOP_RESULT(UNVERIFIED_OP.toInt()), // v232 253
    UNK_218(UNVERIFIED_OP.toInt()), // v232 254
    SET_CASH_ITEM_NOTICE(UNVERIFIED_OP.toInt()), // v265 317; v271 number taken, not mapped
    SET_SPECIAL_CASH_ITEM(UNVERIFIED_OP.toInt()), // v265 318; v271 number taken, not mapped
    SHOW_EVENT_NOTICE(323),
    BOARD_GAME_RESULT(UNVERIFIED_OP.toInt()), // v232 258
    YUT_GAME_RESULT(UNVERIFIED_OP.toInt()), // v232 259
    VALUE_PACK_RESULT(UNVERIFIED_OP.toInt()), // v265 321; v271 number taken, not mapped
    NAVI_FLYING_RESULT(331), // v271 (v265 322): send-site/ctx alignment
    SET_EXCL_REQUEST_SENT(327),
    CHECK_WEDDING_EX_RESULT(333), // v265 324
    BINGO_RESULT(334), // v265 325
    BINGO_CASSANDRA_RESULT(335), // v265 326
    UPDATE_VIP_GRADE(336), // v265 327
    MESO_RANGER_RESULT(337), // v271 (v265 328): send-site/ctx alignment
    SET_MAPLE_POINT(338), // v265 329; v271 reads 1 (1 = shown balance), 4
    SET_MIRACLE_TIME_INFO(UNVERIFIED_OP.toInt()), // v265 332; v271 332 is BINGO_CASSANDRA_RESULT
    HYPER_SKILL_RESET_RESULT(342), // v271 (v265 333): ctx table, reads 1 4 1
    GET_SERVER_TIME(345), // 272 FT now (UTC wall time); the answer to In GET_SERVER_TIME
    GET_CHARACTER_POSITION(346), // v265 336
    UNK_200_259(UNVERIFIED_OP.toInt()), // v232 275
    UNK_200_260(UNVERIFIED_OP.toInt()), // v232 276
    RETURN_EFFECT_CONFIRM(350), // v271 (v265 340): ctx table, reads as v265
    RETURN_EFFECT_MODIFIED(UNVERIFIED_OP.toInt()), // v265 341; v271 341 is GET_SERVER_TIME
    WHITE_ADDITIONAL_CUBE_RESULT(UNVERIFIED_OP.toInt()), // v232 279
    BLACK_CUBE_RESULT(352), // v271 (v265 342): ctx 0x145b39140; memorial entry (0x140792530) gains a trailing 4, window body as v265
    MEMORIAL_CUBE_RESULT(UNVERIFIED_OP.toInt()), // v232 281
    MEMORIAL_CUBE_MODIFIED(353), // v271 (v265 343): ctx 0x145b392e0, no body
    UNK227_280(UNVERIFIED_OP.toInt()), // v232 283
    UNK227_281(UNVERIFIED_OP.toInt()), // v232 284
    REBIRTH_FLAME_RESULT(UNVERIFIED_OP.toInt()), // v232 285
    BLACK_FLAME_OF_RESURRECTION_MODIFIED(356), // v271 (v265 346): ctx 0x145b20e20, 4 type; 1 = flame info [B8 2 4 2, 1 n, n x 8] + window, 2 = close; type 0 reads nothing now
    UNK_POTENTIAL_GRADES_357(357), // 272 0x140679f80: list keyed by potential grade names (Normal..Legendary, additional*, B*, R*, Custom); the same for every account
    MESO_FLAME_ITEM(591), // v271 only: ctx 0x1421e2950, 4 flame id; a bonus-stat reset for mesos sends -id (0 = off)
    UNK_TABLE_592(592), // 272 0x1425ba470 (no read order in the export): no strings, the same for every account
    DRESS_UP_INFO_MODIFIED(358), // 272 0x145f3ee50: GW_DressUpInfo (0x1407ed430 with 0: 4 4 4 1 4 1 4), then redraws the user
    MIRACLE_CIRCULATOR_RESULT(359), // v271 (v265 348): ctx table, reads as v265
    UNK_200_270(UNVERIFIED_OP.toInt()), // v232 287
    RESET_STATE_FOR_OFF_SKILL(UNVERIFIED_OP.toInt()), // v232 288
    SET_OFF_STATE_FOR_OFF_SKILL(UNVERIFIED_OP.toInt()), // v232 289
    ISSUE_RELOGIN_COOKIE(360), // v271 (v265 349): ctx table, S 4 S as v265
    AVATAR_PACK_TEST(354),
    EVOLVING_RESULT(UNVERIFIED_OP.toInt()), // v232 292
    ACTION_BAR_RESULT(362), // v271 (v265 351): ctx table, reads as v265
    GUILD_CONTENT_RANK_RESULT(363), // v271 (v265 352): read sequence equal
    BOSS_CLEAR_RECORD_TABLE(589), // v271 (v265 568): user dispatcher 0x14599f4f0 case 581 -> 0x1406cfe50: 4 n, n x (4 mobId, 4 record, 4 second record, 4)
    GUILD_CONTENTS_TABLE(590), // v271 (v265 569): ctx case 582 -> 0x14086c550 (v265 0x140734590) + B8 B8 4 4 4 4 4 at the end
    GUILD_SEARCH_RESULT(364), // v271 (v265 353): read sequence equal
    HALLOWEEN_CANDY_RANKING_RESULT(UNVERIFIED_OP.toInt()), // v265 355; v271 355 is MIRACLE_CIRCULATOR_RESULT
    GET_REWARD_RESULT(369), // v265 356
    MENTORING(370), // v265 357
    GET_LOTTERY_RESULT(371), // v265 358
    CHECK_PROCESS_RESULT(UNVERIFIED_OP.toInt()), // v265 359; v271 359 is GUILD_CONTENT_RANK_RESULT
    COMPLETE_NPC_SPEECH_SUCCESS(UNVERIFIED_OP.toInt()), // 271.5 361, 272 number not verified
    CASH_ITEM_LIMIT_LIST_RESULT(367), // 272: GMS answers the Cash Shop's request 53 with it: 4 (as asked), 4 limit type, 4 n, n x (4 sn, 4 bought, FT reset)
    CASH_ITEM_LIMIT_RESULT(366), // v271 case 362 -> 0x1420EBFE0: 4 sn, 4 type, 4 bought, FT reset (Can Buy count)
    SET_ACCOUNT_INFO(376), // v265 363
    SET_GACHAPON_FEVER_TIME_INFO(UNVERIFIED_OP.toInt()), // v232 305
    AVATAR_MEGAPHONE_RES(378), // v265 365
    SET_AVATAR_MEGAPHONE(379), // v271 (v265 366): ctx table, reads as v265
    CLEAR_AVATAR_MEGAPHONE(372),
    REQUEST_EVENT_LIST(381), // v271 (v265 368): ctx table, reads as v265
    NEW_EVENT_LIST(383), // v271 1459f0a00 -> 144d29200: modern star menu groups
    UNK227_307(UNVERIFIED_OP.toInt()), // v232 310
    LIKE_POINT(386), // v265 373
    SIGN_ERROR_ACK(387), // v265 374
    ASK_AFTER_ERROR_ACK(388), // v265 375
    EVENT_NAME_TAG(389), // v271 (v265 376): 5 x (S, 1), handler 0x1459e9cd0
    ACQUIRE_EVENT_NAME_TAG(390), // v271 (v265 377)
    JOB_FREE_CHANGE_RESULT(391), // v265 378
    EVENT_LOTTERY_OPEN(UNVERIFIED_OP.toInt()), // v265-era 380; v271 380 is UNK_372
    EVENT_LOTTERY_RESULT(UNVERIFIED_OP.toInt()), // v265 381; v271 381 is LIKE_POINT
    UNK_200_309(UNVERIFIED_OP.toInt()), // v232 327
    SCREEN_MSG(403), // v265 391
    LIMIT_GOODS_NOTICE_RESULT(UNVERIFIED_OP.toInt()), // v232 329
    UNIVERSE_BOSS_POSSIBLE(UNVERIFIED_OP.toInt()), // v232 330
    UNIVERSE_BOSS_IMPOSSIBLE(UNVERIFIED_OP.toInt()), // v232 331
    CASH_SHOP_PREVIEW_INFO(408), // v271 (v265 395): ta-ctx 0x1459dd310; box section changed (see cashShopPreviewInfo)
    CHANGE_SOUL_COLLECTION_RESULT(409), // 272 0x145f3f430: 1 (name the souls), 4 n, n x (4 boss page, 4 flag), 4 m, m x 4 soul item; clears the wait the register request set

    MASTER_PIECE_REWARD(411), // 272 0x14603b760: 1 ok; ok ? item (0x14082fc40) : 4 reason; answers the open Masterpiece or Luna Crystal window and frees it (v265 398)
    PENDANT_SLOT_INC_RESULT(UNVERIFIED_OP.toInt()), // v232 336
    BOSS_ARENA_MATCH_SUCCESS(404),
    BOSS_ARENA_MATCH_FAIL(405),
    BOSS_ARENA_MATCH_REQUEST_DONE(414), // v265 401
    USER_SOUL_MATCHING(415), // v265 402
    CATAPULT_UPGRADE_SKILL(UNVERIFIED_OP.toInt()), // v265 403; v271 403 is CASH_SHOP_PREVIEW_INFO
    CATAPULT_RESET_SKILL(417), // v265 404
    PARTY_QUEST_RANKING_RESULT(418), // v271 (v265 405): ctx 0x145aa8360, reads as v265
    SET_COORDINATION_CONTEST_INFO(419), // v265 406
    WORLD_TRANSFER_RESULT(420), // v265 407
    TRUNK_SLOT_INC_RESULT(421), // v265 408
    UNK_LIST_423(423), // 272 0x1460fafa0: the World Transfer window's worlds (byte: 1 = "ready soon"; int n + n leap worlds, the window refuses to open while empty; two more int-n lists, GMS empty); GMS Challenger World 40, 45, 70
    UNK_INT_424(424), // 272 handler not resolved (the table points at Decode4): 4, 0 at login
    ELITE_MOB_WMI(UNVERIFIED_OP.toInt()), // v232 347
    RANDOM_PORTAL_NOTICE(UNVERIFIED_OP.toInt()), // v265 409; v271 409 is BOSS_ARENA_MATCH_REQUEST_DONE
    UNK_200_332(UNVERIFIED_OP.toInt()), // v232 349
    UNK_200_333(UNVERIFIED_OP.toInt()), // v232 350
    EQUIPMENT_ENCHANT(425), // v271 (v265 412): ctx 0x1459ead40, renumbered sub-types (EquipmentEnchantType)
    TOP_TOWER_RANK_RESULT(427), // v271 (v265 414): ctx table, reads as v265
    FRIEND_TOWER_RANK_RESULT(428), // v271 (v265 415): ctx table, reads as v265
    TOWER_RESULT_UI_OPEN(429), // v271 (v265 416): ctx table, reads as v265
    UNK_200_338(UNVERIFIED_OP.toInt()), // v232 355
    UNK_200_339(UNVERIFIED_OP.toInt()), // v232 356
    IRON_BOX_PACKET(UNVERIFIED_OP.toInt()), // v232 357
    CREATE_KOREAN_JUMPING_GAME(UNVERIFIED_OP.toInt()), // v265 420; v271 420 is EQUIPMENT_ENCHANT
    CREATE_SWING_GAME(426),
    UPDATE_MAPLE_TV_SHOW_TIME(436), // v265 423
    RETURN_TO_TITLE(437), // v271 (v265 424): CWvsContext 0x145abb060, no payload
    RETURN_TO_CHARACTER_SELECT(438), // v271 (v265 425): CWvsContext 0x1459f1720, no payload; the client answers with In 587
    FLAME_WIZARD_FLAME_WALK_EFFECT(439), // v271 (v265 426): ctx table, reads as v265
    FLAME_WIZARD_FLARE_BLINK(440), // v271 (v265 427): ctx table, reads as v265
    SUMMONED_AVATAR_SYNC(442), // v265 429
    CASH_SHOP_EVENT_INFO(435),
    BLACK_LIST(444), // v271 (v265 431): read sequence equal
    OPEN_UI_TEST(UNVERIFIED_OP.toInt()), // v265 432; v271 432 is RETURN_TO_TITLE
    SWITCH_BLACK_LIST_VIEW(446), // v271 (v265 433): read sequence equal
    SCROLL_UPGRADE_FEVER_TIME(453), // v265 434
    TEXT_EQUIP_INFO(454), // v265 435
    TEXT_EQUIP_UI_OPEN(455), // v265 436
    UI_STAR_PLANET_MINI_GAME_RESULT(UNVERIFIED_OP.toInt()), // v265 432; v271 432 is RETURN_TO_TITLE
    UNK203_365(UNVERIFIED_OP.toInt()), // v232 374
    UNK203_366(UNVERIFIED_OP.toInt()), // v232 375
    UNK203_367(UNVERIFIED_OP.toInt()), // v232 376
    UNK203_368(UNVERIFIED_OP.toInt()), // v232 377
    UNK220_368(UNVERIFIED_OP.toInt()), // v232 378
    UNK203_369(UNVERIFIED_OP.toInt()), // v232 379
    UNK232_380(UNVERIFIED_OP.toInt()), // v232 380
    BACK_SPEED_CTRL(464), // v265 445 // *
    SET_MAZE_AREA(465), // v265 446
    CHARACTER_BURNING(466), // v271 (v265 447): ctx table, handler 0x1459f6ce0 reads 1 [4, stat extra 0x140782360]
    BATTLE_STAT_CORE_INFO(467), // v265 448
    BATTLE_STAT_CORE_ACK(468), // v265 449
    BEAUTY_COUPON_TEST_RESULT(469), // v271 (v265 450): context table, reads as v265 (unused)
    UNK218_378(UNVERIFIED_OP.toInt()), // v232 387
    NICK_SKILL_EXPIRED(473), // v271 (v265 452): ctx 0x1459f8e70
    RANDOM_MISSION_RESULT(474), // v271 (v265 453): ctx table, reads as v265
    ON_12TH_TREASURE_RESULT(UNVERIFIED_OP.toInt()), // v232 390
    ON_12TH_TREASURE_BUFF(UNVERIFIED_OP.toInt()), // v232 391
    ITEM_COLLECTION_RESULT(476), // v265 455
    CHECK_COLLECTION_COMPLETE_RESULT(461),
    ITEM_COLLECTION_LIST(478), // v265 457; 272 0x1460b8c30: 2 n, n x (2 group, 2 m, 6 x 4, m x (2 set, 2 k, 0x140713750: 2 4 4 4 2, k x (1, 0x140712f90: 4 4 2 2 2 2 2)))
    RECEIVE_TOADS_HAMMER_REQUEST_RESULT(479), // v271 (v265 458): ctx 0x145ac2000
    UNK_483(483), // 272 handler not resolved (the table entry reads nothing): 16 bytes 3 0 1 1 at login
    ITEM_RENTAL_RESULT(484), // 272 0x1460434a0 (271.5 479, 0x145ac23d0): 2, frees the rental window for its next request
    RECEIVE_HYPER_STAT_SKILL_RESET_RESULT(485), // v271 (v265 460): ctx table, reads 1 4 1
    GET_SAVED_URSUS_SKILL(UNVERIFIED_OP.toInt()), // v232 397
    UNK227_394(UNVERIFIED_OP.toInt()), // v232 398
    INVENTORY_OPERATION_RESULT(488), // v265 463
    MVP_URL_INFO(490), // 272 0x140d62410: S S (https://g.nexonstatic.com/maplestory/ingame/mvp/ and .../mvp), then per-grade flag rows; the same for every account
    SET_ROLE_PLAYING_CHARACTER_INFO(UNVERIFIED_OP.toInt()), // v265 464; v271 464 is BEAUTY_COUPON_TEST_RESULT (v271 484 by table)
    MVP_ALARM(UNVERIFIED_OP.toInt()), // v232 401
    MONSTER_COLLECTION_RESULT(491), // v271 (v265 466): context table, 4 4 4 4 4 4 1 S as v265
    TOWER_CHAIR_SETTING_RESULT(492), // v271 (v265 467): context table, next to 486
    NEED_CLIENT_RESPONSE(494), // v265 469
    CHARACTER_MODIFIED(475),
    CHARACTER_DATA_UPDATE(495), // 272.1 0x145f6b890: CharacterData (0x140829e90) on the live character, then the stat window refresh; no warp. Not in any GMS
    UNK_364(UNVERIFIED_OP.toInt()), // v232 406
    TRADE_KING_SHOP_ITEM(497), // v271 (v265 472): ctx 0x1459fc320, reads as v265
    TRADE_KING_SHOP_RES(498), // v271 (v265 473): ctx table, reads as v265
    UNK214_415(UNVERIFIED_OP.toInt()), // v232 409
    PLATFORMAR_ENTER_RESULT(500), // v271 (v265 475): ctx table, reads as v265
    PLATFORMAR_OXYZEN(501), // v271 (v265 476): ctx table, reads as v265
    UNK203_402(UNVERIFIED_OP.toInt()), // v232 411
    RECYCLE_ITEM(UNVERIFIED_OP.toInt()), // v232 412
    UNK203_404(UNVERIFIED_OP.toInt()), // v232 413
    MATRIX_UPDATE(504), // v271 (v265 479): 0x1459cab50, core map 0x140793990 (CharacterData F50), 1, [4]; V271Matrix
    MATRIX_RESULT(505), // 272: GMS sends it as 505; new in v271 (no v265 number), v271 0x145817710: B4 type, B4 code, per-type body (V271Matrix.result)
    NODE_STONE_OPEN_RESULT(UNVERIFIED_OP.toInt()), // v265 480; v271 has no node results (ctx 499 -> 500 -> 501)
    NODE_ENHANCE_RESULT(UNVERIFIED_OP.toInt()), // v265 482; gone in v271
    NODE_DISASSEMBLE_RESULT(UNVERIFIED_OP.toInt()), // v265 484; gone in v271
    NODE_CRAFT_RESULT(UNVERIFIED_OP.toInt()), // v265 485; gone in v271
    NODE_VANISHED(UNVERIFIED_OP.toInt()), // v232 419
    NODE_OPEN_VMATRIX(UNVERIFIED_OP.toInt()), // v265 487; not in the v271 ctx table
    UNK_232_421(UNVERIFIED_OP.toInt()), // v232 421
    AUCTION_MESSAGE(2786), // v271 (v265 2659): auction stage 0x1427b1d70 -> 0x142b03730 (1 type, 1 code, as v265)
    UNK203_412(UNVERIFIED_OP.toInt()), // v232 422
    UNK203_413(UNVERIFIED_OP.toInt()), // v232 423
    UNK203_414(UNVERIFIED_OP.toInt()), // v232 424
    UNK223_416(UNVERIFIED_OP.toInt()), // v232 425
    UNK223_417(UNVERIFIED_OP.toInt()), // v232 426
    UNK227_422(UNVERIFIED_OP.toInt()), // v232 427
    UNK227_423(UNVERIFIED_OP.toInt()), // v232 428
    INAPPROPRIATE_BAN_MSG(UNVERIFIED_OP.toInt()), // v232 429
    OPEN_CHUCHU_SHOP(UNVERIFIED_OP.toInt()), // v232 430
    RESET_CHUCHU_INVENTORY(UNVERIFIED_OP.toInt()), // v232 431
    UNK203_419(UNVERIFIED_OP.toInt()), // v232 432
    UNK203_420(UNVERIFIED_OP.toInt()), // v232 433
    UNION_ASSIGN_RESULT(517), // v271 (v265 501): 0x1459feb50, union block 0x1411c6b70 read as v265 0x1411ffc00
    UNK_TIMER_520(520), // 272 0x145f9e350: B4; 0 or less closes the client's timer, more starts one; GMS sends 0 right before every job's STAT_CHANGED
    UNION_STAT_RESULT(518), // 272 0x141a9eab0: Legion stats, int sub-type (100 save, 101 reset, 102 preset, 103 open window, 150 flags, 200 info, 201 member, 300 error); on GMS v272 packets read to the end
    UNK203_423(UNVERIFIED_OP.toInt()), // v232 435
    UNK203_424(UNVERIFIED_OP.toInt()), // v232 436
    UNION_PRESETS(521), // v271 (v265 504): case stub -> 0x145a26ff0, preset record 0x1411c7de0 (1, 8 x 4, 4 n members) // v265 RE 0x14541d9f0 -> 0x1412011b0: 5 Legion presets (byte has, 8 ints grid, int n members, ...); not champions
    UNION_CHAMPION_RESULT(618), // v271 (v265 592): send-site/ctx alignment; v265 RE 0x1421e6560: int type 0/1 (int), 2 (int; 0 -> byte, byte)
    UNION_CHAMPION_INFO(653), // v271 (v265 626): ctx alignment, same handler as 645; v265 RE 0x1421e6fe0 -> 0x1421e8e40: int part (0-6), int, int slot (<6), short has, part body (0 = CharacterData decode)
    UNION_CHAMPION_RAID_RESULT(654), // v271 (v265 627): send-site/ctx alignment; v265 RE 0x1421e6fe0: int type switch
    UNK_EMPTY_662(662), // 272 0x1460339b0: empty; sets ctx+0x38d4 and rebuilds the object it guards
    // v271 Midnight Chaser field (fieldType 318, field class 0x142972030, dispatcher 0x142972040, Etc/midnightChaser.img)
    MIDNIGHT_CHASER_HINT(2635), // v271 (v265 2522); 0x142972D20 -> 0x142FEC590: byte hint slot, byte furniture; slot > 0 also marks slot - 1 found; 271.5 2594, 272 0xa4a from the client
    MIDNIGHT_CHASER_OBJECTS(2636), // v271 (v265 2523); 0x142972CA0 -> 0x1429731D0: byte n, n x (byte area key, byte furniture) -> "%s/area/%d/pos:object/%d"; 271.5 2595, 272 0xa4b from the client
    MIDNIGHT_CHASER_STATE(2637), // v271 (v265 2524); 0x142972ED0: int 1 start, 2 clear (also finishes the hint bar), 3 fail; 271.5 2596, 272 0xa4c from the client
    MIDNIGHT_CHASER_STEP_RESULT(2638), // v271 (v265 2525); 0x142972F70: byte minimap index (0x142FED870 indexes field/pos:area), byte success; 271.5 2597, 272 0xa4d from the client
    // RP Dungeon (Blast) fields, OnPacket 0x142d26880; field ops are per class
    RP_DUNGEON_MEMBER_EFFECT(2639), // 272 0x142d26c80: 4 member, 4 value: effect + the field list at +0x87c
    RP_DUNGEON_OPEN_SELECT(2641), // 272 0x142d26d80 -> 0x145a654c0: 4 value, opens Champ Select (builder 0x144f825b0)
    RP_DUNGEON_MAP_ROOMS(2642), // 272 0x142d26f20: 4 (999999999 = none), then the Dungeon Map's room map ids (user+0x56e8, drawn by 0x144f8f460 as randomField nodes)
    RP_DUNGEON_WINDOW(2643), // 272 0x142d27000: 1 on; when on, a 12-byte record for the window at DAT_149564900
    RP_DUNGEON_MAP_CLEARED(2644), // 272 0x142d27050: int list (user+0x5700) for the Dungeon Map's refresh 0x144f90b60: the cleared rooms (Inferred)
    RP_DUNGEON_SELECT_MARK(2645), // 272 0x142d26dd0: 4 champion, 1 flag, 1 refresh (Champ Select window)
    SPECTER_CHARACTER_SELECT(2655), // 272 Specter Blast Entrance (fieldType 482, OnPacket 0x142cbc4e0 -> 0x142cbc5c0): 4 sub; 0: 4 mode (5 opens window 1805 UIMiniGame.img/2026specterBlast/characterSelect in party mode, 0x141b5d030); 1: 4 character id, 4 champion (1 Gaon, 2 Keira, 3 random; another player's pick, 0x141b5d3a0); 2: 4 champion (refused: the pick is cleared, 0x141b5d420); 3: 4 champion (marked, 0x141b5d480)
    RP_DUNGEON_SELECT_PICK(2646), // 272 0x142d26e50: 4 character id, 4, 4 champion (Champ Select: who picked what)
    RP_DUNGEON_RESET(2647), // 272 0x142d271e0: no body; ends the run's UI
    // v265 RE: Spirit Savior field (fieldType 168) handles 2816 in its own vfunc (slot 15, 0x143106340)
    SPIRIT_SAVIOR_SAVING_COUNT(2968), // v271 (v265 2816): 0x143704c30 cmp 0xb5f, 4; int -> UI/UIWindow6.img/spiritSavior/savingCount/%d
    // v265 RE: Erda Spectrum fields 220 (OnPacket 0x142bc7c30) and 222 (0x142bca530); 221 is a plain field. Names are guesses
    // v271 RE: 220 dispatcher 0x143193130, 222 dispatcher 0x143195a40
    FIELD_GIMMICK_CREATE(2433), // 272 0x1438e0d00 == 0x980 (v271 0x1434d8ef0 (field router 0x958..0x975): int 1, int type, int id, int char id (0 = all) -> factory 0x14310c6f0; type 31 erdaLoss / 33 erdaGain (0x143129060 / 0x143129ec0): int duration ms, int l, t, r, b, int x, y); 271.5 2393
    FIELD_GIMMICK_REMOVE(2434), // 272 0x1438e0d00 == 0x981 (v271 0x1434d8ef0): int 1, int type, int id, int char id; 0 matches any; 271.5 2394
    ERDA_SPECTRUM_VALUES(2530), // v271 (v265 2420) 0x1431943e0: 220: int time ms, int goal (600000, 10) | 222: int time ms (150000); 271.5 2489
    ERDA_SPECTRUM_STATE(2531), // v271 (v265 2421) 0x143194440: int -> field +0x840; 2 harvest/laser key allowed, 3 collector on (cluster mode), 4 phase end; 271.5 2490
    ERDA_SPECTRUM_GAUGE(2532), // v271: absolute gauge snapshot into field +0x848. 220 (0x1407fa3b0): int charge, int gate swap, int unused, int points, int collector colour | 222 (0x1407fa6b0): int charge, int defeat count, int max defeat count; 271.5 2491, 272 by the upgrade build map
    // v265 RE: Hungry Muto field 148 (OnPacket 0x1430536a0)
    HUNGRY_MUTO_VALUE(UNVERIFIED_OP.toInt()), // v265 2006: int (stored at +0x800); GMS v271 doesn't send it
    HUNGRY_MUTO_INFO(2106), // v271 (v265 2007), GMS 271.4: int type; 1: int ms; 2: clear; 3: dish, food, phase, int, int, n, n x (item, need, have); 4: dish, food, phase, n, n x (item, need, have); 5: n, n x (chr, item, count)
    // v265 0x145d5a500 on the field's actor channel (CField::OnPacket case 874): as USER_ACTOR_REPLICATION, no char
    FIELD_ACTOR_REPLICATION(952), // 272 0x146c3bb10: 0B + object stream, no char id; the 103-byte field object at entry, AMapleSkillAffectedArea (Lynn's fissure) as in 271.5
    // v265 RE: Ranheim Defense field 286 (OnPacket 0x142777cf0)
    RANHEIM_DEFENSE_877(955), // v271 (v265 877): int state (2 running, 3 cleared), int fragments destroyed, int Light Magic charge 0-1000
    RANHEIM_DEFENSE_879(957), // v271 (v265 879): int char id, int launcher (the launcher fires)
    RANHEIM_DEFENSE_880(958), // v271 (v265 880): int launcher, int target mob object id (the shot hit)
    // v265 RE: Esfera Guardian field 282 (OnPacket 0x1427b9580)
    ESFERA_GUARDIAN_INFO(2606), // v271 (v265 2493), GMS: 6 ints (150, 10, 15, 45, 1620, 120), int n, n x mob id; 271.5 2565, 272 0xa2d from the client
    ESFERA_GUARDIAN_GAUGE(2607), // v271 (v265 2494), GMS: int erda, int gates down; 271.5 2566, 272 0xa2e from the client
    ESFERA_GUARDIAN_END(2608), // v271 (v265 2495): no body; 271.5 2567, 272 0xa2f from the client
    // v265 RE: Monster Park Extreme field (fieldType 310, OnPacket 0x142487b80); layouts in ContentPacket
    MONSTER_PARK_EXTREME_START(2623), // v271 (v265 2510): field class 0x142a27570, reads equal; 0x142487f20: int timer s, int hold ms, int x, int y, 4 ints key area (Etc/monsterParkExtreme.img/altar); 271.5 2582, 272 0xa3e from the client
    MONSTER_PARK_EXTREME_RESET(2624), // v271 (v265 2511); 0x1424880c0: no body; clears the hunt list; 271.5 2583, 272 0xa3f from the client
    MONSTER_PARK_EXTREME_HUNT(2625), // v271 (v265 2512); 0x142488110: int mob id, int killed, int needed, int (one hunt row, upserted by mob); 271.5 2584, 272 0xa40 from the client
    MONSTER_PARK_EXTREME_BOSS(2626), // v271 (v265 2513); 0x142488240: int, int, FT leaves at, int, int hp 1/1000, int ms on the map; 271.5 2585, 272 0xa41 from the client
    MONSTER_PARK_EXTREME_ALTAR(2627), // v271 (v265 2514); 0x142488280: int value, int state 0 disabled, 1 enabled, 2 activating, 3 activated; 271.5 2586, 272 0xa42 from the client
    EPIC_DUNGEON_UI_OPEN(2841), // v271 (v265 2713): UI router 0x1444f5800 -> 0x142c41640, reads equal; 0x1426833c0: int region, int n, n x (int region, int, int nxRecordKey, str record)
    ITEM_BURNING_PLUS_MISSION_GEAR(2852), // 272 UI-event router 0x144989100 -> 0x141c5ce60: 4 listener key (0 = window 1740, 1 = window 1798), str mission<n>[_cooldownCap], 4 n, n items; the Item Burning Plus window's gear after each stage (22 sends)
    ITEM_BURNING_PLUS_RESET(2853), // 272 UI-event router 0x144989100 -> 0x141c5d1a0: 4 listener key; closes the window and empties its stage cache
    MONSTER_PARK_RESULT(2843), // v271 (v265 2715): 0x1426cbfb0; window kind 1 reads 6 ints (v265 5), see ContentPacket; v265 RE 0x143ebfcb0 -> 0x142192810: int kind; 1: int window (1 MP, 2 MP Extreme), [1: int, 5 ints, int n, n x (int, int, str, str, int, int, int)]; 2: int result, str message (Spiegelmann dialog unless 1)
    UNION_PRESET_INFO_RESULT(522), // v271 (v265 505): case stub -> 0x145a27030 (4, preset record)
    // HEXA Matrix and Union Artifacts: v271 numbers from the ctx table, handlers compared with v265's
    SKILL_ALARM_RESULT(600), // 272 0x1460d49b0: In 1106's bytes back, read as 271.5's 0x145b4e2a0 (Out 592) reads them
    HEXA_MESSAGE(605), // v271 (v265 581): 0x145a03920, B4 type, B4 code, tail 0x142cc2120 as v265
    HEXA_SKILL_UPDATE(606), // 272 0x145f78b80: 4 n, n x (4 core, 4 level, 1, 1), 1, 4 n, then 1 announce deactivated nodes (GMS 1 at the 6th job)
    HEXA_STAT_UPDATE(607), // v271 (v265 583): 0x145a03c60, stats 0x140794710 (= F60)
    HEXA_MATRIX_INFORMATION(608), // v271 (v265 584): 0x14298d220, two new tables after the upgrade costs
    HEXA_MATRIX_ACTIVATION_RESULT(609), // v271 (v265 585): 0x145aa8ee0, 1
    HEXA_MATRIX_ITEM_USE_RESULT(610), // 272 0x142d6b960: 4 result (0 done, then 4 energy; else error string 0x142d6ba40), clears the request lock In 1152 sets
    HEXA_SKILL_ERDA_CONVERSION(611), // v271 (v265 586): 0x1426f84c0, record vector 0x140ecf810 as v265
    UNION_ARTIFACT_RESULT(612), // v271 (v265 587): 0x145a03d90, 4 n {4, 1407950f0: 5 x 4, B8}
    UNION_ARTIFACT_INFORMATION(613), // v271 (v265 588): 0x145024580, 4 n {4 4 4}
    UNION_ARTIFACT_MSG(614), // v271 (v265 589): 4 4 4
    UNION_ARTIFACT_UPDATE(615), // v271 (v265 590): case 0x145a04110 -> 0x144f0d9f0 as v265, only while the artifact window exists
    UNION_ARTIFACT_QUEST_MSG(616), // v271 (v265 591): B4, 4 4 4 4 4
    UNK_LIMIT_MAP_617(617), // 272 0x145f79460: 4 value, 4 n, n x (4, 8) into the singleton 0x1494b8218; 1000000000 and n 0 at login
    // v265 class packets: the reference tree's values
    POTENTIAL_RPC_RESULT(560), // v271 ctx case 0x1459a0fee -> 0x1467def00: 4 call id, 4 status (0 = ok, else the call fails),
    // ok: the method's reply, B mask, [1: 4 result (0 = ok)] [2: 4 rank up] [4: 8] [8: 4]; any reply clears the request lock
    SKILL_USE_COUNT(558), // v271 (v265 544): ctx table, byte reset, int n, n x (int skill, int uses left)
    SIXTH_SKILL_COUNT_OTHER(579), // v271 ctx 0x145b63150: same layout, the client's second use-count map; GMS sends it empty after 573
    TREASURE_HUNTER_EFFECTS(583), // 272 0x145f867f0: 4 n, n x S screen effect paths under Effect/TreasureHunter.img/screenEff, then S event name "TreasureHunter"; GMS sends it on entering hunting fields
    TREASURE_HUNTER_ITEMS(584), // 272 0x145f86af0: 4 n (16) item entries (Gold EXP Gem Rare 2024280, Epic 2024281 ..), then S "TreasureHunter"; sent with TREASURE_HUNTER_EFFECTS
    TREASURE_HUNTER_EVENT(585), // 272 0x145f86f70: S event name "TreasureHunter"; sent on its own later in the same hunting fields
    SIXTH_SKILL_COUNT(578), // v271 ctx 0x145b63070: int n, n x (int skill, int uses); GMS sends each Ascent skill's 6thCount at a boss entry
    EXTRA_SYSTEM_RESULT(559), // v271 (v265 545): ctx 0x145a2a700; reads as v265 plus one int; T value; the client's case opens with int, short (Mo Xuan's gauge)
    STACK_SKILL_REQUEST_RESULT(UNVERIFIED_OP.toInt()), // v265 570 (0x145556440: 4 key, 1 flag, the open stack request closed and its timer restarted) is the 272 client's STACK_OVER_TIME_SKILL_RESULT 594 (0x1460ea880, the same body); 272 has no second packet for it
    REN_IMUGI_SPIRIT_SWORD_REQUEST(UNVERIFIED_OP.toInt()), // T 639
    UNK203_426(UNVERIFIED_OP.toInt()), // v232 438
    UNK203_427(UNVERIFIED_OP.toInt()), // v232 439
    UNK203_428(UNVERIFIED_OP.toInt()), // v232 440
    UNK203_429(UNVERIFIED_OP.toInt()), // v232 441
    POWER_CRYSTAL_INFO(526), // v271 (v265 509): 0x1459ffe00, records 0x140798d60 (B8 4 4 8 B8 B8) as v265
    CASH_GACHAPON_RESULT(527), // v271 (v265 510): 0x145b08d20, 1 1 4 box, 4 n, n x (item, 4); plays the box's UIGachapon window (ssb, wonderBerry ...)
    UNK_NPC_FLAG_529(529), // 272 0x145fe4d10: 4 npc template id, 1 on/off -> the set at ctx+0x2e0; off refreshes that NPC (GMS: Haezel 3007110 on at the Lethe login, off 34 s later)
    UNK203_430(UNVERIFIED_OP.toInt()), // v232 443
    UNK203_431(UNVERIFIED_OP.toInt()), // v232 444
    UNK203_432(UNVERIFIED_OP.toInt()), // v232 445
    UNK203_433(UNVERIFIED_OP.toInt()), // v232 446
    COMBAT_POWER_MSG(UNVERIFIED_OP.toInt()), // v232 447
    UNK203_435(UNVERIFIED_OP.toInt()), // v232 448; *
    UNK203_436(UNVERIFIED_OP.toInt()), // v232 449
    UNK203_437(UNVERIFIED_OP.toInt()), // v232 450
    CREATE_INGAME_CHAR_RESULT(UNVERIFIED_OP.toInt()), // v232 451
    UNK203_439(UNVERIFIED_OP.toInt()), // v232 452
    UNK203_440(UNVERIFIED_OP.toInt()), // v232 453
    TRAINEE_INFO(UNVERIFIED_OP.toInt()), // v232 454
    UNK212_460(UNVERIFIED_OP.toInt()), // v232 455
    UNK212_461(UNVERIFIED_OP.toInt()), // v232 456
    // blank
    UNK212_471(UNVERIFIED_OP.toInt()), // v232 458; *
    RANK_POINT_RESULT(UNVERIFIED_OP.toInt()), // v232 459
    BRAWLOSSEUM_RANKING_RESULT(UNVERIFIED_OP.toInt()), // v232 460
    HERO_SQUAD_RESULT(UNVERIFIED_OP.toInt()), // v232 461; *
    UNK212_478(UNVERIFIED_OP.toInt()), // v232 462
    // blank
    UNK212_480(UNVERIFIED_OP.toInt()), // v232 464
    HAIR_COLOR_CHANGE_RESULT(UNVERIFIED_OP.toInt()), // v232 465
    CARTA_RESULT(UNVERIFIED_OP.toInt()), // v232 466
    UNK209_472(UNVERIFIED_OP.toInt()), // v232 467
    UNK203_443(UNVERIFIED_OP.toInt()), // v232 468
    UNK203_444(UNVERIFIED_OP.toInt()), // v232 467
    UNK203_445(UNVERIFIED_OP.toInt()), // v232 468
    UNK203_446(UNVERIFIED_OP.toInt()), // v232 469
    UNK212_486(UNVERIFIED_OP.toInt()), // v232 470; * -8
    SHERANIAN_CULVERT_CAN_BE_ENTERED(UNVERIFIED_OP.toInt()), // v232 471
    EMOTICON_RESULT(555), // 272 0x1460a2a70: byte sub-type 0..7; 0 = short tab slot, int group, int n, n x (int id, FILETIME, short favourite slot), 9 of them at a new character's first login on GMS v272; 1 and 7 = short, short; 5 = int id, short slot; 6 = int id
    UNK212_489(UNVERIFIED_OP.toInt()), // v232 473
    UNK218_471(UNVERIFIED_OP.toInt()), // v232 474
    UNK218_472(UNVERIFIED_OP.toInt()), // v232 475
    ARAN_DIRE_WOLF_CURSE(UNVERIFIED_OP.toInt()), // v232 476
    // blank
    UNK220_476(UNVERIFIED_OP.toInt()), // v232 478
    UNK220_477(UNVERIFIED_OP.toInt()), // v232 479
    UNK218_475(UNVERIFIED_OP.toInt()), // v232 480
    UNK218_476(UNVERIFIED_OP.toInt()), // v232 481
    UNK218_477(UNVERIFIED_OP.toInt()), // v232 482
    UNK223_483(UNVERIFIED_OP.toInt()), // v232 483
    UNK227_490(UNVERIFIED_OP.toInt()), // v232 484
    DEATH_PENALTY(575), // v271 (v265 561): ctx table, reads as v265; v265 RE 0x145406d70: short type (0/1 = 4 ints, 2/3 clear), 4 ints
    UNK223_485(UNVERIFIED_OP.toInt()), // v232 486
    UNK227_493(UNVERIFIED_OP.toInt()), // v232 487
    UNK227_494(UNVERIFIED_OP.toInt()), // v232 488
    UNK228_497(UNVERIFIED_OP.toInt()), // v232 489
    HYPER_STAT_SKILL_UPDATE_RESULT(597), // v271 (v265 572), handler 0x145a12270 reads as v265; v265 RE 0x145407ea0: byte preset, byte has, presets x (int n, n x 4 4 4)
    UNK_INT_LIST_599(599), // 272 0x1460332e0: 4 n, n x 4 (only while 0x149561970 exists); n 0 at login
    UNK_INTS_602(602), // 272 0x145f4a890: 4 4 4 (0-40, 0-3000, 0-5); 16 sends in the 2229 and on GMS only
    UNK214_488(UNVERIFIED_OP.toInt()), // v232 491
    UNK214_489(UNVERIFIED_OP.toInt()), // v232 492
    UNK214_490(UNVERIFIED_OP.toInt()), // v232 493
    UNK214_491(UNVERIFIED_OP.toInt()), // v232 494
    POTION_POT_RESULT(711), // v271 (v265 652): ctx table, reads as v265; v265 RE 0x1454c8e60: 1 type; 0 -> 1 msg (1 no item, 2 full, 3 max capacity, 4 rusty, 5 not rusty, 6 empty, 8 blocked); 2 HP/MP saved, 3 capacity raised, 4 expiry extended (from the record 654 sent)
    POTION_POT_UPDATE(713), // v271 (v265 654): ctx 0x145ad0b50; v265 RE 0x1454c9480: 4 item, 4 char id (key), 4 max, 4 hp, 4 mp, 8 FT start, 8 FT end; upserts the pot record
    // blank
    UNK203_449(UNVERIFIED_OP.toInt()), // v232 497
    // v265 RE: v232 495..505 sit at +157 here (652 pot, 655 report, 657 trade limit, 659 BBS, 662 potion discount)
    USER_REPORT_RESULT(714), // v265 655 // v232 498; v265 RE 0x1454cb450 ("You have been reported to the GM's by a user.")
    // blank
    TRADE_MESO_LIMIT_REACHED(716), // v265 657 // v232 500; v265 RE 0x1454c95d0 ("Players that are Level 15 and below ... trade 1 million")
    SET_GENDER(717), // 272 0x146052e70: 1 -> ctx+0x2450, the gender the face check 0x141f249d0 reads for every job but Zero; GMS sends the character's gender
    UNK203_453(UNVERIFIED_OP.toInt()), // v232 491
    GUILD_BBS_RESULT(718), // v271 (v265 659): ctx -> 0x145a18f90, new board (GuildBBSPacket); v232 502; v265 RE 0x145525f30: byte type, 3 = pages (int, int, int n, ...), 7 = record
    UNK_CTX_INT_719(719), // 272 0x145f90870: 4 -> ctx+0x5a44 (no exported reader); a different value each login
    UNK203_461(UNVERIFIED_OP.toInt()), // v232 503
    UNK203_462(UNVERIFIED_OP.toInt()), // v232 504
    REDUCE_POTIONS_PRICE_BY_EQUIP(721), // v265 662 // v232 505; v265 RE 0x14540dd40 ("For equipping %s, potions will be discounted %d%%")
    // blank
    UNK205_488(UNVERIFIED_OP.toInt()), // v232 507
    TRANSFER_REQUEST_RESULT(UNVERIFIED_OP.toInt()), // v232 508
    PERSONAL_SHOP_SHUTDOWN_BY_GM_MSG(UNVERIFIED_OP.toInt()), // v232 509
    HACK_BLOCK_MSG(UNVERIFIED_OP.toInt()), // v232 510
    PREMIUM_SILVER_BOX_RESULT(UNVERIFIED_OP.toInt()), // v232 511
    NEW_YEAR_CARD_SEND_RESULT(UNVERIFIED_OP.toInt()), // v232 512
    GIFT_BLESSING_RESULT(UNVERIFIED_OP.toInt()), // v232 513
    // blank
    CREW_RESULT(UNVERIFIED_OP.toInt()), // v232 515
    TRANSFORM_POTION(UNVERIFIED_OP.toInt()), // v232 516
    CANCEL_REQUEST_RESULT(UNVERIFIED_OP.toInt()), // v232 517
    MAPLE_TEAM_LETTER(UNVERIFIED_OP.toInt()), // v232 518
    UNK203_477(UNVERIFIED_OP.toInt()), // v232 519
    PAM_SONG_INTERVENE(UNVERIFIED_OP.toInt()), // v232 520
    RELOAD_MAP(UNVERIFIED_OP.toInt()), // v232 521
    // unsure about the 3 here
    NPC_SPEECH_DONE(374), // v271 ctx 0x1459e89b0: empty; refreshes the quest window after USER_COMPLETE_NPC_SPEECH (GMS every time)
    QUEST_EX_RUN_ACT_RESULT(375), // v271 ctx 0x1459e89d0: 4 quest id; GMS answers QUEST_EX_RUN_ACT with it
    STACK_OVER_TIME_SKILL_RESULT(594), // v271 ctx 0x145b62b00: 4 skill (or key < 0), 1 restart, 4 (-1 for skills); GMS answers each stack-over-time increase request
    STACK_OVER_TIME_SKILL_TICK_RESULT(595), // 272: 1 0, 1 1, 4 count 1, then 4 skill, 4, 4 -1; GMS answers each stack tick that leaves the stack open with it (after In 1014, after In 1013)
    SCROLL_RESULT_NOTICE(1602), // v271 local 0x1454e80e0: 1 success, 4 scroll, 4 item, 1; chat line after a potential scroll
    CUBE_RESULT_NOTICE(1605), // v271 local 0x1454e8990: 1 ok, 4 cube, 4, 4 item, 1; chat line after a cube
    UPDATE_VOYAGE_INFO(734), // 272.3 case 734 of 0x145f15430 -> 0x145f90760 (272.1 0x145f8f000): 1 type, 9..17; 11 and 12: 1 ok then the vessel 1 4 4 4 FILETIME into CharacterData+0x1933, which the sailing UI reads for its energy check; 13 1 ok, 1 route. GMS sends 0C 01 00 01000000 00000000 64000000 FT
    UNK_SESSION_KEY_630(630), // 272 0x145fdc560: S "world_charId_yyyyMMddHHmmssSSS_" -> ctx+0x78, then B4 -> ctx+0x80 (0)

    SUMMON_SKILL_RESULT(UNVERIFIED_OP.toInt()), // v232 525
    UNK203_485(UNVERIFIED_OP.toInt()), // v232 526
    UPDATE_DBCHAR(UNVERIFIED_OP.toInt()), // v232 527
    MAGIC_GACHAPON_WHEEL_MSG(UNVERIFIED_OP.toInt()), // v232 528
    FIRST_ENTER_REWARD(736), // v232 529; 272 0x1460516e0: 1 type; 9 = 8, n gifts (0x1407fe960, mask 9); 11 = 4 index 4 points; 12 and 13 = 4 index 4 key; 14 and 15 = 4 index 8 amount 4 key; 21 and 22 = 1 code; 20, 23, 24 and 27 nothing
    ACCEPT_SOME_QUEST(UNVERIFIED_OP.toInt()), // v232 530
    UNK203_491(UNVERIFIED_OP.toInt()), // v232 531
    UNK203_492(UNVERIFIED_OP.toInt()), // v232 532
    UNK203_493(UNVERIFIED_OP.toInt()), // v232 533
    UNK203_494(UNVERIFIED_OP.toInt()), // v232 534
    // blank
    // blank
    UNK203_499(UNVERIFIED_OP.toInt()), // v232 537
    UNK203_500(UNVERIFIED_OP.toInt()), // v232 538
    UNK203_501(UNVERIFIED_OP.toInt()), // v232 539
    UNK203_502(UNVERIFIED_OP.toInt()), // v232 540
    UNK203_503(UNVERIFIED_OP.toInt()), // v232 541
    UNK203_504(UNVERIFIED_OP.toInt()), // v232 542
    UNK203_505(UNVERIFIED_OP.toInt()), // v232 543
    SET_USER_CUSTOM_TITLE(747), // v271 (v265 694): ctx 0x145a1b0c0, record (4 4 S B8) then 4 B4 4 (v265 4 4 4); v265 RE CWvsContext 0x145410420: record (4 4 S FT), int 0 ok / 1 + int reason
    UNK_TIMED_RECORDS_750(750), // 272 0x146ac99a0: 4 1 n x (B8 4 4 4 4 4 B8 8) twice, 4 1 4, two more lists, 4 (4 4 4) 1; the same for every account
    UPDATE_USER_CUSTOM_TITLE(UNVERIFIED_OP.toInt()), // v265 695; v265 695 has no v271 ctx case (v271 695 is another packet); v265 RE CWvsContext 0x1454106a0: record (4 4 S FT), opens the window
    UNK203_538(UNVERIFIED_OP.toInt()), // v232 546
    UNK203_539(UNVERIFIED_OP.toInt()), // v232 547
    UNK203_540(UNVERIFIED_OP.toInt()), // v232 548
    UNK220_539(UNVERIFIED_OP.toInt()), // v232 549
    UNK227_554(UNVERIFIED_OP.toInt()), // v232 550
    MACRO_SYS_DATA_INIT(790), // v265 718; v271 765 -> 0x145aab150 (macro reset + 0x143a9b9e0), layout unchanged

    // CStage::OnPacket        v223.1
    SET_FIELD(791), // v271 (v265 719): stage selector 0x14411e430 -> handler 0x14411e540; 720/721 are 767/768 there
    SET_FARM_FIELD(UNVERIFIED_OP.toInt()), // v232 553
    SET_AUCTION_HOUSE_FIELD(792), // v271 (v265 720): stage selector 0x14411e430 -> 0x144120fe0: B8, CharacterData mode 0 (the auction ctor reads nothing)
    // blank
    REWARD_DISPLAY(3046), // our hook only: 4 format (1), 4 revision, 2 n, n x (S path, 1 kind, 8 number or S text); no 272.3 client handler, so a client without the hook ignores it
    EVENT_LIST_SET(382), // 272 0x145f65270 -> 0x140d88150: 4 type (28 = all), 4 n, n x event record 0x1413a3a40 (S name, 9 ints, 1, ..., S description); replaces that type's events at ctx+0x4230; GMS sends the Cash Inventory Transfer Event (type 25) on Cash Shop entry
    UNK_PERIOD_LIST_443(443), // 272 0x145f6bf60: B8 start, B8 end, 4 n, n x 0x14139e9e0 (4, 4 n, n x 4, 4) at ctx+0x4390; GMS sends 2013-08-15 to 2015-05-20 and no entries on every Cash Shop entry
    SET_CASH_SHOP(793), // v271 (v265 721): stage selector 0x14411e430 -> 0x144120c50 (B8, CharacterData, CCashShop ctor 0x14202d6e0)

    // CField::OnPacket        v223.1
    TRANSFER_CHANNEL_REQ_IGNORED(805), // 271.5 0x1434882f0: 1 reason, notices 1 channel, 2 Cash Shop, 3 Auction House, 6 battle wait
    TRANSFER_PVP_REQ_IGNORED(806), // 271.5 0x1434889d0: 1 reason, Battle Mode notices (1 cannot join, 2 party member info)
    FIELD_SPECIFIC_DATA(808), // v265 736
    GROUP_MESSAGE(809), // v271 (v265 737): field table 143489380; the item-linked form is the same packet
    FIELD_UNIVERSE_MESSAGE(810), // v265 738
    WHISPER(811), // v271 (v265 739): field table 14348a100
    SUMMON_ITEM_UNAVAILABLE(UNVERIFIED_OP.toInt()), // v232 565
    FIELD_EFFECT(815), // v271 (v265 742): field table 0x14348c430; types 0-64 read as v265 (65 adds 4 floats, 66+ renumbered)
    V232_SOME_DEBUG_COMMAND(UNVERIFIED_OP.toInt()), // v232 567
    UNK_517(UNVERIFIED_OP.toInt()), // v232 568
    UNK_518(UNVERIFIED_OP.toInt()), // v232 569
    UNK_519(UNVERIFIED_OP.toInt()), // v232 570
    UNK_520(UNVERIFIED_OP.toInt()), // v232 571
    UNK_521(UNVERIFIED_OP.toInt()), // v232 572
    UNK_522(UNVERIFIED_OP.toInt()), // v232 573
    BLOW_WEATHER(823), // v271 (v265 750): field 0x143497220, 4 S 4 1 B480 1 (v265 B120)
    PLAY_JUKE_BOX(824), // v265 751
    ADMIN_RESULT(UNVERIFIED_OP.toInt()), // v232 576
    QUIZ(UNVERIFIED_OP.toInt()), // v232 577
    FIELD_SET_DESC(828), // v265 755
    CLOCK(829), // v271 (v265 756): field vtable +0x2c0 -> 0x14347d5d0, as v265 (+0x278 -> 0x142eab520)
    UNK214_575(UNVERIFIED_OP.toInt()), // v232 580
    UNK214_576(UNVERIFIED_OP.toInt()), // v232 581
    UNK214_577(UNVERIFIED_OP.toInt()), // v232 582
    SET_QUEST_CLEAR(834), // v271 (v265 761): field 0x14349c130, no body
    SET_QUEST_TIME(835), // v271 (v265 762): field table, reads as v265
    SET_OBJECT_STATE(836), // v271 (v265 763): field table, reads as v265
    UNK214_581(UNVERIFIED_OP.toInt()), // v232 586
    UNK214_582(UNVERIFIED_OP.toInt()), // v232 587
    UNK214_583(UNVERIFIED_OP.toInt()), // v232 588
    UNK214_584(UNVERIFIED_OP.toInt()), // v232 589
    UNK214_585(UNVERIFIED_OP.toInt()), // v232 590
    // CField_KillCount::OnPacket
    FIELD_KILL_COUNT(802),
    // back
    UNK214_587(UNVERIFIED_OP.toInt()), // v232 592
    QUICKSLOT_INIT(UNVERIFIED_OP.toInt()), // v232 593; v265 sends the quick slots in FUNC_KEY_MAPPED_MAN_INIT
    FOOT_HOLD_MOVE(795),
    CORRECT_FOOT_HOLD_MOVE(844), // v265 771
    FIELD_DYNAMIC_OBJ_VISIBLE(846), // v271 (v265 773): field table 0x1434d5b60: S name, 4 state, 4, 1 apply even if older, 4 stamp
    UNK_545(UNVERIFIED_OP.toInt()), // v232 596
    STALK_RESULT(UNVERIFIED_OP.toInt()), // v265 767; v271 767 is SET_AUCTION_HOUSE_FIELD
    FOOT_HOLD_APPEAR(847), // v271 (v265 774): field table, 4 S 1 4 4 4
    DESTROY(UNVERIFIED_OP.toInt()), // v232 599
    // blank
    SMART_MOB_NOTICE(851), // v271 (v265 778): field table, 4 4 4 4 S
    CHANGE_PHASE(852), // v271 (v265 779): field table 0x14349d190, 4 4 1
    CHANGE_MOB_ZONE(853), // 272: GMS sends it as 8 bytes, mob object id and zone (1, 4, 0), between CHANGE_PHASE and FIELD_SKILL_DELAY; v271 (v265 780): field vtable +0x2c8 -> 0x14349d4b0, 4 4 (v265 +0x280); 271.5 827
    HEKATON_FIELD_CHANGE(UNVERIFIED_OP.toInt()), // v232 604
    PV_P_MIGRATE_INFO_RESULT(807),
    CUR_NODE_EVENT_END(856), // v271 (v265 783): field table, 1
    GUIDED_ARROW_CREATE(861), // v271 handler 0x1434aff30: 4 owner id, 4 key, 1 toMob, 4 target, 6 atom ints, 16 rect
    CREATE_FORCE_ATOM(857), // v271 (v265 784): field table 0x1434ac3a0; layout changed (V271 force atom block)
    CREATE_ARK_FORCE_ATOM(858), // v271 (v265 785): field table, as v265
    REMOVE_FORCE_ATOM(859), // v271 (v265 786): field table 0x1434adcc0, as v265; v265 RE 0x1431f90d0 (via 0x142ebc230): int type; 1: faKey, chrId (remove); 2: faKey, chrId (fade); else n keys, chrId
    GUIDE_FORCE_ATOM(860), // 272 0x1438b4850: key, chr, then the atom's own reader (vtable +0x48); GMS Illium relay type 2 = 29 bytes
    SET_ACHIEVE_RATE(862), // v271 (v265 789): field table, 4
    SET_QUICK_MOVE_INFO(863), // v271 (v265 790): field table, as v265
    USER_OPEN_QUICK_MOVE(643), // v271 (v265 619): ctx table, reads as v265; T value: answer to USER_OPEN_QUICK_MOVE_REQUEST
    CREATE_OBSTACLE(864), // v271 (v265 791): field table 0x1435d9c10, as v265
    BLACK_MAGE_OBSTACLE(865), // v271 field table 0x1435dbc40: 1 type, 1 has, then one atom: 4 x7, 1, 16, 4 x7, 8 (double angle), 4 4, 1 [4 4]; GMS Black Mage FieldSkill 100010 (BMObstacle)
    UNK_562(UNVERIFIED_OP.toInt()), // v232 614
    CLEAR_OBSTACLE(866), // v271 (v265 793): field table, no payload
    OBSTACLE_CLEAR_BY_TYPE(869), // 272 0x1439e9b30 (272.1 868, 271 843): 4 create type; atoms of the field's obstacle list whose +0x28 matches go (not started) or end; GMS Black Mage phase 2 sends 0 then 5 right after the pattern timer
    OBSTACLE_SUPPRESS_KEY(870), // v271 field table 0x1435dc7b0: 4 (key); atoms with that key go inert, 0 clears
    UNK_510(UNVERIFIED_OP.toInt()), // v232 616
    B2_FOOT_HOLD_CREATE(871), // v271 (v265 796): field table, as v265
    UNK_209_605(UNVERIFIED_OP.toInt()), // v232 618
    DEBUFF_OBJ_ON(874), // v271 (v265 799): field table, 1 4 4 S S 1
    CREATE_FALLING_CATCHER(875), // v271 (v265 800): field table, S 4 4 n {4 4}
    CHASE_EFFECT_SET(876), // v271 (v265 801): field table, 4 2 4
    MESO_EXCHANGE_RESULT(877), // v265 802
    GLOBAL_MESO_MARKET_RESULT(878), // 272 0x14242e8f0: 4 type, then a record (0x1405debc0) or the market block (0x1405de3a0) and a SYSTEMTIME
    SET_MIRROR_DUNGEON_INFO(UNVERIFIED_OP.toInt()), // v232 623
    SET_INTRUSION(831),
    CANNOT_DROP(882), // v265 807
    FOOT_HOLD_OFF(883), // v271 (v265 808): field table, 4
    LADDER_ROPE_OFF(884), // v271 (v265 809): field table, 4
    MOMENT_AREA_OFF(885), // v271 (v265 810): field table, 4 S 4
    MOMENT_AREA_OFF_ALL(886), // v271 (v265 811): field table, as v265
    CHAT_INDUCE_CLIENT_CONNECT(UNVERIFIED_OP.toInt()), // v232 630
    COORDINATION_CONTEST_PACKET(839),
    ELITE_STATE(889), // v271 (v265 814): field table, as v265
    PLAY_SOUND(890), // v271 (v265 815): field table, S
    STACK_EVENT_GAUGE(892), // v271 (v265 817): field table, 4
    SET_UNION_FIELD(893), // v265 818
    // CField_Massacre::OnPacket
    MASSACRE_INC_GAUGE(UNVERIFIED_OP.toInt()), // v265 768; v271 768 is SET_CASH_SHOP
    // Back
    UNK_209_625(UNVERIFIED_OP.toInt()), // v232 637
    UNK_585(UNVERIFIED_OP.toInt()), // v232 638
    UNK_586(UNVERIFIED_OP.toInt()), // v232 639
    UNK_587(UNVERIFIED_OP.toInt()), // v232 640
    UNK_588(UNVERIFIED_OP.toInt()), // v232 641
    PUBLIC_SHARE_STATE(900), // v271 (v265 825): field table (out-map), 1 S S S S S S as v265
    FUNCTION_TEMP_BLOCK(901), // v271 (v265 826): field table, no reads as v265
    UI_STATUS_BAR_PACKET(902), // 272 0x1451868e0: int mode; mode 0 int skill id (GMS sends it before COOLTIME_SET_MS 0 when a proc ends a cooldown), mode 1 byte, type, string
    FIELD_SKILL_DELAY(854),
    FIELD_SKILL(905), // v271 (v265 830): field table, 4 4
    FIELD_SKILL_REMOVE(906), // v271 field table 0x1434cc170: 4 4 (skill, level)
    FIELD_SKILL_REMOVE_LEVEL(907), // v271 field table 0x1434cc240: 4 4 (skill, level)
    FIELD_SKILL_CLEAR(908), // v271 field table 0x1434cc310: no payload, every field skill ends
    UNK_594(UNVERIFIED_OP.toInt()), // v232 647
    UNK_595(UNVERIFIED_OP.toInt()), // v232 648
    WEATHER_PACKET_ADD(909), // v271 (v265 833): field table (out-map), 4 as v265
    WEATHER_PACKET_REMOVE(910), // v271 (v265 834): field table (out-map), 4 as v265
    WEATHER_PACKET_MSG(911), // v271 (v265 835): field table (out-map), 4 as v265
    ADD_WRECKAGE(912), // v271 (v265 836): field table (out-map), 9 x 4 as v265
    DEL_WRECKAGE(913), // v271 (v265 837): field table (out-map), 4 4 1 1 [4] as v265
    CREATE_MIRROR_IMAGE(914), // v271 (v265 838): field table, as v265
    FUNCTION_FOOTHOLD_MAN(915), // v271 (v265 839): field table (out-map), 4 [4 S] as v265
    GROUP_CHAIR_SIT_RESULT(916), // v271 (v265 840): field table (out-map), chair record: seat 4 1 4 4 (v265 4 1 4), then 1 1 1 S (v265 1 S); v265 RE CField 0x142edb1a0: 4 chr, 1, 1, chair record(s) 0x14072eaf0
    GROUP_CHAIR_INVITATION_RESULT(917), // v271 (v265 841): field table (out-map), 4 1 [4] as v265; v265 RE CField 0x142edb3e0: int type, byte, [type 3: int]
    // blank
    UNK_606(UNVERIFIED_OP.toInt()), // v232 659
    PAPULATUS_MOB_ABSORBED(919), // v272 (0x0396 on GMS, one below PAPULATUS_FIELD_OBJECT_CHANGED): int index, int mob object id; GMS sends it for each monster Papulatus's seal time takes away
    PAPULATUS_FIELD_OBJECT_CHANGED(920), // v271 (v265 844): Papulatus field 0x14367b010 -> 0x14367b160, as v265; v265 RE Papulatus field 0x14307bf50 -> 0x14307c0a0: int type 0/1/2/4/5/6 (3 unused), then by type
    FIELD_CONSUME_ITEM_COOLTIME(921), // v271: CField 0x1434cdd30, 4 seconds; overrides the map's consumeItemCoolTime (0x14346f8c0) while above 0
    // Somewhere
    VERUS_HILLA_FIELD_OBJECT_CHANGED(922), // v271 (v265 846): VH field 0x143199da0 -> 0x14319cee0, as v265; v265 RE (boss-mech): VH field 0x142bce9e0 -> 0x142bd1e50, int subtype; 271.5 896, 272 0x399 from the client
    EPIC_DUNGEON_FIELD(923), // v271 (v265 847): field class 0x1428dc8b0 -> 0x1428dcd80, reads equal; High Mountain fields 0x142349ab0: int type; 0 int x, int y, int max (heal altar); 1 int value; 2 byte success; 3 int id, int delayMs; 271.5 897, 272 0x39a from the client
    EPIC_DUNGEON2_OBJECTS(UNVERIFIED_OP.toInt()), // v271 (v265 849): Angler field class 0x1428dd3a0 -> 0x1428ddb50, reads equal; 271.5 900, 272 number not verified
    EPIC_DUNGEON2_OBJECT(UNVERIFIED_OP.toInt()), // v271 (v265 850): 0x1428ddbc0, reads equal; 271.5 901, 272 number not verified
    RP_DUNGEON_STATE(2309), // 272 0x905: RP Dungeon fields (vtable +0x5a0 = 0x142cc3bf0): int sub; sub 0 -> +0x5a8 (Specter Entrance 0x142cbc520 -> base 0x142cc3c50): int state, long, int ms; sub 1 -> +0x5b0 (0x142cc3c90); state 3 in the Entrance readies window 1805 (clears "Loading. Please wait.", 0x141b5d4c0) and starts its timer gauge (0x141b5d4f0)
    ELITE_BOSS_BGM(2312), // 272 0x907, numbered from GMS: str BGM path ("Bgm36.img/RoyalGuard"), sent as World Inside the Hat's waves end and its Elite Boss comes
    ELITE_BOSS_BGM_END(2313), // 272 0x908 on GMS: no body, sent as that Elite Boss dies
    TYNOS_FLASH(2314), // v271 (v265 2210): field class 0x14284abd0, reads equal; Tynos fields (358/363, OnPacket 0x1422bca70) 0x1422bcc30: no body, 1.5 s screen flash; 271.5 2274, 272 0x909 from the client
    TYNOS_MITRA_FLARE(2315), // v271 (v265 2211); 0x1422bcc50: int on; on 1: int x, int y, int l, int t, int r, int b, str sound; 271.5 2275, 272 0x90a from the client
    TYNOS_SPINE(2316), // v271 (v265 2212); 0x1422bd090: int delayMs, int id (In 1531 when the delay ends), str spine, int, int n, n x (str ani, int loop); 271.5 2276, 272 0x90b from the client
    TYNOS_PHASE(2317), // v271 (v265 2213); 0x1422bd550: str, Effect/ClientDirection.img/highMountain/tynus/phaseStart/%s; 271.5 2277, 272 0x90c from the client
    CHAMPION_RAID_FIELD(2319), // v271 (v265 2215): field class 0x14209e4f0 -> 0x14209e6b0, reads as v265; Champion Raid field (fieldType 409, OnPacket 0x141caab90) 0x141caad50: int type 0-11; 271.5 2279, 272 0x90e from the client
    VERUS_HILLA_FIELD_MAYBE_UNK218_648(UNVERIFIED_OP.toInt()), // v232 663
    VERUS_HILLA_FIELD_MAYBE_UNK218_649(UNVERIFIED_OP.toInt()), // v232 664
    // back
    UNK218_650(UNVERIFIED_OP.toInt()), // v232 665
    UNK218_651(UNVERIFIED_OP.toInt()), // v232 666
    UNK227_671(UNVERIFIED_OP.toInt()), // v232 667
    // blank
    UNK218_653(UNVERIFIED_OP.toInt()), // v232 669
    UNK218_654(UNVERIFIED_OP.toInt()), // v232 670
    UNK218_655(UNVERIFIED_OP.toInt()), // v232 671
    UNK228_680(UNVERIFIED_OP.toInt()), // v232 672

    // prob an inbetween function here (UNK218_656~UNK218_662)
    UNK228_689(UNVERIFIED_OP.toInt()), // v232 681
    UNK228_690(UNVERIFIED_OP.toInt()), // v232 682
    UNK228_691(UNVERIFIED_OP.toInt()), // v232 683
    UNK228_692(UNVERIFIED_OP.toInt()), // v232 684

    UNK232_685(UNVERIFIED_OP.toInt()), // v232 685
    UNK218_663(UNVERIFIED_OP.toInt()), // v232 686; *
    UNK220_668(UNVERIFIED_OP.toInt()), // v232 687

    // CUserPool::OnPacket
    USER_ENTER_FIELD(1014), // v271 (v265 929): CUserPool 0x1456741e0, init 0x14568e800 (UserPool.userEnterField)
    USER_LEAVE_FIELD(1015), // v271 (v265 930): reads 4

    // CUserPool::OnCommonPacket
    CHAT(1019), // v271 (v265 931): user router 0x145675ce0 case 0x3e3; OnChat and its chat-info reads as v265
    ITEM_LINKED_CHAT(1030), // v271 (v265 942): user common table, reads as v265
    AD_BOARD(1031), // v271 (v265 943): user common table, reads as v265
    MINI_ROOM_BALLOON(1032), // v271 (v265 944): user common table, 1 4 S 1 1 1 1 1 as v265
    SET_CONSUME_ITEM_EFFECT(1033), // v265 945
    // v265 RE: user router 0x1450d70d0 cases 946 (0x144ae6430: remote only, byte -> Enchant/Success|Failure),
    // 949 fireworks, 951/952 empty stubs, 953 no reads
    SHOW_ITEM_UPGRADE_EFFECT(1038), // v271 (v265 950): user common table, 1 4 4 as v265
    SHOW_ITEM_SKILL_SOCKET_UPGRADE_EFFECT(UNVERIFIED_OP.toInt()), // v232 697
    SHOW_ITEM_SKILL_OPTION_UPGRADE_EFFECT(UNVERIFIED_OP.toInt()), // v232 698
    SHOW_ITEM_RELEASE_EFFECT(UNVERIFIED_OP.toInt()), // v232 699; 951 is an empty stub in v265
    SHOW_ITEM_UNRELEASE_EFFECT(UNVERIFIED_OP.toInt()), // v232 700
    SHOW_ITEM_LUCKY_ITEM_EFFECT(1036), // v271 (v265 948): user common table, 1 4
    SHOW_ITEM_MEMORIAL_EFFECT(UNVERIFIED_OP.toInt()), // v232 702
    SHOW_ITEM_ADDITIONAL_UN_RELEASE_EFFECT(UNVERIFIED_OP.toInt()), // v232 703
    SHOW_ITEM_ADDITIONAL_SLOT_EXTEND_EFFECT(UNVERIFIED_OP.toInt()), // v232 704
    SHOW_ITEM_FIRE_WORKS_EFFECT(UNVERIFIED_OP.toInt()), // v232 705
    SHOW_ITEM_OPTION_CHANGE_EFFECT(UNVERIFIED_OP.toInt()), // v232 706
    RED_CUBE_RESULT(UNVERIFIED_OP.toInt()), // v232 707; no slot here in v265 (951..954 are four small handlers)
    BONUS_CUBE_RESULT(UNVERIFIED_OP.toInt()), // v232 708; same
    HIT_BY_USER(UNVERIFIED_OP.toInt()), // v232 709
    DOT_BY_USER(UNVERIFIED_OP.toInt()), // v232 710
    RESET_ALL_DOT(UNVERIFIED_OP.toInt()), // v232 711
    DAMAGE_BY_USER(UNVERIFIED_OP.toInt()), // v232 712
    TESLA_TRIANGLE(1043), // v271 (v265 955): user common table, reads as v265
    FOLLOW_CHARACTER(1045), // v271 (v265 957): user common table, reads as v265
    SHOW_PQ_REWARD(UNVERIFIED_OP.toInt()), // v232 715
    SET_ONE_TIME_ACTION(1046), // v271 (v265 958): user common table, reads as v265
    MAKING_SKILL_RESULT(1047), // v271 (v265 959): user common table
    SET_MAKING_MEISTER_SKILL_EFF(1048), // 272 0x145755e90: int chr id (router), int Meister profession skill id
    GATHER_RESULT(1049), // v271 (v265 961): user common table, 1
    USER_EXPLODE(1050), // v265 962
    USER_HIT_BY_COUNTER(1051), // v271 (v265 963): user common table, 4 as v265
    PYRAMID_LETHAL_ATTACK(1052), // v265 964
    MIXER_RESULT(1053), // v265 965
    WAIT_QUEUE_RESPONSE(1054), // v265 966
    CATEGORY_EVENT_NAME_TAG(1055), // v265 967
    DRAW_EVENT_NAME_TAGS(1056), // v265 968
    SET_DAMAGE_SKIN(1057), // v271 (v265 969): user common table, 4 S S as v265
    SET_PREMIUM_DAMAGE_SKIN(UNVERIFIED_OP.toInt()), // v232 728; none in v265 (970 is SET_SOUL_EFFECT): 969 carries the skin
    SET_UNIT_DAMAGE_SKIN(UNVERIFIED_OP.toInt()), // v232 729; none in v265
    SET_OTHER_DAMAGE_SKIN(UNVERIFIED_OP.toInt()), // v232 730; none in v265
    SET_SOUL_EFFECT(1058), // v271 (v265 970): user common table, 1 1
    SIT_RESULT(1059), // v271 (v265 971): user common table; 0x1452aea30 reads 1 [2] as v265 0x144ce88e0
    TOSSED_BY_MOB_SKILL(1060), // v271 (v265 972): user common table 0x1452aeaa0, 4 4 4 4 4
    BATTLE_ATTACK_HIT(UNVERIFIED_OP.toInt()), // v232-era guess; v271 973 is FIELD_SET_CONTEXT_UPDATE
    BATTLE_USER_HIT_BY_MOB(1062), // v265 974
    // v271 CField::OnPacket 0x14345e5e0: the field-set context store at [field+0xd8]+0x3170 (BossFieldSetInfo.img Context)
    FIELD_SET_CONTEXT_INIT(995), // v271 (v265 917): 0x1434e56c0 -> 0x140c59c90; 4 n, n x (S key, 4 0, 4 max, 4 min, 4 value) field defs, 4 0, 4 users, users x (4 char, 4 n, n x (S, 4 0, 4 max, 4 min, 4 value), 4 0); field type 453 also builds the Malefic Star gauge + predation windows
    FIELD_SET_CONTEXT_ALIAS(996), // v271 (v265 918): 0x1434e5960; two maps (4 n, n x (S, S)) and two sets (4 n, n x S); e.g. DeathCountKey -> context name; sent after 971 by FieldSetContext.send (Jupiter)
    FIELD_SET_CONTEXT_UPDATE(997), // v271 new: 0x1434e60d0, 4 type: 0 field S key 4 amount 4 everyMs 4 forMs; 1 field S key (remove); 2 user 4 char + as 0; 3 user 4 char S; 4 user 4 char, 8 double time scale. Type 4 (1.0) follows 971/972 on each fight-map entry; the rest not sent (971 resends values)
    UNK205_700(UNVERIFIED_OP.toInt()), // v232 736
    UNK209_711(UNVERIFIED_OP.toInt()), // v232 737
    FREEZE_HOT_EVENT_INFO(1001),
    EVENT_BEST_FRIEND_INFO(1002),
    SET_REPEAT_ONE_TIME_ACTION(UNVERIFIED_OP.toInt()), // v232-era; v271 979 is MOB_PATTERN_RESUME
    SET_REPLACE_MOVE_ACTION(1068), // v271 (v265 980): user common table, 4 4 as v265
    SELF_ENCHANT_RESULT(1069), // v265 981 // v265 RE: Chaos Ring self-enchant window (Etc/SelfEnchantInfo.img); not a cube result
    UNK_667(UNVERIFIED_OP.toInt()), // v232 744
    SET_ACTIVE_EMOTICON_ITEM(UNVERIFIED_OP.toInt()), // v232 745; v265 is 983 (CUser 0x144cf1820: int itemId 3120000..3129999, int value), not bound yet
    UNK209_720(UNVERIFIED_OP.toInt()), // v232 746
    CREATE_PSYCHIC_LOCK(UNVERIFIED_OP.toInt()), // v265 984; v265 984..990 have no v271 user-pool case; v271 978..986 are mob pattern packets
    RECREATE_PATH_PSYCHIC_LOCK(UNVERIFIED_OP.toInt()), // v232 748; v271 985 is MOB_PATTERN_QUEUE, real number unknown
    RELEASE_PSYCHIC_LOCK(UNVERIFIED_OP.toInt()), // v265 986; v265 984..990 have no v271 user-pool case; v271 978..986 are mob pattern packets
    RELEASE_PSYCHIC_LOCK_MOB(UNVERIFIED_OP.toInt()), // v265 987; v265 984..990 have no v271 user-pool case; v271 978..986 are mob pattern packets
    CREATE_PSYCHIC_AREA(UNVERIFIED_OP.toInt()), // v265 988; v265 984..990 have no v271 user-pool case; v271 978..986 are mob pattern packets
    RELEASE_PSYCHIC_AREA(UNVERIFIED_OP.toInt()), // v265 989; v265 984..990 have no v271 user-pool case; v271 978..986 are mob pattern packets
    FIELD_LIGHT(970), // 272 0x1438e02d0: 4 type; 1: 4 on; 2: off; 3-5: 4 layer, 4 r, 4 g, 4 b; 6: those, 4 tween, 4 ms; 7: a light object (0x142d75040): 4 action, 4 kind, S name, the action's ints
    // v271 field OnPacket 0x14345e5e0: 978-986 all go to the mob pattern selector (0x1434e6690: 4 mob id, then
    // 0x14289aa40 by op); the v232-era names above on these numbers are not what the v271 client reads there
    MOB_PATTERN_RUN_END(977), // 4 mob, 4 run, 4 state, 1 trailing byte; state 0 releases the run's objects and ends it on the mob
    MOB_PATTERN_EVENT_RESULT(980), // v271 field 0x1434e5430: 4 mob, 4 run id (0x1428b3510), 4 event (0x1427e5ea0 -> run callback); 9: 4 facing (1 = left), 4 action group (0x141a0bb10); 10: 8 position, 4 key, 4 has facing, [4 facing] (0x141a0b7c0)
    FIELD_PLAYER_GAUGE_LIST(983), // v271 field 0x1434e6990: 4 stamp (server ms tick, an older one is ignored), 4 n, n x (4 char id, 4 value); Limbo erosion per party member
    FIELD_PLAYER_GAUGE_REMOVE(984), // v271 field 0x1434e6c20: 4 stamp, 4 char id (hides that member's entry)
    MOB_REWARD_EFFECT(985), // 272 0x1438ef270 (export 984): 4 mob template, 1 by template (0: the int is a mob object id), 4 x, 4 y; RewardEffect/ScreenEff above x, y by half the template's stand height
    MOB_PATTERN_RESUME(1003), // v271: field 0x1434e6690 (978..986); 4 mob: clears the "pattern used" flag; 4 mob: clears the "pattern used, waiting for the server" flag the client sets on each use
    MOB_PATTERN_SYNC(1004), // 272 0x142c66f50: 4 mob, 4 owner, 4 controller, 4 run number, 4 run + 4 n x 4, queue as 1008 (4 n x 4, 4 tail -1, 0x142c678b0), 4 n (<= 100) x (4 key, 4 mob, 4 key, 4 state, 4 cooltime left, 4 shared delay left, 4 value, 4 100, 1, 1, 4)
    MOB_PATTERN_RUN_NUMBER(1006), // client 0x14289aa50 case 0x3d6: 4 mob, 4 run number (+0x28, sent back in the next MOB_REQUEST 0x0e); 981 sets it only when it differs
    MOB_PATTERN_QUEUE(1009), // v271: field 0x1434e6690; 4 mob, 4 n, n x 4 global pattern id; the selector only tries the head; 4 mob, 4 n, n x 4 global pattern id (cat*100000 + diff*1000 + n): the selector only tries the head; empty = no patterns
    RW_ZERO_BUNKER_MOB_BIND(UNVERIFIED_OP.toInt()), // v265 990; v271 990 is USER_ENTER_FIELD
    SKILL_ON_OFF_EFFECT(1073), // v271 (v265 992): user pool case 1049 -> 0x1452da170: 1 on, 4 skill; sets the local toggle map 0x1452dd660 reads
    SKILL_ON_OFF_EFFECT_2(UNVERIFIED_OP.toInt()), // v232 755
    ADD_MESO_CHAIR_COUNT(1074), // v271 (v265 993): user common table (position), read sequence equal
    REFRESH_NAME_TAG_MARK(UNVERIFIED_OP.toInt()), // v265 995; v271 995 is CHAT
    UNK_683(UNVERIFIED_OP.toInt()), // v232 757
    SPIRIT_FLOW_INFO(UNVERIFIED_OP.toInt()), // v232 758
    UNK_685(UNVERIFIED_OP.toInt()), // v232 759
    STIGMA_EFFECT(1078), // v271 (v265 996): user common table 0x1452b9eb0, 1
    SHOOT_OBJECT_EXPLODE_RESULT(1079), // v271 (v265 997): user common table, reads as v265
    UNK_688(UNVERIFIED_OP.toInt()), // v232 762
    UNK218_740(UNVERIFIED_OP.toInt()), // v232 763
    UNK_689(UNVERIFIED_OP.toInt()), // v232 764
    UNK_690(1080), // v271 (v265 998): user common table, reads as v265
    UNK205_730(UNVERIFIED_OP.toInt()), // v232 766
    UNK212_752(UNVERIFIED_OP.toInt()), // v232 767
    HO_YOUNG_SHAPESHIFT_RESULT(1086), // v271 (v265 1004): user common table, reads as v265
    // v271 (v265 1005): CUserPool 0x145675ce0 case 0x427 -> 0x146685760 on the user's actor manager: int char,
    // byte (9: RPC calls, else an object stream)
    USER_ACTOR_REPLICATION(1087), // v271 (v265 1005): user common table between 1062 and 1064 (both read as v265); GMS 1063 is the most frequent packet
    IMMOVABLE_OBJ_CREATED(1088), // v271 (v265 1006): user common table, reads as v265
    IMMOVABLE_OBJ_REMOVED(1089), // v271 (v265 1007): user common table, reads as v265
    JUPITER_THUNDER_CREATED(1090), // v271 (v265 1008): user common table, reads 4 1 4 as v265
    JUPITER_THUNDER_REMOVED(1091), // v271 (v265 1009): user common table, reads as v265
    JUPITER_THUNDER_UPDATE_RESULT(1092), // v271 (v265 1010): user common table, reads as v265
    USER_REVIVE_IN_PLACE(1093), // 272 0x145a1a140: 4 char (local only), 4 x, 4 y; stands the character up there with the revive grace time. GMS answers USER_IN_BOSS_REVIVE_REQUEST with it
    INHUMAN_SPEED_AFTERIMAGE(1096), // 272 0x14576e420 (272.1 export; GMS 272.2 sends it as 1095, 4 1 4, after each cast): 4 char id, 1 on, 4 ms; on sets user+0x999c = now + ms, off clears it. The cast Inhuman Speed afterimage only fires while that time is ahead
    USER_ITEM_EFFECT_SETTING(1101), // 272 0x14576e5a0 (user table 0x145bdf5c0 case 0x44c): 4 char id, 10 look effect flags (0x1407f24c0); the local user's request lock is released
    USER_PETS_REFRESH(1102), // 271.5 0x145311460: user common table, 1 byte to the user's vfunc +0x1f8, then re-inits its 3 pets (0x1453114b0)
    UNK228_782(UNVERIFIED_OP.toInt()), // v232 774

    // CUser::OnPetPacket       v223.1
    PET_ACTIVATED(1115), // v271 (v265 1028): user router 0x145675ce0 sends 0x443..0x44c to the pet dispatcher 0x1450a5d50; 0x1456a7670 reads 4 1 [1 + pet init 0x143e3c370, which gained an int after the template id]
    PET_MOVE(1116), // v271 (v265 1029): pet dispatcher case 0, 4 idx + move path
    PET_ACTION(1117), // v271 (v265 1030): case 1, 4 idx 1 1 S
    PET_ACTION_SPEAK(1118), // v271 (v265 1031): case 2, 4 idx S
    PET_NAME_CHANGED(1119), // v271 (v265 1032): pet dispatcher case 4, S; v271 1032 is DRAW_EVENT_NAME_TAGS
    PET_HUE_CHANGED(UNVERIFIED_OP.toInt()), // v265 1033; v271 1033 is SET_DAMAGE_SKIN (v271 1096 by the pet table)
    PET_MODIFIED(UNVERIFIED_OP.toInt()), // v265 1034; v271 1034 is SET_SOUL_EFFECT (pet dispatcher: 1097)
    //
    //
    PET_ACTION_COMMAND(1124), // v271 (v265 1037): pet dispatcher case 9, 1 1 1 1 1 4

    // CUser::OnDragonPacket       v223.1
    // v271: user router 0x145675ce0 sends 0x44d..0x450 to the dragon dispatcher 0x1450a9330
    DRAGON_CREATED(1125), // v271 (v265 1038): Init 0x14338d890 reads 4 4 1 2 2 (x, y, action, fh, job), as v265
    DRAGON_MOVE(1126), // v271 (v265 1039): move path
    DRAGON_REMOVE(1127), // v271 (v265 1040): no body
    DRAGON_REMOVE_RP_CHAR(1128), // v271: no body; removes Mir unless the job is Evan (2001, 2200-2299)

    // CUser::OnAndroidPacket       v223.1
    ANDROID_CREATED(1129), // v265 1042; v271 android router 0x1450a9610 cases 0x451..0x455
    ANDROID_MOVE(1130), // v271 (v265 1043): android router 0x1450a9610, move path
    ANDROID_ACTION_SET(1131), // v271 (v265 1044): android router 0x1450a9610
    CLIENT_STATE_CHECK(40), // 272 empty, the client answers In 167 (1 1 1 1); GMS sends it at the end of the login burst and every 1800 s after
    CLIENT_SESSION_TOKEN_SET(73), // v271 handler 0x1431f8b70: string, the client answers In 203 with the token it stored before
    COMBAT_POWER_REQUEST(1445), // v271 handler 0x1454c1670: empty, the client answers In 1984
    ANDROID_LOOK_RESULT(673), // v271 handler 0x141c56340: 4 type; type 1 = 4 owner id, AvatarLook
    UNK_RECORDS_674(674), // 272 0x145dba480: 4 n, n x (4 4 4 4 1 1 4 1 1 1); 8 records, the same for every account
    UNK_NPC_LINES_676(676), // 272 0x145e2b210: 4 4 n x S, NPC talk lines ("Why do you use a sword?", "Tell me of your fight with Balrog."); the same for every account
    UNK_INTS_678(678), // 272 0x141944330: B4 mode (0 applies), 4 previous title, 4 title: the worn title changed (draws it, redoes stats)
    UNK_FLAG_LIST_682(682), // 272 0x145f8de10: 1 flag, then 4 n, n x (4, B8, 1); GMS sends 1 with n 0 at login
    UNK_SPIRIT_EVENT_688(688), // 272 0x141c45b00: 4 4 4 (S 1 4) records: Radiant Spirit, Malefic Spirit (hType hidden), specialReward2, diceRoll; the same for every account
    FIELD_BUFF_RULE(668), // v271 handler 0x145b50140: 4 a, 4 on, 4 c, 4 d; entering a boss waiting room (on) and leaving the run (off); the client answers In 1160
    FIELD_BUFF_RULE_ACK_RESULT(669), // v271 handler 0x145b502e0, empty: the answer to In 1160
    NPC_NOTICE(672), // 272 0x145f8dbe0 (only while 0x149216198 exists): B4 mode; 0 = show: 4 NPC id, S title, 4 ms shown, S text, 4 id, 4 listed, 4 (100), 1, 1 (clears the box), 1, 4, 1 (+ avatar look); 1 = 4 id to take away. GMS: Maple Administrator 9010000 with the Hyper Burning MAX greeting, NPC 9063744 Hyper Blink / Jump-Start Tutorial guides
    ANDROID_MODIFIED(1132), // v271 (v265 1045): android router 0x1450a9610
    ANDROID_REMOVED(1133), // v271 (v265 1046): android router 0x1450a9610

    // CUser::OnFoxManPacket        v223.1
    FOX_MAN_ENTER_FIELD(1134), // v265 1047; v271 fox-man router 0x1450a9900 cases 0x456..0x45b, same order as v265 0x144aeb2d0: 2, 2 2 pos, 1, 2 fh, 4, 4
    FOX_MAN_MOVE(1135), // v271 (v265 1048): fox-man router, movement path
    FOX_MAN_EXCL_RESULT(1136), // v271 (v265 1049): fox-man router 0x1450a9900; v265 1049: no reads
    FOX_MAN_SHOW_CHANGE_EFFECT(1137), // v271 (v265 1050): fox-man router 0x1450a9900; v265 1050: no reads
    FOX_MAN_MODIFIED(1138), // v271 (v265 1051): fox-man router 0x1450a9900; v265 1051: 1 [4 fan], then 1 for the local user
    FOX_MAN_LEAVE_FIELD(1139), // v271 (v265 1052): fox-man router 0x1450a9900; v265 1052: no reads

    // CUser::OnSkillPetPacket      v223.1
    SKILL_PET_UNK(UNVERIFIED_OP.toInt()), // v232 800
    SKILL_PET_MOVE(UNVERIFIED_OP.toInt()), // v265 1054; v271 1054 is STIGMA_EFFECT
    SKILL_PET_ACTION(UNVERIFIED_OP.toInt()), // v265 1055; v271 1055 is SHOOT_OBJECT_EXPLODE_RESULT
    SKILL_PET_STATE(UNVERIFIED_OP.toInt()), // v265 1056; v271 1056 is UNK_690
    SKILL_PET_CREATED(1146), // v271 (v265 1059): skill-pet dispatcher 0x1452d3ad0 cmp 0x462 -> user vfunc; v265 RE skill-pet dispatcher 0x144d16980 -> user vfunc +0x1b0 (0x145122670): int oid, then 0x142c10a40: int skill, byte, short x, short y, byte, short fh

    // CUser::OnSecondAtomPacket       v223.1
    CREATE_SECOND_ATOM(1148), // v271 (v265 1061): CUserPool range 0x464-0x469 -> 0x1452ae2b0 -> 0x142e2bfe0 (cases in v265 order)
    SECOND_ATOM_COMMAND_RESULT(1149), // v271 (v265 1062)
    CREATE_MULTIPLE_SECOND_ATOMS(1150), // v271 (no v265 case): 0x142e2c580, int count + records
    SECOND_ATOM_ATTACK(1151), // v271 (v265 1064): 0x142e2d080, 4 4
    SECOND_ATOM_COLLISION_RESULT(1152), // v271 (v265 1065)
    REMOVE_SECOND_ATOM(1153), // v271 (v265 1066)

    // CUserPool::OnCommonPacket (last part )        v223.1
    GACHAPON_EFFECT(1161), // v271 (v265 1070): user common table, last case (empty as v265); v265 RE: user pool 1070 -> 0x144d6d1e0, plays Effect/BasicEff.img/Gachapon/Open
    REMOTE_CHAT(1159), // v271 (v265 1068): same handler as CHAT
    REMOTE_ITEM_LINKED_CHAT(1160), // v271 (v265 1069): user common table, reads as v265
    UNK_730(UNVERIFIED_OP.toInt()), // v232 817
    UNK_731(UNVERIFIED_OP.toInt()), // v232 818
    UNK_732(UNVERIFIED_OP.toInt()), // v232 819
    UNK_733(UNVERIFIED_OP.toInt()), // v232 820
    UNK_734(UNVERIFIED_OP.toInt()), // v232 821
    UNK_736(UNVERIFIED_OP.toInt()), // v232 822

    // CFamiliar::OnPacket      v223.1
    // v271 (v265 1076-1079): user router 0x14531f920 (0x472-0x475); enter = user vtable +0x230 (remote 0x1456c8290,
    // local 0x14551b150), 1 1 1 1 {1 [4 4 S 2 2 1 2]} as v265; the others: 1 idx, then move (path, no key pads:
    // 0x143446c00 passes 0), info 1 4 4 4 8, rename S
    FAMILIAR_ENTER_FIELD(1162), // v271 (v265 1076): familiar router 0x14531f920
    FAMILIAR_MOVE(1163), // v271 (v265 1077): familiar router 0x14531f920
    FAMILIAR_INFO(1164), // v271 (v265 1078): familiar router 0x14531f920
    FAMILIAR_RENAME(1165), // v271 (v265 1079): familiar router 0x14531f920

    // CUser::Unk      v223.1
    USER_UNK212_800(UNVERIFIED_OP.toInt()), // v232 827
    USER_UNK212_801(UNVERIFIED_OP.toInt()), // v232 828
    USER_UNK212_802(UNVERIFIED_OP.toInt()), // v232 829
    USER_UNK214_814(UNVERIFIED_OP.toInt()), // v232 830

    // CUserRemote::OnPacket        v223.1
    REMOTE_MOVE(1170), // v271 (v265 1084): remote router case 0x47a -> 0x145698f90, path decoder as MOB_MOVE
    REMOTE_MELEE_ATTACK(1181), // v271 (v265 1095): cases 0x485..0x488 -> 0x145699030; tail partly VM-protected
    REMOTE_SHOOT_ATTACK(1182), // v271 (v265 1096)
    REMOTE_MAGIC_ATTACK(1183), // v271 (v265 1097)
    REMOTE_BODY_ATTACK(1184), // v271 (v265 1098)
    REMOTE_SKILL_PREPARE(1185), // 272 remote router 0x145be0610 case 1 -> 0x145c12500: 4 skill, 1 level, 2 action, 1 speed (v265 1099)
    REMOTE_MOVING_SHOOT_ATTACK_PREPARE(1186), // 272 remote router case 2 -> 0x145c12c00: 1 1 [4] 2 1 (v265 1100)
    REMOTE_SKILL_CANCEL(1187), // v271 (v265 1101): ta-uremote, reads 4 4
    REMOTE_HIT(1188), // 272 0x145c11f60: type, damage, crit, flag (set = ends, never in GMS), byte, record; type -12 reads one int more
    REMOTE_EMOTION(1189), // v271 (v265 1103): 4 4 1
    REMOTE_ANDROID_EMOTION(1190), // v271 (v265 1104): ta-uremote, reads 4 4
    REMOTE_SET_ACTIVE_EFFECT_ITEM(1191), // v265 1105
    REMOTE_SET_MONKEY_EFFECT_ITEM(1192), // v265 1106
    REMOTE_SET_ACTIVE_NICK_ITEM(1195), // v271 (v265 1107): remote table 0x1456a5bd0, reads as v265
    REMOTE_SET_DEFAULT_WING_ITEM(1197), // v271 (v265 1109): remote user table, reads as v265
    REMOTE_SET_KAISER_TRANSFORM_ITEM(1198), // v265 1110
    REMOTE_SET_CUSTOM_RIDING(1199), // v271 (v265 1111): remote byte table 0x145675adc -> 0x1456a9090, 4 as v265
    REMOTE_SHOW_UPGRADE_TOMB_EFFECT(1201), // v265 1113
    REMOTE_SET_ACTIVE_PORTABLE_CHAIR(1202), // v271 (v265 1114): remote byte table -> 0x1456a5cd0, 4 4 1 + chair (+0x18 readers equal)
    REMOTE_AVATAR_MODIFIED(1203), // v271 (v265 1115): 0x1456a6040, one counted byte list more at the end
    REMOTE_EFFECT(1204), // v271 (v265 1116): 0x145085370, the EFFECT reader (v271 type numbers)
    REMOTE_SET_TEMPORARY_STAT(1205), // v271 (v265 1117): 0x1456a8020, remote stat reader 0x1413ff7b0
    REMOTE_RESET_TEMPORARY_STAT(1206), // v271 (v265 1118): 0x1456a8290
    REMOTE_RECEIVE_HP(1207), // v271 (v265 1119): remote table -> 0x1456a6920, reads as v265 0x145106060
    REMOTE_GUILD_UPDATE(1208), // v271 (new): remote router -> 0x1456a6b10, 4 4 guild S 2 1 2 1 4 [4 1 len+bytes] + 4 4 4 1; v232 855
    REMOTE_GUILD_NAME_CHANGED(1209), // v271 (v265 1121): remote router 0x145675080 second table -> 0x1456a6cd0, S (as v265)
    REMOTE_GUILD_MARK_CHANGED(1210), // 272 0x145c143b0: user router case 0x28 (table 0x145bdf3b0), charId then 2 1 2 1 4 [4 1 len+bytes], no world int
    // v271 1184 (0x1456a6b10: 4 4 S, mark, the 4 4 4 1 guild bytes) and 1187 (0x1456a6e90: 4 4 4 1) are new, not sent
    REMOTE_PVP_TEAM_CHANGED(UNVERIFIED_OP.toInt()), // v265 1123 has no v271 remote case
    REMOTE_GATHER_ACTION_SET(1213), // v271 (v265 1124): remote table, 1 4 4
    REMOTE_UPDATE_PVP_HP_TAG(UNVERIFIED_OP.toInt()), // v265 1125; v271 1125 is SECOND_ATOM_COMMAND_RESULT
    REMOTE_DRAGON_GLIDE(UNVERIFIED_OP.toInt()), // v265 1127; v271 1127 is SECOND_ATOM_ATTACK
    REMOTE_KEY_DOWN_AREA_MOVE_PATH(UNVERIFIED_OP.toInt()), // v265 1128; v271 1128 is SECOND_ATOM_COLLISION_RESULT
    REMOTE_LASER_INFO_FOR_REMOTE(UNVERIFIED_OP.toInt()), // v265 1129; v271 1129 is REMOVE_SECOND_ATOM
    REMOTE_KAISER_COLOR_OR_MORPH_CHANGE(1220), // v271 (v265 1131): remote second table 0x1456a95c0, 4 4 1
    REMOTE_DESTROY_GRENADE(1221), // v271 (v265 1132): remote user table, reads as v265
    REMOTE_SET_ITEM_ACTION(1223), // v265 1134
    REMOTE_ZERO_TAG(1224), // v271 (v265 1135): remote second table 0x1456a96b0; the avatar block changed (B528); v271 1135 is REMOTE_CHAT
    REMOTE_INTRUSION(UNVERIFIED_OP.toInt()), // v265 1136; v271 1136 is REMOTE_ITEM_LINKED_CHAT
    REMOTE_ZERO_LAST_ASSIST_STATE(1226), // v271 (v265 1137): remote second table 0x1456a99e0
    REMOTE_SET_MOVE_GRENADE(1227), // v271 (v265 1138): remote table, 4 4 F8 4 1 as v265; v271 1138 is FAMILIAR_ENTER_FIELD
    REMOTE_UNK_788(UNVERIFIED_OP.toInt()), // v232 871
    REMOTE_SET_CUSTOMIZE_EFFECT(UNVERIFIED_OP.toInt()), // v265 1123 has no v271 remote case
    REMOTE_RUNE_STONE_ACTION(1232), // v271 (v265 1143): uremote table, reads 1 4 as v265
    REMOTE_KINESIS_PSYCHIC_ENERGY_SHIELD_EFFECT(UNVERIFIED_OP.toInt()), // v265 1144; v265 1144 has no v271 remote case
    REMOTE_DRAGON_ACTION(1233), // v271 (v265 1145): ta-uremote, reads 4 4 4
    REMOTE_DRAGON_BREATH_EARTH_EFFECT(1235), // v271 (v265 1147): ta-uremote, reads 4 4 4 4 4 4
    REMOTE_RELEASE_RW_GRAB(1237), // v271 (v265 1148): remote user table, reads as v265
    REMOTE_RW_MULTI_CHARGE_CANCEL_REQUEST(1236), // v271 (v265 1149): remote table 0x1456c3c30, 1 n, n x 4 skill (between 1211 and 1213)
    REMOTE_SCOUTER_MAX_DAMAGE_UPDATE(1174),
    REMOTE_STIGMA_DELIVERY_RESPONSE(1239), // v271 (v265 1151): remote second table 0x1456c4eb0, 4 4 4
    REMOTE_SHOOT_OBJECT(1240), // v271 (v265 1152): remote table 0x1456c4f80
    REMOTE_UNK_729(UNVERIFIED_OP.toInt()), // v232 882
    REMOTE_UNK_800(UNVERIFIED_OP.toInt()), // v232 883
    REMOTE_UNK_801(UNVERIFIED_OP.toInt()), // v232 884
    REMOTE_UNK_802(UNVERIFIED_OP.toInt()), // v232 885
    // 272.1 remote user table 0x145bde8f0 case 0x4de -> 0x145c18ab0: 4 char id, 4 Sol Hecate skin id, kept on the
    // remote user (+0xb6e8) and read when that user's Sol Hecate spirit loads a move (0x1419590d0)
    REMOTE_SOL_HECATE_SKIN(1247),
    REMOTE_THROW_GRENADE(1250), // v271 (v265 1160): remote 0x1456a6f20; encoder matches (emulated, 53 bytes read)

    // CUserLocal::OnPacket        v223.1
    EMOTION(1251), // v271 (v265 1161): 4 4 1
    ANDROID_EMOTION(1262), // v271 (v265 1172): CUserLocal table, reads as v265
    EFFECT(1263), // v271 (v265 1173): local table case 1238 -> 0x145085370 (v271 type numbers, Effect.v271Type)
    TELEPORT(1265), // v271 (v265 1174): CUserLocal 0x1453a2f80; type != 0 reads 1 flag, 4 more after the position
    MESO_GIVE_SUCCEEDED(1267), // v265 1176
    MESO_GIVE_FAILED(UNVERIFIED_OP.toInt()), // v265 1177; v271 1177 is REMOTE_SHOW_UPGRADE_TOMB_EFFECT
    QUEST_RESULT(1269), // v271 (v265 1178): CUserLocal handler 0x1453a3220, result cases 8-26 read as v265
    NOTIFY_HP_DEC_BY_FIELD(1270), // v271 (v265 1179): local table, 4 as v265
    USER_PET_SKILL_CHANGED(UNVERIFIED_OP.toInt()), // v265 1180; v271 1180 is REMOTE_EFFECT
    UNK227_894(UNVERIFIED_OP.toInt()), // v232 897
    BALLOON_MSG(UNVERIFIED_OP.toInt()), // v265 1182; v271 1182 is REMOTE_RESET_TEMPORARY_STAT
    PLAY_EVENT_SOUND(1274), // v271 (v265 1183): local table, S as v265
    PLAY_MINIGAME_SOUND(1275), // v271 (v265 1184): local table, S as v265
    MAKER_RESULT(1276), // v271 (v265 1185): CUserLocal table, read sequence equal (20 reads)
    // blank
    OPEN_UI(1278), // v271 (v265 1187): CUserLocal 0x1453a84d0, 4 as v265; only UI 0x4fd reads more (a list with looks), not sent
    CLOSE_UI(1279), // v271 (v265 1188): CUserLocal table, reads as v265
    OPEN_UI_WITH_OPTION(1280), // v271 (v265 1189): CUserLocal 0x1453a8800, 4 ui 4 option 4 n x 4; GMS: skill window at Summon Familiars (3, 80011951)
    UI_WINDOW_POSITION(1283), // 272 0x145bdda50 -> 0x1458e5e90 table case 0x1458ef760: 4 UI id, 4 x, 4 y; moves that open window (0x141d7ac90) to x, y on a 1366x768 layout. GMS sends it right after OPEN_UI of the same id: 1331 354 41, 1562 221 318
    SET_DIRECTION_MODE(1285), // v271 (v265 1193): local 0x1453a96b0, 1
    SET_IN_GAME_DIRECTION_MODE(1286), // v271 (v265 1194): 0x1453a96f0, 1 mode 1 exit flag / mode != 0: 4 x 1, str
    SET_STAND_ALONE_MODE(1287), // v271 (v265 1195): CUserLocal 0x1453a9c00, 1 (run +67 from SET_DIRECTION_MODE)
    HIRE_TUTOR(1288), // v271 (v265 1196): CUserLocal table, reads as v265
    TUTOR_MSG(1289), // v271 (v265 1197): CUserLocal table, reads as v265
    HIRE_TUTOR_BY_ID(1290), // v265 1198
    SET_PARTNER(1291), // v265 1199
    UNK_831(UNVERIFIED_OP.toInt()), // v232 913
    SET_PARTNER_ACTION(1292), // v265 1200
    SET_PARTNER_FORCE_FLIP(1293), // v265 1201
    SWITCH_RP(UNVERIFIED_OP.toInt()), // v265 1183; v271 1183 is a remote user packet
    UNK208_879(UNVERIFIED_OP.toInt()), // v232 917
    MOD_COMBO_RESPONSE(1296), // v271 (v265 1204): CUserLocal table, 4 as v265 (Aran combo counter)
    INC_COMBO_RESPONSE_BY_COMBO_RECHARGE(1297), // v271 (v265 1205): CUserLocal table, 4 4 as v265
    OPEN_SKILL_GUIDE(1230),
    NOTICE_MSG(1299), // v271 (v265 1207): local 0x145470b60, S 1 1
    CHAT_MSG(1300), // v271 (v265 1208): 2 S
    SET_UTIL_DLG(1303), // v271 (v265 1211): local table, S 4 as v265
    UNK214_908(UNVERIFIED_OP.toInt()), // v232 924
    BUFFZONE_EFFECT(1304), // v265 1212
    TIME_BOMB_ATTACK(1305), // 272 0x1458f0c50 (272.2 0x1458f0d70): local-user case 1304 of 0x1458e5e90, reads 4 4 4 4 4 (skill, x, y, knock-back %, damage)
    EXPLOSION_ATTACK(1306), // v271 (v265 1214): CUserLocal table, reads as v265
    PASSIVE_MOVE(UNVERIFIED_OP.toInt()), // v265-era 1215; v271 1215 is REMOTE_STIGMA_DELIVERY_RESPONSE
    FOLLOW_CHARACTER_FAILED(1308), // v265 1216
    SET_NEXT_SHOOT_EX_JABLIN(UNVERIFIED_OP.toInt()), // v232 930
    GATHER_REQUEST_RESULT(1310), // v271 (v265 1218): CUserLocal table, 4 4
    UNK221_914(UNVERIFIED_OP.toInt()), // v232 932
    UNK221_915(UNVERIFIED_OP.toInt()), // v232 933
    UNK232_934(UNVERIFIED_OP.toInt()), // v232 934
    RUNE_STONE_USE_ACK(1314), // v271 (v265 1222): local table, between 1288 and BAG_ITEM_USE_RESULT 1290 (VM code in both)
    BAG_ITEM_USE_RESULT(1315), // v271 (v265 1223): CUserLocal table, reads as v265; 271.5 1290, 272 0x522 from the client
    RANDOM_TELEPORT_KEY(1316), // v265 1224; 271.5 1291, 272 0x523 from the client
    // blank
    IN_GAME_DIRECTION_EVENT(1318), // v271 (v265 1226): direction object reader 0x14385dd30; delay done -> In 301
    MEDAL_REISSUE_RESULT(1319), // v271 (v265 1227): CUserLocal table, reads as v265; 271.5 1294, 272 0x526 from the client
    DODGE_SKILL_READY(1321), // v271 (v265 1228): local table, between 1294/1296 (+67) with the same handler spacing; empty
    REMOVE_MICRO_BUFF_SKILL(1322), // v265 1229
    VIDEO_BY_SCRIPT(1323), // v271 (v265 1230): CUserLocal table, reads as v265
    VIDEO_WEB_BY_SCRIPT(1324), // v271: CUserLocal 0x14547c700, string + byte like VIDEO_BY_SCRIPT, plays a web page in the client player
    REWARD_MOB_LIST_RESULT(1325), // v271 (v265 1232): CUserLocal table, reads as v265
    INC_JUDGEMENT_STACK_RESPONSE(1326), // v271 (v265 1233): CUserLocal table, reads as v265
    INC_CHARM_BY_CASH_PR_MSG(1327), // v265 1234
    SET_BUFF_PROTECTOR(1328), // v271 (v265 1235): local table, 4 1
    INC_LARKNESS_RESPONSE(UNVERIFIED_OP.toInt()), // v265 1236; no v271 handler, the gauge rides on the Larkness stat
    DETONATE_BOMB(1329), // v271 (v265 1237): same body, 4 1
    AGGRO_RANK_INFO_NAME(1330), // v271 (v265 1238): user local table, 4 S
    DEATH_COUNT_INFO(1331), // v271 (v265 1239): user local table 0x145486890, 4
    DEATH_COUNT_INFO_2(1332), // v271 (v265 1240): user local table, 4 4
    DEATH_COUNT_SETUP(1333), // v271: user local 0x145486be0, 2 limit, 2 mode, 4 char id, 4 left
    UNK223_940(UNVERIFIED_OP.toInt()), // v232 954
    UNK223_941(UNVERIFIED_OP.toInt()), // v232 955
    SET_DRESS_CHANGED(1336), // v271 (v265 1244): CUserLocal table, 1 1
    SERVER_ACK_MOB_ZONE_STATE_CHANGE(1337), // v271 (v265 1245): user local table, 1
    // blank
    // blank
    RANDOM_EMOTION(1340), // v265 1248
    SET_FLIP_THE_COIN_ENABLED(1341), // v271 (v265 1249): CUserLocal table, reads as v265
    TRICK_OR_TREAT_RESULT(UNVERIFIED_OP.toInt()), // v232 962
    GIANT_PET_BUFF(1342), // v265 1250
    B2_BODY_RESULT(UNVERIFIED_OP.toInt()), // v265 1251; v271 1251 is MAKER_RESULT
    B2_BODY_RESULT_NEW(1344), // v271 (v265 1252): CUserLocal table, reads as v265
    SET_DEAD(1345), // v271 (v265 1253): user local table, 1 4
    OPEN_UI_DEAD(1347), // v271 (v265 1255): user local table 0x145488860
    EXPIRED_NOTICE(1348), // v265 1256
    DO_LOTTERY_UI(1349), // v271 (v265 1257): CUserLocal table, reads as v265
    ROULETTE_START(1350), // v265 1258
    SIT_TIME_CAPSULE(1284),
    SIT_DUMMY_PORTABLE_CHAIR(1352), // v271 (v265 1260): CUserLocal table, 4 4
    GO_MONSTER_FARM(UNVERIFIED_OP.toInt()), // v232 973
    MONSTER_LIFE_INVITE_ITEM_RESULT(UNVERIFIED_OP.toInt()), // v232 974
    PHOTO_GET_RESULT(UNVERIFIED_OP.toInt()), // v232 975
    TRAP_SEED_PLACED(1590), // v271: remote handler 0x14550b800, 4 area object id, 4 tick, 4 delay ms, 4 n, n x (4 x, 4 y); the owner's In 626
    TRAP_SEED_TRIGGERED(1591), // v271: remote handler 0x14550ba80, 4 area object id, 4 tick, 1, 4 n, n x 4 seed index; the owner's In 627
    AETHER_FORGE_ATTACK(1593), // 272 0x1459ef1f0: local-user case, 4 skill id; the client looks the skill up and attacks with it (271.5 1568)
    FINAL_ATTACK_REQUEST(1353), // 272 0x1458fd8b0: local-user table case 1352, reads 4 4 4 4 4 4 [4] as 271.5 0x1453b6510
    SET_GUN(1354), // 272 local-user case -> 0x1459d82a0: S S 4 4 B16 (v265 1262, +92 like its neighbours)
    SET_AMMO(1355), // 272 0x1459d84b0: 4 (v265 1263)
    CREATE_GUN(1356), // 272 0x1459d81f0: no body (v265 1264)
    CLEAR_GUN(1357), // 272 0x1459d8260: no body (v265 1265)
    RESULT_SHOOT_ATTACK_IN_FPS_MODE(1358), // v271 (v265 1266): CUserLocal table, reads as v265
    UNK209_949(UNVERIFIED_OP.toInt()), // v232 982
    MIRROR_DUNGEON_ENTER_FAIL(1360), // v265 1268 // CUserLocal 0x144ed23d0: byte reason (1-7), 3/4/6 add names
    MIRROR_DUNGEON_UNIT_CLEARED(1361), // v271 (v265 1269): local 0x14548b520; 0x144ed2690: byte reset, byte noEffect, int n, n x int room index
    REGISTER_MIRROR_DUNGEON_BOSS(1295), // 0x144ed2730: int n, n x int
    MIRROR_DUNGEON_RECORD(1363), // v271 (v265 1271): CUserLocal table; 0x144ed2750: clear window (seconds, best seconds, -, long EXP, int WP, str, int level cap)
    EPIC_DUNGEON_STAGE_UI(1364), // v271 (v265 1272): CUserLocal table 0x14548baa0, B36 as v265; CUserLocal 0x144ed2c20: 36-byte block (uiType, tooltip, -, stage, time?, mission?, missionMax, deaths?, maxDeaths)
    EPIC_DUNGEON_MISSION(1365), // v271 (v265 1273): 0x14548bba0; 0x144ed2d20: int mission count
    EPIC_DUNGEON_MORPH_RESULT(1366), // v271 (v265 1274): 0x14548bc20; 0x144ed2da0: no body; ends the Mitra morph request (In 1529)
    OPEN_URL(1367), // v271 (v265 1275): local 0x14548bcf0, 1 type, 1 has url, [S url opened in the browser]
    ZERO_COMBAT_RECOVERY(1301),
    MIRROR_STUDY_UI_OPEN(1302),
    SKILL_COOLTIME_REDUCE(1370), // v271 (v265 1278): local table, 4 1 4
    MIRROR_READING_UI_OPEN(1371), // v265 1279
    USER_CTRL_MOB_SKILL_Q_PUSH(UNVERIFIED_OP.toInt()), // v265 1280; v271 1280 is TIME_BOMB_ATTACK
    ZERO_LEVEL_UP_ALARM(1373), // v265 1281
    USER_CTRL_MOB_SKILL_Q_POP(1307),
    USER_CTRL_MOB_SKILL_FAIL(UNVERIFIED_OP.toInt()), // v232 995
    FORCE_SUMMONED_REMOVE(1376), // v265 1284
    USER_RESPAWN(1377), // v271 (v265 1285): local table, 4 4 as v265
    USER_CTRL_MOB_SKILL_FORCED_POP(1311),
    IS_UNIVERSE(1379), // v271 (v265 1287): CUserLocal table, reads as v265
    PORTAL_GROUP(1380), // v265 1288
    SET_MOVABLE(1381), // v271 (v265 1289): local table, 4 as v265
    USER_CTRL_MOB_SKILL_PUSH_COOL_TIME(1383), // v265 1291
    MOVE_PARTICLE_EFF(1384), // v271 (v265 1292): CUserLocal table, reads as v265
    DO_ACTIVE_EVENT_SKILL_BY_SCRIPT(UNVERIFIED_OP.toInt()), // v265 1293; v271 1293 is IN_GAME_DIRECTION_EVENT
    RUNE_STONE_SKILL_ACK(1387), // v271 (v265 1295): local table, reads 4 as v265
    RUNE_STONE_USE_END(1574), // 272 0x145a63ba0: 1 (always 1), 1 flag; a set flag clears the request lock at ctx+0x2550 the rune's end notice set; GMS sends it last after every rune, flag 1 when a Rune of Might leaves its potion
    RESET_RUNE_STONE_ACTION(1388), // v271 (v265 1296): local table, between 1361 and 1363
    MOVE_TO_CONTENTS_CANNOT_MIGRATE(1389), // v265 1297
    UNK_921(UNVERIFIED_OP.toInt()), // v232 1009
    PLAY_AMBIENT_SOUND(1390), // v265 1298
    STOP_AMBIENT_SOUND(1391), // v265 1299
    FLAME_WIZARD_ELEMENT_FLAME_SUMMON(UNVERIFIED_OP.toInt()), // v265 1301; v271 1301 is INC_CHARM_BY_CASH_PR_MSG
    CAMERA_MODE(1394), // v271 (v265 1302): local table, 1
    SPOTLIGHT_TO_CHARACTER(1395), // v271 (v265 1303): local table, 4 as v265
    BOSS_PARTY_CHECK_DONE(UNVERIFIED_OP.toInt()), // v232 1015
    FREE_LOOK_CHANGE_UI_OPEN(UNVERIFIED_OP.toInt()), // v265 1304; v271 1304 is AGGRO_RANK_INFO_NAME
    FREE_LOOK_CHANGE_SUCCESS(UNVERIFIED_OP.toInt()), // v265 1305; v271 1305 is DEATH_COUNT_INFO
    GRAY_BACKGROUND(UNVERIFIED_OP.toInt()), // v265 1306; v271 1306 is DEATH_COUNT_INFO_2
    GET_NPC_CURRENT_ACTION(1399), // v265 1307
    CAMERA_ROTATION(UNVERIFIED_OP.toInt()), // v265 1036; v271 1036 is TOSSED_BY_MOB_SKILL
    CAMERA_SWITCH(1403), // GMS 272.3 (the Home tutorial scenes): byte type, then for types with values
    // a zero byte and ints (FieldPacket.cameraSwitch); 1402 had no GMS packet. (v271 1376, v265 1311)
    NETWORK(UNVERIFIED_OP.toInt()), // v265 1312; 272.3's 1403 is CAMERA_SWITCH (GMS run)
    USER_SET_FIELD_FLOATING(1404), // v265 1313
    ADD_POPUP_SAY(1405), // v271 (v265 1314): local table, 4 4 S S 1 4 1 1 4 1
    REMOVE_POPUP_SAY(UNVERIFIED_OP.toInt()), // v265 1315; v271 1315 is SET_FLIP_THE_COIN_ENABLED
    JAGUAR_SKILL(UNVERIFIED_OP.toInt()), // v265 1316; v271 1316 is GIANT_PET_BUFF
    ACTION_LAYER_RELMOVE(1408), // v265 1318
    UNK_940(UNVERIFIED_OP.toInt()), // v232 1028
    SEND_CLIENT_RESOLUTION(1410), // v271 (v265 1320): local 0x1454a2b10, empty
    USER_BONUS_ATTACK_REQUEST(1411), // 272 0x145b5d880: skill, n, byte, int, int, n x (4 4), per-skill extras; the int is the triggering attack
    USER_RAND_AREA_ATTACK_REQUEST(1412), // v271 (v265 1322): local table, reads 4 4 4 4 4 4 as v265
    USER_EXTRA_ATTACK_REQUEST(1413), // v265 1323
    JAGUAR_ACTIVE(UNVERIFIED_OP.toInt()), // v265 1324; v271 1324 is ROULETTE_START
    COOLTIME_SET_MS(1416), // v271: GMS's cooldown packet (local, VM-protected handler): 4 n {4 skill, 4 ms, 4 (0 or a linked skill)}; GMS never sends 1646
    USER_RECIPE_COOLTIME_RESULT(1415), // v271 (v265 1325): local 0x1453aab30, 4 4
    SKILL_COOLTIME_SET_M(1417), // v271 (v265 1326): CUserLocal table position (+65, handler 0x145458800 is VM code like v265's), medium
    SKILL_COOLTIME_RESET(1419), // 272 0x145bdda50 (dispatcher): int skill id; GMS sends it right after COOLTIME_SET_MS 0 when a proc ends a cooldown
    SET_CARRY_REACTOR_INFO(1421), // v265 1330
    REACTOR_SKILL_USE_REQUEST(1422), // v265 1331
    OPEN_BATTLE_PVP_CHAMP_SELECT_UI(1423), // v265 1332
    BATTLE_PVP_ITEM_DROP_SOUND(1424), // v265 1333
    SET_MESO_COUNT_BY_SCRIPT(1425), // v265 1334
    PLANT_POT_CLICK_RESULT(1426), // v265 1335
    PLANT_POT_EFFECT(1362),
    UNK205_996(UNVERIFIED_OP.toInt()), // v232 1043
    DAMAGE(UNVERIFIED_OP.toInt()), // v265 1338; v271 1338 is EPIC_DUNGEON_STAGE_UI (DAMAGE is 1403 by the table)
    ROYAL_GUARD_ATTACK(1430), // v271 (v265 1339): local table, reads 1 as v265 (Mihile Royal Guard counter)
    DO_ACTIVE_PSYCHIC_AREA(UNVERIFIED_OP.toInt()), // v265 1340; v271 1340 is EPIC_DUNGEON_MORPH_RESULT
    ENTER_FIELD_PSYCHIC_INFO(1431), // v271 (v265 1341): CUserLocal table, reads as v265
    LEAVE_FIELD_PSYCHIC_INFO(1368),
    TOUCH_ME_STATE_RESULT(1369),
    FIELD_SCORE_UPDATE(UNVERIFIED_OP.toInt()), // v265 1344
    URSUS_REUSLT_UI_OPEN(UNVERIFIED_OP.toInt()), // v232 1051
    SET_NO_MORE_LIFE(1372),
    SOME_DECODE4(UNVERIFIED_OP.toInt()), // v232 1053
    UNK_881(UNVERIFIED_OP.toInt()), // v232 1054
    BONUS_ATTACK_DELAY_REQUEST(UNVERIFIED_OP.toInt()), // v271 1410 (and v265 1348) read 2 2 1, not a skill/delay list; delayed bonus attacks use USER_BONUS_ATTACK_REQUEST's delay int
    CREATE_AREA_DOT_INFO(1437), // v265 1349
    CREATE_MULTI_AREA_DOT_INFO(1438), // v271 CUserLocal 0x1454b78d0: indexed area rects; the client answers In 312
    UNK214_1038(UNVERIFIED_OP.toInt()), // v232 1057
    GROUP_CHAIR_INVITE(1439), // v271 (v265 1351): CUserLocal 0x1454b62b0, 4 as v265; v232 1058; v265 RE 0x144f001a0: int inviter; answers with in 463 USER_GROUP_CHAIR_INVITE_RESPONSE
    UNK200_969(UNVERIFIED_OP.toInt()), // v232 1059
    SET_SLOW_DOWN(1441), // v271 (v265 1353): CUserLocal table, reads as v265
    REGISTER_EXTRA_SKILL(1442), // v271 (v265 1354): local table, entry reader 0x1411b0c00 as v265
    RES_WARRIOR_LIFT_MOB_INFO(1443), // v265 1355
    USER_RENAME_RESULT(1382),
    USER_SWITCH_CHARACTER_RESULT(634), // v271 (v265 609): CWvsContext table, reads 1 4 1 S as v265
    DAMAGE_SKIN_SAVE_RESULT(635), // v271 (v265 610): context table, 1 1 1 as v265
    UNK_DATE_NAME_LIST_637(637), // 272 0x142f06080: 4 4 n x (4 S "dateXX" S "nameXX"); the same for every account
    MAPLE_PLANNER_UPDATE(638), // v271 (v265 613): CUserLocal dispatcher 0x14599f4f0 case 629 -> 0x142b1b080: 4 request, 4 result (0 = ok)
    UNK_GLOBALS_639(639), // 272 0x142d8af90: 4 4 4 1 4 4 into globals 0x149562cf0..d04 (read by stat code 0x1413240f0); 30 10 5 1 100 0 at login
    UNK_INTS_641(641), // 272 0x14292b950: signed ints (-300, -370, 300, 220 ...), the same for every account
    UNK203_987(UNVERIFIED_OP.toInt()), // v232 1065
    BURNING_RESULT(UNVERIFIED_OP.toInt()), // v232 1066
    UNK203_990(UNVERIFIED_OP.toInt()), // v232 1067
    SHOOT_OBJECT_CREATED(1451), // v271: GMS answers In 934 with 1, the request's leading int, skill, slv, n, n x object id (21 bytes for one)
    LIGHTNING_UNION_SUB_ATTACK(1452), // v271 (v265 1363): CUserLocal table, reads as v265
    GIANT_SHADOW_SPEAR_ATTACK(UNVERIFIED_OP.toInt()), // v265 1364; v271 1364 is PLAY_AMBIENT_SOUND
    UNK227_1069(UNVERIFIED_OP.toInt()), // v232 1071
    UNK227_1070(UNVERIFIED_OP.toInt()), // v232 1072
    UNK202_987(UNVERIFIED_OP.toInt()), // v232 1073
    UNK202_988(UNVERIFIED_OP.toInt()), // v232 1074
    TELEPORT_TO_PORTAL(1455), // 271.5 1429 (0x1454c7ff0: S portal name, 1); 272 0x5ae from the client
    GREATER_DARK_SERVANT_SWAP_RESULT(1456), // v271 (v265 1369): local 0x1454c8040, 4 4 4 4 1 1 (v265 4 4 1)
    SKILL_REQUEST_REQUEST(UNVERIFIED_OP.toInt()), // v232 1076
    ACE_IN_THE_HOLE_FINISHER(1457), // v271 (v265 1370): CUserLocal table, reads as v265
    TIDE_OF_BATTLE(1458), // v265 1371
    // blank
    UNK209_1046(UNVERIFIED_OP.toInt()), // v232 1080
    CADENA_VOID_STRIKE_REQUEST(1461), // 272 0x145a1bac0: local-user table case 1460, reads 4 4 as 271.5 0x1454cb270
    USER_WEATHER_EFFECT(1464), // v265 1377
    PINK_BEAN_DECREASE(1465), // v271 (v265 1378): user local table, as v265
    UNK203_1006(UNVERIFIED_OP.toInt()), // v232 1084
    UNK203_1007(UNVERIFIED_OP.toInt()), // v232 1085
    MEDAL_OBTAIN(UNVERIFIED_OP.toInt()), // v232 1086
    UNK203_1009(UNVERIFIED_OP.toInt()), // v232 1087
    VERTICAL_JUMP(UNVERIFIED_OP.toInt()), // v232 1088
    UNK203_1011(UNVERIFIED_OP.toInt()), // v232 1089
    UNK203_1012(UNVERIFIED_OP.toInt()), // v232 1090
    UNK203_1013(UNVERIFIED_OP.toInt()), // v232 1091
    UNK203_1014(UNVERIFIED_OP.toInt()), // v232 1092
    UNK203_1015(UNVERIFIED_OP.toInt()), // v232 1093
    UNK205_1046(UNVERIFIED_OP.toInt()), // v232 1094
    DISCOVERY_SKILL(UNVERIFIED_OP.toInt()), // v232 1095
    UNK203_1017(UNVERIFIED_OP.toInt()), // v232 1096
    UNK203_1018(UNVERIFIED_OP.toInt()), // v232 1097
    UNK214_1079(UNVERIFIED_OP.toInt()), // v232 1098
    UNK214_1080(UNVERIFIED_OP.toInt()), // v232 1099
    UNK220_1079(UNVERIFIED_OP.toInt()), // v232 1100
    STOP_KEY_DOWN_SKILL_REQUEST(UNVERIFIED_OP.toInt()), // v232 1101
    UNK218_1075(UNVERIFIED_OP.toInt()), // v232 1102
    UNK203_1022(UNVERIFIED_OP.toInt()), // v232 1103
    UNK227_1102(UNVERIFIED_OP.toInt()), // v232 1104
    UNK216_1082(UNVERIFIED_OP.toInt()), // v232 1105
    BLACK_MAGE_DEATHCOUNT_MAP_EFFECT(UNVERIFIED_OP.toInt()), // v232 1106
    UNK203_1024(UNVERIFIED_OP.toInt()), // v232 1107
    UNK209_1069(UNVERIFIED_OP.toInt()), // v232 1108
    UNK209_1070(UNVERIFIED_OP.toInt()), // v232 1109
    UNK209_1071(UNVERIFIED_OP.toInt()), // v232 1110
    UNK209_1072(UNVERIFIED_OP.toInt()), // v232 1111
    UNK209_1073(UNVERIFIED_OP.toInt()), // v232 1112
    UNK209_1074(UNVERIFIED_OP.toInt()), // v232 1113
    UNK209_1075(UNVERIFIED_OP.toInt()), // v232 1114
    USER_CONSUME_ITEM_COOLTIME(1493), // v271 (v265 1407): local 0x1454de290
    UNK209_1077(UNVERIFIED_OP.toInt()), // v232 1116
    UNK212_1091(UNVERIFIED_OP.toInt()), // v232 1117
    UNK212_1092(UNVERIFIED_OP.toInt()), // v232 1118
    URSUS_SURVIVORS_COUNTER(1496), // v271 (v265 1410): CUserLocal table, reads as v265
    UNK212_1094(UNVERIFIED_OP.toInt()), // v232 1120
    TRUE_NOBILITY_SHIELD(UNVERIFIED_OP.toInt()), // v232 1121
    UNK214_1100(UNVERIFIED_OP.toInt()), // v232 1122
    UNK214_1101(UNVERIFIED_OP.toInt()), // v232 1123
    UNK220_1102(UNVERIFIED_OP.toInt()), // v232 1124
    UNK218_1096(UNVERIFIED_OP.toInt()), // v232 1125
    UNK218_1097(UNVERIFIED_OP.toInt()), // v232 1126
    UNK218_1098(UNVERIFIED_OP.toInt()), // v232 1127
    UNK218_1099(UNVERIFIED_OP.toInt()), // v232 1128
    UNK218_1100(UNVERIFIED_OP.toInt()), // v232 1129
    UNK218_1101(UNVERIFIED_OP.toInt()), // v232 1130
    UNK218_1102(UNVERIFIED_OP.toInt()), // v232 1131
    UNK218_1103(UNVERIFIED_OP.toInt()), // v232 1132
    UNK218_1104(UNVERIFIED_OP.toInt()), // v232 1133
    UNK223_1120(UNVERIFIED_OP.toInt()), // v232 1134
    POOLMAKER(1511), // v271 (v265 1426): CUserLocal table, reads as v265
    UNK218_1106(UNVERIFIED_OP.toInt()), // v232 1136
    EGO_WEAPON(1513), // v271 (v265 1428): CUserLocal table, reads as v265
    ARTS_ASTRA_TRIGGER(1515), // 272 0x145a52580 (local-user table): 4 skill; only 400041087 counts: the client fires Arts: Astra if it has it off cooldown. GMS sends it when an Arts skill hits
    DEATH_BLESSING(1517), // 272 0x145a40d30: local-user table case 1516, reads 4 4 4 [4 4 4] as 271.5 0x1454eeb10
    DEATH_BLESSING_MATERIALISATION(1518), // v271 (v265 1434): local 0x145501950
    REMAIN_INCENSE_ACTIVATION(1520), // v271 (v265 1436): local 0x1454f2a80
    KAIN_STACK_OVER_TIME_SKILL_INCREASE_RESULT(1519), // 272 0x145a451e0 (local-user case 1518) -> 0x14072f500 -> 0x14072e800: 4 skill, 4 timer elapsed, 4 stack, 4 max, 4 interval, 1
    UNK223_1129(UNVERIFIED_OP.toInt()), // v232 1142
    UNK223_1130(UNVERIFIED_OP.toInt()), // v232 1143
    UNK223_1131(UNVERIFIED_OP.toInt()), // v232 1144
    UNK223_1132(UNVERIFIED_OP.toInt()), // v232 1145
    UNK227_1144(UNVERIFIED_OP.toInt()), // v232 1146
    UNK227_1145(UNVERIFIED_OP.toInt()), // v232 1147
    UNK227_1146(UNVERIFIED_OP.toInt()), // v232 1148
    UNK227_1147(UNVERIFIED_OP.toInt()), // v232 1149
    UNK227_1148(UNVERIFIED_OP.toInt()), // v232 1150
    UNK228_1159(UNVERIFIED_OP.toInt()), // v232 1151
    UNK228_1160(UNVERIFIED_OP.toInt()), // v232 1152
    UNK228_1161(UNVERIFIED_OP.toInt()), // v232 1153
    UNK228_1162(UNVERIFIED_OP.toInt()), // v232 1154
    UNK228_1163(UNVERIFIED_OP.toInt()), // v232 1155
    SUMMON_SEQUENCE_ATTACK_INSTRUCTIONS(UNVERIFIED_OP.toInt()), // v265 1452; no v271 case (v265 1450 -> 1508, 1453 -> 1509)
    UNK228_1165(UNVERIFIED_OP.toInt()), // v232 1157
    UNK228_1166(UNVERIFIED_OP.toInt()), // v232 1158
    UNK228_1168(UNVERIFIED_OP.toInt()), // v232 1160
    UNK228_1169(UNVERIFIED_OP.toInt()), // v232 1161
    UNK228_1170(UNVERIFIED_OP.toInt()), // v232 1162
    UNK228_1171(UNVERIFIED_OP.toInt()), // v232 1163
    UNK232_1164(UNVERIFIED_OP.toInt()), // v232 1164
    // blank
    // blank
    // blank
    // blank
    RANDOM_MESO_SACK_SUCCEED(UNVERIFIED_OP.toInt()), // v232 1168; *
    RANDOM_MESO_SACK_FAIL(UNVERIFIED_OP.toInt()), // v232 1169
    REGISTER_FADE_IN_OUT_ANIMATION(UNVERIFIED_OP.toInt()), // v232 1170
    UNK203_1028(UNVERIFIED_OP.toInt()), // v232 1171
    UNK203_1029(UNVERIFIED_OP.toInt()), // v232 1172
    UNK203_1030(UNVERIFIED_OP.toInt()), // v232 1173
    SET_CASH_SHOP_2(UNVERIFIED_OP.toInt()), // v232 1174
    EVENT_LEVELUP_CHECKPOINT(UNVERIFIED_OP.toInt()), // v232 1175
    UNK203_1033(UNVERIFIED_OP.toInt()), // v232 1176
    SHOW_QUEST_MESSENGER(UNVERIFIED_OP.toInt()), // v232 1177
    UNK203_1035(UNVERIFIED_OP.toInt()), // v232 1178
    UNK203_1036(UNVERIFIED_OP.toInt()), // v232 1179
    MOUNT_RESULT(UNVERIFIED_OP.toInt()), // v232 1180
    // v271 (v265 1537): 0x14551b500, no mask: B23 codex record, then B12 / B8 into the record's preset (byte +0x16);
    // read only once CharacterData F85 bit 1 created the record
    CODEX_UPDATE(1637), // v271 (v265 1537): local table (1536 -> 1607, 1538 -> 1609)
    FAMILIAR_ADD_RESULT(1638), // v271 (v265 1538): 0x14551b5d0, int n, n x B56 GW_Familiar (no key, no mask)
    // v271 (v265 1539): 0x14551b940, int n, n x 21 bytes: int owner, byte page (badge id / 4), 4 x int collected mask
    FAMILIAR_BADGE_ADD_RESULT(1639), // v271 (v265 1539): local table
    FAMILIAR_MODIFY_RESULT(1640), // reads as on 271.5 (Mystic Frontier type 15); the familiar window waits for it after a request
    JUMPSTART_CHARACTER_CREATE(UNVERIFIED_OP.toInt()), // v232 1185
    UNK203_1043(UNVERIFIED_OP.toInt()), // v232 1186
    UNK203_1044(UNVERIFIED_OP.toInt()), // v232 1187
    UNK203_1045(UNVERIFIED_OP.toInt()), // v232 1188
    GUARDIANS_BLESSING_RESULT(UNVERIFIED_OP.toInt()), // v232 1189
    UNK203_1047(UNVERIFIED_OP.toInt()), // v232 1190
    UNK203_1048(UNVERIFIED_OP.toInt()), // v232 1191
    UNK203_1049(UNVERIFIED_OP.toInt()), // v232 1192
    SET_CAMERA_ON_POSITION(UNVERIFIED_OP.toInt()), // v232 1193
    KANNA_SOUL_BOMB(UNVERIFIED_OP.toInt()), // v265 1550; v265 1542..1550 have no v271 local case
    CREATE_NAVIGATION(UNVERIFIED_OP.toInt()), // v232 1195
    UNK205_1089(UNVERIFIED_OP.toInt()), // v232 1196
    DISPLAY_LOCATION(UNVERIFIED_OP.toInt()), // v232 1197
    UNK203_1055(UNVERIFIED_OP.toInt()), // v232 1198
    RED_LEAF_INFO(1578),
    BOSS_INTRO_SKIP_BUTTON(1581), // 272 0x145a1fc10, local-user case 1580 of 0x1458e5e90 (272.1): 4 stage; 1 opens the Skip window 0x5e3 (0x142eebc20, its button sends In BOSS_INTRO_SKIP_REQUEST), 2 sets its button state (first press), 3 closes it (the skip)
    BOSS_PATTERN_TELEPORT(1582), // 272 0x145a5e8d0, local-user case 1581 of 0x1458e5e90: 4 pattern key, 4 (0 = a position follows), 4 x, 4 y; moves the user there and plays Mob/BossPattern/%s/%d/%03d/hit/%d
    UNK203_1057(UNVERIFIED_OP.toInt()), // v232 1200
    UNK203_1058(UNVERIFIED_OP.toInt()), // v232 1201
    UNK203_1059(UNVERIFIED_OP.toInt()), // v232 1202
    PUSH(UNVERIFIED_OP.toInt()), // v232 1203
    USER_BEAUTY_DATA_RESULT(1650), // v271 (v265 1557): CUserLocal table (keyed sub-readers not compared); v265 case 1557 -> keyed Beauty Album responses (0x142f45670)
    HARVEST_RESULT(1652), // v271 (v265 1559): CUserLocal table, reads as v265
    OPEN_EGG_HATCH(1585),
    MOD_HAYATO_COMBO(UNVERIFIED_OP.toInt()), // v265 1561; v265 1560..1562 have no v271 local case; v265 RE CUserLocal 1561 -> 0x144f71610: short combo, drives a gauge UI (between 1560 egg and 1563 sit)
    UNK203_1064(UNVERIFIED_OP.toInt()), // v232 1207
    HYPER_ROCK_PRICE_LIST(1587), // v271 CUserLocal 0x14550bc60: opens the Hyper Teleport Rock window (UI 0x652); 4 n, n x (4 minutes, 4, 4 mesos)
    HYPER_ROCK_BUY_RESULT(1588), // v271 CUserLocal 0x14550bd80: 1 ok, 4, 4 minutes; reads quest-ex 1953 "time" for the message
    SCREEN_NOTICE_PAIR(1589), // 272 0x145a66680 (272.1 1588): S, S; each non-empty one shown as a screen notice (0xffc898ff, 2000 ms), the second first; GMS sends the Trace of Darkness line with an empty second
    UNK203_1066(UNVERIFIED_OP.toInt()), // v232 1209
    UNK203_1067(UNVERIFIED_OP.toInt()), // v232 1210
    UNK203_1068(UNVERIFIED_OP.toInt()), // v232 1211
    UNK203_1069(UNVERIFIED_OP.toInt()), // v232 1212
    CHARACTER_DATA_LOG(1655), // v265 1568
    UNK_ANDROID_TEXTS_1655(1656), // 272 local-user dispatcher 0x145bdda50: android model texts (Aster AS37, Rhea RH621, Kat KT4917) and action names; the same for every account
    UNK_LOCAL_INT_1664(1665), // 272 0x145bdda50 -> 0x1458e5e90 table case 0x145a7ffb0: clears the id set at ctx+0x5c00, then 4 n, n x 4 id, and refreshes it; 0 at login, about 5 s after the field
    UNK_TIME_INT_1668(1669), // 272 0x145f93d20: FILETIME -> ctx+0x5ec8, 4 -> ctx+0x5ed0; 1900 + a random int on most logins, a 2026 time + 1 on the new character
    CHAT_POINT_MISSIONS(1670), // 272 local-user dispatcher 0x145bdda50: NPC favors that earn Chat Points (Cayne, Kenshin, Shingen, Alika, Gillie: "Earn 25 Chat Points each time you eliminate 300 monsters near your level"); the same for every account
    UNK203_1071(UNVERIFIED_OP.toInt()), // v232 1214
    UNK203_1072(UNVERIFIED_OP.toInt()), // v232 1215
    UNK203_1073(UNVERIFIED_OP.toInt()), // v232 1216
    UNK203_1074(UNVERIFIED_OP.toInt()), // v232 1217
    // empty op
    UNK203_1076(UNVERIFIED_OP.toInt()), // v232 1219
    UNK203_1077(UNVERIFIED_OP.toInt()), // v232 1221
    UNK203_1079(UNVERIFIED_OP.toInt()), // v232 1222
    UNK203_1078(UNVERIFIED_OP.toInt()), // v232 1223
    UNK203_1080(UNVERIFIED_OP.toInt()), // v232 1224
    UNK203_1081(UNVERIFIED_OP.toInt()), // v232 1225
    MONAD_REWARD(UNVERIFIED_OP.toInt()), // v232 1226
    // empty op
    UNK203_1083(UNVERIFIED_OP.toInt()), // v232 1228
    UNK203_1085(UNVERIFIED_OP.toInt()), // v232 1229
    UNK212_1155(UNVERIFIED_OP.toInt()), // v232 1230
    UNK221_1184(UNVERIFIED_OP.toInt()), // v232 1231
    UNK227_1216(UNVERIFIED_OP.toInt()), // v232 1232
    UNK227_1217(UNVERIFIED_OP.toInt()), // v232 1233
    SKILL_COOLTIME_SET(1676), // v271 (v265 1586): CUserLocal 0x145458560, 4 n {4 skill, 4 seconds} (client x1000)

    // CSummonedPool::OnPacket      v223.1
    SUMMONED_CREATED(1678), // v271 (v265 1588): CSummonedPool 0x1441febc0; Init 0x14413ac20 (see Summoned.summonedCreated)
    SUMMONED_REMOVED(1689), // v271 (v265 1599): CSummonedPool 0x1441febc0 case 0x1442012d0, reads 1
    SUMMONED_MOVE(1690), // v271 (v265 1600): CSummonedPool 0x1441febc0 case 0x144200350, path
    SUMMONED_ATTACK(1691), // 272 0x1445df290: an int hit action after each mob id (was a byte), a byte more for Lethe's vassals (0x141200ca0)
    SUMMONED_ATTACK_PVP(1692), // v271 (v265 1602): CSummonedPool 0x1441febc0 case 0x144201b80
    SUMMONED_SET_REFERENCE(1693), // v271 (v265 1603): CSummonedPool 0x1441febc0 case 0x144201c00
    SUMMONED_SKILL(1694), // v271 (v265 1604): CSummonedPool 0x1441febc0 case 0x144201560, reads as v265
    // blank
    SUMMONED_SKILL_PVP(1696), // v271 (v265 1606): CSummonedPool 0x1441febc0 case 0x144201bc0
    SUMMONED_UPDATE_HP_TAG(1697), // v271 (v265 1607): CSummonedPool 0x1441febc0 case 0x1442015e0, 4
    SUMMONED_ATTACK_DONE(1698), // v271 (v265 1608): CSummonedPool 0x1441febc0 case 0x144201620
    SUMMONED_SET_RESIST(1699), // v271 (v265 1609): CSummonedPool 0x1441febc0 case 0x144201660, 1
    SUMMONED_ACTION_CHANGE(1700), // v271 (v265 1610): CSummonedPool 0x1441febc0 case 0x1442016a0, 1
    SUMMONED_ASSIST_ATTACK_REQUEST(1701), // v271 (v265 1611): CSummonedPool 0x1441febc0 case 0x1442016e0
    SUMMONED_SUMMON_ATTACK_ACTIVE(1702), // v271 (v265 1612): CSummonedPool 0x1441febc0 case 0x144201740, 1
    SUMMONED_BEHOLDER_REVENGE_ATTACK(1704), // v271 (v265 1614): CSummonedPool 0x1441febc0 case 0x144201800, 4 n {4 mob}
    SUMMONED_DO_ATTACK_REQUEST(1705), // v271 (v265 1615): CSummonedPool 0x1441febc0 case 0x144201860, 4 1
    SUMMONED_STATE_CHANGED(1706), // 272: 271.5 number + 29 as EFFECT and UPGRADE_STAGE; v271 (v265 1616): CSummonedPool 0x1441febc0 case 0x1442018c0
    SUMMONED_SET_NEW_POSITION(1707), // 272: 271.5 number + 29 as EFFECT and UPGRADE_STAGE; v271 (v265 1617): CSummonedPool 0x1441febc0 case 0x144201900, 4 4
    SUMMONED_REPOSITION_SUMMON(1708), // 272: 271.5 number + 29 as EFFECT and UPGRADE_STAGE; v271 (v265 1618): CSummonedPool 0x1441febc0 case 0x144201940, 4 4 4 4
    SUMMONED_ASSIST_SPECIAL_ATTACK_REQUEST(1709), // 272: 271.5 number + 29 as EFFECT and UPGRADE_STAGE; v271 (v265 1619): CSummonedPool 0x1441febc0 case 0x144201980, reads only 4 skill (v265 had 1 4 4 more)
    SUMMONED_EFFECT(1711), // 272: GMS sends the Elder Crystal's effect here: type 2 after each charge, 3 + int 0 at the form change, 4 + skill + byte; v271 (v265 1620): CSummonedPool 0x1441febc0 case 0x144201a00; 1680 is a new no-payload case
    SUMMONED_SUMMON_USE_SPECIFIED_SKILL(1712), // 272: between EFFECT and UPGRADE_STAGE as on 271.5; v271 (v265 1621): CSummonedPool 0x1441febc0 case 0x144201a40, 4 4 1
    SUMMONED_UPGRADE_STAGE(1713), // 272: GMS sends the Elder Crystal's 4 type, 4 charge, 4 state on 1712 before each EFFECT 2, type 3 bare after a crystal skill; v271 (v265 1622): CSummonedPool 0x1441febc0 case 0x144201a80
    SUMMONED_SEQUENCE_ATTACK(1714), // 272 0x1445e8520 (export 1713, case 0x6b1 of 0x144673450): owner id, summon object id, 4 type (1 start, 2 end), 4 skill, 4 level; True Arachnid Reflection's attack mode
    SUMMONED_UNK1065(UNVERIFIED_OP.toInt()), // v232 1260
    SUMMONED_UNK228_1268(UNVERIFIED_OP.toInt()), // v232 1261
    SUMMONED_GRAVITY_CRUSH_DAMAGE(UNVERIFIED_OP.toInt()), // v232 1262
    SUMMONED_GRAVITY_CRUSH_MAX_DAMAGE(UNVERIFIED_OP.toInt()), // v265 1624; v271 table tail (1684-1688) not matched, not sent
    SUMMONED_JETT_SUMMON(UNVERIFIED_OP.toInt()), // v232 1264
    SUMMONED_SPIRIT_DOMAIN_STATE(UNVERIFIED_OP.toInt()), // v265 1630; no v271 case found, not sent
    SUMMONED_VASSAL_EMPOWER(1718), // 272 0x1455c7cb0: owner id, summon object id, then (byte applied, int ms) for the Spur speed-up and (byte applied, int ms) for the Oath Incarnate aura; a pair with byte 0 does nothing (Lethe: Spur 5000, Majeure 8000, Eye of Eternity 10000 and byte 0 on each of its attacks)
    SUMMONED_VASSAL_TARGET(1719), // v272, new: owner id, summon object id, int mob object id (Lethe: Proscribe names the mob for every vassal, Sally sends 0)
    SUMMONED_HIT(1721), // v271 (v265 1631): CSummonedPool 0x1441febc0 case 0x1442015a0, 1 4 4 1 as v265

    // CMobPool::OnPacket      v223.1
    MOB_ENTER_FIELD(1722), // v271 (v265 1632): handler 0x143cabf70: new string after the first byte; init 0x143b75e90 one int fewer near the end; MobStat sent empty
    MOB_LEAVE_FIELD(1733), // v271 (v265 1643): handler 0x143cac810, three ints (v265 two) for death types 0, 1, 5-11
    MOB_CHANGE_CONTROLLER(1734), // v271 (v265 1644): handler 0x143cac900 -> 0x143cacff0 reads as v265 (no new string); init as MOB_ENTER_FIELD
    MOB_SET_AFTER_ATTACK(1735), // v271 (v265 1645): CMobPool stub 13 0x143cac980, 4 2 4 4 1 as v265
    MOB_BLOCK_ATTACK(UNVERIFIED_OP.toInt()), // v232 1271
    MOB_EFFECT_BY_SKILL(1738), // 272 0x1440dda00: 4 n, n x (4 mob, 4 skill, 1 has pos, [4 x, 4 y], 4 char); GMS sends it for each mob Illium's Resonance touches
    MOB_UNK212_1195(UNVERIFIED_OP.toInt()), // v232 1274
    MOB_UNK218_1214(UNVERIFIED_OP.toInt()), // v232 1275
    // CrcKeyChanged (below)

    // CMobPool::OnMobPacket      v223.1
    MOB_MOVE(1741), // v271 (v265 1651): per-mob router 0x143cad580 (1709..1845) case 0 -> 0x143bb2740, reads as v265 (22 + path 0x143cde610)
    MOB_CTRL_ACK(1752), // v271 (v265 1662): 0x143bb3560, 2 1 4 4 2 4 4 1 as v265
    MOB_STAT_SET(1754), // v271 (v265 1664): mob router 0x143bb3980; MobStat bits renumbered (V271MobStat), body after the stats as v265
    MOB_STAT_RESET(1755), // v271 (v265 1665): mob router 0x143bb3a00; mask renumbered (V271MobStat), body as v265
    MOB_SUSPEND_RESET(1756), // v271 (v265 1666): mob router 0x143bb3b30, 1
    MOB_AFFECTED(1757), // v271 (v265 1667): mob router 0x143bb4180, 4 2 1 4 as v265
    MOB_DAMAGED(1758), // v271 (v265 1668): 0x143bb4280, 1 8 [8 8] as v265
    MOB_DAMAGED_BY_SKILL(1759), // v271 (v265 1669): mob router 0x143bb4370, as v265
    MOB_SPECIAL_EFFECT_BY_SKILL(1761), // v271 (v265 1671): mob router 0x143bb4c30, 4 4 2 as v265
    MOB_CRC_KEY_CHANGED(UNVERIFIED_OP.toInt()), // v232 1288
    MOB_CRC_DATA_REQUEST(1763), // v271 (v265 1673): mob router 0x143bbb3b0, no payload
    MOB_HP_INDICATOR(1764), // v271 (v265 1674): 0x143bb5c50, 4 1 1 (one byte more)
    MOB_CATCH_EFFECT(1765), // v271 (v265 1675): mob router 0x143bb4a90, 1 1
    MOB_STEAL_EFFECT(1766), // v271 (v265 1676): mob router 0x143bb4af0, 4
    MOB_EFFECT_BY_ITEM(1767), // v271 (v265 1677): mob router 0x143bb4be0, 4 1
    MOB_SPEAKING(1768), // v271 (v265 1678): mob router 0x143bb6330, 4 4
    MOB_SKILL_DELAY(1770), // v271 (v265 1680): mob router 0x143bb63d0, 4 4 4 4 4 n x rect; GMS 1738 = 28 bytes, answered by In 1323
    ESCORT_FULL_PATH(1771), // v271 (v265 1681): mob router 0x143bb6440, as v265
    ESCORT_STOP_END_PERMISSION(1772), // v271 (v265 1682): mob router 0x143c11990, no payload
    ESCORT_STOP_BY_SCRIPT(1773), // v271 (v265 1683): mob router 0x143c11a10, no payload
    ESCORT_STOP_SAY(1774), // v271 (v265 1684): mob router 0x143c11aa0, 4 4 1 1 [S 4]
    ESCORT_RETURN_BEFORE(1775), // v271 (v265 1685): mob router 0x143c11cd0, [4]
    MOB_NEXT_ATTACK(1776), // v271 (v265 1686): mob router 0x143c121c0, 4
    MOB_FORCE_ATTACK(1777), // v271 mob router 0x143c12320: 4 (> 0), 4 attack index, 4 (read for index 7); GMS: the Black Mage phase 2 attack 0 [1, 0, 0]
    MOB_UNK204_1151(UNVERIFIED_OP.toInt()), // v232 1303
    MOB_UNK204_1152(UNVERIFIED_OP.toInt()), // v232 1304
    MOB_UNK204_1153(UNVERIFIED_OP.toInt()), // v232 1305
    MOB_TELEPORT_REQUEST(1780), // v271 (v265 1690): mob router 0x143c11e90, as v265
    MOB_FORCED_ACTION(1783), // v271 mob router 0x143bb69b0: 4 action (plays 30 + it), 1 force (0: skipped while the mob is busy); GMS: the Black Mage's field skill actions
    MOB_SKILL_ACTION(1784), // v271 mob router stub 0x143cad99e -> 0x143bb6a00: 4 mob, 4 action - 1 (client action = 30 + it: skill1..), byte with hit (also runs the skill's hit on the targets), byte flag (mob +0x1118); GMS: Arkarium's Screen Crack [10, 1, 0] with ARKARIUM_SCREEN_CRACK type 2
    MOB_ATTACK_ACTION(1782), // v271 mob router 0x143bb6960: 4 attack index, 1; plays that attack's action (GMS: after each MOB_SKILL_DELAY)
    MOB_FORCED_SKILL_ACTION(1787), // v271 (v265 1697): mob router 0x143bbb470, 4
    MOB_BIND_REGISTER(1789), // v271 (v265 1699): mob router 0x143bb8730, 1 + 5-int records as v265
    UNK_USER_SKILL_1789(1790), // 272 0x143fd9f10: 4 object id, 4, 4 skill id (80004114), 4, 4 another character's id, 4; sent in groups in the Lethe on GMS
    MOB_UNK205_1194(UNVERIFIED_OP.toInt()), // v232 1309
    MOB_UNK214_1238(UNVERIFIED_OP.toInt()), // v232 1310
    MOB_UNK205_1195(UNVERIFIED_OP.toInt()), // v232 1311
    MOB_UNK228_1319(UNVERIFIED_OP.toInt()), // v232 1312
    MOB_TIME_RESIST(UNVERIFIED_OP.toInt()), // v232 1313
    MOB_ON_EKILL_DAMAGE(1791), // v271 (v265 1701): mob router 0x143bb8bd0, no payload
    MOB_ATTACK_BLOCK(1792), // v271 (v265 1702): mob router 0x143bb8c10, 4 n {4}
    MOB_ATTACK_PRIORITY(1793), // v271 (v265 1703): mob router 0x143bb8d70, as v265
    MOB_ATTACK_TIME_INFO(1794), // v271 (v265 1704): mob router 0x143bb9050, as v265
    MOB_DAMAGE_SHARE_INFO_TO_LOCAL(1795), // v271 (v265 1705): mob router 0x143c2d830
    MOB_DAMAGE_SHARE_INFO_TO_REMOTE(1796), // v271 (v265 1706): mob router 0x143c2d8c0
    MOB_BREAK_DOWN_TIME_ZONE_TIME_OUT(1797), // v271 (v265 1707): mob router 0x143c2d920, no payload
    MOB_MOVE_AREA_SET(1798), // v271 (v265 1708): mob router 0x143bb9220, 4
    MOB_DO_SKILL_BY_HIT(1799), // v271 (v265 1709): mob router 0x143c36e10, 4 4
    MOB_CASTING_BAR_SKILL(1800), // v271 (v265 1710): mob router 0x143bb9260, as v265
    MOB_FLY_TARGET(1801), // v271 (v265 1711): mob router 0x143c36fb0, 4 4
    MOB_BOUNCE_ATTACK_SKILL(1802), // v271 (v265 1712): mob router 0x143bb9ff0, as v265
    MOB_AREA_INSTALL_BY_HIT(1803), // v271 (v265 1713): mob router 0x143bba060, 4 4
    MOB_LTRB_DAMAGE_SKILL(1804), // v271 (v265 1714): mob router 0x143bba5e0
    MOB_SUMMON_SUB_BODY(1805), // v271 (v265 1715): mob router 0x143bba890, 4 4
    MOB_LASER_CONTROL(1806), // v271 (v265 1716): mob router 0x143bbac80, 4 4 1
    UNK205_1213(UNVERIFIED_OP.toInt()), // v232 1330
    UNK205_1214(UNVERIFIED_OP.toInt()), // v232 1331
    UNK205_1215(UNVERIFIED_OP.toInt()), // v232 1332
    MOB_SCALE(1811), // v271 (v265 1720): mob router 0x143c36040, 4
    UNK205_1217(UNVERIFIED_OP.toInt()), // v232 1334
    HIT_BLEND_EFFECT(UNVERIFIED_OP.toInt()), // v232 1335
    MOB_PART_HIT(1813), // v271 mob router: CMob vtable +0x158 (base empty 0x143c45420; body-part mobs 0x143ff53c0): str part name -> that part (map at +0x15d8) steps to its next damage frame (0x140f2ef80/0x140f2ef10). GMS: Zakum body "box_body" / arms "R_Arm_00N_bound" on every hit
    MOB_FORCE_CHASE(1814), // v271 (v265 1723): mob router 0x143bbaf00, 1
    UNK218_1275(UNVERIFIED_OP.toInt()), // v232 1337
    MOB_HANG_OVER_REQUEST(1816), // v271 (v265 1725): mob router 0x143bbb0f0, 1
    MOB_HANG_OVER_RELEASE_REQUEST(1817), // v271 (v265 1726): mob router 0x143bbb150, 1
    MOB_DEAD_FPS_MODE(1818), // v271 (v265 1727): mob router 0x143bbb1b0, 4
    MOB_AIR_HIT(1819), // v271 (v265 1728): mob router 0x143bbb1e0, 2 2
    MOB_DEMIAN_DELAYED_ATTACK_CREATE(1820), // v271 (v265 1729): mob router 0x143c46860, as v265
    MOB_REGISTER_REL_MOB_ZONE(1821), // v271 (v265 1730): mob router 0x143c28240, 4 4
    MOB_UNREGISTER_REL_MOB_ZONE(1822), // v271 (v265 1731): mob router 0x143c28440, 4 4
    MOB_NEXT_TARGET_FROM_SVR(1850), // v271 (v265 1757): mob router 0x143c58120, 4 char id -> CMob+0x1384 (target); GMS: (mob, controller) right before each control grant, (mob, 0) for every controlled mob when leaving the map
    MOB_LAST_HIT_INFO(1865), // v271 mob router 0x143bbef10: 4 char, 4 -> CMob+0x14b0/+0x14b4 (stored only); GMS sends (mob, killer, 3000) on every kill, before the control release and MOB_LEAVE_FIELD
    MOB_FREEZE_EFFECT(1860), // v271 (v265 1767): mob router 0x143c484e0, 4
    MOB_BURNED_INFO_REMOVE(1824), // v271 (v265 1733): mob router 0x143c485d0, 4 n {4}; v265 RE mob router -> 0x1436412c0: int n, n x int (erases MobStat+0x770 entries with that key)
    MOB_SPECIAL_SELECTED_EFFECT_BY_SKILL(1825), // v271 (v265 1734): mob router 0x143c486d0, 4 4 4 4; v265 RE 0x1436413d0: int skill, int chr, int, int (stored on the mob)
    MOB_UNK213_214_1274(UNVERIFIED_OP.toInt()), // v232 1348
    MOB_UNK213_214_1275(UNVERIFIED_OP.toInt()), // v232 1349
    MOB_UNK213_214_1276(UNVERIFIED_OP.toInt()), // v232 1350
    MOB_UNK213_214_1277(UNVERIFIED_OP.toInt()), // v232 1351
    MOB_UNK213_214_1278(UNVERIFIED_OP.toInt()), // v232 1352
    MOB_STATUS_EFFECT_BY_SKILL(1831), // v271 (v265 1740): mob router 0x143c12950, 4 4; v265 RE 0x14360b200: int skill (0x141078180: 152100012 Umbral Brand + 3 others), int chrId
    MOB_UNK218_1292(UNVERIFIED_OP.toInt()), // v232 1354
    MOB_UNK213_214_1280(UNVERIFIED_OP.toInt()), // v232 1355
    MOB_UNK213_214_1281(UNVERIFIED_OP.toInt()), // v232 1356
    MOB_UNK213_214_1282(UNVERIFIED_OP.toInt()), // v232 1357
    MOB_UNK213_214_1283(UNVERIFIED_OP.toInt()), // v232 1358
    MOB_UNK213_214_1284(UNVERIFIED_OP.toInt()), // v232 1359
    MOB_UNK214_1285(UNVERIFIED_OP.toInt()), // v232 1360
    MOB_UNK213_214_1286(UNVERIFIED_OP.toInt()), // v232 1361
    MOB_UNK213_214_1288(UNVERIFIED_OP.toInt()), // v232 1362
    MOB_UNK213_214_1289(UNVERIFIED_OP.toInt()), // v232 1363
    MOB_UNK213_214_1290(UNVERIFIED_OP.toInt()), // v232 1364
    MOB_UNK213_214_1291(UNVERIFIED_OP.toInt()), // v232 1365
    // blank
    MOB_UNK218_1306(UNVERIFIED_OP.toInt()), // v232 1367
    MOB_UNK218_1307(UNVERIFIED_OP.toInt()), // v232 1353
    MOB_UNK218_1308(UNVERIFIED_OP.toInt()), // v232 1354
    MOB_UNK213_214_1293(UNVERIFIED_OP.toInt()), // v232 1355
    MOB_UNK218_1310(UNVERIFIED_OP.toInt()), // v232 1356
    MOB_UNK218_1311(UNVERIFIED_OP.toInt()), // v232 1372
    MOB_UNK223_1338(UNVERIFIED_OP.toInt()), // v232 1373
    MOB_UNK223_1339(UNVERIFIED_OP.toInt()), // v232 1374
    MOB_UNK213_214_1294(UNVERIFIED_OP.toInt()), // v232 1375
    MOB_UNK213_214_1295(UNVERIFIED_OP.toInt()), // v232 1376
    MOB_UNK213_214_1296(UNVERIFIED_OP.toInt()), // v232 1377
    // blank
    MOB_UNK213_214_1298(UNVERIFIED_OP.toInt()), // v232 1379
    MOB_UNK213_214_1299(UNVERIFIED_OP.toInt()), // v232 1380
    MOB_ATTACKED_BY_MOB(1881), // v271 (v265 1783): mob router 0x143bb5e00, as v265; 271.5 1845, 272 0x758 from the client
    MOB_UNK213_214_1301(UNVERIFIED_OP.toInt()), // v232 1382; *

    // CNpcPool::OnPacket      v223.1
    NPC_ENTER_FIELD(1883), // v271 (v265 1785): 4 objid, 4 template, CNpc::Init 0x143d6a8b0 reads as v265; an objid the client already has: 4 only
    NPC_LEAVE_FIELD(1884), // v271 (v265 1786): 4
    NPC_ENTER_FIELD_FOR_QUICK_MOVE(UNVERIFIED_OP.toInt()), // v232 1386
    NPC_CHANGE_CONTROLLER(1885), // v271 (v265 1787): 1 4, then 4 template + Init only for an objid the client doesn't have (on)
    NPC_UNK232_1388(UNVERIFIED_OP.toInt()), // v232 1388
    NPC_UNK232_1389(UNVERIFIED_OP.toInt()), // v232 1389
    NPC_UNK232_1390(UNVERIFIED_OP.toInt()), // v232 1390

    // CNpcPool::OnNpcPacket      v223.1
    NPC_MOVE(1889), // v271 (v265 1791): NPC router 0x143dabc40 (base 1847, same 28 cases as v265)
    NPC_UPDATE_LIMITED_INFO(1890), // 272 NPC router 0x1441dcfc0 (1889-1908, v265 1791-1810 +98): 1
    NPC_SET_QUIZ_SCORE(1891), // 272 NPC router: no body
    NPC_SET_QUIZ_SCORE_ANI(1892), // 272 NPC router: 1 1 1
    NPC_SET_FORCE_MOVE(1893), // v271 (v265 1795): NPC router 0x143dabc40 (base 1847, same 28 cases as v265)
    NPC_SET_FORCE_FLIP(1894), // v271 (v265 1796): NPC router 0x143dabc40 (base 1847, same 28 cases as v265)
    NPC_SET_EMOTION(1895), // 272 NPC router: 4 4 1
    NPC_SET_CHARACTER_BASE_ACTION(1896), // 272 NPC router: S 4 1
    NPC_VIEW_OR_HIDE(1897), // 272 NPC router 0x1441a9000: 1 1 (v265 1799)
    NPC_PRESENT_ITEM_SET(1898), // 272 NPC router: 4 4
    NPC_PRESENT_TIME_SET(1899), // 272 NPC router: 1 4
    NPC_RESET_SPECIAL_ACTION(1901), // v271 (v265 1802) NPC router 0x143d763e0: 4 object id
    NPC_SET_ALPHA(1905), // v271.5: 4 object id, 4 alpha, 4 fade ms; GMS fades the story NPCs in and out with it
    NPC_LOCAL_NPC_REPEAT_EFFECT(1902), // v271 (v265 1804): NPC router 0x143d77d80 (+62), reads S as v265
    NPC_SET_NOTICE_BOARD_INFO(1903), // 272 NPC router 0x1441a92e0: 4 4 (v265 1805)
    NPC_UNK200_1222(UNVERIFIED_OP.toInt()), // v232 1405
    NPC_UNK200_1223(UNVERIFIED_OP.toInt()), // v232 1406
    NPC_UNK200_1224(UNVERIFIED_OP.toInt()), // v232 1407
    NPC_UNK209_1299(UNVERIFIED_OP.toInt()), // v232 1408
    NPC_SET_SPECIAL_ACTIONS(1907), // 272 0x1441db500 case 0x772: 1 flag, 4 count, count x (S action, 4 ms)
    NPC_SET_SPECIAL_ACTION(1908), // v271 (v265 1810): NPC router 0x143dabc40 (base 1847, same 28 cases as v265)


    //TODO Not updated to NEO yet

    // CField_MomentSwimArea::OnPacket
    MOMENT_SWIM_AREA_SET_WATER_LEVEL(2056),

    // CUnk::OnPacket
    UNK203_1246(UNVERIFIED_OP.toInt()), // v232 1395
    UNK203_1247(UNVERIFIED_OP.toInt()), // v232 1396
    UNK203_1248(UNVERIFIED_OP.toInt()), // v232 1397
    UNK203_1249(UNVERIFIED_OP.toInt()), // v232 1398
    UNK203_1250(UNVERIFIED_OP.toInt()), // v232 1399
    //TODO Not updated to NEO yet


    // CDropPool::OnPacket      v223.1
    DROP_ENTER_FIELD(1916), // v271 (v265 1818): handler 0x1433ab9e0 reads as v265 (49 reads)
    DROP_LEAVE_FIELD(1918), // v271 (v265 1820): 0x1433b10f0, as v265 except type 4's delay is an int

    // CMessageBoxPool::OnPacket      v223.1
    CREATE_MESSAGE_BOX_FAILED(1855), // 271.5 1821, 272 0x73e from the client
    MESSAGE_BOX_ENTER_FIELD(1856), // 271.5 1822, 272 0x73f from the client
    MESSAGE_BOX_LEAVE_FIELD(1857), // 271.5 1823, 272 0x740 from the client

    // CAffectedAreaPool::OnPacket      v223.1
    AFFECTED_AREA_CREATED(1922), // v271 (v265 1824): area pool 0x141655ed0 -> 0x141662db0; one int fewer after the element
    INSTALLED_AREA_FIRE(1923), // v271 (v265 1825): area pool -> 0x14167a520, as v265
    AFFECTED_AREA_REMOVED(1924), // v271 (v265 1826): area pool -> 0x141664b90, 4 4 4 as v265

    // CTownPortalPool::OnPacket      v223.1
    TOWN_PORTAL_CREATED(1925), // v271 (v265 1827): town portal pool 0x144275910; v223.1 numbering; v271 1827 is in the mob router (MOB_REQUEST_RESULT); 271.5 1889, 272 0x784 from the client
    TOWN_PORTAL_REMOVED(1926), // v271 (v265 1828): town portal pool 0x144275910 (1889..1890)
    // v271 mob router 0x143cad580 case 1827 -> CMob vtable +0x178 (0x141fd3bc0): 4 mob, 4 subtype (raw), by subtype;
    // 0x0e (0x141fd9050) starts a pattern: 4, 4 run id, 4 pattern id, 8, 4, then the runner's start data
    MOB_REQUEST_RESULT(1861), // v271: mob router 0x143cad580 case 1827 -> CMob vtable +0x178: 4 mob, 4 subtype; 271.5 1827, 272 0x744 from the client

    // CRandomPortalPool::OnPacket      v223.1
    RANDOM_PORTAL_CREATED(1927), // v265 1829; v271 router 0x144278b80 (base 0x763)
    RANDOM_PORTAL_TRY_ENTER_REQUEST(1928), // v265 1830
    RANDOM_PORTAL_REMOVED(1929), // v271 (v265 1831): router 0x144278b80 (base 0x763)

    // COpenGatePool::OnPacket      v223.1
    OPEN_GATE_CREATED(1930), // v271 (v265 1832): open-gate pool 0x143e0e760 (1894..1897)
    OPEN_GATE_CLOSE(1931), // v271 (v265 1833): open-gate pool 0x143e0e760 (1894..1897)
    OPEN_GATE_REMOVED(1933), // v271 (v265 1835): open-gate pool 0x143e0e760 (1894..1897)

    // CReactorPool::OnPacket      v223.1
    REACTOR_CHANGE_STATE(1934), // v271 (v265 1836): reactor pool 0x143ed3b50 (+62) idx 0, 4 1 2 2 2 1 4 4 as v265
    REACTOR_IDK(UNVERIFIED_OP.toInt()), // v232 1435
    REACTOR_ENTER_FIELD(1946), // v271 (v265 1848): reactor pool idx 12, as v265
    REACTOR_RESET_STATE(1947), // v271 (v265 1849): reactor pool idx 13, 4 1 as v265
    REACTOR_OWNER_INFO(1948), // v271 (v265 1850): reactor pool idx 14, 4 4 as v265
    REACTOR_REMOVE(1949), // v271 (v265 1851): reactor pool idx 15, 4 as v265
    REACTOR_IDK2(UNVERIFIED_OP.toInt()), // v232 1440
    REACTOR_UNK200_1259(UNVERIFIED_OP.toInt()), // v232 1441
    REACTOR_UNK202_1266(UNVERIFIED_OP.toInt()), // v232 1442
    REACTOR_UNK202_1267(UNVERIFIED_OP.toInt()), // v232 1443
    REACTOR_LEAVE_FIELD(1954), // v271 (v265 1856): reactor pool idx 20, as v265

    // CFishingZonePool::OnPacket      v223.1
    FISHING_INFO(UNVERIFIED_OP.toInt()), // v265-era 1857; v271 1857 is NPC_SET_FORCE_MOVE
    FISHING_REWARD(UNVERIFIED_OP.toInt()), // v265-era 1858; v271 1858 is NPC_SET_FORCE_FLIP
    FISHING_ZONE_INFO(UNVERIFIED_OP.toInt()), // 1895 is an NPC router case in 272

    // CPersonalMapObjectPool::OnPacket      v223.1
    DECOMPOSER_ENTER_FIELD(UNVERIFIED_OP.toInt()), // 1896 is an NPC router case in 272
    DECOMPOSER_LEAVE_FIELD(UNVERIFIED_OP.toInt()), // 1897 is an NPC router case in 272

    // CUnk::OnPacket      v223.1
    UNK203_1284(UNVERIFIED_OP.toInt()), // v232 1450
    UNK203_1285(UNVERIFIED_OP.toInt()), // v232 1451
    UNK203_1286(UNVERIFIED_OP.toInt()), // v232 1452
    UNK203_1287(UNVERIFIED_OP.toInt()), // v232 1453

    // CFieldUnk      v223.1
    UNK212_1366(UNVERIFIED_OP.toInt()), // v232 1454
    UNK212_1367(UNVERIFIED_OP.toInt()), // v232 1455
    UNK212_1368(UNVERIFIED_OP.toInt()), // v232 1456
    UNK212_1369(UNVERIFIED_OP.toInt()), // v232 1457

    // CField_GuildBoss::OnPacket
    GUILD_BOSS_HEALER_MOVE(UNVERIFIED_OP.toInt()), // v265 1882; v271 1882 is DROP_LEAVE_FIELD
    GUILD_BOSS_PULLEY_STATE_CHANGE(1919),

    // CFieldUnk
    UNK212_1370(UNVERIFIED_OP.toInt()), // v232 1458
    UNK212_1371(UNVERIFIED_OP.toInt()), // v232 1459


    // CMonsterCarnival::OnPacket (2 functions for this)
    MONSTER_CARNIVAL_CARNIVAL_ENTER(1920),
    MONSTER_CARNIVAL_PERSONAL_CP(1921),
    MONSTER_CARNIVAL_TEAM_CSCORE(UNVERIFIED_OP.toInt()), // v265 1886; v271 1886 is AFFECTED_AREA_CREATED
    MONSTER_CARNIVAL_SPELL_COOLTIME(UNVERIFIED_OP.toInt()), // v265 1887; v271 1887 is INSTALLED_AREA_FIRE
    MONSTER_CARNIVAL_RESULT_SUCCESS(UNVERIFIED_OP.toInt()), // v265 1888; v271 1888 is AFFECTED_AREA_REMOVED
    MONSTER_CARNIVAL_RESULT_FAIL(UNVERIFIED_OP.toInt()), // v265-era 1889; v271 1889 is TOWN_PORTAL_CREATED
    MONSTER_CARNIVAL_DEATH(UNVERIFIED_OP.toInt()), // v265-era 1890; v271 1890 is TOWN_PORTAL_REMOVED
    MONSTER_CARNIVAL_MEMBER_OUT(UNVERIFIED_OP.toInt()), // v265 1891; v271 1891 is RANDOM_PORTAL_CREATED
    MONSTER_CARNIVAL_SHOW_GAME_RESULT(UNVERIFIED_OP.toInt()), // v265 1892; v271 1892 is RANDOM_PORTAL_TRY_ENTER_REQUEST
    MONSTER_CARNIVAL_UPDATE_RANK_INFO(UNVERIFIED_OP.toInt()), // v265 1893; v271 1893 is RANDOM_PORTAL_REMOVED

    // CField_MultiStage::OnPacket
    MULTI_STAGE_SET_STAGE(UNVERIFIED_OP.toInt()), // v232 1442
    MULTI_STAGE_SET_MONSTER_GAUGE(UNVERIFIED_OP.toInt()), // v232 1443

    // CFieldUnk
    UNK212_1372(UNVERIFIED_OP.toInt()), // v232 1460
    UNK212_1373(UNVERIFIED_OP.toInt()), // v232 1461

    // CField_Piranha::OnPacket
    PIRANHA_INIT(1990),
    PIRANHA_INFO(1991),

    // CFieldUnk
    UNK212_1384(UNVERIFIED_OP.toInt()), // v232 1472

    // CFieldUnk
    UNK212_1386(UNVERIFIED_OP.toInt()), // v232 1474
    UNK212_1387(UNVERIFIED_OP.toInt()), // v232 1475

    // CFieldUnk
    UNK212_1388(UNVERIFIED_OP.toInt()), // v232 1476

    // CFieldUnk
    UNK212_1390(UNVERIFIED_OP.toInt()), // v232 1478
    UNK212_1391(UNVERIFIED_OP.toInt()), // v232 1479
    UNK212_1392(UNVERIFIED_OP.toInt()), // v232 1480
    UNK212_1393(UNVERIFIED_OP.toInt()), // v232 1481
    UNK212_1394(UNVERIFIED_OP.toInt()), // v232 1482
    UNK212_1395(UNVERIFIED_OP.toInt()), // v232 1483
    UNK212_1396(UNVERIFIED_OP.toInt()), // v232 1484
    UNK212_1397(UNVERIFIED_OP.toInt()), // v232 1485
    UNK212_1398(UNVERIFIED_OP.toInt()), // v232 1486
    UNK212_1399(UNVERIFIED_OP.toInt()), // v232 1487
    UNK212_1400(UNVERIFIED_OP.toInt()), // v232 1488
    UNK212_1401(UNVERIFIED_OP.toInt()), // v232 1489
    UNK212_1402(UNVERIFIED_OP.toInt()), // v232 1490

    // CNewPyramid
    NEW_PYRAMID_SET_WAVE(UNVERIFIED_OP.toInt()), // v232 1491
    NEW_PYRAMID_SET_LIFE(UNVERIFIED_OP.toInt()), // v232 1492
    NEW_PYRAMID_SET_POINT(UNVERIFIED_OP.toInt()), // v232 1493
    NEW_PYRAMID_RESULT(UNVERIFIED_OP.toInt()), // v232 1495

    // CFieldUnk (2 diff funcs)
    UNK212_1408(UNVERIFIED_OP.toInt()), // v232 1496
    UNK212_1409(UNVERIFIED_OP.toInt()), // v232 1497
    UNK212_1410(UNVERIFIED_OP.toInt()), // v232 1498
    UNK212_1411(UNVERIFIED_OP.toInt()), // v232 1499
    UNK212_1412(UNVERIFIED_OP.toInt()), // v232 1500

    // CFieldUnk (Battlefield)
    UNK212_1413(UNVERIFIED_OP.toInt()), // v232 1501
    UNK212_1414(UNVERIFIED_OP.toInt()), // v232 1502
    UNK212_1415(UNVERIFIED_OP.toInt()), // v232 1503
    UNK212_1416(UNVERIFIED_OP.toInt()), // v232 1504
    UNK212_1417(UNVERIFIED_OP.toInt()), // v232 1505
    UNK212_1418(UNVERIFIED_OP.toInt()), // v232 1506
    UNK212_1419(UNVERIFIED_OP.toInt()), // v232 1507
    UNK212_1420(UNVERIFIED_OP.toInt()), // v232 1508
    UNK212_1421(UNVERIFIED_OP.toInt()), // v232 1509

    // CField_BonusReward::OnPacket
    BONUS_REWARD_BOARD_FAO(1997),

    // CFieldUnk
    UNK212_1422(UNVERIFIED_OP.toInt()), // v232 1510
    UNK212_1423(UNVERIFIED_OP.toInt()), // v232 1511

    // CFieldUnk
    UNK212_1424(UNVERIFIED_OP.toInt()), // v232 1512

    // CFieldUnk
    UNK212_1425(UNVERIFIED_OP.toInt()), // v232 1513
    UNK212_1426(UNVERIFIED_OP.toInt()), // v232 1514
    UNK212_1427(UNVERIFIED_OP.toInt()), // v232 1515
    UNK212_1428(UNVERIFIED_OP.toInt()), // v232 1516
    UNK212_1429(UNVERIFIED_OP.toInt()), // v232 1517
    UNK212_1430(UNVERIFIED_OP.toInt()), // v232 1518
    UNK212_1431(UNVERIFIED_OP.toInt()), // v232 1519
    UNK212_1432(UNVERIFIED_OP.toInt()), // v232 1520
    UNK212_1433(UNVERIFIED_OP.toInt()), // v232 1521
    UNK212_1434(UNVERIFIED_OP.toInt()), // v232 1522
    UNK212_1435(UNVERIFIED_OP.toInt()), // v232 1523
    UNK212_1436(UNVERIFIED_OP.toInt()), // v232 1524

    // CFieldUnk (also includes the next cfieldunk op
    UNK212_1437(UNVERIFIED_OP.toInt()), // v232 1525
    UNK212_1438(UNVERIFIED_OP.toInt()), // v232 1526
    UNK212_1439(UNVERIFIED_OP.toInt()), // v232 1527

    // CFieldUnk
    UNK212_1440(UNVERIFIED_OP.toInt()), // v232 1528

    // CField::OnPacket part 2
    FIELD_ON_RANK_CREATE(2049), // v265 1951
    FIELD_RANK_SET_USERNAME(1988),
    FIELD_RANK_NOTIFY_DATA(1989),

    // CFieldUnk
    UNK212_1444(UNVERIFIED_OP.toInt()), // v232 1532
    UNK212_1445(UNVERIFIED_OP.toInt()), // v232 1533
    UNK212_1446(UNVERIFIED_OP.toInt()), // v232 1534

    // CFieldUnk (with 2 other lower ops) (was bingo, not sure now)
    BINGO_ENTER_GAME(UNVERIFIED_OP.toInt()), // v232 1539
    BINGO_HOST_NUMBER(UNVERIFIED_OP.toInt()), // v232 1540
    BINGO_HOST_NUMBER_READY(UNVERIFIED_OP.toInt()), // v232 1541
    BINGO_ADD_RANK(UNVERIFIED_OP.toInt()), // v232 1542
    BINGO_REMOVE_RANK(UNVERIFIED_OP.toInt()), // v232 1543
    BINGO_FINISH_RANK(UNVERIFIED_OP.toInt()), // v232 1544
    BINGO_CHECK_NUMBER_ACK(UNVERIFIED_OP.toInt()), // v232 1545
    BINGO_GAME_STATE(UNVERIFIED_OP.toInt()), // v232 1546
    UNK212_1459(UNVERIFIED_OP.toInt()), // v232 1547

    // CField_BossArena::OnPacket
    BOSS_ARENA_FIELD_STATE_CHANGE(2006),
    BOSS_ARENA_CURRENT_TEAM_INFO(2007),
    BOSS_ARENA_SELECTED_TEAM_INFO(2008),
    BOSS_ARENA_SELECT_OPPONENT_SELECT_BOSS(2009),
    BOSS_ARENA_SELECT_OPPONENT_CONFIRM(2010),

    // CField_Hekaton::OnPacket
    DO_HEKATON_SKILL(UNVERIFIED_OP.toInt()), // v232 1553
    DO_HEKATON_SKILL_2(UNVERIFIED_OP.toInt()), // v232 1554
    HEKATON_UNK_205_1430(UNVERIFIED_OP.toInt()), // v232 1555
    HEKATON_UNK_205_1431(UNVERIFIED_OP.toInt()), // v232 1556

    // CField_BossArena::OnPacket
    BOSS_ARENA_SCORE(UNVERIFIED_OP.toInt()), // 271.5 1979, 272 number not verified (proposed 2014)
    BOSS_ARENA_RESULT_INFO(2016),

    // CField_Hekaton::OnPacket
    HEKATON_UNK_205_1434(UNVERIFIED_OP.toInt()), // v232 1559

    // CField_BossArena::OnPacket
    BOSS_ARENA_FADE_IN_OUT(2018),
    BOSS_ARENA_SUMMON_HEAD_GEAR(2019),
    BOSS_ARENA_BOSS_INFO(2020),
    BOSS_ARENA_USER_HP_CHANGED(2021),

    // CFieldUnk
    UNK212_1476(UNVERIFIED_OP.toInt()), // v232 1564
    UNK212_1477(UNVERIFIED_OP.toInt()), // v232 1565
    UNK212_1478(UNVERIFIED_OP.toInt()), // v232 1566
    UNK212_1479(UNVERIFIED_OP.toInt()), // v232 1567
    UNK212_1480(UNVERIFIED_OP.toInt()), // v232 1568
    COMPLETE_RUNE(UNVERIFIED_OP.toInt()), // v232 1569
    UNK212_1482(UNVERIFIED_OP.toInt()), // v232 1570

    // CField
    FIELD_FADE_OBJECT_INFO(2091), // v271 0x1434b9990: 4 animate, S object tag, 4 shown
    RUNE_STONE_CLEAR_AND_ALL_REGISTER(2092), // v271 (v265 1994): field table, reads as v265
    RUNE_STONE_DISAPPEAR(2093), // v271 (v265 1995): 4 4 4 1 1 as v265
    RUNE_STONE_APPEAR(2094), // v271 (v265 1996): 4 4 (4) 4, rune 4 4 1 as v265

    // CFieldUnk
    UNK212_1487(UNVERIFIED_OP.toInt()), // v232 1575

    // CField
    CHASER_MOVE(UNVERIFIED_OP.toInt()), // v232 1576

    // CFieldUnk
    UNK212_1492(UNVERIFIED_OP.toInt()), // v232 1577
    UNK212_1493(UNVERIFIED_OP.toInt()), // v232 1578

    // CField_MonsterDefense::OnPacket
    BOUNTY_HUNT_SET_CURRENT_WAVE(UNVERIFIED_OP.toInt()), // v232 1579

    // CFieldUnk
    GUARD_CASTLE_SET_WAVE(UNVERIFIED_OP.toInt()), // v232 1580
    GUARD_CASTLE_SET_LIFE(UNVERIFIED_OP.toInt()), // v232 1581

    // CField_CourtshipDancing::OnPacket
    COURTSHIP_DANCING_STAGE(UNVERIFIED_OP.toInt()), // v232 1582
    COURTSHIP_DANCING_QUICK_TIME_EVENT(UNVERIFIED_OP.toInt()), // v232 1583

    // CFieldUnk
    UNK212_1503(UNVERIFIED_OP.toInt()), // v232 1584

    // CFieldUnk
    UNK212_1499(UNVERIFIED_OP.toInt()), // v232 1585
    UNK212_1500(UNVERIFIED_OP.toInt()), // v232 1586
    UNK212_1501(UNVERIFIED_OP.toInt()), // v232 1587
    UNK212_1502(UNVERIFIED_OP.toInt()), // v232 1588

    // CChuChuPQ - FoodType
    UNK212_1504(UNVERIFIED_OP.toInt()), // v232 1590
    UNK212_1505(UNVERIFIED_OP.toInt()), // v232 1591

    // CField
    UNK203_1427(UNVERIFIED_OP.toInt()), // v232 1592

    // CField_Demian::OnPacket
    DEMIAN_STIGMA_INCINERATE_OBJECT_PACKET(2108), // v271 (v265 2009): Demian field 0x1435ae3b0 (+63), as v265
    DEMIAN_STIGMA_OBJECT_EFFECT(2109), // v271 (v265 2010): Demian field, as v265
    DEMIAN_FLYING_SWORD_CREATE(2110), // v271 (v265 2011): Demian field, as v265
    DEMIAN_FLYING_SWORD_MAKE_ENTER_REQUEST(2111), // v271 (v265 2012): Demian field, as v265
    DEMIAN_FLYING_SWORD_MAKE_ENTER_INFO(2112), // v271 (v265 2013): Demian field, as v265
    DEMIAN_FLYING_SWORD_NODE(2113), // v271 (v265 2014): Demian field, as v265
    DEMIAN_FLYING_SWORD_TARGET(2114), // v271 (v265 2015): Demian field, as v265
    DEMIAN_CORRUPTION_CHANGE(2118), // v271 (v265 2019): Demian field, as v265

    // CFieldUnk
    UNK212_1515(UNVERIFIED_OP.toInt()), // v232 1601

    // CField
    UNK203_1437(UNVERIFIED_OP.toInt()), // v232 1602
    UNK203_1438(UNVERIFIED_OP.toInt()), // v232 1603

    // CField_Lucid::OnPacket
    LUCID_BUTTERFLY_CREATED(2122), // v271 (v265 2023): Lucid fields 0x14361b6a0 / 0x143625160 (+63), as v265; 271.5 2086, 272 0x849 from the client
    LUCID_BUTTERFLY_ACTION(2123), // v271 (v265 2024): Lucid fields, as v265; 271.5 2087, 272 0x84a from the client
    LUCID_DRAGON_CREATED(2125), // v271 (v265 2026): Lucid fields, as v265; v265 RE (boss-mech): phase 1 field object +0x7f0 -> 0x143018400 (4 4 4 4 4 1); 271.5 2089, 272 0x84c from the client
    DO_LUCID_SKILL(2126), // v271 (v265 2027): Lucid fields, as v265; v265 RE: Lucid field 0x14301c620 -> 0x14301f910 (int, int, ...); 271.5 2090, 272 0x84d from the client
    LUCID_PHASE_2_STAINED_GLASS_ON_OFF(2127), // v271 (v265 2028): Lucid phase 2, as v265; 271.5 2091, 272 0x84e from the client
    LUCID_PHASE_2_STAINED_GLASS_BREAK(2128), // v271 (v265 2029): Lucid phase 2, as v265; 271.5 2092, 272 0x84f from the client
    LUCID_STATUE_STATE_CHANGE(2129), // v271 (v265 2030): Lucid fields, as v265; 271.5 2093, 272 0x850 from the client
    LUCID_PHASE_2_SET_FLYING_MODE(2130), // v271 (v265 2031): Lucid phase 2, as v265; v265 RE: Lucid phase 2 field 0x1430263e0 -> 0x14302acb0 (byte); 271.5 2094, 272 0x851 from the client
    LUCID_PHASE_2_WELCOME_BARRAGE(2131), // v271 (v265 2032): Lucid phase 2 0x14362f3f0, as v265; v265 RE (boss-mech) handler 0x143030500: int type; 0 (4,4), 3 (4x4), 4/5 (8 ints), 6 end -> client sends 1515; 271.5 2095, 272 0x852 from the client
    LUCID_UNK_200_1431(UNVERIFIED_OP.toInt()), // v232 1614

    // CPapulatusField
    PAPULATUS_TELEPORT(UNVERIFIED_OP.toInt()), // v232 1615
    PAPULATUS_CLOCK(2134), // v271 (v265 2035): Papulatus field 0x14367b010 -> 0x14367b8d0, as v265; v265 RE: Papulatus field 0x14307bf50 -> 0x14307c7d0 (byte type, ints)
    PAPULATUS_UNK3(2135), // v271 (v265 2036): -> 0x14367bb10, 4 as v265; v265 RE: Papulatus field -> 0x14307ca10 (int); 271.5 2099, 272 0x856 from the client

    // Damien/Lucid field?
    UNK_232_FIELD_1618(UNVERIFIED_OP.toInt()), // v232 1618

    // CUnionField::OnPacket
    // v265 RE: Legion raid field (fieldType 155, OnPacket 0x14312afc0) handles 2038-2040
    UNION_RAID_DAMAGE(2137), // v271 (v265 2038): union raid field 0x14372ad80 -> 0x14372a710, 8 as v265; v232 1619; 0x14312a930: long damage; 271.5 2101, 272 0x858 from the client
    UNION_RAID_COIN(2138), // v271 (v265 2039): -> 0x14372a740, 4 1 as v265; 271.5 2102, 272 0x859 from the client
    UNION_RAID_BOSS_UPDATE(2139), // v271 (v265 2040): -> 0x14372a830, 4 8 8 4 8 8 as v265; v232 1621; 0x14312aa50: int mob, long hp, long max, int mob2, long hp2, long max2; 271.5 2103, 272 0x85a from the client

    // CBossPixRog
    UNK212_1535(UNVERIFIED_OP.toInt()), // v232 1622
    UNK212_1536(UNVERIFIED_OP.toInt()), // v232 1623
    UNK212_1537(UNVERIFIED_OP.toInt()), // v232 1624
    UNK212_1538(UNVERIFIED_OP.toInt()), // v232 1622
    UNK212_1539(UNVERIFIED_OP.toInt()), // v232 1626

    // CGachDlg::OnPacket
    GACH_OPEN(2482), // 272 0x144b67950 -> 0x144b5f5c0: 1 open type (0 = a tab per gachapon ticket held), 1 dlg, 1 n + n S, 2 n + n (4, 2, item), 1 n + n (1, 4) (= GachaponDlg.openGach)
    GACH_RESULT(2483), // v271 (v265 2373): 0x1446c98b0; v265 RE: 0x14409cba0 result: 1 r; r 0: 4 item, 2 qty, item; r 2: S

    // CFieldUnk
    UNK212_1540(UNVERIFIED_OP.toInt()), // v232 1627

    // CFieldUnk
    UNK212_1541(UNVERIFIED_OP.toInt()), // v232 1628
    UNK212_1542(UNVERIFIED_OP.toInt()), // v232 1629
    UNK212_1543(UNVERIFIED_OP.toInt()), // v232 1630
    UNK212_1544(UNVERIFIED_OP.toInt()), // v232 1631
    UNK212_1545(UNVERIFIED_OP.toInt()), // v232 1632
    UNK212_1546(UNVERIFIED_OP.toInt()), // v232 1633
    UNK212_1547(UNVERIFIED_OP.toInt()), // v232 1634
    UNK212_1548(UNVERIFIED_OP.toInt()), // v232 1635
    UNK212_1549(UNVERIFIED_OP.toInt()), // v232 1636

    // CField::OnPacket, part 3
    HORNTAIL_TIMER(UNVERIFIED_OP.toInt()), // v232 1631
    ZAKUM_TIMER(UNVERIFIED_OP.toInt()), // v232 1632

    // CFieldUnk
    UNK212_1550(UNVERIFIED_OP.toInt()), // v232 1637

    // CFieldUnk
    UNK212_1551(UNVERIFIED_OP.toInt()), // v232 1638
    UNK212_1552(UNVERIFIED_OP.toInt()), // v232 1639
    UNK212_1553(UNVERIFIED_OP.toInt()), // v232 1640
    UNK212_1555(UNVERIFIED_OP.toInt()), // v232 1642
    UNK212_1556(UNVERIFIED_OP.toInt()), // v232 1643
    UNK212_1557(UNVERIFIED_OP.toInt()), // v232 1644
    UNK228_1652(UNVERIFIED_OP.toInt()), // v232 1645
    UNK228_1653(UNVERIFIED_OP.toInt()), // v232 1646
    UNK212_1558(UNVERIFIED_OP.toInt()), // v232 1647
    UNK212_1559(UNVERIFIED_OP.toInt()), // v232 1648
    UNK212_1560(UNVERIFIED_OP.toInt()), // v232 1649
    UNK212_1561(UNVERIFIED_OP.toInt()), // v232 1650
    UNK212_1562(UNVERIFIED_OP.toInt()), // v232 1651
    UNK212_1563(UNVERIFIED_OP.toInt()), // v232 1652
    UNK212_1564(UNVERIFIED_OP.toInt()), // v232 1653
    UNK212_1565(UNVERIFIED_OP.toInt()), // v232 1654
    UNK212_1566(UNVERIFIED_OP.toInt()), // v232 1655
    UNK228_1663(UNVERIFIED_OP.toInt()), // v232 1656
    UNK228_1664(UNVERIFIED_OP.toInt()), // v232 1657
    UNK212_1567(UNVERIFIED_OP.toInt()), // v232 1658
    UNK212_1568(UNVERIFIED_OP.toInt()), // v232 1659
    UNK212_1569(UNVERIFIED_OP.toInt()), // v232 1660
    UNK212_1570(UNVERIFIED_OP.toInt()), // v232 1661
    UNK212_1571(UNVERIFIED_OP.toInt()), // v232 1662
    UNK212_1572(UNVERIFIED_OP.toInt()), // v232 1663
    UNK212_1573(UNVERIFIED_OP.toInt()), // v232 1664
    UNK228_1672(UNVERIFIED_OP.toInt()), // v232 1665
    UNK228_1673(UNVERIFIED_OP.toInt()), // v232 1666
    UNK228_1674(UNVERIFIED_OP.toInt()), // v232 1667
    UNK228_1675(UNVERIFIED_OP.toInt()), // v232 1668
    UNK212_1574(UNVERIFIED_OP.toInt()), // v232 1669
    UNK212_1575(UNVERIFIED_OP.toInt()), // v232 1670
    UNK228_1678(UNVERIFIED_OP.toInt()), // v232 1671
    UNK228_1679(UNVERIFIED_OP.toInt()), // v232 1672
    UNK228_1680(UNVERIFIED_OP.toInt()), // v232 1673
    UNK228_1681(UNVERIFIED_OP.toInt()), // v232 1674
    UNK228_1682(UNVERIFIED_OP.toInt()), // v232 1675
    UNK228_1683(UNVERIFIED_OP.toInt()), // v232 1676

    // CFieldUnk (Boss/Event)
    UNK212_1576(UNVERIFIED_OP.toInt()), // v232 1677
    UNK212_1577(UNVERIFIED_OP.toInt()), // v232 1678
    UNK212_1578(UNVERIFIED_OP.toInt()), // v232 1679
    UNK212_1579(UNVERIFIED_OP.toInt()), // v232 1680
    UNK212_1580(UNVERIFIED_OP.toInt()), // v232 1681
    UNK212_1581(UNVERIFIED_OP.toInt()), // v232 1682

    // CField_Will::OnPacket
    WILL_UNK_207_1538(2201), // v271 (v265 2102): Will field case 65 is a plain ret in both; v232 1683; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2165, 272 0x898 from the client
    WILL_UNK_207_1539(2202), // v271 (v265 2103): Will field 0x143777680 (+63) case 66, 4 4 as v265; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2166, 272 0x899 from the client
    WILL_MOONLIGHT_STATUS(2203), // v271 (v265 2104): Will field case 67, 4 as v265; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2167, 272 0x89a from the client
    WILL_MOONLIGHT_COOLDOWN(2204), // v271 (v265 2105): Will field case 68, 4 as v265; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2168, 272 0x89b from the client
    WILL_BEHOLDER(2205), // v271 (v265 2106): Will phase fields 0x143784270/0x14378aea0/0x14378dd80 -> 0x1437770c0, as v265 (type 0: 4 4 4; 1: 4 4 4 4 4 1 [B16]); v232 1687; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2169, 272 0x89c from the client
    WILL_WEB(2206), // v271 (v265 2107): Will web field 0x14378dd80 -> 0x14378d3c0, as v265; v232 1688; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2170, 272 0x89d from the client
    WILL_WEB_HIT(2207), // v271 (v265 2108): 0x14378e120, 1 4 as v265; v232 1689; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2171, 272 0x89e from the client
    WILL_INFECTIONS(2208), // v271 (v265 2109): 0x14378ea00, as v265; v232 1690; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2172, 272 0x89f from the client
    WILL_INFECTION_CREATE(2209), // v271 (v265 2110): 0x14378e410, as v265; v232 1691; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2173, 272 0x8a0 from the client
    WILL_INFECTION_REMOVE(2210), // v271 (v265 2111): 0x14378e680, as v265; v232 1692; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2174, 272 0x8a1 from the client
    WILL_INFECTION_TRANSFORM(2211), // v271 (v265 2112): 0x14378e770, 4 4 4 as v265; v232 1693; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2175, 272 0x8a2 from the client
    WILL_INFECTION_ATTACK(2212), // v271 (v265 2113): 0x14378e210, 4 as v265; v232 1694; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2176, 272 0x8a3 from the client
    WILL_MOONLIGHT_USE_TRANSITION(2213), // v271 (v265 2114): Will field case 77, 4 as v265; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2177, 272 0x8a4 from the client
    FIELD_SET_EVENT(1869), // v271: BossFieldSetInfo handler output; GMS First Adversary: type 25 timer tick (4 ms, str name), type 4 field effect; 271.5 1835, 272 0x74c from the client
    WILL_P1_TIMER(2214), // v271 only: Will phase 1 field 0x143784270 case 0x882, 4 state 4 ms (GMS: 0 countdown, 1 Will unlocks his power, 2 pupil test, 3 phase over); 271.5 2178, 272 0x8a5 from the client
    WILL_TRIGGER_BLOCK_P1(2215), // v271 (v265 2115, +64: v271 adds 2178): 0x143786bb0, as v265; v232 1696; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2179, 272 0x8a6 from the client
    WILL_TRIGGER_BLOCK_P2(2217), // v271 (v265 2116): Will phase field 0x14378aea0 -> 0x14378b450, as v265; v232 1697; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2180, 272 0x8a8 from the client
    WILL_MOOONLIGHT_SHOW_EFFECT(2218), // v271 (v265 2117): 0x1437874d0 / 0x14378b7c0, no reads as v265; v232 1698; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2181, 272 0x8a9 from the client
    WILL_UNK_207_1554(2219), // v271 (v265 2118): no reads as v265; v232 1699; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2182, 272 0x8aa from the client
    WILL_UNK_207_1555(2220), // v271 (v265 2119): no reads as v265; v232 1700; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2183, 272 0x8ab from the client

    // CField_Gloom::OnPacket
    GLOOM_GAUGE_UPDATE(2221), // v271 (v265 2120): Gloom field 0x142d3f700 -> 0x142d3fbc0, 1 4 4 as v265; v232 1701; v265 RE (boss-mech): Will/Gloom field OnPacket, +419; 271.5 2184, 272 0x8ac from the client
    GLOOM_TERROR_DEATH(2222), // v271 Gloom field 0x142d3fc60: 4 char id; skill 80003926 effect on that character + sound; a character died while in Terror; 271.5 2185, 272 0x8ad from the client
    GLOOM_TERROR_SURVIVED(2223), // v271 Gloom field 0x142d3fe60: 4 char id; skill 80003926 effect on that character; its Terror ran out without a death; 271.5 2186, 272 0x8ae from the client

    // will again
    WILL_USE_SKILL(2224), // 272 0x1431377a8: Darknell field (type 204) case 0x8b0 -> 0x143137fb0, byte-led list of elite attacks (entry 0x1404056f0, golden DarknellElitePatternGoldenTest); Will field case 87 as v265; 271.5 2187

    // CHundredRSP
    UNK212_1601(UNVERIFIED_OP.toInt()), // v232 1705
    UNK212_1602(UNVERIFIED_OP.toInt()), // v232 1706
    UNK212_1603(UNVERIFIED_OP.toInt()), // v232 1707
    UNK212_1604(UNVERIFIED_OP.toInt()), // v232 1708
    UNK212_1605(UNVERIFIED_OP.toInt()), // v232 1709

    // CFieldUnk
    UNK212_1606(UNVERIFIED_OP.toInt()), // v232 1710
    UNK212_1607(UNVERIFIED_OP.toInt()), // v232 1711
    UNK212_1608(UNVERIFIED_OP.toInt()), // v232 1712

    // CFieldUnk
    UNK212_1609(UNVERIFIED_OP.toInt()), // v232 1713

    // CAdminShopDlg::OnPacket
    ADMIN_SHOP_RESULT(UNVERIFIED_OP.toInt()), // v232 1710
    ADMIN_SHOP_COMMODITY(UNVERIFIED_OP.toInt()), // v232 1711

    // CHundredShooting
    UNK212_1610(UNVERIFIED_OP.toInt()), // v232 1714
    UNK212_1611(UNVERIFIED_OP.toInt()), // v232 1715
    UNK212_1612(UNVERIFIED_OP.toInt()), // v232 1716
    UNK212_1613(UNVERIFIED_OP.toInt()), // v232 1717

    // CFieldUnk
    UNK212_1614(UNVERIFIED_OP.toInt()), // v232 1718

    // CFieldUnk (Interesting)
    UNK212_1615(UNVERIFIED_OP.toInt()), // v232 1719
    UNK212_1616(UNVERIFIED_OP.toInt()), // v232 1720
    UNK212_1617(UNVERIFIED_OP.toInt()), // v232 1721

    // CFieldUnk
    UNK212_1618(UNVERIFIED_OP.toInt()), // v232 1722

    // CCrazyPlash
    UNK212_1619(UNVERIFIED_OP.toInt()), // v232 1723
    UNK212_1620(UNVERIFIED_OP.toInt()), // v232 1724
    UNK212_1621(UNVERIFIED_OP.toInt()), // v232 1725
    UNK212_1622(UNVERIFIED_OP.toInt()), // v232 1726
    UNK212_1623(UNVERIFIED_OP.toInt()), // v232 1727
    UNK212_1624(UNVERIFIED_OP.toInt()), // v232 1728
    UNK212_1625(UNVERIFIED_OP.toInt()), // v232 1729
    UNK212_1626(UNVERIFIED_OP.toInt()), // v232 1730
    UNK212_1627(UNVERIFIED_OP.toInt()), // v232 1731

    // CField::OnPacket
    ZAKUM_TIMER2(UNVERIFIED_OP.toInt()), // v232 1728

    // CFieldUnk (Seatron?)
    UNK212_1628(UNVERIFIED_OP.toInt()), // v232 1732
    UNK212_1629(UNVERIFIED_OP.toInt()), // v232 1733
    UNK212_1630(UNVERIFIED_OP.toInt()), // v232 1734

    // CFieldUnk
    UNK212_1631(UNVERIFIED_OP.toInt()), // v232 1735

    // CPolloFritto::TreasureHunting
    POLLO_FRITTO_TREASURE_HUNT_UNK216_1646(UNVERIFIED_OP.toInt()), // v232 1736
    POLLO_FRITTO_TREASURE_HUNT_UNK216_1647(UNVERIFIED_OP.toInt()), // v232 1737

    // CFieldUnk (plus 2 below seren?)
    UNK227_1706(UNVERIFIED_OP.toInt()), // v232 1738

    //These somehow only work in Hilla's Tower(262031300)
    HILLA_VAMP_EFFECT_START(2259), // 272 0x1439ecc90 (Hilla field 0x1439ecb80): 4 Hilla object id (v232 1739); GMS sends it as the vamp starts
    HILLA_VAMP_EFFECT_MOB_ABSORB(2260), // 272 0x1439ed1b0: 4 Hilla, 4 n, n x 4 mob object id (v232 1740); GMS: every ~2.3 s while it lasts
    HILLA_VAMP_EFFECT_HILLA_ABSORB(2261), // 272 0x1439ede30: 4 Hilla (v232 1741); not seen in GMS's ticks

    // CFieldUnk
    UNK227_1710(UNVERIFIED_OP.toInt()), // v232 1742
    UNK227_1711(UNVERIFIED_OP.toInt()), // v232 1743
    VERUS_HILLA_BLACK_HAND(1833), // v271 (v265 1742): mob router 0x143c28550, as v265; v265 RE (boss-mech): mob pool 0x14369eb30 (int oid) -> 0x1436201c0; n x (4 id, skill sub 0x140b699b0)
    VERUS_HILLA_SPIRIT(1834), // v271 (v265 1743): mob router 0x143c28650, as v265; v265 RE (boss-mech): mob pool -> 0x1436202c0; 4, int list, 2, 2, skill sub (not the ref's spirit layout)

    // CFieldUnk
    UNK227_1713(UNVERIFIED_OP.toInt()), // v232 1745
    UNK227_1715(UNVERIFIED_OP.toInt()), // v232 1747

    // CFieldUnk, new 228 slime boss?
    UNK228_1757(UNVERIFIED_OP.toInt()), // v232 1751; *

    // CFieldUnk
    UNK228_1758(UNVERIFIED_OP.toInt()), // v232 1752
    UNK228_1759(UNVERIFIED_OP.toInt()), // v232 1753
    UNK228_1760(UNVERIFIED_OP.toInt()), // v232 1754
    UNK228_1761(UNVERIFIED_OP.toInt()), // v232 1755
    UNK228_1762(UNVERIFIED_OP.toInt()), // v232 1756
    UNK228_1763(UNVERIFIED_OP.toInt()), // v232 1757

    // CMultiBingo
    UNK212_1632(UNVERIFIED_OP.toInt()), // v232 1758
    UNK212_1633(UNVERIFIED_OP.toInt()), // v232 1759
    UNK212_1634(UNVERIFIED_OP.toInt()), // v232 1760
    UNK212_1635(UNVERIFIED_OP.toInt()), // v232 1761
    UNK212_1636(UNVERIFIED_OP.toInt()), // v232 1762
    UNK212_1637(UNVERIFIED_OP.toInt()), // v232 1763
    UNK212_1638(UNVERIFIED_OP.toInt()), // v232 1764
    UNK212_1639(UNVERIFIED_OP.toInt()), // v232 1765

    // CMultiBingo2?
    UNK212_1640(UNVERIFIED_OP.toInt()), // v232 1766
    UNK212_1641(UNVERIFIED_OP.toInt()), // v232 1767
    UNK212_1642(UNVERIFIED_OP.toInt()), // v232 1768
    UNK212_1643(UNVERIFIED_OP.toInt()), // v232 1769
    UNK212_1644(UNVERIFIED_OP.toInt()), // v232 1770
    UNK212_1645(UNVERIFIED_OP.toInt()), // v232 1771
    UNK212_1646(UNVERIFIED_OP.toInt()), // v232 1772
    UNK212_1647(UNVERIFIED_OP.toInt()), // v232 1773
    UNK212_1648(UNVERIFIED_OP.toInt()), // v232 1774
    UNK212_1649(UNVERIFIED_OP.toInt()), // v232 1775
    UNK212_1650(UNVERIFIED_OP.toInt()), // v232 1776
    UNK212_1651(UNVERIFIED_OP.toInt()), // v232 1777

    // CFieldUnk (Boss/Event)
    UNK212_1652(UNVERIFIED_OP.toInt()), // v232 1778
    UNK212_1653(UNVERIFIED_OP.toInt()), // v232 1779
    UNK212_1654(UNVERIFIED_OP.toInt()), // v232 1780
    UNK212_1655(UNVERIFIED_OP.toInt()), // v232 1781
    UNK212_1656(UNVERIFIED_OP.toInt()), // v232 1782
    UNK212_1657(UNVERIFIED_OP.toInt()), // v232 1783
    UNK212_1658(UNVERIFIED_OP.toInt()), // v232 1784

    // CSurvivorField
    SURVIVOR_FIELD_UNK215_1674(UNVERIFIED_OP.toInt()), // v232 1785
    SURVIVOR_FIELD_UNK215_1675(UNVERIFIED_OP.toInt()), // v232 1786
    SURVIVOR_FIELD_UNK215_1676(UNVERIFIED_OP.toInt()), // v232 1787
    SURVIVOR_FIELD_UNK215_1678(UNVERIFIED_OP.toInt()), // v232 1789
    SURVIVOR_FIELD_UNK215_1679(UNVERIFIED_OP.toInt()), // v232 1790
    SURVIVOR_FIELD_OPEN_SURVIVOR_VOTE(UNVERIFIED_OP.toInt()), // v232 1791
    SURVIVOR_FIELD_UNK215_1681(UNVERIFIED_OP.toInt()), // v232 1792
    SURVIVOR_FIELD_UNK215_1682(UNVERIFIED_OP.toInt()), // v232 1793
    SURVIVOR_FIELD_UNK215_1683(UNVERIFIED_OP.toInt()), // v232 1794

    // CFieldUnk
    VOYAGE_FIELD_INFO(2357), // 272.3 0x143adf220: the En Route field (fieldType 56) OnPacket takes 0x935 -> 0x143adf630, 1 type 4..9 (272.1 0x143add740, 0x934); v232 1795

    // CField
    UNK203_1570(UNVERIFIED_OP.toInt()), // v232 1796
    UNK203_1571(UNVERIFIED_OP.toInt()), // v232 1797

    // CFieldUnk
    UNK212_1672(UNVERIFIED_OP.toInt()), // v232 1798
    UNK212_1673(UNVERIFIED_OP.toInt()), // v232 1799
    UNK212_1674(UNVERIFIED_OP.toInt()), // v232 1800
    UNK212_1675(UNVERIFIED_OP.toInt()), // v232 1801
    UNK212_1676(UNVERIFIED_OP.toInt()), // v232 1802
    UNK212_1677(UNVERIFIED_OP.toInt()), // v232 1803
    UNK212_1678(UNVERIFIED_OP.toInt()), // v232 1804

    // CFieldUnk
    UNK212_1679(UNVERIFIED_OP.toInt()), // v232 1805
    UNK212_1680(UNVERIFIED_OP.toInt()), // v232 1806
    UNK212_1681(UNVERIFIED_OP.toInt()), // v232 1807
    UNK212_1682(UNVERIFIED_OP.toInt()), // v232 1808
    UNK212_1683(UNVERIFIED_OP.toInt()), // v232 1809
    UNK212_1684(UNVERIFIED_OP.toInt()), // v232 1810
    UNK212_1685(UNVERIFIED_OP.toInt()), // v232 1811

    // CFieldUnk
    UNK212_1686(UNVERIFIED_OP.toInt()), // v232 1812
    UNK212_1687(UNVERIFIED_OP.toInt()), // v232 1813
    UNK212_1688(UNVERIFIED_OP.toInt()), // v232 1814
    UNK212_1689(UNVERIFIED_OP.toInt()), // v232 1815
    UNK212_1690(UNVERIFIED_OP.toInt()), // v232 1816
    UNK212_1691(UNVERIFIED_OP.toInt()), // v232 1817
    UNK212_1692(UNVERIFIED_OP.toInt()), // v232 1818

    // CFieldUnk
    UNK212_1693(UNVERIFIED_OP.toInt()), // v232 1819
    UNK212_1694(UNVERIFIED_OP.toInt()), // v232 1820
    UNK212_1695(UNVERIFIED_OP.toInt()), // v232 1821
    UNK212_1696(UNVERIFIED_OP.toInt()), // v232 1822
    UNK212_1697(UNVERIFIED_OP.toInt()), // v232 1823
    UNK212_1698(UNVERIFIED_OP.toInt()), // v232 1824
    UNK212_1699(UNVERIFIED_OP.toInt()), // v232 1825

    // CCastleColumn::OnPacket  v223
    CASTLE_COLUMN_START(UNVERIFIED_OP.toInt()), // v232 1834
    CASTLE_COLUMN_UPDATE(UNVERIFIED_OP.toInt()), // v232 1835
    CASTLE_COLUMN_END(UNVERIFIED_OP.toInt()), // v232 1836

    // CFieldUnk
    UNK220_1751(UNVERIFIED_OP.toInt()), // v232 1838
    UNK220_1752(UNVERIFIED_OP.toInt()), // v232 1839
    UNK220_1753(UNVERIFIED_OP.toInt()), // v232 1840
    UNK220_1754(UNVERIFIED_OP.toInt()), // v232 1841
    UNK220_1755(UNVERIFIED_OP.toInt()), // v232 1842
    UNK220_1756(UNVERIFIED_OP.toInt()), // v232 1843
    UNK220_1757(UNVERIFIED_OP.toInt()), // v232 1844
    UNK220_1758(UNVERIFIED_OP.toInt()), // v232 1845
    UNK220_1759(UNVERIFIED_OP.toInt()), // v232 1846

    // CFieldUnk
    UNK220_1762(UNVERIFIED_OP.toInt()), // v232 1849
    UNK220_1763(UNVERIFIED_OP.toInt()), // v232 1850
    UNK220_1764(UNVERIFIED_OP.toInt()), // v232 1851
    UNK220_1765(UNVERIFIED_OP.toInt()), // v232 1852
    UNK220_1766(UNVERIFIED_OP.toInt()), // v232 1853
    UNK220_1767(UNVERIFIED_OP.toInt()), // v232 1854

    // Random
    UPDATE_TEMPORARY_SKILL_BAR(2421), // 272 0x1438d1b10 case 0x974: 4 bar (0 = none), then 4 bar, 1, 4, 4 record quest, 4 n, n records (0x1413dd7a0: 1, 4 skill, 1 state, 6 x 4, 1, 3 x 1, sub-record 0x1413dcbb0, 1), 4, S, 4 seconds. GMS: the Battlesim lobby, 70 skills, record 69481
    TEMPORARY_SKILL_2318(UNVERIFIED_OP.toInt()), // v265 2318 (0x143bf7300: 4 4 4); v271 2382 (4 4 4 1) or 2383 (4 4 4)
    BOSS_FIELD_SKILL_COOLTIME(2422), // v271 CTemporarySkillMan range (2381..2390): 4 skill, 4 cooltime ms, 4, 1; GMS sends it about 40 ms after each cast of a temporary-bar boss skill (Enduring Will 6000 ms); 271.5 2382, 272 0x975 from the client
    TEMPORARY_SKILL_2319(UNVERIFIED_OP.toInt()), // v265 2319 (0x143bf74a0: 4 4 4); v271 2383 likely
    TEMPORARY_SKILL_BAR_RECORDS(2424), // 272 0x1438d1b10 case 0x977: 4 bar (only the shown bar), then (1 more, record 0x1413dd7a0) until 1 = 0; updates skills already on the bar. GMS: a Battlesim Program taken
    TEMPORARY_SKILL_2321(2425), // v271 (v265 2321): 0x144219380, 4 1 4 4 4 + records; 271.5 2385, 272 0x978 from the client
    TEMPORARY_SKILL_ACTIVE(2428), // 272 0x1446902f0 (via 0x1438d3380): 4 skill, 1 on; lights a toggle skill on the temporary bar. GMS: Kai's Chrono Rend 1 when it starts, 0 when it ends
    UNK_FIELD_SKILL_COUNT_2428(2429), // 272 no exported handler: 4 skill id, 4 count; GMS sends 80013271 and 5 when a Battlesim run starts
    TEMPORARY_SKILL_2322(UNVERIFIED_OP.toInt()), // v265 2322 (0x143bf7a20: 4); v271 2386..2390 not paired
    TEMPORARY_SKILL_2323(UNVERIFIED_OP.toInt()), // v265 2323 (0x143bf7b90: 4); v271 2386..2390 not paired
    UNK223_1772(UNVERIFIED_OP.toInt()), // v232 1858
    UNK223_1773(UNVERIFIED_OP.toInt()), // v232 1859
    UNK223_1774(UNVERIFIED_OP.toInt()), // v232 1860
    UNK223_1775(UNVERIFIED_OP.toInt()), // v232 1838

    // CFieldUnk
    UNK212_1782(UNVERIFIED_OP.toInt()), // v232 1888
    UNK212_1783(UNVERIFIED_OP.toInt()), // v232 1889
    UNK212_1784(UNVERIFIED_OP.toInt()), // v232 1890
    UNK212_1785(UNVERIFIED_OP.toInt()), // v232 1891

    // CHiddenCatch
    UNK212_1786(UNVERIFIED_OP.toInt()), // v232 1892
    UNK212_1787(UNVERIFIED_OP.toInt()), // v232 1893
    UNK212_1788(UNVERIFIED_OP.toInt()), // v232 1894
    UNK212_1789(UNVERIFIED_OP.toInt()), // v232 1895
    UNK212_1790(UNVERIFIED_OP.toInt()), // v232 1896

    // CScriptMan::OnPacket
    UNK_OBJECTIVE_TIMER_2474(2475), // 272 no exported handler: 1 type (3), 1 on, then on: 4 ms; GMS sends 3 1 30000 entering a Battlesim floor to survive and 3 0 when it is cleared
    SCRIPT_MESSAGE(2477), // v271 (v265 2367): stub 0x143f3ac90; head and type switch read as v265

    // CShopDlg::OnPacket
    SHOP_OPEN(2479), // v271 (v265 2369): field chain 0x986 -> 0x143fbdb30; dialog 0x143fb5a70
    SHOP_RESULT(2480), // v271 (v265 2370): result types >= 4 are one higher

    // CField random
    SHOP_COLLECTOR_INIT(2481), // v265 2371; v271 adds 1, 4 before the period list

    // CFieldUnk
    UNK212_1817(UNVERIFIED_OP.toInt()), // v232 1924

    // CField_Part3
    TRUNK_DLG(2506), // v271 (v265 2396): 0x144286030, types and item lists as v265
    // //
    RPS_GAME_DLG(UNVERIFIED_OP.toInt()), // v232 1929
    GO_STOP_RPS_GAME_DLG(UNVERIFIED_OP.toInt()), // v232 1930
    UI_MESSENGER(2509), // v271 (v265 2399): field table, 1 type
    MINI_ROOM_BASE_DLG(2510), // v271 (v265 2400): field table -> 0x143b5cd70; 4 type, types from 16 on +2 (MiniRoomAction)
    UNK_1444(UNVERIFIED_OP.toInt()), // v232 1933
    SET_CASH_SHOP_INITIAL_ITEM(UNVERIFIED_OP.toInt()), // v232 1934
    TRY_MIGRATE_CASH_SHOP(UNVERIFIED_OP.toInt()), // v232 1935
    UNK1447(UNVERIFIED_OP.toInt()), // v232 1936

    // CFieldUnk
    UNK212_1831(UNVERIFIED_OP.toInt()), // v232 1937
    UNK212_1832(UNVERIFIED_OP.toInt()), // v232 1938
    UNK212_1833(UNVERIFIED_OP.toInt()), // v232 1939
    UNK212_1834(UNVERIFIED_OP.toInt()), // v232 1940
    UNK212_1835(UNVERIFIED_OP.toInt()), // v232 1941

    // CFieldUnk
    UNK212_1836(UNVERIFIED_OP.toInt()), // v232 1942
    UNK212_1837(UNVERIFIED_OP.toInt()), // v232 1943

    // CGhostPark::OnPacket
    UNK212_1839(UNVERIFIED_OP.toInt()), // v232 1945
    UNK212_1840(UNVERIFIED_OP.toInt()), // v232 1946
    UNK212_1841(UNVERIFIED_OP.toInt()), // v232 1947
    UNK212_1842(UNVERIFIED_OP.toInt()), // v232 1948
    UNK212_1843(UNVERIFIED_OP.toInt()), // v232 1949
    UNK212_1844(UNVERIFIED_OP.toInt()), // v232 1950

    // CField
    PARCEL_DLG(2750), // v271 (v265 2622): field table, reads as v265; v265 RE: CField stub 0x142e7115a -> parcel OnPacket 0x143818b10; 271.5 2700, 272 0xabd from the client

    // CFieldUnk
    UNK212_1848(UNVERIFIED_OP.toInt()), // v232 1954
    UNK212_1849(UNVERIFIED_OP.toInt()), // v232 1955
    UNK212_1850(UNVERIFIED_OP.toInt()), // v232 1956

    // CFieldUnk
    UNK212_1851(UNVERIFIED_OP.toInt()), // v232 1957
    UNK212_1852(UNVERIFIED_OP.toInt()), // v232 1958
    UNK212_1853(UNVERIFIED_OP.toInt()), // v232 1959
    UNK212_1854(UNVERIFIED_OP.toInt()), // v232 1960
    UNK212_1855(UNVERIFIED_OP.toInt()), // v232 1961

    // CHilla::OnPacket (?)
    IDK_BOSS_FIELD_212_1856(UNVERIFIED_OP.toInt()), // v232 1962
    VERUS_HILLA_FIELD_212_1857(UNVERIFIED_OP.toInt()), // v232 1963
    VERUS_HILLA_FIELD_212_1858(2528), // v271 (v265 2418): field table, reads as v265

    // CFieldUnk
    UNK212_1859(UNVERIFIED_OP.toInt()), // v232 1965
    UNK212_1860(UNVERIFIED_OP.toInt()), // v232 1966
    UNK212_1861(UNVERIFIED_OP.toInt()), // v232 1967
    UNK212_1862(UNVERIFIED_OP.toInt()), // v232 1968

    // CMonsterPyramid::OnPacket
    MONSTER_PYRAMID_UPDATE(UNVERIFIED_OP.toInt()), // v265 2438; v271 2438 is SHOP_OPEN. v232 1969, IDB medium

    // CFieldUnk
    UNK212_1864(UNVERIFIED_OP.toInt()), // v232 1970
    UNK212_1865(UNVERIFIED_OP.toInt()), // v232 1971
    UNK212_1866(UNVERIFIED_OP.toInt()), // v232 1972
    UNK212_1867(UNVERIFIED_OP.toInt()), // v232 1973
    UNK212_1868(UNVERIFIED_OP.toInt()), // v232 1974

    // CFieldUnk
    UNK212_1869(UNVERIFIED_OP.toInt()), // v232 1975

    // CFieldUnk
    UNK212_1870(UNVERIFIED_OP.toInt()), // v232 1976
    UNK212_1871(UNVERIFIED_OP.toInt()), // v232 1977
    UNK212_1872(UNVERIFIED_OP.toInt()), // v232 1978
    UNK212_1873(UNVERIFIED_OP.toInt()), // v232 1979
    UNK212_1874(UNVERIFIED_OP.toInt()), // v232 1980

    // CFieldUnk
    UNK212_1875(UNVERIFIED_OP.toInt()), // v232 1981

    // CGloryPRField::OnPacket (?)
    UNK212_1879(UNVERIFIED_OP.toInt()), // v232 1985
    UNK212_1880(UNVERIFIED_OP.toInt()), // v232 1986
    UNK212_1881(UNVERIFIED_OP.toInt()), // v232 1987
    UNK212_1882(UNVERIFIED_OP.toInt()), // v232 1988
    UNK212_1883(UNVERIFIED_OP.toInt()), // v232 1989
    UNK232_1990(UNVERIFIED_OP.toInt()), // v232 1990

    // CFieldUnk
    UNK212_1890(UNVERIFIED_OP.toInt()), // v232 1991; *

    // CFieldUnk228
    UNK228_2003(UNVERIFIED_OP.toInt()), // v232 1992
    UNK228_2004(UNVERIFIED_OP.toInt()), // v232 1993
    UNK228_2005(UNVERIFIED_OP.toInt()), // v232 1994
    UNK228_2006(UNVERIFIED_OP.toInt()), // v232 1995
    UNK228_2007(UNVERIFIED_OP.toInt()), // v232 1996

    // CFieldUnk228
    UNK228_2008(UNVERIFIED_OP.toInt()), // v232 1997
    UNK228_2009(UNVERIFIED_OP.toInt()), // v232 1998
    UNK228_2010(UNVERIFIED_OP.toInt()), // v232 1999
    UNK228_2011(UNVERIFIED_OP.toInt()), // v232 2000
    UNK228_2012(UNVERIFIED_OP.toInt()), // v232 2001
    UNK228_2013(UNVERIFIED_OP.toInt()), // v232 2002
    UNK228_2014(UNVERIFIED_OP.toInt()), // v232 2003
    UNK228_2015(UNVERIFIED_OP.toInt()), // v232 2004
    UNK228_2016(UNVERIFIED_OP.toInt()), // v232 2005
    UNK228_2017(UNVERIFIED_OP.toInt()), // v232 2006
    UNK228_2018(UNVERIFIED_OP.toInt()), // v232 2007

    // CFieldUnk228
    UNK228_2019(UNVERIFIED_OP.toInt()), // v232 2008
    UNK228_2020(UNVERIFIED_OP.toInt()), // v232 2009
    UNK228_2021(UNVERIFIED_OP.toInt()), // v232 2010
    UNK228_2022(UNVERIFIED_OP.toInt()), // v232 2011
    UNK228_2023(UNVERIFIED_OP.toInt()), // v232 2012
    UNK228_2024(UNVERIFIED_OP.toInt()), // v232 2013

    // CField
    UNK228_2025(UNVERIFIED_OP.toInt()), // v232 2014

    // CFieldUnk
    UNK228_2026(UNVERIFIED_OP.toInt()), // v232 2015
    UNK228_2027(UNVERIFIED_OP.toInt()), // v232 2016
    UNK228_2028(UNVERIFIED_OP.toInt()), // v232 2017

    // CFieldUnk (new 218)
    UNK218_1901(UNVERIFIED_OP.toInt()), // v232 2018
    UNK218_1902(UNVERIFIED_OP.toInt()), // v232 2019
    UNK218_1903(UNVERIFIED_OP.toInt()), // v232 2020
    UNK218_1904(UNVERIFIED_OP.toInt()), // v232 2021
    UNK218_1905(UNVERIFIED_OP.toInt()), // v232 2022
    UNK218_1906(UNVERIFIED_OP.toInt()), // v232 2023

    // CFieldUnk (new 220)
    UNK220_1919(UNVERIFIED_OP.toInt()), // v232 2024
    UNK220_1920(UNVERIFIED_OP.toInt()), // v232 2025

    // ..
    UNK220_1922(UNVERIFIED_OP.toInt()), // v232 2026

    // ..
    UNK227_1966(UNVERIFIED_OP.toInt()), // v232 2027

    // CFieldUnk (Boss/Event map)
    UNK212_1895(UNVERIFIED_OP.toInt()), // v232 2028
    UNK212_1896(UNVERIFIED_OP.toInt()), // v232 2029
    UNK212_1897(UNVERIFIED_OP.toInt()), // v232 2030
    UNK212_1898(UNVERIFIED_OP.toInt()), // v232 2031
    UNK212_1899(UNVERIFIED_OP.toInt()), // v232 2032
    UNK212_1900(UNVERIFIED_OP.toInt()), // v232 2033
    UNK212_1901(UNVERIFIED_OP.toInt()), // v232 2034
    UNK212_1902(UNVERIFIED_OP.toInt()), // v232 2035
    UNK212_1903(UNVERIFIED_OP.toInt()), // v232 2036
    UNK212_1904(UNVERIFIED_OP.toInt()), // v232 2037
    UNK212_1905(UNVERIFIED_OP.toInt()), // v232 2038
    UNK224_1955(UNVERIFIED_OP.toInt()), // v232 2039

    // CField
    UNK228_2051(UNVERIFIED_OP.toInt()), // v232 2040
    UNK228_2052(UNVERIFIED_OP.toInt()), // v232 2041

    // CCashShop::OnPacket (v271 0x142058140: 84, 86, 2701, table 2702..2735 = v265 2624..2639 +78, 2641..2658 +77)
    CASH_SHOP_UNK220_1936(UNVERIFIED_OP.toInt()), // v232 2042; can open some window in chrome
    CASH_SHOP_QUERY_CASH_RESULT(2752), // v271 (v265 2624): 4 4 4
    CASH_SHOP_CASH_ITEM_RESULT(2753), // v271 (v265 2625): sub-types 2..106 as v265; cash item record quantity 4 bytes
    CASH_SHOP_UNK_208_1848(UNVERIFIED_OP.toInt()), // v232 2045
    CASH_SHOP_GIFT_RESULT(UNVERIFIED_OP.toInt()), // v232 2046
    CASH_SHOP_POPUP_NOTICE(2759), // 272 0x1423cd750: 4 mode, 4 result, 4 n (max 6) x B480; mode 1/2 open UI/CashShop.img/CSPopup/4|5/notice; GMS sends 0 0 0 on every Cash Shop entry
    STYLE_COUPON_TABLE(2765), // 272 0x1423cdce0: 1 mode (0), B8 load time, 4 n, n x (4 revision, 4 coupon item, B4 style type, B8, B8, 4 n, n x (1 gender, B4, 4 n, n x (4 style, 4 weight))); 363 coupons (5150000 ...) on Cash Shop entry
    CASH_SHOP_CHAR_STAT_CHANGED(2756), // v271 (v265 2628): table position (unused)
    CASH_SHOP_REQUEST_LOCK_RESULT(2761), // v271 CCashShop table 0x142058140 case 0xa97: clears the window's request lock, then byte 1-3 drive a sub window
    CASH_SHOP_UNK_208_1851(UNVERIFIED_OP.toInt()), // v232 2048
    CASH_SHOP_UNK_208_1852(UNVERIFIED_OP.toInt()), // v232 2049
    CASH_SHOP_OUTFIT(UNVERIFIED_OP.toInt()), // v232 2050
    CASH_SHOP_UNK_208_1854(UNVERIFIED_OP.toInt()), // v232 2051
    CASH_SHOP_UNK_208_1855(UNVERIFIED_OP.toInt()), // v232 2052
    CASH_SHOP_UNK_208_1856(UNVERIFIED_OP.toInt()), // v232 2053
    CASH_SHOP_UNK_208_1857(UNVERIFIED_OP.toInt()), // v232 2054
    CASH_SHOP_UNK_208_1858(UNVERIFIED_OP.toInt()), // v232 2055
    CASH_SHOP_UNK_208_1859(UNVERIFIED_OP.toInt()), // v232 2056
    CASH_SHOP_UNK_227_1996(UNVERIFIED_OP.toInt()), // v232 2057
    CASH_SHOP_UNK_227_1997(UNVERIFIED_OP.toInt()), // v232 2058
    CASH_SHOP_UNK_208_1861(UNVERIFIED_OP.toInt()), // v232 2059
    CASH_SHOP_SURPRISE_ITEM_RESULT(2774), // v271: CCashShop table 0x142058140 -> 0x14203f340, 1 type: 0xb8 open done, 0xb7 / 0xb9 failed, 0xba multi; v232 2066
    CASH_SHOP_UNK_208_1867(UNVERIFIED_OP.toInt()), // v232 2068
    CASH_SHOP_UNK_213_1931(UNVERIFIED_OP.toInt()), // v232 2075
    CASH_SHOP_UNK_216_1957(UNVERIFIED_OP.toInt()), // v232 2076
    CASH_SHOP_UNK_208_1879(UNVERIFIED_OP.toInt()), // v232 2077

    // CAuctionMan::OnPacket
    AUCTION_RESULT(2787), // v271 (v265 2660): auction stage 0x1427b1d70 -> 0x142b03800; types as v265 up to 56, 57/58 gone
    UNK_INTS_2791(2792), // 272 0x144987f60: 4 n, int rows; the same for every account
    UNK_TIMED_ENTRIES_2793(2794), // 272 0x144988030: 4 n, n x (4 id, 1, 1, FILETIME, FILETIME, 4); one entry (id 194) for every account
    UNK204_1799(UNVERIFIED_OP.toInt()), // v232 2079

    // CUIHandler::OnPacket
    ATTENDANCE_EVENT_INFO(UNVERIFIED_OP.toInt()), // v232 2081
    UNK200_1779(UNVERIFIED_OP.toInt()), // v232 2082
    ARK_FISHING_INFO(UNVERIFIED_OP.toInt()), // v232 2083
    UNK200_1781(UNVERIFIED_OP.toInt()), // v232 2084
    UNK200_1782(UNVERIFIED_OP.toInt()), // v232 2085
    UNK200_1783(UNVERIFIED_OP.toInt()), // v232 2086
    TOWER_OF_OZ_TIMER_INFO(2797), // 272 0x144989c70: 4 timer type, then the type-1 (Tower of Oz) window 0x1454acc20: 4 state, 4 ms left, 4, 4 max ms, 4 quest (42011); GMS answers every USER_TIMER_REQ with it
    // 1 skipped
    CLEAR_RESULT(UNVERIFIED_OP.toInt()), // v232 2089
    UNK200_1786(UNVERIFIED_OP.toInt()), // v232 2090
    UNK200_1787(UNVERIFIED_OP.toInt()), // v232 2091
    UNK200_1788(UNVERIFIED_OP.toInt()), // v232 2092
    CHAR_SECURITY_MESSAGE(UNVERIFIED_OP.toInt()), // v232 2093
    JIGSAW_PUZZLE(UNVERIFIED_OP.toInt()), // v232 2095
    CONTENTS_GUIDE_REWARD_LIST(2801), // v271 UI router 0x1444f5810 case 0xabf -> 0x140700c70
    DAILY_GIFT_INIT(2803), // v265 2676; v271 UI router 0x1444f5800 (base 2741); calendar ends with one more list
    DISGUISE(2727), // 271.5 2678, 272 0xaa6 from the client
    UNK_FLAG_2748(2749), // 272 0x1438758c0: 1; 0 resets the global 0x1494b7a78, else 4 S 1 1 and three lists; 00 at every field entry (512 sends)
    SOME_GIFT_THING(UNVERIFIED_OP.toInt()), // v232 2097
    DIMENSIONAL_MIRROR(2807), // v271 (v265 2680): UI router 0x1444f5800 -> 0x1444f6cf0, reads as v265
    UNK200_1795(UNVERIFIED_OP.toInt()), // v232 2099
    // contents dispatcher 0x143ebfcb0 (2664-2739)
    UNION_RESULT(2809), // v271 (v265 2682): UI table 0x1444f5800 (base 2741) -> 0x1444f6d80 // 0x143ec10d0: int unclaimed coins, byte open artifact tab, union block 0x1411ffc00; opens the Legion window
    UNION_REQUEST_FAIL(2810), // v271 (v265 2683): -> 0x1444f7010 -> 0x144f0dc20 (2) // 0x144911970: short 1/2 "while using", 3 "incapacitated", 4 "in the middle of a task"
    UNION_UNCLAIMED_COIN(2811), // v271 (v265 2684): -> 0x1444f7060 (reads only while the Legion window exists) // 0x143ec13b0: int unclaimed coins (open Legion window)
    ARCANE_SYMBOL_ENHANCE(2812), // 272 0x1449892a0: 4 mode, 4 result (+4 worn slot for mode 1); GMS answers a merge with 0 0, a level up with 1 0 slot
    GRAND_SYMBOL_ENHANCE_RESULT(2814), // 272 0x144989b00: same reads as SACRED_SYMBOL_ENHANCE_RESULT, its messages name 1714000 Tallahart
    AUTH_SYMBOL_ENHANCE(UNVERIFIED_OP.toInt()), // v232 2102
    PARTICIPATION_EVENT(UNVERIFIED_OP.toInt()), // v232 2103
    UNK200_1799(UNVERIFIED_OP.toInt()), // v232 2104
    STAR_STAMP_CLAIM_NOTE(UNVERIFIED_OP.toInt()), // v232 2105
    DREAM_DEFENDER_RANKING(UNVERIFIED_OP.toInt()), // v232 2106
    UNION_RANKING(UNVERIFIED_OP.toInt()), // v232 2107
    UNK200_1803(UNVERIFIED_OP.toInt()), // v232 2108
    ONLY_SEALED_RUNE_MSG(UNVERIFIED_OP.toInt()), // v232 2109
    UNK214_1990(UNVERIFIED_OP.toInt()), // v232 2110
    UNK200_1806(UNVERIFIED_OP.toInt()), // v232 2111
    UNION_COIN(2824), // v271 (v265 2697): -> 0x1444fad20 (4 4) // 0x143ec46e0: int seconds until the unclaimed coins are full (<0 clears), int cap; popup when QR 18098 coin == cap
    UNK200_1809(UNVERIFIED_OP.toInt()), // v232 2113
    UNK200_1810(UNVERIFIED_OP.toInt()), // v232 2114
    ALLIANCE_RANK_UNLOCK_MSG(UNVERIFIED_OP.toInt()), // v232 2115
    UNK200_1812(UNVERIFIED_OP.toInt()), // v232 2116
    UNK200_1813(UNVERIFIED_OP.toInt()), // v232 2117
    // not in this sub
    UNK214_1999(UNVERIFIED_OP.toInt()), // v232 2118
    UNK214_2000(UNVERIFIED_OP.toInt()), // v232 2119
    UNK217_2001(UNVERIFIED_OP.toInt()), // v232 2120
    // back to sub
    REWARD_CLAIMED_FAIL(UNVERIFIED_OP.toInt()), // v232 2121
    REWARD_CLAIMED_SUCCESS(UNVERIFIED_OP.toInt()), // v232 2122
    UNK200_1816(UNVERIFIED_OP.toInt()), // v232 2123
    UNK228_2135(UNVERIFIED_OP.toInt()), // v232 2124
    OPEN_DAILY_QUEST_BOARD(UNVERIFIED_OP.toInt()), // v232 2125
    UNK200_1818(UNVERIFIED_OP.toInt()), // v232 2126
    UNK200_1819(UNVERIFIED_OP.toInt()), // v232 2127
    UNK200_1820(UNVERIFIED_OP.toInt()), // v232 2128
    UNK200_1821(UNVERIFIED_OP.toInt()), // v232 2129
    UNK200_1822(UNVERIFIED_OP.toInt()), // v232 2130
    UNK200_1823(UNVERIFIED_OP.toInt()), // v232 2131
    UNK200_1824(UNVERIFIED_OP.toInt()), // v232 2132
    UNK200_1825(UNVERIFIED_OP.toInt()), // v232 2133
    UNK200_1826(UNVERIFIED_OP.toInt()), // v232 2134
    UNK200_1827(UNVERIFIED_OP.toInt()), // v232 2135
    UNK205_1901(UNVERIFIED_OP.toInt()), // v232 2136
    UNK205_1902(UNVERIFIED_OP.toInt()), // v232 2137
    UNK205_1903(UNVERIFIED_OP.toInt()), // v232 2138
    UNK205_1904(UNVERIFIED_OP.toInt()), // v232 2139
    UNK223_2051(UNVERIFIED_OP.toInt()), // v232 2140
    UNK223_2052(UNVERIFIED_OP.toInt()), // v232 2141
    OZ_BUY_RESULT(UNVERIFIED_OP.toInt()), // v232 2142
    UNK227_2081(UNVERIFIED_OP.toInt()), // v232 2143

    // Unk sub
    UNK202_1857(UNVERIFIED_OP.toInt()), // v232 2154; *
    UNK202_1858(UNVERIFIED_OP.toInt()), // v232 2155
    UNK202_1859(UNVERIFIED_OP.toInt()), // v232 2156
    UNK202_1860(UNVERIFIED_OP.toInt()), // v232 2157
    UNK202_1861(UNVERIFIED_OP.toInt()), // v232 2158
    UNK202_1862(UNVERIFIED_OP.toInt()), // v232 2159

    // Unk
    UNK220_2054(UNVERIFIED_OP.toInt()), // v232 2165
    UNK220_2055(UNVERIFIED_OP.toInt()), // v232 2166
    UNK220_2056(UNVERIFIED_OP.toInt()), // v232 2167
    UNK220_2057(UNVERIFIED_OP.toInt()), // v232 2168
    UNK220_2058(UNVERIFIED_OP.toInt()), // v232 2169
    UNK220_2059(UNVERIFIED_OP.toInt()), // v232 2170
    UNK220_2060(UNVERIFIED_OP.toInt()), // v232 2171
    UNK220_2061(UNVERIFIED_OP.toInt()), // v232 2172
    UNK220_2062(UNVERIFIED_OP.toInt()), // v232 2173
    UNK220_2064(UNVERIFIED_OP.toInt()), // v232 2175
    UNK220_2065(UNVERIFIED_OP.toInt()), // v232 2176

    // ..
    UNK220_2068(UNVERIFIED_OP.toInt()), // v232 2179
    UNK220_2069(UNVERIFIED_OP.toInt()), // v232 2180
    UNK220_2070(UNVERIFIED_OP.toInt()), // v232 2181
    UNK220_2071(UNVERIFIED_OP.toInt()), // v232 2182
    UNK220_2072(UNVERIFIED_OP.toInt()), // v232 2183
    UNK220_2073(UNVERIFIED_OP.toInt()), // v232 2184

    // CFuncKeyMappedMan::OnPacket (3 below CStage::OnPacket)
    FUNC_KEY_MAPPED_MAN_INIT(2934), // v271 (v265 2784): stub 0x143812ea0; 4 key presets now
    PET_CONSUME_HP_INIT(2936), // v271 (v265 2786): stub 0x143812ea0 case 0xb3f, int item
    PET_CONSUME_MP_INIT(2939), // v271 (v265 2787): case 0xb42, int item (0xb40/0xb41 are new)
    PET_CONSUME_AC_INIT(2940), // v271 (v265 2788): case 0xb43, int item

    // CUIEgoEquip::OnPacket
    GOLD_HAMMER_ITEM_UPGRADE_RESULT(2925), // v271 (v265 2775): 0x1434db6b0 (2855..2868 = v265 2762..2775)
    GOLD_HAMMER_ITEM_UPGRADE_REQUEST(2826),
    UNK_PREMIUM_GIFTS_2828(2829), // 272 0x14498b090: 4 n x (1 (1 S S) 4 (1 S S)): PC Cafe / premium time login gifts; the same for every account

    // ZeroWeaponGrade
    EGO_EQUIP_GAUGE_COMPLETE_RETURN(2954), // v271 (v265 2802): 0x14461b4b0 (cmp 0xb51), empty; v265 RE CUIEgoEquip::OnPacket 0x143fe4280 (2801..2806 via 0x142ead830): empty
    EGO_EQUIP_CREATE_UPGRADE_ITEM_COST_RESULT(2955), // v271 (v265 2803): 0x14461b4b0 (cmp 0xb51), 4 4 4 1 1 1; v265 RE: 4 type, 4 meso, 4 wp, 1 ask, 1, 1 sealed
    EGO_EQUIP_CHECK_UPDATE_ITEM_RESULT(2956), // v271 (v265 2804): 0x14461b4b0 (cmp 0xb51), 1 S 4; v265 RE: 1 ok, S error, 4 slot
    GUILD_ATTEND_MAP_INFO(2859), // v271 only: router 0x1444f5800 -> 0x14086ab70: 4 n {4 map}, 4 m {4 lo, 4 hi}, 4 version
    UNK_ENTRIES_2861(2862), // 272 0x14064bd20: 4 n, n x (4 4 4 S); two entries with "2606_6" for every account
    UNK_EVENT_ACHIEVEMENTS_2865(2866), // 272 0x14498b570: 4 4 4 n x (4 4 S S 4 4 4 S 4 4 4): Nenne/TuTu hunts ("Hunt 100 Tutu Clones", keys 59600_1 ...); the same for every account
    UNK_JOB_STAGES_2866(2867), // 272 0x14498b5d0: 4 S 4 n x (4 4 4 S 4 4 S S 4) per job (Aran, Demon, Evan, Lumi ...) with BtNormal/BtQuestion/Stage/cdirec_N; the same for every account
    UNK_2868(2869), // 272 0x14498b6e0: 4 n, n x (4 x9 S 4 4 4 4 S S 4 S 4); the same for every account
    OPEN_NAMED_UI(2874), // v272.3: 1, string "UIHousingManager"
    UNK_EVENT_BENEFITS_2874(2875), // 272 0x14498b810: event item benefits ("Double-click to obtain the Viva Unlimited Elixir", Hyper Teleport Rock every 30 minutes); a few variants
    UNK_REWARD_POINTS_2875(2876), // 272 0x14498c040: n x (4 4 B8 B8 ... S ... S 4 4): "Press the [Button] to receive 100 Reward Points." rows; the same for every account
    EGO_EQUIP_COMPLETE(2957), // v271 (v265 2805): 0x14461b4b0 (cmp 0xb51); v271 2805 is GUILD_ATTEND_MAP_INFO; v265 RE: 1 success, 1 effect (2794 is a CField sub-router, not this)

    // Inheritance
    INHERITANCE_BEGIN(UNVERIFIED_OP.toInt()), // v232 2214
    INHERITANCE_INFO(2960), // v271 (v265 2808): 0x14474fc00 (cmp 0xb57); 1, 7 x 4, 1, 4 x 4 (v265 6 x 4 at the end); v265 RE CUIInheritance 0x14412a980 (2807..2811 via 0x142ead870): 1 open, 7 ints, 1 a [if a: 6 ints]
    INHERITANCE_COMPLETE(2961), // v271 (v265 2809): 0x14474fc00, 1; v265 RE: 1 max rank notice, closes the window
    INHERITANCE_FAILED(2962), // v271 (v265 2810): 0x14474fc00, empty; v265 RE: empty ("Try again later."), closes the window
    INHERITANCE_END(UNVERIFIED_OP.toInt()), // v232 2218

    // CFieldAttackObjPool::OnPacket        v223.1
    FIELD_ATTACK_CREATE(2970), // v271 (v265 2818): 0x143558de0 (2913..2924) -> 0x14355a080, 4 4 4 4 1 4 4 1
    FIELD_ATTACK_REMOVE_BY_KEY(2971), // v271 (v265 2819): 0x14355a750, 4
    FIELD_ATTACK_REMOVE_LIST(2877),
    MAPLE_RELAY_BLOCK_FIELD(2878), // 272 0x1444fa260: 1 closes the Maple Relay windows and blocks their key, 0 releases it; GMS sends it twice after the SET_FIELD of every field change, 1 in 57 fields (resources/data/maple-relay-blocked-272.tsv)
    UNK_2879(2880), // 272 0x14498c250: 4 4 B8 B8 4 x7; a different FILETIME each login
    UNK_200_1900(UNVERIFIED_OP.toInt()), // v232 2229
    FIELD_ATTACK_SET_ATTACK(2976), // v271 (v265 2824): same router, 4 obj, 4 attack
    // 272.3 router 0x1439672a0 -> per-object 0x1439673e0 (int object id first): 0xba1 0x1439642b0 byte boarded, int,
    // int char id (clears the client's request lock); 0xba2 0x143964320 byte (got off); 0xba3 0x143964940 int, byte
    FIELD_ATTACK_RESULT_BOARD(2977),
    FIELD_ATTACK_RESULT_GET_OFF(2978),
    FIELD_ATTACK_PUSH_ACT(2979),
    SHINE_PASS_CONFIG(2886), // 272 UI::OnPacket 0x144989100 -> 0x1405e9a50 -> 0x1405e9940: int type (3), int flag (0 inactive / 1 active -> start FT, end FT, 8 ints, int capSec, int n, n x long thresholds, int bonusExpPct, int bonusDropPct)
    UNK_203_1930(UNVERIFIED_OP.toInt()), // v232 2235
    FIELD_ATTACK_INFO(UNVERIFIED_OP.toInt()), // v232 2236

    // CBattleRecordMan::OnPacket       v223.1
    DOT_DAMAGE_INFO(2983), // v271 (v265 2831): 0x141f06c30 (2925..2934), reads as v265
    KILL_DAMAGE_INFO(2985), // v271 (v265 2833): 0x141f06c30 (2925..2934), reads as v265
    BATTLE_DAMAGE_INFO(2986), // v271 (v265 2834): 0x141f06c30 (2925..2934), reads as v265
    SERVER_ON_CALC_REQUEST_RESULT(2987), // v271 (v265 2835): 0x141f06c30 (2925..2934), reads as v265
    AGGRO_RANK_INFO(2988), // 272 0x142276360: 4 n, n x (str name, 4, 4, 4); GMS sends it with AGGRO_RANK_INFO_NAME on the same names right before it, during boss fights (values 50 50 100 or 100 0 100)
    AGGRO_MONITORING_INFO(2893),
    SKILL_DAMAGE_LOG(2894),
    MINIGAME_EVENT_LIST(2902), // 272 0x1438c0fd0: event minigame entries (HundredShooting, BullsAndCows, multiBingo, mapleLIVE, BloomingRace ...); the same for every account
    REQUEST_STATUS_CHECK(2993), // v271 (v265 2841): answer to In REQUEST_STATUS_CHECK: int id, byte (matches GMS)
    UNK_SKILL_SLOTS_3008(3009), // 272 0x1429114d0: 4 n (must be 100), 100 x (1, 1 slot, 4 skill id) via 0x140574ec0; GMS fills them with the character's skills (Erda Shower 400001036, Sol Janus 500001000)
    UNK_IGNORED_3009(3010), // 272 0x1429114d0 does nothing for this number: 3 bytes; 00 00 00 for a new character
    MOBS_DEFEATED_INC(2990), // v271 0x141f06c30 case 2933 -> 0x141f0b160: no payload, while recording +1 Enemies Defeated (inc [+0x98]) (v232 2244)

    // CUIEgoEquip  ::OnPacket continued
    SOCKET_CREATE_RESULT(UNVERIFIED_OP.toInt()), // v232 2246

    // CEventGroupMan::OnPacket
    INVITATION_INFO(UNVERIFIED_OP.toInt()), // v232 2247
    INVITATION(UNVERIFIED_OP.toInt()), // v232 2248
    INVITATION_FAIL(UNVERIFIED_OP.toInt()), // v232 2249
    INVITATION_ACCEPT(UNVERIFIED_OP.toInt()), // v232 2250
    EVENT_GROUP_INFO(UNVERIFIED_OP.toInt()), // v232 2251
    EVENT_GROUP_PACKET(UNVERIFIED_OP.toInt()), // v232 2252

    // CStarPlanetMatchingMan::OnPacket
    OPEN_UI_STAR_PLANET(UNVERIFIED_OP.toInt()), // v232 2255
    REGISTER_ACK_STAR_PLANET(UNVERIFIED_OP.toInt()), // v232 2256
    UNREGISTER_ACK_STAR_PLANET(UNVERIFIED_OP.toInt()), // v232 2257
    WAIT_ASSENT_STAR_PLANET(UNVERIFIED_OP.toInt()), // v232 2258
    TRANSFER_STAR_PLANET(UNVERIFIED_OP.toInt()), // v232 2259
    ERROR_STAR_PLANET(UNVERIFIED_OP.toInt()), // v232 2260

    // CStarPlanetInvitationMan::OnPacket
    RUN_MATCHING_INVITATION(UNVERIFIED_OP.toInt()), // v232 2263
    REGISTER_INVITATION_ACK(UNVERIFIED_OP.toInt()), // v232 2264
    END_INVITATION(UNVERIFIED_OP.toInt()), // v232 2265

    // CField::OnPacket  v204.1
    UNK204_1942(UNVERIFIED_OP.toInt()), // v232 2244

    // CMonsterLife::OnPacket  v204.1
    UNK204_1975(UNVERIFIED_OP.toInt()), // v232 2277
    UNK204_1976(UNVERIFIED_OP.toInt()), // v232 2278
    UNK204_1977(UNVERIFIED_OP.toInt()), // v232 2279
    UNK204_1978(UNVERIFIED_OP.toInt()), // v232 2280
    UNK204_1979(UNVERIFIED_OP.toInt()), // v232 2281
    UNK204_1980(UNVERIFIED_OP.toInt()), // v232 2282
    UNK204_1981(UNVERIFIED_OP.toInt()), // v232 2283
    UNK204_1983(UNVERIFIED_OP.toInt()), // v232 2285
    UNK204_1984(UNVERIFIED_OP.toInt()), // v232 2286
    UNK204_1985(UNVERIFIED_OP.toInt()), // v232 2287
    UNK204_1986(UNVERIFIED_OP.toInt()), // v232 2288
    UNK204_1987(UNVERIFIED_OP.toInt()), // v232 2289
    FARM_LEVEL_UP(UNVERIFIED_OP.toInt()), // v232 2290
    UNK204_1989(UNVERIFIED_OP.toInt()), // v232 2291
    UNK204_1990(UNVERIFIED_OP.toInt()), // v232 2292
    UNK204_1991(UNVERIFIED_OP.toInt()), // v232 2293
    UNK204_1992(UNVERIFIED_OP.toInt()), // v232 2294
    UNK204_1993(UNVERIFIED_OP.toInt()), // v232 2295
    UNK204_1994(UNVERIFIED_OP.toInt()), // v232 2296
    UNK204_1995(UNVERIFIED_OP.toInt()), // v232 2297
    UNK204_1996(UNVERIFIED_OP.toInt()), // v232 2298
    UNK204_1997(UNVERIFIED_OP.toInt()), // v232 2299
    UNK204_1998(UNVERIFIED_OP.toInt()), // v232 2300
    UNK204_1999(UNVERIFIED_OP.toInt()), // v232 2301
    UNK204_2000(UNVERIFIED_OP.toInt()), // v232 2302
    UNK204_2001(UNVERIFIED_OP.toInt()), // v232 2303
    UNK204_2002(UNVERIFIED_OP.toInt()), // v232 2304
    UNK204_2003(UNVERIFIED_OP.toInt()), // v232 2305
    UNK204_2004(UNVERIFIED_OP.toInt()), // v232 2306
    UNK204_2005(UNVERIFIED_OP.toInt()), // v232 2307
    UNK204_2006(UNVERIFIED_OP.toInt()), // v232 2308
    UNK204_2007(UNVERIFIED_OP.toInt()), // v232 2309
    UNK204_2008(UNVERIFIED_OP.toInt()), // v232 2310
    UNK204_2009(UNVERIFIED_OP.toInt()), // v232 2311
    UNK204_2010(UNVERIFIED_OP.toInt()), // v232 2312
    UNK204_2012(UNVERIFIED_OP.toInt()), // v232 2314
    UNK204_2014(UNVERIFIED_OP.toInt()), // v232 2316
    UNK204_2015(UNVERIFIED_OP.toInt()), // v232 2317
    UNK204_2016(UNVERIFIED_OP.toInt()), // v232 2318
    UNK204_2017(UNVERIFIED_OP.toInt()), // v232 2319
    UNK204_2018(UNVERIFIED_OP.toInt()), // v232 2320
    UNK204_2019(UNVERIFIED_OP.toInt()), // v232 2321

    // CMonsterUnk::OnPacket  v204.1
    UNK204_2022(UNVERIFIED_OP.toInt()), // v232 2324
    UNK204_2023(UNVERIFIED_OP.toInt()), // v232 2325
    UNK204_2024(UNVERIFIED_OP.toInt()), // v232 2326
    UNK204_2025(UNVERIFIED_OP.toInt()), // v232 2327
    UNK204_2026(UNVERIFIED_OP.toInt()), // v232 2328
    UNK204_2027(UNVERIFIED_OP.toInt()), // v232 2329
    UNK204_2028(UNVERIFIED_OP.toInt()), // v232 2330
    UNK204_2029(UNVERIFIED_OP.toInt()), // v232 2331
    UNK204_2030(UNVERIFIED_OP.toInt()), // v232 2332

    // sub_14BF240  v204.1
    UNK204_2036(UNVERIFIED_OP.toInt()), // v232 2333

    // CField_GiantBoss::OnPacket       v223.1
    GOLLUX_MINI_MAP(3032), // v271 (v265 2884): GiantBoss field 1435d1370, 4 + n x (S S)
    GOLLUX_PORTAL_OPEN(3033), // v271 (v265 2885): GiantBoss field 1435d1370, S 4
    UNK_FLAG_3036(3037), // 272 0x1438f9d30: 1 (only while 0x14956c028 exists); 0 at login

    // CField::OnPacket       v223.1
    UNK204_2039(UNVERIFIED_OP.toInt()), // v232 2341

    // sub_149B4E0       v223.1
    UNK204_2040(UNVERIFIED_OP.toInt()), // v232 2342
    UNK204_2041(UNVERIFIED_OP.toInt()), // v232 2343

    // CField::OnPacket       v223.1
    UNK204_2042(UNVERIFIED_OP.toInt()), // v232 2344

    NODESTONE_RESULT_BULK(UNVERIFIED_OP.toInt()), // v265 481; v271 gemstones answer through MATRIX_RESULT 500 type 1 // v265 RE 0x1453c22b0: int, int n, n x (int icon, level, skill1, skill2, skill3)

    // CUserLocal soul weapon results (local dispatcher 0x144de0270)
    SOUL_ENCHANTER_RESULT(1603), // v271 (v265 1516): local table, 1
    SOUL_OPTION_RESULT(1604), // 272 0x145a392f0 (272.2 0x145a39430): 1 success, 1 destroyed, 4 weapon, 4 soul; fires the Enhance window's Soul Weapon event

    // CUserLocal monster marks (local dispatcher 0x144de0270)
    ATTACK_MONSTER_DEBUFF_MARK(1546), // v271 (v265 1465): int skill, int max stack, int, int n, n x (int mob, int delay), int attack skill
    SET_MOB_ADVENTURER_MARK(1547), // v271 (v265 1466): int skill, byte isSet; set: rest is read by the mark object of that skill
    ATTACK_ADVENTURER_MARK(1548), // v271 (v265 1467): 4 4 4 4 4 4: int original skill, int skill, int, int n, n x (int mob, int)
    UNK_LOCAL_INT_1565(1566), // 272 0x145bdda50 -> 0x1458e5e90 table case 0x1459ec2a0: 4, kept at user local +0xcb68 only when the character has Grand Orbital Flame 12110020; 0 at login

    MANNEQUIN_RESULT(430), // v271 (v265 417): ctx 0x145af6520, B1 B1 B4 as v265; v265 RE CWvsContext 0x1454f28c0: B1 type, B1, B4, then more; messages via 0x1428b5020 (mannequin StringPool 0x3700..)
    ERDA_LINK_INFO(751), // v271 (v265 699): ctx 0x145a1c6e0, reads as v265; v271 699 is USER_REPORT_RESULT; v265 RE CWvsContext 0x145413570: decoder 0x1406525d0 (int n, n x (stone, int, level), byte, int m, m x int)
    ERDA_LINK_RESULT(752), // v271 (v265 700): ctx 0x145a1c790, B4 as v265; v265 RE CWvsContext 0x145413620: int type; 0/1: int code + (stone, B4 category[, before, after]); 2 clears
    BEAUTY_ALBUM_RESULT(753), // v271: CWvsContext 0x14599f4f0 -> 0x145b05db0: 1 album type, 1 mode, 1 (unread); BeautyAlbumMode
    BOSS_MISSION_INFO(776), // 272 0x1412bcb70: 4 4 4 4 4 S B4 S records: per-boss challenge texts ("Challenge on Hard Mode", "Start with a Death Count of 2", "Hit Lotus with laser 5 times"); the same for every account
    UNK_LISTS_778(778), // 272 0x141495620: nested int lists (4 4 4 2 2 2 2 rows); the same for every account
    // Seren field (fieldType 270/271, OnPacket 0x1427bd720)
    SEREN_SUN_GAUGE(2263), // v271 (v265 2164): Seren field 0x142d89350 -> 0x142d8a230, 4 4 as v265; 0x1427be2c0: int max, int cur; 271.5 2226, 272 0x8d6 from the client
    SEREN_SUN_CLOCK(2264), // v271 Seren phase 2 field 0x142d8ade0: 4 type, then by type (SerenSunClock); 271.5 2227, 272 0x8d7 from the client
    SEREN_SKILL_POSITIONS(2265), // v271 (v265 2166): Seren field -> 0x142d89610, 8 x 4 as v265; 271.5 2228, 272 0x8d8 from the client
    SEREN_FIELD_RESET(2266), // v271 (v265 2167): Seren field -> 0x142d898e0, no reads as v265; 271.5 2229, 272 0x8d9 from the client
    SEREN_SUN_PHASE(2262), // v271 Seren phase 2 field 0x142d8add0 -> 0x142d8af00: int phase (1 noon, 2 dusk, 3 midnight, 4 dawn): BGM + effect; 271.5 2225, 272 0x8d5 from the client
    SEREN_RAY_OF_LIGHT(2269), // v271 Seren phase 2 field -> 0x142d8b010: int key, int ms; the client answers In 1646 when the time is up; 271.5 2231, 272 0x8dc from the client
    // Kalos fields 292/293 (P1 0x142d0ad10, P2 0x142d0ba90)
    GUARDIAN_ANGEL_SLIME_FIELD(2273), // v271 Guardian Angel Slime fields (fieldType 279, 0x142d49510): int type, body (GuardianAngelSlimeFieldPacket); 271.5 2235, 272 0x8e0 from the client
    BLACK_MAGE_FIELD_TIMER(2272), // v271 Black Mage fields (14184eb70 -> vt+0x4f8): int type; 2 = int ms to the next big pattern (P1 Shrieking Wall 40000, P2 70000), 1 = phase over, 3 = failed; 271.5 2234, 272 0x8df from the client
    KALOS_FIELD_RESULT(2274), // v271 P1 0x142d0ad40, P2 0x142d0bf30: int type, int sub, body (KalosFieldPacket); 271.5 2236, 272 0x8e1 from the client

    // CWvsContext boss reward storage (jump table index 0x9c/0x9d)
    BOSS_REWARD_STORAGE(162), // v271 (v265 156): CWvsContext 0x1459c8620; lists and record (B8 4 4 8 B8 B8) as v265; 0x1453bf820: 5 x (int n, n items), int n records; refreshes the inventory BossReward panel
    BOSS_REWARD_STORAGE_RESULT(163), // v265 157 // 0x1453bf900: int type (5 = can't open while incapacitated)

    // Kaling field (base OnPacket 0x14245eb00)
    KALING_SEASON_PICK(2276), // v271 Kaling's Four Seasons hub (fieldType 312, 0x142a115a0): int type; 0 init (int count, per member: int charId, 4 pick, int pick-extra, byte ready, 480 packed look, str name, int job; then FileTime deadline; 0x140405760), 1 member (int charId + block; 0x140405160), 2/6 notices 0x3f41/0x3f6d, 3 pick (int charId, 4 pick, int extra), 4 ready (int charId, byte), 5 member left (int charId); 271.5 2238, 272 0x8e3 from the client
    KALING_FIELD_EVENT(2277), // v271 (v265 2175): Kaling field 0x1429ffbc0 -> 0x1429ffe50, as v265 (59 reads); 0x14245ed90: int subtype 0x3e9.., per-subtype body; 271.5 2239, 272 0x8e4 from the client
    KALING_SPRING_RESULT(2278), // v271 Qiongqi's field 0x142a088a0 -> 0x142a08a20: int type; 0 = int ms to the next disturbance (Torn Spring); 271.5 2240, 272 0x8e5 from the client
    KALING_ELECTRIC_EVENT(2279), // v271 (v265 2177): Taowu field 0x142a03010 -> 0x142a03280, as v265 (65 reads); 271.5 2241, 272 0x8e6 from the client
    ARKARIUM_SCREEN_CRACK(2275), // v271 Arkarium field 0x142d00ba0 -> 0x142d00c30: int type, int ms; 1 = warning timer (In 1707 byte 1 when up), 2 = crack timer + warning text (In 1707 byte 2, byte, byte); 271.5 2237, 272 0x8e2 from the client
    KALING_HUNDUN_FIELD(2280), // v271 Hundun's field 0x142a08d00 -> 0x142a08ff0: int type; 1 = int field skill; 2 = byte on [8 bar max]; 4 = byte, int mob, str, 2, str, 20 zero (GMS); 5 = int ms; 6 = 8 bar value; 7 = int mob template; 271.5 2242, 272 0x8e7 from the client
    KALING_FIELD_RESULT(2282), // v271 (v265 2180): -> 0x1429ffdc0, as v265; 0x14245ed00: int type; 0 = int willpower, 1 = 3 x (int, byte), 2 = int, 3 = (0x140358830) byte; 271.5 2244, 272 0x8e9 from the client
    // Lotus fields 368-370 (OnPacket 0x142808410; 2248 -> 0x142807600)
    LOTUS_ALERT_GAUGE(2286), // v271: 0x142808e30, 4 type; 0 = create (4 difficulty, 4 phase, 4 mode, 4 gauge, 4 gauge2; difficulty 3: no UI), 1 = 4 gauge, 4 reason (0), 1; 2 = the same for gauge2; 3 = 4 mode (0 off, 1 alert, 2 overload off, 3 overload on; 0x141f38cc0); 271.5 2247, 272 0x8ed from the client
    // Limbo fields 380-385 (OnPacket 0x1422155f0)
    LIMBO_FIELD_RESULT(2290), // 272 0x142b64a70 -> switch 0x142b64ab0 (jump table 0x142b64b70, 0-15): int type; 0 = int phase, int Spirit Purification energy, int risk; 1 = int phase, int energy, byte used; 2 = int risk; 3 = int (new in 272, 0x142b66d10); 4, 5 = byte side (turn soon, turn), field type 383 (vtable 0x147d2cb98): 4 no body, 5 int form (0x142b6f5b0); 13 = int skill, int, str platform; 271.5 2250 had no type 3 (turns 3 and 4, platform 12); GMS type 4, type 5, type 13
    // pattern-system boss fields, Baldrix 411-417 (OnPacket 0x1417a63d0)
    BOSS_PATTERN_FIELD_RESULT(2708), // v271 (v265 2593): pattern field 0x141b6d940 -> 0x141b6e5d0 -> 0x141b6e7a0 (= v265 0x1417a70a0, 39 reads); 0x1417a7060: int type; 7 = byte effect, int value for the 4-digit deathCountNumber (0x1417a70a0); 271.5 2666, 272 0xa93 from the client
    UNK_CHAR_ID_2713(2714), // 272 no exported handler: 4 character id (own at login, others in the map later)
    BLAST_PARTY(2716), // 272 Blast field OnPacket 0x141b58730 (0xa9c): 4 sub; 0 add (4 id, str, 4), 1 remove (4 id), 2 level/EXP (4 id, 4, 4, double ratio -> main UI EXP bar), 3 (4 id, str, 4), 4 (4 id, 4)
    LUXE_SAUNA_EXP(2717), // 272.3 Luxe Sauna Room field (993263300, type 448) override 0x145dc8630: 8 EXP gained so far, 8 of it under the Red PC penalty; each send counts a tick in the room window; see LuxeSaunaPacket
    MVP_RESORT_EXP(2718), // 272 MVP Resort field (993267600) override 0x145dd7160 of CField 0x143863540: 8 EXP gained so far, 8 (on GMS); stored at field+0x868 (+0x18, +0x28), UI refresh 0x145ddc820. GMS: every 5 s while in the resort, +40,328,634 per send
    UNK_FIELD_INT_2723(2724), // 272 0x1438f40f0: 4 n, records with strings; 0 at every field entry (512 sends)
    ZODIAC_EVENT_STATE(899), // v271 field table 0x1434bf920: 4 event id, 1 on, 8 end time; looks up Etc/ZodiacEvent.img/<id>/info questId
    EVENT_SWITCH_STATE(898), // v271 field table 0x1434bf720: 4 event id, 1 on, 8 end time when on; ids 0x48e 0x493 0x497 0x49e 0x507 0x52a 0x76c each set their own event flag
    RATE_EVENT_NOTICE(740), // v271 0x145ad0d40: the [Event] drop/exp rate event will take place / has ended notices; schedule entries with %02d:%02d times
    UNK_TIME_WINDOW_741(741), // 272 0x146051ff0: 1 on, then FILETIME start and end -> ctx+0x596c; off resets them; GMS sends 0 at login
    MEDAL_OBTAINED_MESSAGE(1468), // v271 0x145492670: 4, 4 medal id -> chat line "Obtained <%s> medal."
    SACRED_SYMBOL_ENHANCE_RESULT(2813), // v271 0x1444f7740: Sacred Symbol enhance failure and max-level messages; next to ARCANE_SYMBOL_ENHANCE
    UNK_LEVEL_GOALS_2814(2815), // 272 0x144989f10: 1 4 n x (4 4 (S 4 4 S 4 ...)) 4 4: "Lv. 205!\nClear Monster Park <Vanishing Journey> 2x" .. "Lv. 220!\nComplete Lachelein Story Quest"; the same for every account
    ENCHANT_EFFECT(1034), // v271 0x1450a4b60: 1 success, plays Effect/BasicEff.img/Enchant/Success or Failure
    QUEST_ARRIVED_EFFECT(1479), // v271 0x1454cfcb0: Effect/BasicEff.img/QuestEffect/<name>, "A quest has arrived" light bulb notice
    UNK_LOCAL_INT_1486(1487), // 272 local-user dispatcher 0x145bdda50 (case not resolved): 4, 0 at every field entry (501 sends)
    MOB_STUN_IMMUNE_MESSAGE(1508), // v271 0x1454ea760: 4, 4 mob; shows "Protected by monster's unique energy and cannot be stunned." throttled to 30 s
    DRAGON_BALL_UPDATE(732), // v271 0x145a19300: 4, 1, 1, 1; UI/UIWindow.img/DragonBall_A and DragonBall_B windows
    UNK_CHECK_VALUE_738(738), // 272 0x145f93950: 4 mode (0 list, 1 clear, 3 compare, 4 text); 3 compares the int with 0x1492160b8+0x14 and answers In 1327 2 when it differs; GMS sends 3, 0x0C3F32A8
    SKIN_EQUIP_MESSAGE(702), // v271 0x1417063f0: mode 0 "The %s skin has been equipped", 1 "has been enabled"; 4 skin id
    EQUIP_POLISH_RESULT(2836), // 272 0x1425663f0: 4 code (0 polished, 1 failed, 3-12 error box); 15 = the rows: 4 sub-type, 4 n, n x 36-byte row; GMS sends 15, 1, 90 rows in the login burst
    UNK_ID_LIST_2836(2837), // 272 0x14045abc0: 4 n (1147), n ints; the same for every account
    UNK_2837(2838), // 272 0x1410acd30: 4 4 4 4 then rows; the same for every account
    PROTECTED_TICK_REPLY(3016), // v271 protected socket code (no case in the exported dispatcher, like 2958): empty body, GMS answers each empty In 1967 about 30 ms later; no client state read
    CTX_CHAR_DOUBLE_MAP(603), // v271 ctx 0x1459fe200: 4 n, n x (4 charId, 8 double) replaces the map at ctx+0x45c8; GMS sends one with the player's own id and 20.0 every few seconds in boss fights, n 0 otherwise
    UNK_REPORT_SEED_604(604), // 272 0x145f8aee0: 4 -> ctx+0x5728, the key 0x1414180c0 puts in the In 690 report every 300000 ms; GMS rotates 10 values, about every 7 minutes
    CTX_STORED_INT(692), // 272 0x145f5e5f0: 4, stored at ctx+0x40bc (0 when the client starts); read only by 0x145f8ea60 (< 5000, else < limit) for Cassandra's Crystal Ball (80004127, 80004136-80004139, limit 15000), so without it the client counts the player as always in combat. GMS sends it about every 5 s in every field (also idle and in towns): ms since the player's last attack (USER_*_ATTACK and some skill uses, not USER_AFFECTED_AREA_FOR_SCREEN_ATTACK), 0 right after an attack; a field change resets it, so it then reads the channel's uptime. Not sent: which skill uses count is not settled and we have no Crystal Ball
    ULTIMA_DAILY_ATTEND_TABLE(693), // 272 0x140bd0a20: the DailyAttend_2026_06 tree (quest ids, spDice, tileData, item/item2 rewards, Config, Hero, Utility); the same for every account, sent at channel entry with the other content tables; the reward slots of UI 1795/1797 bind to it by itemIDRtPath ("DailyAttend_2026_06/item/<n>/id"), see UltimaRewardTable
    UNK_MODE_697(697), // 272 0x145f8ede0: 2 mode (5, 6, 9) on ctx+0x5888; GMS sends 9 at login
    UNK_PLAYABLE_BOSS_700(700), // 272 0x141092f60: S, (4 4) and (8 8) maps: a playable-boss game (Lucid, Gaon, Keira, playable_boss_lucid, elements, classes); the same for every account
    EVENT_KEY_CONFIG(701), // 272 0x1405ca630: S "UI/UIChangeBurning.img/Lucid/EventKeyConfig", 36 skill ids 80004200-80004235, then per-key B1 rows; the same for every account
    FIELD_TAG_STATE_INIT(934), // v271 field table 0x1434db170: 4 n, n x (S tag, 1, 1, 4); empty at nearly every field entry, filled for about 25 maps (event and story states such as off/backOff, lightSpring, core_open); the per-map values are not derivable from our data
    USER_COMMON_ID_PAIR(1071), // 272 0x1457f2410 (user dispatcher 0x145bdda50 case 0x42e): 4, 4 at user+0x2430/0x2434, both zeroed unless the first is an emoji item 3120000..3129999; GMS sends the char id and 0, 0 at login and after every slot move (not a bag push)
    MOB_PERCENT_AND_MAX(1835), // v271 mob router 0x143c52ee0: 4 percent (previous kept at +0x12a4), 8 max at CMob+0x12a8; 0 to above 0 builds a mob gauge; GMS boss runs send 100 down to 0 with max 21000000 or 10500000
    MOB_EFFECTS(1836), // v271 mob router: 4 mob, then while a 1 byte: S path, 4 repeat (-1 = loop), 1 + S sound; client 0x143cade69; 271.5 1804, 272 0x72b from the client
    MOB_PATH_EFFECT(1853), // v271 mob router 0x143cadfd5: 4 mob, S path, 4 placement (-1 = from the data, 0x143bcaaf0), 4 flag, 4 with sound + 4 mob template (its mob sound; Seren's Dawn forms 8880603/8880633/8880653 play sound 0x4d); 271.5 1819, 272 0x73c from the client
    UNK_871(897), // v271 field table 0x1434bf700: 1 stored at CField+0x2db0; GMS sends 0 at every field entry
    FIELD_TAG_VISIBLE_INIT(932), // v271 field table 0x1434db0c0: 1 flag, 4 n, n x (S tag, 1 visible); GMS sends 0, 0 at every field entry
    KEPT_BUFF_SKILL_SET(577), // v271 ctx 0x145b62f00: 4 n, n x 4 skill ids kept at local data +0x158; the buff copy 0x14111cf40 keeps the buffs of these skills (and long consumable buffs) and drops the rest; GMS sends the same 49 ids at every field entry
    EVENT_OBJECT_STATE(556), // v271 ctx 0x145ace290: 4 event id, 1 on, 4; ids 0x188b4 and 0x7a4fa build or drop an event object; GMS sends 0x7a4fa off, 0
    USER_LOCAL_INT_LIST(1516), // v271 CUserLocal table 0x1454ee500: 1 on; if on 4 n, n x 4 (kept as an int set); GMS sends 0 (drops it)
    USER_LOCAL_INT_LISTS(1526), // v271 CUserLocal table 0x1454f9550: 1 on; if on 4 n, n x 4, 4 n, n x 4; GMS sends 0
    FIELD_UI_GUIDE(1609), // 272 local-user dispatcher 0x145bdda50: 4 field, 4 mode; 3 = highlight: S anchor "lt", 4 UI, 4 left 4 top 4 right 4 bottom (0 0 0 0 = the window); 4 = clear; 1 = 4 quest, S key, S value (Lethe tutorial)
    UNK_LOCAL_LONGS_1528(1529), // 272 local-user dispatcher 0x145bdda50 (case not resolved): 8 8, different at every send (on GMS)
    FIELD_ANNUAL_EVENT_INFO(895), // v271 field table 0x1434bf470: 1, 4, 4, 4, S image path under UI/UIAnnualEvent.img, 4, 4, 1, 8 double, 1, 1, 1, 1 [4, 4, 1, 8]; GMS sends the same event record at every field entry
    UNK_915(942), // v271 field table (handler stub 0x14345f8ea, layout unresolved): GMS sends 1 byte, 0 (1 in about 1 percent)
    FIELD_OBJECT_VIEW(946), // 272 0x1438E5700: int mode, 1 -> field vtable +0x438 (CField 0x1438E5740: str tag, int on; CField_GuardianAngelSlime 0x143151C30 adds a 16-byte view rect)
    UNK_916(943), // v271 field table (handler stub 0x14345f8ea, layout unresolved): GMS sends int 0 at every field entry
    USER_PAIR_LIST(1016), // v271 user pool 0x145678250: 4 n (capped at 1,000,000), n x (4 char id, 4 char id) replaces the list at 0x145678240; GMS sends 0 at every field entry, one pair only in a Lucid/Will run
    CTX_RATIO_SYNC(530), // v271 ctx 0x1459ffd30: 4 value; when it differs from the client's own ((a * b / 20 + 1) * 100 / 20, or -2) the client answers In 477 with its value; GMS sends -1/-2 first, then the answer back after every SET_FIELD
    SET_SERVER_FILETIME(531), // 272 0x14604a7e0: FILETIME -> ctx+0x48a8 with the tick at ctx+0x48b0; 0x14604a770 returns it plus the ticks since (the client's server clock)
    UNK_CHAR_RECORD_538(538), // 272 0x146073570: 4 4 (2 4 8 S) (B8 B8 4 4 4 1 4 S 4 S S S 4 4) 1; holds the character's id and name, 86 bytes at login
    UNK_MODE_539(539), // 272 0x146073680: B1 mode, then by mode (0x66: 4 n records via 0x140f0e9d0); GMS sends 0x66 with n 0 at login
    UNK_DOUBLE_540(540), // 272 0x145f7d910: double -> ctx+0x4958 (no exported reader); 1.0 at login
    UNK_DATE_RANGES_541(541), // 272 0x145f7de90: records with yyyymmdd start/end strings (2016-2023); the same for every account
    CHARACTER_CREATE_TIME(503), // v271 ctx 0x145ac8120: FILETIME (UTC, to the minute) kept at ctx+0x44e8; Send Package refuses characters made less than 3 days ago (0x143e24b10, StringPool 0x23af), events check it against their start
    ITEM_USE_UNLOCK(1575), // v271 0x14550ea30: empty; clears the request lock at ctx+0x24b8 and restarts its timer (0x1459ab710), which 0x1459ab560 checks before item use; GMS sends it last after every potion use
    FIELD_TAG_INT_INIT(818), // v271 field table 0x1434eced0: 4 n, n x (S tag, 4); GMS sends 0 at every field entry
    UNK_DEATH_1105(1105), // 272: GMS sends it as a Specter Blast champion goes down (4 char id, 4 1889530, 4 44, 8 -1, 1 1; fields Unknown)
    UNK_RESPAWN_COUNTDOWN_2406(2406), // 272: 4 seconds; GMS sends 10 as a Specter Blast champion goes down (the respawn follows 10 s later)
    NO(UNVERIFIED_OP.toInt()), // 271.5 9999, 272 number not verified

    ;

    /** Java kept a `short`; the wire reads it that way. */
    @get:JvmName("getValue")
    val `value`: Short = v.toShort()

    /** Whether this header is logged at all; the chatty per-frame ones are not. */
    fun isSpamHeader(): Boolean = SPAM.contains(this)

    companion object {

        /** Headers whose packets are too frequent to log. */
        private val SPAM: List<OutHeader> = listOf(
        ISSUE_RELOGIN_COOKIE,
        ALIVE_REQ,
        PING_CHECK_RESULT,
        PRIVATE_SERVER_PACKET,
        MOB_CTRL_ACK,
        CHAT_MSG,
        MOB_HP_INDICATOR,
        STAT_CHANGED,
        MOB_CHANGE_CONTROLLER,
        MOB_MOVE,
        FAMILIAR_MOVE,
        REMOTE_MOVE,
        REMOTE_EMOTION,
        EXCL_REQUEST,
        NPC_MOVE,
        DROP_LEAVE_FIELD,
        TEMPORARY_STAT_RESET,
        PET_MOVE,
        NPC_ENTER_FIELD,
        NPC_CHANGE_CONTROLLER,
        MOB_ENTER_FIELD,
        RESULT_INSTANCE_TABLE,
        TEMPORARY_STAT_SET,
        MOB_STAT_SET,
        MOB_STAT_RESET,
        MOB_SKILL_DELAY,
        MOB_FORCE_CHASE,
        ANDROID_MOVE,
        CREATE_OBSTACLE,
        BLACK_MAGE_OBSTACLE,
        REMOTE_SET_TEMPORARY_STAT,
        QUEST_RESULT,
        SUMMONED_MOVE,
        EGO_EQUIP_CREATE_UPGRADE_ITEM_COST_RESULT,
        WILL_MOONLIGHT_STATUS,
        )

        /** Every header with a verified v265 value, by op. Unverified ones are left out on purpose. */
        private val opMap: MutableMap<Short, OutHeader> = HashMap<Short, OutHeader>()

        init {
            for (header in entries) {
                if (header.`value` != UNVERIFIED_OP) {
                    opMap[header.`value`] = header
                }
            }
        }

        @JvmStatic
        fun getOutHeaderByOp(op: Int): OutHeader? = opMap[op.toShort()]

        @JvmStatic
        fun isSpamHeader(outHeader: OutHeader): Boolean = SPAM.contains(outHeader)
    }
}
