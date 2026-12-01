package net.swordie.ms.handlers.header;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.util.Util;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.*;

import static net.swordie.ms.ServerConstants.UNVERIFIED_OP;

/**
 * Values are GMS v265.3. UNVERIFIED_OP marks entries with no known v265 value yet (the old v232 value is in the
 * trailing comment); they are never matched on receive.
 */
public enum InHeader {
    LEAVE_BUTTON_PRESSED(-1),
    DUMMY_CODE(100),
    BEGIN_SOCKET(101),
    SECURITY_PACKET(102),
    PERMISSION_REQUEST(113),
    LOGIN_BASIC_INFO(114),
    CHECK_LOGIN_AUTH_INFO(115),
    VIEW_CHANNEL_REQUEST(118),
    SELECT_WORLD(119),
    CHECK_SPW_REQUEST(121),
    CHAR_SELECT(122),
    CLIENT_LOADING_TIME_LOG(123),
    CHECK_SPW_EXIST_REQUEST(124),
    SELECT_CHARACTER(126), // ?
    MIGRATE_IN(125),
    SELECT_ACCOUNT(127),
    WORLD_INFO_REQUEST(131),
    CHECK_DUPLICATE_ID(132),
    WORLD_LIST_REQUEST(133), // the reference tree's LOGOUT_WORLD; resets the client's world list, 7 ints + 1 byte
    PERMISSION_REQUEST_FAKE(134),
    CHECK_LOGIN_AUTH_INFO_FAKE(135),
    CREATE_MAPLE_ACCOUNT_FAKE(136),
    SELECT_ACCOUNT_FAKE(137),
    SELECT_WORLD_FAKE(138),
    SELECT_CHARACTER_FAKE(139),
    CREATE_NEW_CHARACTER_FAKE(140),
    CREATE_NEW_CHARACTER(141),
    DELETE_CHARACTER(144),
    RESERVED_DELETE_CHARACTER_CONFIRM(145),
    RESERVED_DELETE_CHARACTER_CANCEL(146),
    RENAME_CHARACTER(147),
    EXCEPTION_LOG(148),
    EXCEPTION_LOG_2(149),
    PONG(150),
    SOCKET_NOTICE_151(151), // v271 new, sender 0x1431fcac0 in the socket class: 4 (0 at world select); no reply
    PRIVATE_SERVER_PACKET(153),
    RESET_LOGIN_STATE_ON_CHECK_OTP(154),
    CHANGE_SPW_REQUEST_OLD(UNVERIFIED_OP), // v232 135
    // v271: 151 is new (socket sender 0x1431fcac0), so v265 151..162 are +1 (157..163 by send-site alignment)
    CHECK_SOW_REQUEST_FAKE(157),
    CHECK_OTP_REQUEST(158),
    CHECK_DELETE_CHARACTER_OTP(159),
    CHECK_OTP_FOR_WEB_LAUNCHING_REQUEST(160),
    CREATE_SECURITY_HANDLE(161),
    ALBA_REQUEST(162),
    UPDATE_CHARACTER_CARD_REQUEST(163), // v271 sender 0x1439cd2d0 (the SET_PHYSICAL_WORLD_ID handler); no reply
    ALIVE_ACK(169), // v271 (v265 168)
    PING_CHECK_ACK(170), // v271 in-game answer to PING_CHECK_RESULT: 11 opaque ints
    CLIENT_ERROR(172), // v271 (v265 171): the client's copy of a packet it failed to read
    APPLY_HOTFIX(175), // v271 (v265 174)
    SERVER_STATUS_REQUEST(177), // v271 (v265 176), bracket only
    LOGIN_FILE_CHECK_REPORT_SINK(178), // 272 0x1416ffc90 (sibling of 177, same function): 4 index, 4 5, 2 len, hashed file entries; ~190 per login right after the world pick, GMS answers none
    WVS_SET_UP_STEP(180), // v271 (v265 179): login setup step numbers (0x11..0x1d at start)
    WVS_CRASH_CALLBACK(181), // v271 (v265 180): sender 0x1431f9f40, S
    SELECT_CHARACTER_AFTER_CREATE(185), // v271 (v265 184): sent by the create result 0x1439ca2f0, 4 1 S S
    CHAR_POSITION_CHANGE(186), // v271 (v265 185): sender 0x14206a6f0, 4 account, 4 n, n x 4
    UNK288_169(UNVERIFIED_OP), // v232 169
    ANTI_MACRO_RESPONSE(192), // 272 senders 0x142e88520 / 0x142e7a860: 4 anti-macro type, S typed answer; the drawing test sends 4 type + n x (4 x, 4 y) (0x142f748c0)
    SOME_CHANNEL_INFO_REQUEST(UNVERIFIED_OP), // v232 182
    WORLD_STATUS_REQUEST(184), // v271 (v265 183): sender 0x1439d21b0, 1 4 4 1 4 (Burning dialog)
    USE_AUTH_SERVER(194), // v271 (v265 192)
    CHANGE_SPW_REQUEST(156), // v271 (v265 155): no plain sender in either client; +1 from the 151 insert, unverified
    CHAR_SELECT_NO_PIC(UNVERIFIED_OP), // v232 190
    AUTH_FAILURE(200), // v271 (v265 198): sender 0x145900f00
    CREATE_NEW_CHARACTER_CHECKER(182), // v271 (v265 181): sender 0x1439be2d0, S
    WORLD_LEAP_REQUEST(209), // v271 (v265 207): sender 0x1439d33d0, 4
    CLIENT_LOCALE_REPORT(210), // v271: three ints, each the client's Windows locale id (0x0409 on an en-US PC), sent at character select after SELECT_WORLD_RESULT_ACK; no literal send site (built off the usual path); GMS doesn't reply
    LOGIN_PANEL_NOTICE(208), // v271 0x143a82520 (v265 206, never handled): byte from the world/channel panel, no reply
    USER_GET_TIME_REQUEST(226), // v271 (v265 223): sender 0x1439c0b40, 4 S S S
    SPECIAL_LOGIN_AUTH_REQUEST(231), // v271 (v265 228); byte, int token (the hook's "WebStart <int>")
    UNK232_195(UNVERIFIED_OP), // v232 195; before login, 8-byte machine/session value
    UNK232_197(UNVERIFIED_OP), // v232 197; empty, right after CHECK_SPW_EXIST_REQUEST
    DONE_LOADING(UNVERIFIED_OP), // v232 198
    SOME_DATE_REQUEST(UNVERIFIED_OP), // v232 199

    BEGIN_USER(249), // 271.5 247; 272 = +2 like every C2S number from 239 (USER_TRANSFER_FIELD_REQUEST 252 -> 254)
    USER_TRANSFER_FIELD_REQUEST(254), // v271 (v265 248); the portal form has no plain client sender: layout as v265, unverified
    USER_TRANSFER_CHANNEL_REQUEST(255), // v271 (v265 249): send-site alignment, 1 4
    USER_TRANSFER_TO_HUB_REQUEST(256), // v265 250
    WORLD_TRANSFER_REQUEST(UNVERIFIED_OP), // 271.5 251, 272 number not verified
    WORLD_TRANSFER_SHINNING_STAR_REQUEST(UNVERIFIED_OP), // v265 252; v271 252 is USER_TRANSFER_FIELD_REQUEST
    WORLD_LEAP_IN_GAME_REQUEST(257), // 272 0x145e653e0 sender: int target world, then 5 zero bytes
    USER_MIGRATE_TO_CASH_SHOP_REQUEST(258), // v271 (v265 253): send-site alignment, 4 1
    USER_MIGRATE_AUCTION_REQUEST(259), // v271 (v265 254): sender 0x145999f10, 4 (v265 B4 4); the server reads nothing
    USER_MIGRATE_TO_MONSTER_FARM(UNVERIFIED_OP), // v232 208
    USER_MIGRATE_TO_MONSTER_FARM_BY_INVITE_ITEM(UNVERIFIED_OP), // v232 209
    USER_TRANSFER_ASWAN_REQUEST(UNVERIFIED_OP), // v232 210
    USER_TRANSFER_ASWAN_READY_REQUEST(UNVERIFIED_OP), // v232 211
    ASWAN_RETIRE_REQUEST(UNVERIFIED_OP), // v232 212
    USER_REQUEST_PV_P_STATUS(UNVERIFIED_OP), // v265 257; v271 257 is USER_MIGRATE_AUCTION_REQUEST
    USER_MIGRATE_TO_PVE_REQUEST(263), // v265 258
    USER_MOVE(265), // v271 (v265 260): bracket 262=259/264=261, test-14 bytes; path grammar v271 (MovementInfo)
    USER_SIT_REQUEST(266), // v271 (v265 261): sender 0x1459c2220, 2
    USER_PORTABLE_CHAIR_SIT_REQUEST(267), // v271 (v265 262): sender 0x1459c1380, 4 4 4 1 4 4 4 + chair data (+0x48 encoders equal)
    USER_EMOTICON_ITEM_USE_REQUEST(UNVERIFIED_OP), // v232 217
    USER_DANCE_STOP_REQUEST(271), // v271 (v265 266): send-site alignment
    USER_MELEE_ATTACK(272), // v271 (v265 267): senders 0x1453d9550 etc. (ctor 0x10e); new int after the mask byte and per mob before the damage lines
    USER_SHOOT_ATTACK(273), // v271 (v265 268): sender 0x143393730; same two new ints
    USER_MAGIC_ATTACK(274), // v271 (v265 269): sender 0x143391400; same two new ints
    USER_BODY_ATTACK(275), // v271 (v265 270): bracket only (no literal sender in either client), medium
    USER_AREA_DOT_ATTACK(276), // v271 (v265 271): senders 0x1455e9a10/0x1455f4290, melee deltas
    USER_AREA_DOT_ATTACK_NO_AREA(277), // v271: sender 0x1455ee5a0 (Angelic Buster, GMS 234x): the area-dot sequence without the area object id and one int
    USER_AFFECTED_AREA_FOR_SCREEN_ATTACK(278), // v271 (v265 273): send-site alignment, same encode sequence
    //
    USER_HIT(280), // v271 (v265 275): sender 0x142a1bb00 (ctor 0x116); all 20 senders write as in v265
    //
    USER_CHAT(282), // v271 (v265 277): senders 0x143462310/0x1435631b0, 4 S 1
    USER_ITEM_LINKED_CHAT(283), // v271 by send-site alignment (high, same encode order), sender 0x143462310
    USER_AD_BOARD_CLOSE(284), // v265 279
    USER_EMOTION(285), // v271 (v265 280): 4 4 1
    ANDROID_EMOTION(286), // v265 281
    USER_ACTIVATE_EFFECT_ITEM(287), // v265 282
    USER_MONKEY_EFFECT_ITEM(UNVERIFIED_OP), // v265 283; v271 283 is USER_EMOTION
    USER_ACTIVATE_NICK_ITEM(291), // v271 (v265 284): send-site alignment, 4 4 (field entry sends 0 0)
    USER_ACTIVATE_DAMAGE_SKIN(292), // v271 (v265 285): senders 0x14269d611/6a3, B4 B4 [4 4] as v265
    USER_NICK_ITEM_PRESET_REQUEST(293), // 272 0x141944610: 4 mode; mode 0 (wear) adds 4 title, right after USER_ACTIVATE_NICK_ITEM (GMS)
    USER_ACTIVATE_DAMAGE_SKIN_PREMIUM(UNVERIFIED_OP), // v265 286 (the skill ring window); no v271 sender found
    USER_ACTIVATE_DAMAGE_SKIN_UNIT(294), // v271 (v265 287): 8 4; 271.5 291, 272 0x126 from the client
    USER_ACTIVATE_DAMAGE_SKIN_UNK(UNVERIFIED_OP), // collides with 285; probably a duplicate

    USER_DAMAGE_SKIN_SAVE_REQUEST(295), // v271 (v265 288): types 0/1/2/3/6/7 with the v265 bodies
    USER_DEFAULT_WING_ITEM(297), // v271 (v265 290): send-site alignment, 4 item
    USER_KAISER_TRANSFORM_WING(UNVERIFIED_OP), // v265 291; v271 291 is USER_ACTIVATE_DAMAGE_SKIN_UNIT (send sites: v271 295)
    USER_KAISER_TRANSFORM_TAIL(UNVERIFIED_OP), // v265 292; v271 292 is USER_DAMAGE_SKIN_SAVE_REQUEST (send sites: v271 296)
    USER_UPGRADE_TOMB_EFFECT(300), // v265 293
    USER_BAN_MAP_BY_MOB(301), // v271 (v265 294): send-site alignment
    USER_MONSTER_BOOK_SET_COVER(302), // v265 295
    USER_SELECT_NPC(303), // v271 (v265 296): 4 2 2 4
    USER_SCRIPT_MESSAGE_ANSWER(304), // v271 (v265 297): the 70 answer senders read as in v265
    USER_SHOP_REQUEST(306), // v271 (v265 299): senders 0x143fca830.. types 0-4 as v265, quantities 4 bytes
    USER_TRUNK_REQUEST(309), // v271 (v265 300): senders 0x144280600.. types as v265, quantities 4 bytes
    USER_STORE_BANK_REQUEST(UNVERIFIED_OP), // v232 252
    USER_PARCEL_REQUEST(310), // v271 (v265 301): senders 0x143e233a0 (5 claim), 0x143e23590 (6 delete), 0x143e24b00 / 0x143e26c40 (3 send), 0x143e2a990 (8 close), 0x141a3d810 (0/1 open)
    USER_EFFECT_LOCAL(312), // v271 by send-site alignment (high, same encode order), sender 0x1455b8120,0x1455b8250
    USER_SPECIAL_EFFECT_LOCAL(UNVERIFIED_OP), // v232 255
    USER_UNK214_259(UNVERIFIED_OP), // v232 256
    USER_CREATE_AREA_DOT_REQUEST(314), // v271 (v265 305): GMS 311 = 4, 4 skill, 4, 2 n, n x rect, 4 -1 (as the handler)
    USER_CREATE_MULTI_AREA_DOT_REQUEST(315), // v271 client 0x1454b78d0: reply to Out 1412
    USER_CREATE_HOLIDOM_REQUEST(316), // v265 307
    USER_RECIPE_COOLTIME_REQUEST(UNVERIFIED_OP), // v232 260
    AUCTION_REQUEST(319), // v271 (v265 310): 20 senders, bodies as v265; types 57+ are 2 lower (old-claim 40-42 gone)
    AUCTION_LEAVE_REQUEST(320), // v271 (v265 311): sender 0x142b14720, empty
    UNK233_264(UNVERIFIED_OP), // v232 263
    USER_GATHER_ITEM_REQUEST(323), // v271 (v265 314): 4 tick, 1 inv
    USER_SORT_ITEM_REQUEST(324), // v271 (v265 315): 4 tick, 1 inv
    BAG_GATHER_ITEM_REQUEST(330), // 272 client: 4 tick, 1 inv, 4 bag index (0-based), sent by the bag window Gather
    BAG_SORT_ITEM_REQUEST(331), // 272 client: same layout, sent by the bag window Sort
    USER_CHANGE_SLOT_POSITION_REQUEST(325), // 272 sender 0x145f20c90: 4 tick, 1 inv, 2 from, 2 to, 4 qty, B8, 4 item at from, 4 item at to
    USER_TEXT_EQUIP_INFO(326), // v271 (v265 317): send-site alignment, 4 S
    USER_POP_OR_PUSH_BAG_ITEM_TO_INVEN(327), // v265 318
    USER_BAG_TO_BAG_ITEM(328), // v265 319
    USER_POUR_IN_BAG_TO_BAG(UNVERIFIED_OP), // v265 320; v271 320 is USER_GATHER_ITEM_REQUEST (send sites: v271 326)
    USER_STAT_CHANGE_ITEM_USE_REQUEST(332), // v271 (v265 323): senders 0x1459afb70/0x1459b1860, 4 tick 2 slot 4 item 4
    USER_STAT_CHANGE_ITEM_CANCEL_REQUEST(333), // v271 (v265 324): 4
    USER_STAT_CHANGE_BY_PORTABLE_CHAIR_REQUEST(334), // v271 (v265 325): send-site alignment, same shape
    USER_MOB_SUMMON_ITEM_USE_REQUEST(335), // v271 (v265 326): send-site alignment, 4 2 4
    USER_PET_FOOD_ITEM_USE_REQUEST(336), // v271 (v265 327): send-site alignment, 4 2 4
    USER_TAMING_MOB_FOOD_ITEM_USE_REQUEST(337), // v271 (v265 328): send-site alignment, same shape
    USER_SCRIPT_ITEM_USE_REQUEST(338), // v271 (v265 329): sender 0x1459b4a00, 4 tick 2 slot 4 item 4
    USER_RECIPE_OPEN_ITEM_USE_REQUEST(339), // v271 (v265 330): send-site alignment, 4 2 4
    USER_CONSUME_CASH_ITEM_USE_REQUEST(340), // v271 (v265 331): every cash-use sender starts 4 0, 4 tick, 2 slot, 4 item; the cube one (0x1433df8a0) ends 1 1 S
    USER_ADDITIONAL_SLOT_EXTEND_ITEM_USE_REQUEST(UNVERIFIED_OP), // v265 332 (stamp, 4 2 2): no v271 sender, stamps removed
    USER_CASH_PET_PICK_UP_ON_OFF_REQUEST(341), // v271 (v265 333): send-site alignment, 4 1 1 4
    USER_CASH_PET_SKILL_SETTING_REQUEST(342), // v271 (v265 334): send-site alignment, 4 4 1
    USER_OPTION_CHANGE_REQUEST(UNVERIFIED_OP), // v232 282
    USER_DESTROY_PET_ITEM_REQUEST(343), // v271 (v265 335): send-site alignment, 4 B8
    USER_BRIDLE_ITEM_USE_REQUEST(344), // v271 (v265 336): send-site alignment, 4 2 4 4
    USER_SKILL_LEARN_ITEM_USE_REQUEST(345), // v271 (v265 337): send-site alignment, 4 2 4
    USER_SKILL_RESET_ITEM_USE_REQUEST(346), // 272 0x145f37520 (packet init 0x140ef7c10, not OutPacketInit): Use 2500000-2500999: 4 tick, 2 slot, 4 item; the cash ones go as 340
    USER_ABILITY_RESET_ITEM_USE_REQUEST(347), // 272 0x145f37a90: Use 2501000-2501999: 4 tick, 2 slot, 4 item; the cash ones go as 340
    USER_ABILITY_CHANGE_ITEM_USE_REQUEST(348), // 272 0x145f37fa0: Use 2502000: 4 tick, 2 slot, 4 item, B8, B8; the cash one goes as 340
    USER_EXP_CONSUME_ITEM_USE_REQUEST(UNVERIFIED_OP), // 340 is the AP change request
    USER_MONSTER_LIFE_INVITE_ITEM_USE_REQUEST(UNVERIFIED_OP), // v232 290
    USER_EXP_ITEM_GET_REQUEST(349), // v271 (v265 341): send-site alignment, 4 2 4
    USER_CHAR_SLOT_INC_ITEM_USE_REQUEST(350), // v271 (v265 342): send-site alignment, 2 4
    USER_CHAR_RENAME_ITEM_USE_REQUEST(UNVERIFIED_OP), // v232 293
    USER_KAISER_COLOR_CHANGE_ITEM_USE_REQUEST(351), // v271 (v265 343): send-site alignment, 4 4 1
    USER_MAP_TRANSFER_ITEM_USE_REQUEST(354), // v271 (v265 346): send-site alignment, 2 4 4
    // Between 297 and 301 a new Header was added
    USER_PORTAL_SCROLL_USE_REQUEST(355), // v271 (v265 347): send-site alignment, 4 2 4
    USER_FIELD_TRANSFER_REQUEST(356), // v271 (v265 348): send-site alignment, 4
    USER_TOWN_PORTAL_MOVE_REQUEST(357), // v271 (v265 349): the Town Portal window's Move button, 4 field id
    USER_UPGRADE_ITEM_USE_REQUEST(358), // 272 0x145f22df0: 4 2 2 2 2 1, then 1 and, when it is 1, the Enhance window's chances 4 4
    USER_UPGRADE_ASSIST_ITEM_USE_REQUEST(359), // v271 (v265 351): 4 2 2 2 1
    USER_HYPER_UPGRADE_ITEM_USE_REQUEST(360), // v271 (v265 352): 4 2 2 1 1
    USER_EX_ITEM_UPGRADE_ITEM_USE_REQUEST(361), // v271 (v265 353): sender 0x1433da170, 4 tick, 4 n, n x 2 use pos, 4 flame (negative = meso reset), 2 equip, 1 from window, 1 count, 1 1 S
    USER_MEMORIAL_EX_UPGRADE_ITEM_OPTION_REQUEST(362), // v271 (v265 354): sender 0x141a4a250, 4 pick (-1 = keep before), 1 1 S
    USER_KARMA_CONSUME_ITEM_USE_REQUEST(363), // v271 (v265 355): 4 2 2 2
    USER_EVENT_UPGRADE_ITEM_USE_REQUEST(364), // v271 (v265 356): 4 2 2 1
    USER_ITEM_OPTION_UPGRADE_ITEM_USE_REQUEST(365), // v271 (v265 357): 4 2 2 1
    USER_ADDITIONAL_OPT_UPGRADE_ITEM_USE_REQUEST(366), // v271 (v265 358): 4 2 2 1
    USER_EXCEPTIONAL_ITEM_USE_REQUEST(367), // v271 (v265 359): 4 1 2 1 2 1
    USER_EXCEPTIONAL_ENCHANT_REQUEST(368), // v271 (v265 360): B4 0 enhance / B4 1 extract, as v265
    USER_ITEM_SLOT_EXTEND_ITEM_USE_REQUEST(UNVERIFIED_OP), // v265 363 (stamp, 4 2 2): no v271 sender, stamps removed
    USER_DAMAGE_SKIN_ITEM_REPLACE_REQUEST(370), // v271: 4 tick, 4 slot, 4 item, 4 skin id; sent by Yes on "You already have this equipped"
    USER_WEAPON_TEMP_ITEM_OPTION_REQUEST(371), // v271 (v265 364): 4 1
    USER_ITEM_SKILL_SOCKET_UPGRADE_ITEM_USE_REQUEST(372), // v271 (v265 365): 4 2 2
    USER_ITEM_SKILL_OPTION_UPGRADE_ITEM_USE_REQUEST(373), // v271 (v265 366): 4 2 2
    USER_FREE_MIRACLE_CUBE_ITEM_USE_REQUEST(374), // v271 (v265 367): sender 0x1433df8a0, 4 tick, 2 cube, 2 equip, 4, 1 1 S
    USER_BONUS_MYSTICAL_CUBE_ITEM_USE_REQUEST(375), // v271 (v265 368): 4 tick, 2 cube, 4 item, 4 equip, 4, 1 1 S
    USER_BONUS_BRIGHT_CUBE_ITEM_USE_REQUEST(376), // v271 (v265 369): 4 tick, 4 item, 2 cube, 2 equip, 4, 1 count, 1 1 S
    USER_SET_CONVERSION_ITEM_USE_REQUEST(377), // 272 0x145f22d10 (scroll dragged onto the item, 0x1437e3d20, Item.wz forceReplace scrolls such as 2539000): 4 tick, 4 use slot, 4 scroll id, 4 equip slot, 1
    USER_EQUIPMENT_ENCHANT_WITH_SINGLE_UI_REQUEST(378), // v271 (v265 371): senders 0x1421f4980 (52) / 0x1421f4b50 (1 / 7) / scroll tab
    USER_SELF_ENCHANT_REQUEST(379), // v271 (v265 372): 4 4 4 B8
    USER_SELF_ENCHANT_REQUEST_2(380), // v271 (v265 373): 4 4 4 B8
    USER_POTENTIAL_MESO_RESET_REQUEST(715), // v271 (v265 697): sender 0x1433e0520, 4 type (-1 main, -2 bonus), 4 equip, 1 count, 1 1 S

    USER_ARCANE_SYMBOL_REQUEST(381), // v271 (v265 374): send-site alignment, 4 4 | 4 4 4 | 4 4 4 4
    USER_AUTHENTIC_SYMBOL_REQUEST(382), // v271 (v265 375): send-site alignment, same shapes
    USER_GRAND_AUTHENTIC_SYMBOL_REQUEST(383), // v271 (v265 376): send-site alignment, same shapes
    USER_UI_OPEN_ITEM_USE_REQUEST(UNVERIFIED_OP), // was 376 (that is the Grand Sacred Symbol request); no handler
    USER_BAG_ITEM_USE_REQUEST(385), // v271 (v265 378): send-site alignment, 4 2 4 1
    USER_ITEM_RELEASE_REQUEST(386), // v271 (v265 379): bracket 382/384, no literal sender in either client
    USER_ITEM_POSITION_LOCK_REQUEST(387), // 272 0x145f22b00: 4 tick, 4 inventory type, 4 slot, 1 lock; the Inventory window's pin button ('Locks an item's position.'), holds request lock 1, 500 ms apart; lock = not the item's pin bit (callers 0x144880920 / 0x144c18a50, item vtable +0x348)
    USER_UNK228_323(UNVERIFIED_OP), // v232 323
    USER_MEMORIAL_CUBE_OPTION_REQUEST(389), // v271 (v265 382): senders 0x141a4d920 (4 tick, 4 pick, 1 1 S) / 0x141a55ed0 (4 4)
    USER_MIRACLE_CIRCULATOR_OPTION_REQUEST(390), // v271 (v265 383): 4 tick, 1 keep new, 4 item, 1 preset
    USER_UNK227_322_MABYBE_FLAME(UNVERIFIED_OP), // v232 325

    USER_USE_NAVI_FLYING_SKILL_REQUEST(UNVERIFIED_OP), // v232 326
    USER_TOADS_HAMMER_REQUEST(392), // v271 (v265 385): 2 2 2
    USER_TOADS_HAMMER_HELP_REQUEST(393), // v271 (v265 386)
    ITEM_RENTAL_REQUEST(397), // 272 0x1426414c0 (271.5 394, 0x1422a5580): 1 0, 2 0, 2 row of UIItemRental's items; the window waits for ITEM_RENTAL_RESULT
    USER_CHANGE_SOUL_COLLECTION_REQUEST(401), // v271 Soul Collection window (sender 0x14236dfb0): 4 n, n x (4 inventory type, 4 slot); GMS answers CHANGE_SOUL_COLLECTION_RESULT
    USER_SELECT_SOUL_SKILL_UP_REQUEST(399), // v271 (v265 389): 4 1 4 4 4

    USER_ABILITY_UP_REQUEST(403), // v271 (v265 393): 4 B8
    USER_ABILITY_MASS_UP_REQUEST(404), // v271 (v265 394): 4 4 B8 4
    USER_DOT_HEAL(405), // v265 395
    USER_CHANGE_STAT_REQUEST(406), // v271 (v265 396): sender 0x145a660a0, 4 tick 2 hp 2 mp 1 (v265 had a mask)
    USER_CHANGE_STAT_REQUEST_BY_ITEM_OPTION(407), // v271 (v265 397): sender 0x145a66150 from the same recovery tick as 403, 4 tick 2 hp 2 mp (v265 had a mask); item-option recovery every 4 s
    LINK_SKILL_REQUEST(538), // v271 (v265 518): send-site alignment, 1 | 1 4
    USER_SKILL_UP_REQUEST(409), // v271 (v265 398): 4 4 4
    USER_SKILL_USE_REQUEST(1192), // v271 (v265 1156): ~50 senders 0x48d, same prefix + skill-use info 0x141099180; tail 0x141020f30 lost the int after the string
    USER_SKILL_UNK227_340(UNVERIFIED_OP), // v232 343
    USER_SKILL_USE_PRE_NOTICE(1194), // v271 senders 0x145649da0 / 0x1455bc690 (v265 1158): sent just before some USER_SKILL_USE_REQUESTs (Illium's Crystalline Wings); GMS sends no reply
    USER_SKILL_CANCEL_REQUEST(1195), // v271 (v265 1159): bracket only (no literal sender), low; the handler reads only the skill id
    USER_SKILL_PREPARE_STOP(1196), // v271 (v265 1160): senders 0x145445b00 etc., 4 1 4 as v265
    USER_SKILL_PREPARE_START(1197), // v271 (v265 1161): senders 0x1455c2860/0x14564da70; new int first
    USER_SKILL_KEYDOWN_STOP(1198), // v271 (v265 1162): skill id, -1; sent after PREPARE_STOP on key release (GMS sends no reply)
    USER_SKILL_KEYDOWN_CHARGE_REQUEST(UNVERIFIED_OP), // v232 348
    USER_DROP_MONEY_REQUEST(414), // v265 399
    USER_GIVE_POPULARITY_REQUEST(415), // v271 (v265 400): sender 0x145a67000, 4 char id, 1 up/down; GMS answers GIVE_POPULARITY_RESULT
    USER_PARTY_REQUEST(UNVERIFIED_OP), // v265 402; v271 402 is USER_DOT_HEAL
    USER_UNK218_347(UNVERIFIED_OP), // v232 352
    TEMPORARY_SKILL_BAR_LOADOUT_REQUEST(710), // 272 0x140fcf490: 4 bar (0x8b), 4 n, n x (S key, 4 value); GMS sends bar 139's slots before a Battlesim run (1_0..1_3 = 7..10)
    USER_CHARACTER_INFO_SELF_REQUEST(711), // v271 (v265 695): send-site alignment; 8 bytes, sent when a window opens
    USER_CHARACTER_INFO_REQUEST(712), // v271 (v265 696): GMS 703 before each 209: int tick, str name
    TRAP_SEED_PLACE_REQUEST(634), // v271: sender 0x141629af0, 4 area object id, 4 tick, 4 delay ms, 4 n, n x (4 x, 4 y); every attackDelay of a standing Trap Seed
    TRAP_SEED_TRIGGER_REQUEST(635), // v271: sender 0x14162c910, 4 area object id, 4 tick, 1, 4 n, n x 4 seed index
    USER_GUARD_AREA_REQUEST(703), // v271 (v265 687): sender 0x14539a990, 4 (0), 4 x 4 (guard area), the send's trailing int; sent while Reactive Focus guards
    BOSS_UI_REQUEST(718), // v271 (v265 700): sender 0x145b06680 (mov edx 0x2c4) via encoder 0x1403ef320 = v265 0x140342710 (4 1 1 4 1 1)
    CLIENT_FIELD_STATE_REPORT_SINK(719), // 272 0x1460891c0 (4 count, then a set of ids) and 0x146089620 (4 = 1): sent right after the field loads and every minute or so, GMS answers none
    BOSS_UI_NOTICE_ANSWER(720), // v271: sender 0x145b078c6 in 0x145b06fc0, the answer to Out 222: S event, 1 ok, 4 4 4, 4 id, 4 4 4
    USER_ACTIVATE_PET_REQUEST(418), // v271 (v265 403): sender 0x145a67310, 4 tick 2 slot
    USER_REGISTER_PET_AUTO_BUFF_REQUEST(419), // v271 (v265 404): senders 0x145a67880/0x145a67ab0, 4 pet 4 slot 4 skill 1
    USER_CHECK_TEMPORARY_STAT_DURATION_REQUEST(UNVERIFIED_OP), // v265 405 (RE 0x145542910: empty, context tick); v271 405 is GUILD_ATTEND_MAP_INFO_REQUEST
    GUILD_ATTEND_MAP_INFO_REQUEST(408), // v271 only: senders 0x14086aab0 / 0x14086ab20, 4 version (answered with Out 2805)
    USER_TEMPORARY_STAT_UPDATE_REQUEST(UNVERIFIED_OP), // v232 356
    USER_PORTAL_SCRIPT_REQUEST(421), // v271 (v265 406): 1 S 2 2
    USER_PORTAL_AREA_REQUEST(422), // 272 0x14590f780: touching a type 16 portal (an hRange/vRange area, Limbo's pt04): 1 field key, S portal, 2 x, 2 y; no other one until Out 178
    USER_PORTAL_TELEPORT_REQUEST(424), // v271 (v265 409): send-site alignment, 1 S 2 2 2 2 (seen: "pt_up01")
    USER_CALLING_TELEPORT_REQUEST(425), // v271 (v265 410): send-site alignment, 1 1 4
    USER_MAP_TRANSFER_REQUEST(426), // v271 (v265 411): send-site alignment, 1 1 4
    USER_ANTI_MACRO_ITEM_USE_REQUEST(UNVERIFIED_OP), // v232 362
    USER_ANTI_MACRO_SKILL_USE_REQUEST(UNVERIFIED_OP), // v232 363
    USER_ANTI_MACRO_REFRESH_REQUEST(UNVERIFIED_OP), // v232 364
    USER_CLAIM_REQUEST(428), // 272 0x145fea040: 1 type, S name, S reason, then a chat log list for every type but 0, 9, 13, 14
    USER_QUEST_REQUEST(429), // v271 (v265 414): 1 type, 4 quest, 4 npc, 2 2 [4]; QUEST_RESULT 12 sends 422 (7, quest)
    USER_MEDAL_REISSUE_REQUEST(430), // v271 (v265 415): send-site alignment, 4 4; 271.5 423, 272 0x1ae from the client
    USER_CALC_DAMAGE_STAT_SET_REQUEST(432), // v271 (v265 416): empty, sent by the TEMPORARY_STAT_SET/RESET handlers
    USER_B2_BODY_REQUEST(433), // v271 (v265 417): low alignment, but the packets carry short type + own char id
    USER_THROW_GRENADE(434), // v271 (v265 418): bracket 425/427; v265 body after a new leading int (Bat Swarm, Shadow Spark, Thunder Dive seen)
    USER_DESTROY_GRENADE(435), // v271 (v265 419): send-site alignment, 4 1 4
    USER_CREATE_AURA_BY_GRENADE(436), // v271 (v265 420): send-site alignment, 4 4 2 2 1 1 1
    USER_SET_MOVE_GRENADE(437), // v271 (v265 421): seen as int skill, int, 8 bytes, int, byte
    USER_MACRO_SYS_DATA_MODIFIED(440), // v271 (v265 424): sender 0x143a9bd00 -> 0x1407a1db0, 1 n (<= 5) x macro
    USER_SELECT_NPC_ITEM_USE_REQUEST(446), // v271 (v265 428): send-site alignment, 2 4
    USER_LOTTERY_ITEM_USE_REQUEST(447), // v271 (v265 429): send-site alignment, 2 4 1 4
    USER_ROULETTE_START_REQUEST(448), // v271 (v265 430): send-site alignment, 4
    USER_ROULETTE_RESULT_REQUEST(449), // v271 (v265 431): send-site alignment
    USER_ITEM_MAKE_REQUEST(450), // v271 (v265 432): sender 0x144798990 (mov edx, 0x1ba), 4 x 8, 1, 4 4 as v265
    USER_REPAIR_DURABILITY_ALL(UNVERIFIED_OP), // v232 380
    USER_REPAIR_DURABILITY(UNVERIFIED_OP), // v232 381
    USER_QUEST_RECORD_SET_STATE(UNVERIFIED_OP), // v232 382
    USER_SKILL_SEQUENCE_SKILLS(441), // v271 0x141c37ad0: the Sequence window's Skills store, same layout as Out 636
    USER_SKILL_SEQUENCE_RUN(443), // v272 senders 0x141f96a00 / 0x141e06970 (start: 1, tab, row), 0x141e078a0 / 0x141f96590 (stop: 0)
    USER_CLIENT_RESOLUTION_RESULT(452), // v265 434
    USER_FOLLOW_CHARACTER_REQUEST(453), // v265 435
    USER_FOLLOW_CHARACTER_WITHDRAW(454), // v265 436
    USER_SELECT_PQ_REWARD(UNVERIFIED_OP), // v232 386
    USER_REQUEST_PQ_REWARD(UNVERIFIED_OP), // v232 387
    SET_PASSENGER_RESULT(455), // v265 437
    USER_REQUEST_INSTANCE_TABLE(456), // v271 (v265 438): S 4 4; polled over and over ("hyper", 28, 0)
    // Item Pot: gone from the v265 client (no sender between 438 and 439, its strings unreferenced; the imps say
    // "can't be used now"), kept unnumbered
    USER_REQUEST_CREATE_ITEM_POT(UNVERIFIED_OP), // v232 390
    USER_REQUEST_REMOVE_ITEM_POT(UNVERIFIED_OP), // v232 391
    USER_REQUEST_INC_ITEM_POT_LIFE_SATIETY(UNVERIFIED_OP), // v232 392
    USER_REQUEST_CURE_ITEM_POT_LIFE_SICK(UNVERIFIED_OP), // v232 393
    USER_REQUEST_COMPLATE_TO_ITEM_POT(UNVERIFIED_OP), // v232 394
    USER_REQUEST_RESPAWN(457), // v271 (v265 439): send-site alignment
    USER_CONSUME_HAIR_ITEM_USE_REQUEST(458), // v271 (v265 440): sender 0x145af71b0, 4 4 2 4 1 B8 as v265
    USER_MIX_DYE_ITEM_USE_REQUEST(459), // v271 (v265 441): sender 0x145af8460, as v265; v265 RE 0x1454f44d0: Use-tab mix dye coupons
    USER_FORCE_ATOM_COLLISION(460), // v271 (v265 442): seen after Nether Shield, v265 body plus one int
    USER_DEBUFF_OBJ_COLLISION(461), // 272 0x143bd9d10 (271.5 In 453): 4 type (1 with a mob, 0 and 3 without), 4 mob object id or 0, then -1; Wild Hunter in combat; GMS answers nothing tied to it (no reply type above its random rate over 1091 requests, 271.5 and 272.3)
    USER_CREATE_LUCK_OF_THE_DRAW(463), // v265 445
    USER_UPDATE_PARTY_BUFF_AREA(464), // v265 446 // v232 403; v265 RE medium (empty, Benediction sender)
    USER_UPDATE_DEBUFF_OBJ(UNVERIFIED_OP), // v232 405
    UNKNOWN_OPCODE_447(465), // v265 447 // v265 RE 0x144e9a850: int time, on a skill cooldown gate; no handler
    USER_UPDATE_LAPIDIFICATION(467), // v271 (v265 449): int phase 1-4 while petrified, 0 = escape gauge emptied
    USER_REQUEST_CHARACTER_POTENTIAL_SKILL_RAND_VALUE_SET(468), // v271 (v265 450): send-site alignment, 1 4; v271 450 is USER_CONSUME_HAIR_ITEM_USE_REQUEST (send sites: v271 460); v265 RE: Honor reset
    USER_REQUEST_CHARACTER_POTENTIAL_SKILL_RAND_SET_UI(469), // v271 (v265 451): send-site alignment, 1 4 4; v271 451 is USER_MIX_DYE_ITEM_USE_REQUEST (send sites: v271 461); v265 RE: Circulator (Use)
    USER_REQUEST_CHARACTER_POTENTIAL_SKILL_CHANGE_PRESET(470), // v271 (v265 452): send-site/ctx alignment; v265 RE: byte preset
    USER_REQUEST_OCCUMPATION_DATA(UNVERIFIED_OP), // v265 453; v271 453 is USER_DEBUFF_OBJ_COLLISION
    USER_REQUEST_ASWAN_TIME_TABLE_CLIENT_INIT(UNVERIFIED_OP), // v232 411
    USER_PROTECT_BUFF_DIE_MAPLE_POINT_REQUEST(UNVERIFIED_OP), // v232 413
    USER_PROTECT_EXP_DIE_MAPLE_POINT_REQUEST(UNVERIFIED_OP), // v232 413
    USER_KEY_DOWN_AREA_MOVING(472), // v265 454
    USER_CHECK_WEDDING_EX_REQUEST(473), // v265 455
    USER_CATCH_DEBUFF_COLLISION(474), // v265 456
    USER_AFFECTED_AREA_CREATED(475), // v271 (v265 457): send-site alignment, 4 4; 271.5 467, 272 0x1db from the client
    USER_AFFECTED_AREA_REMOVED(476), // v271 (v265 458): send-site alignment, 4; 271.5 468, 272 0x1dc from the client
    USER_DAZZLE_HIT(480), // v271 (v265 459)
    USER_MESO_EXCHANGE_REQUEST(481), // v271 (v265 460): send-site/ctx alignment; v265 RE: byte subtype, sent from UIMesoMarket.img (no handler)
    GLOBAL_MESO_MARKET_REQUEST(482), // 272 0x14241fd40: UIGlobalMesoMarket sender, 4 type, order record 0x1405de6b0, str, 1 (same as 271.5 472)
    USER_GROUP_CHAIR_INVITE_REQUEST(483), // v271 (v265 462): send-site alignment; v265 RE 0x145469080: int target ("You cannot invite a player who has become a giant.")
    USER_GROUP_CHAIR_INVITE_RESPONSE(484), // v271 (v265 463): send-site alignment; v232 421; v265 RE medium (4 4=7/11/12)
    USER_GROUP_CHAIR_REMOVE_REQUEST(485), // v271 (v265 464): send-site alignment; v265 RE 0x145469240: int target ("You cannot eject that player from your Group Chair.")
    USER_GROUP_CHAIR_SIT_REQUEST(486), // v271 (v265 465): send-site alignment; v265 RE 0x145469330: int chair owner ("You cannot sit on a group chair.")

    ZERO_TAG(489), // v271 (v265 468): send-site alignment, 4 4
    ZERO_SHARE_CASH_EQUIP_PART(490), // 272 sender 0x145feb220: 4 body part, 1 share, 4 outfit page (-1 worn, 0-2 cash preset)
    ZERO_LAST_ASSIST_STATE(491), // v271 (v265 470): send-site alignment; 470 is USER_DAZZLE_HIT
    SHOOT_ATTACK_IN_FPS_REQUEST(492), // 272 sender 0x1459d8790 (v265 471): 4 tick, 2 x, 2 y, 4 n, n x (4 mob, 4, 4, 1, 4, 1, 2 2 2 2); GMS answers Out 1358 (1)

    USER_DRAGON_ACTION(495), // v271 (v265 474): send-site alignment, 4 4 4 as v265
    USER_DRAGON_BREATH_EARTH_EFFECT(496), // v271 (v265 475): send-site alignment, 4 4 4 4 4 4 as v265
    BGM_VOLUME_REPLY(487), // v271 sender 0x1459ffd20: 4 volume, only when it differs from the Out 524 value; no reply needed
    UNK212_437(UNVERIFIED_OP), // v232 432
    BROADCAST_MSG(UNVERIFIED_OP), // v232 433
    GROUP_MESSAGE(500), // v271 (v265 479): send-site alignment, same shape
    ITEM_LINKED_GROUP_MESSAGE(501), // v271 (v265 480)
    UNK209_434(UNVERIFIED_OP), // v232 436
    WHISPER(503), // v271 (v265 482): types 5 find, 6 whisper as v265
    ITEM_LINKED_WHISPER(504), // v271 (v265 483); v265 RE 0x142e78160 (same sender as WHISPER 482): 1=6 4 S S S + item link
    MESSENGER(505), // v271 (v265 484): send site, medium; not in the allow lists (UI_MESSENGER not ported)
    MINI_ROOM(506), // v271 (v265 485): the trade dialog's own sends (0x1f0); types from 16 on +2 (MiniRoomAction)
    UNK212_443(UNVERIFIED_OP), // v232 441
    PARTY_REQUEST(508), // v271 (v265 487): types 0-12 as v265, 14+ one higher (PartyHandler)
    PARTY_RESULT(509), // v271 (v265 488): reply types 47-49 = v265 44-46
    PARTY_INVITABLE_SET(510), // v271 (v265 489): send-site alignment, 1
    EXPEDITION_REQUEST(UNVERIFIED_OP), // v232 445
    PARTY_ADVER_REQUEST(UNVERIFIED_OP), // v232 446
    URSUS_PARTY_REQUEST(UNVERIFIED_OP), // v232 447
    GUILD_REQUEST(512), // v271 (v265 491): types renumbered (GuildRequestType.fromV271); v232 448; int type (GuildRequestType), ~50 client senders; join/accept/reject are types now
    GUILD_RESULT(513), // v271 (v265 492); v232 449; int type, str inviter, str self: declining an invitation
    GUILD_JOIN_REQUEST(UNVERIFIED_OP), // v232 450; GUILD_REQUEST type 3 in v265
    GUILD_JOIN_CANCEL_REQUEST(UNVERIFIED_OP), // v232 451; type 4
    GUILD_JOIN_ACCEPT(UNVERIFIED_OP), // v232 452; type 6
    GUILD_JOIN_REJECT(UNVERIFIED_OP), // v232 453; type 7
    GUILD_CONTENT_RANK_REQUEST(514), // v271 (v265 493); v232 454; byte 1 ranking popup, 5 contents page (0x14280e9d0/ea60)
    TOWER_RANK_REQUEST(UNVERIFIED_OP), // v232 455
    ADMIN(UNVERIFIED_OP), // v265 502; v271 502 is GUILD_REQUEST
    LOG(UNVERIFIED_OP), // v265 503; v271 503 is GUILD_RESULT (v271 LOG is 514 by send site)

    CLIENT_RESOURCE_ERROR(UNVERIFIED_OP), // v232 461; short-length string, e.g. PlaySE_0x80070057|ERR_DESC||UOL|Sound/...|SEV|15|
    FRIEND_REQUEST(526), // v271 (v265 505): account friends only, types renumbered (FriendHandler)
    LOAD_ACCOUNT_ID_OF_CHARACTER_FRIEND_REQUEST(UNVERIFIED_OP), // v232 463
    MEMO_REQUEST(528), // v271 (v265 508), types as v265; v265 RE: byte type senders 0x14545c970/0x14545ca40 ([Memo_Load])
    MEMO_FLAG_REQUEST(UNVERIFIED_OP), // v232 465

    ENTER_TOWN_PORTAL_REQUEST(531), // v265 511
    ENTER_RANDOM_PORTAL_REQUEST(532), // v265 512
    ENTER_OPEN_GATE_REQUEST(533), // v265 513
    SLIDE_REQUEST(UNVERIFIED_OP), // v232 469

    FUNC_KEY_MAPPED_MODIFIED(536), // v271 (v265 516): the 7 senders as in v265
    R_P_S_GAME(UNVERIFIED_OP), // v232 472
    G_S_R_P_S_GAME(UNVERIFIED_OP), // v232 473
    G_S_R_P_S_FORCE_SELECT(UNVERIFIED_OP), // v232 474
    MARRIAGE_REQUEST(UNVERIFIED_OP), // v232 475
    WEDDING_WISH_LIST_REQUEST(UNVERIFIED_OP), // v232 476
    GUEST_BLESS(UNVERIFIED_OP), // v232 477
    BOOBY_TRAP_ALERT(UNVERIFIED_OP), // v232 478
    STALK_BEGIN(UNVERIFIED_OP), // v232 479
    ALLIANCE_REQUEST(UNVERIFIED_OP), // v232 480; unused on 272: no such opcode, the alliance window sends GUILD_REQUEST 512 types 47-54 (withdraw 47 from 0x14347f530, "Are you sure you want to leave the Union?"), handled in GuildHandler.handleGuildRequest
    ALLIANCE_RESULT(UNVERIFIED_OP), // v232 481; unused on 272: no such opcode (alliance answers are GUILD_REQUEST types, see ALLIANCE_REQUEST)
    TALK_TO_TUTOR(UNVERIFIED_OP), // v232 482
    TALK_TO_PARTNER(UNVERIFIED_OP), // v232 483
    USER_SWITCH_R_P(UNVERIFIED_OP), // v232 484

    REQUEST_INC_COMBO(UNVERIFIED_OP), // v232 486
    REQUEST_DEC_COMBO(UNVERIFIED_OP), // v232 487
    REQUEST_SET_BLESS_OF_DARKNESS(UNVERIFIED_OP), // v265 524; v271 524 is ENTER_OPEN_GATE_REQUEST
    UNK227_486(UNVERIFIED_OP), // v232 489
    DEMON_BLOOD_SPILL_REQUEST(UNVERIFIED_OP), // v232 490
    XENON_CORE_OVERLOAD(UNVERIFIED_OP), // v232 491
    REQUEST_SET_HP_BASE_DAMAGE(544), // v265 525
    MOB_CRC_KEY_CHANGED_REPLY(UNVERIFIED_OP), // v232 493
    MOB_CRC_DATA_RESULT(552), // v271 (v265 534): send-site alignment
    MAKING_SKILL_REQUEST(553), // v271: sender logs "MakingSkillRequest"; 0 recipe, 1 extract (Alchemy window), 2 fuse
    BROADCAST_EFFECT_TO_SPLIT(555), // v265 537
    BROADCAST_ONE_TIME_ACTION_TO_SPLIT(556), // v265 538
    BROADCAST_AFFECTED_EFFECT_TO_SPLIT(557), // v265 539
    DEBUG_ONLY_COMMAND(UNVERIFIED_OP), // v265 540; v271 540 is ARAN_SKILL_AREA_NOTICE
    MICRO_BUFF_END_TIME(560), // v265 542
    REQUEST_SESSION_VALUE(UNVERIFIED_OP), // v232 501
    USER_TRANSFER_FREE_MARKET_REQUEST(UNVERIFIED_OP), // v232 502
    USER_REQUEST_SET_STEAL_SKILL_SLOT(562), // v271 (v265 544): sender 0x1455f89b0, 4 4; GMS answers RESULT_SET_STEAL_SKILL
    USER_REQUEST_STEAL_SKILL_MEMORY(563), // v265 545
    USER_REQUEST_STEAL_SKILL_LIST(564), // v265 546
    USER_REQUEST_STEAL_SKILL(UNVERIFIED_OP), // v265 547; v271 547 is BROADCAST_ONE_TIME_ACTION_TO_SPLIT
    RECALL_SUMMON(UNVERIFIED_OP), // v265 548; v271 548 is BROADCAST_AFFECTED_EFFECT_TO_SPLIT

    REWARD_MOB_LIST_REQUEST(568), // v271 (v265 550): send-site alignment, 2 4

    USER_LV_UP_GUIDE_NOTICE(UNVERIFIED_OP), // v265 551; v271 551 is MICRO_BUFF_END_TIME
    RESET_CROSS_HUNTER_ALERT(UNVERIFIED_OP), // v232 512
    CROSS_HUNTER_COMPLETE_REQUEST(UNVERIFIED_OP), // v232 513
    CROSS_HUNTER_SHOP_REQUEST(UNVERIFIED_OP), // v232 514
    USER_EQUIP_SLOT_LEVEL_MINUS_ITEM_USE_REQUEST(570), // v265 552
    BOARD_GAME_REQUEST(573), // v265 555
    USER_REQUEST_FLYING_SWORD_START(571), // v265 553
    BINGO_REQUEST(574), // v265 556
    BINGO_CASSANDRA_REQUEST(575), // v265 557
    ACTION_BAR_REQUEST(576), // v265 558
    USER_REQUEST_SET_OFF_TRINITY(577), // v271 by send-site alignment (high, same encode order), sender 0x1448af260,0x1448af320
    USER_DRAGON_LINK_REQUEST(UNVERIFIED_OP), // v232 523
    USER_HYPER_SKILL_UP_REQUEST(578), // v271 (v265 561): send-site alignment, 4 4
    USER_HYPER_SKILL_RESET_REQUEST(579), // v271 (v265 562): 4 1 1
    USER_HYPER_STAT_SKILL_UP_REQUEST(580), // v271 (v265 563): 4 4 4 4
    USER_HYPER_STAT_SKILL_RESET_REQUEST(581), // v271 (v265 564): 4 4
    USER_HYPER_SKILL_PRESET_REQUEST(582), // v271 (v265 565): 4 4
    USER_SET_DRESS_CHANGED_REQUEST(583), // v271 (v265 566): send-site alignment, 1 1 1
    ENTRY_RECORD_REQUEST(584), // v265 567
    SET_MAX_GAUGE(585), // v265 568
    USER_RETURN_EFFECT_RESPONSE(586), // v271 by send-site alignment (high, same encode order), sender 0x143efd1d0
    EVENT_SKILL_START_REQUEST(1126), // 272: 4 skill; the client sends it when an EVENT_SKILL_EFFECT has played (GMS: Shadow Supplies 80004175, then the box spawns)
    EVENT_SKILL_END_REQUEST(1130), // 272: 4 skill; sent when the EVENT_SKILL_START time runs out
    UI_BUTTON_REQUEST(1125), // 272 0x465, client 0x145f88850: int ui id, int button; salted (0x145eeab60 lists it with 0x495, 0x49a, 0x49e, 0x4a1: int seed, then (mt19937(seed) % 10) + 1 bytes). GMS: 140145 (UIMake QuanahBurning) and 1346 (HyperStepup) 10000 as it opens, 0 support gift, 1 Lv. 200 menu, 3000 take all
    EVENT_LIST_ENTRY_REQUEST(1176), // 272 0x498, client 0x145232c40: int 0, int category, int entry, byte; category 2 entry 8 opens Challenger Hyper Burning MAX (GMS answers CLOSE_UI 1663, CLOSE_UI 1346, OPEN_UI 140145), entry 1 a type 5 one's (CLOSE_UI 1663, CLOSE_UI 140145, OPEN_UI 1346)
    GET_SERVER_TIME(588), // 272 0x146050230: empty; the client asks when its clock has drifted from its tick count (checked every 10 min, 30 min apart), answered by Out GET_SERVER_TIME
    GET_CHARACTER_POSITION(UNVERIFIED_OP), // v232 534
    USER_REQUEST_CHANGE_MOB_ZONE_STATE(590), // v271 (v265 573): send-site alignment, 4 4 4
    EVOLVING_REQUEST(UNVERIFIED_OP), // v232 536
    USER_MIXER_REQUEST(UNVERIFIED_OP), // v232 537
    SUMMON_EVENT_REWARD(UNVERIFIED_OP), // v232 538
    MYSTIC_FIELD_MOVE(UNVERIFIED_OP), // v232 539
    YUT_GAME_REQUEST(UNVERIFIED_OP), // v232 540
    VALUE_PACK_REQUEST(UNVERIFIED_OP), // v232 541
    REQUEST_RELOGIN_COOKIE(595), // v271 (v265 579): sender 0x1459f17a0 (logout / exit path 0x1459fd330, after In 1963)
    WAIT_QUEUE_REQUEST(UNVERIFIED_OP), // v232 543
    CHECK_TRICK_OR_TREAT_REQUEST(UNVERIFIED_OP), // v232 544
    MONSTER_FARM_MIGRATE_OUT_REQUEST(UNVERIFIED_OP), // v232 545
    HALLOWEEN_CANDY_RANKING_REQUEST(UNVERIFIED_OP), // v232 546
    GET_REWARD_REQUEST(UNVERIFIED_OP), // v232 547
    MAPLE_STYLE_BONUS_REQUEST(UNVERIFIED_OP), // v232 548
    MAPLE_STYLE_ADVICE_REQUEST(UNVERIFIED_OP), // v232 549
    MAPLE_STYLE_SET_SCORE_REQUEST(UNVERIFIED_OP), // v232 550
    MENTORING(UNVERIFIED_OP), // v232 550
    GET_LOTTERY_RESULT(UNVERIFIED_OP), // v232 551
    ROOT_ABYSS_ENTER_REQUEST(UNVERIFIED_OP), // v232 552
    USER_SET_ITEM_ACTION(UNVERIFIED_OP), // v232 553
    USER_SET_BITS_CASE(UNVERIFIED_OP), // v232 554
    USER_SET_BITS_SLOT(UNVERIFIED_OP), // v232 555
    USER_ANTI_MACRO_QUESTION_RESULT(UNVERIFIED_OP), // v232 556
    USER_PINKBEAN_ROLLING(UNVERIFIED_OP), // v232 557
    USER_WIND_ENERGY_REQUEST(UNVERIFIED_OP), // v232 558

    USER_QUICK_MOVE_SCRIPT(610), // v265 594 // v271 0x144a7b270: int entry code (100+), sent when the client allows the entry
    USER_INVENTORY_SHOP_REQUEST(612), // v265 596 // v265 client 0x141871f30: int chr id, int, int x, int y (the inventory's Shop button)
    //    TIME_GATE_REQUEST(562), // ?
    USER_COMPLETE_NPC_SPEECH(613), // v265 597
    USER_COMPLETE_COMBO_KILL_COUNT_CHECK(615), // v271 (v265 599): send-site alignment, 4 4 4; no reply
    USER_COMPLETE_MULTI_KILL_COUNT_CHECK(609),
    USER_COMPLETE_MULTI_KILL_CHECK_LIST(616), // v271 sender 0x145a7c050: 4 4 4 [4 x n]; the kill-quest ids met, no reply
    USER_COMPLETE_MULTI_KILL_CHECK(617), // v265 600
    USER_DAMAGE_FALLING_CHECK(UNVERIFIED_OP), // v232 567
    USER_COMPLETE_PERSONAL_SHOP_BUY_CHECK(UNVERIFIED_OP), // v232 568
    USER_DAILY_COMMITMENT_CHECK(UNVERIFIED_OP), // v232 569
    USER_MOB_DROP_MESO_PICKUP(UNVERIFIED_OP), // v232 570
    USER_BREAK_TIME_FIELD_ENTER(UNVERIFIED_OP), // v232 571

    USER_ZERO_SKILL_COOLTIME_REQUEST(UNVERIFIED_OP), // v232 574
    USER_RUN_ACT_QUEST(UNVERIFIED_OP), // v232 570
    JOURNAL_AVATAR_REQUEST(UNVERIFIED_OP), // v232 571
    REQUEST_EVENT_LIST(624), // v265 609
    USER_SIGN_REQUEST(618),
    ADD_ATTACK_RESET(UNVERIFIED_OP), // 271.5 611, 272 number not verified
    SET_EVENT_NAME_TAG(627), // v265 612
    USER_AFFECTED_AREA_REMOVE_BY_TIME(UNVERIFIED_OP), // v232 578
    REQUEST_FREE_CHANGE_JOB(UNVERIFIED_OP), // v232 579
    LIBRARY_START_SCRIPT(637), // v265 621
    CHANNEL_USER_COUNT_REQUEST(UNVERIFIED_OP), // v232 581
    UN_URSUS_SELECTED_SKILL_LIST(UNVERIFIED_OP), // v232 582
    SOUL_DUNGEON_SYS(UNVERIFIED_OP), // v232 583
    USER_COORDINATION_CONTEST_REQUEST(UNVERIFIED_OP), // v232 584
    USER_SOUL_EFFECT_REQUEST(641), // v271 (v265 625): 1
    USER_SPIN_OFF_NEW_MODIFY_REQUEST(UNVERIFIED_OP), // v232 587
    // v271 (v265 627): actor RPCs to the server, sender 0x1466854f0: byte 9, byte, then {u16 len, int object, u16 rpc, args}
    USER_ACTOR_RPC(643),

    BLACK_LIST(644), // v271 (v265 628): send-site alignment, same shape
    SKILL_HELPER_POPUP(UNVERIFIED_OP), // v232 590
    BLOCKBUSTER(UNVERIFIED_OP), // v232 591
    M_TALK_OFFLINE_ACCOUNT_FRIENDS_NAME_REQUEST(UNVERIFIED_OP), // v232 592
    CHARACTER_BURNING(UNVERIFIED_OP), // v232 592
    TRY_REGISTER_TELEPORT(648), // v265 632 // v265 RE 0x145041e20: int skill (checks 20031205 Shroud Walk)
    USER_TOWER_CHAIR_SETTING(UNVERIFIED_OP), // v232 594
    BULLET_BARRAGE_DURATION_EXTENSION_REQUEST(UNVERIFIED_OP), // v232 595

    UNION_REQUEST(655), // v271 (v265 639): send-site alignment, 1
    GRAND_GUARDIAN_REQUEST(UNVERIFIED_OP), // v232 601
    TRADE_KING_SHOP_REQ(656), // v265 640 // v265 RE 0x1448c7d60: byte buy (1) / sell (0), int list index, int count
    TRADE_KING_SHOP_INFO_REQ(657), // v265 641 // v265 RE 0x1448c7930: no body, the shop's offer expired
    KEY_DOWN_SKILL_COST(666), // v265 650

    MATRIX_UPDATE_REQUEST(677), // v271: one opcode for the new V matrix, 4 type first (senders 0x1459c79b0..7d40), V271Matrix

    MATRIX_CRAFT_NODESTONE_REQUEST(UNVERIFIED_OP), // v265 661; v271 has no node crafting
    SKILL_ICON_ON_OFF_REQUEST(1171), // v271 sender 0x144b5d840: skills with skillIconOnOff (Akatsuki Samurai...), 4 skill
    USER_SWITCH_CHARACTER_REQUEST(1172), // v271 (v265 1145): send-site alignment, 4 S 1
    NODESTONE_BULK_USE_REQUEST(UNVERIFIED_OP), // v265 1136 + 6 by send-site alignment gave 1142, but 1142 is Fate Shuffle (0x1429BE000 sends it with one int); the bulk use sender isn't found yet

    MOD_SPECTRA_ENERGY(679), // v265 663 // v265 RE 0x145549060: int spectra (Ark; checks 155000007/155001008/155101006)
    UNK_232_621(UNVERIFIED_OP), // v232 621
    USER_IN_BOSS_REVIVE_REQUEST(681), // v271 (v265 665): send-site alignment, 1 1
    GREATER_DARK_SERVANT_SWAP_REQUEST(682), // v271 sender 0x1455b40a0 (Shadow Slide 400041095 / 500061004): 4 skill, 1, 4 x, 4 y
    //
    INHUMAN_SPEED_FORCE_ATOM_REQUEST(683), // v271 (v265 668): sender 0x145604010, 4 4; GMS answers CREATE_FORCE_ATOM
    //
    CRYSTAL_SKILL_REQUEST(685), // v265 670
    UNK232_629(UNVERIFIED_OP), // v232 629; large int-triplet list (count, hash, skill id) or opaque blob; client report
    //
    SPAM_HEADER(UNVERIFIED_OP), // v232 632
    //
    UNK228_643(UNVERIFIED_OP), // v232 643


    B_E_G_I_N__P_E_T(UNVERIFIED_OP), // v265 711; v271 711 is MONSTER_PARK_UI_REQUEST
    PET_MOVE(741), // v271 (v265 712): the pet's move path is built with opcode 0x2d4 (pet init 0x143e3c370)
    PET_ACTION(742), // v271 (v265 713): 4 4 1 1 S
    PET_INTERACTION_REQUEST(743), // v271 (v265 714): send-site alignment, 4 1 1 1
    PET_DROP_PICK_UP_REQUEST(744), // v271 (v265 715): send-site alignment, 4 1 4 4 2 2 4 4 4 2 2 4 4
    PET_STAT_CHANGE_ITEM_USE_REQUEST(745), // v271 (v265 716): sender 0x1459b2150, as v265
    PET_UPDATE_EXCEPTION_LIST_REQUEST(746), // v271 (v265 717): send-site alignment, 4 B8 1 4
    PET_FOOD_ITEM_USE_REQUEST(747), // v271 (v265 718): send-site alignment, 4 4 2 4
    PET_OPEN_SHOP(748), // v271 (v265 719): send-site alignment, 4
    E_N_D__P_E_T(UNVERIFIED_OP), // v265 720

    B_E_G_I_N__S_K_I_L_L_P_E_T(UNVERIFIED_OP), // v265 721
    SKILL_PET_MOVE(751), // v271 (v265 722): send-site alignment, 4 1
    SKILL_PET_ACTION(752), // v271 (v265 723): send-site alignment, 4 4 1 1 S
    SKILL_PET_STATE(753), // v271 (v265 724): send-site alignment, 4 1
    SKILL_PET_DROP_PICK_UP_REQUEST(754), // v271 (v265 725): send-site alignment, 4 1 4 2 2 4 4
    SKILL_PET_UPDATE_EXCEPTION_LIST_REQUEST(755), // v271 (v265 726): send-site alignment, 4 1 4
    E_N_D__S_K_I_L_L_P_E_T(UNVERIFIED_OP), // v265 727

    B_E_G_I_N__S_U_M_M_O_N_E_D(UNVERIFIED_OP), // v265 728; v271 728 is PET_STAT_CHANGE_ITEM_USE_REQUEST
    SUMMONED_MOVE(758), // v271 (v265 729): send sites, 4 + path
    SUMMONED_ATTACK(759), // v271 (v265 730): senders 0x14413eb40 etc. (ctor 0x2e6); new int after the summon id, sub 0x1411d34d0 changed, int before each mob's damage lines
    SUMMONED_HIT(760), // v271 (v265 731): sender 0x144166c50, as v265
    SUMMONED_SKILL(761), // v271 (v265 732): send sites
    SUMMONED_CREATE_SHOOT_OBJ(762), // 272 0x144615320: the record before the objects (0x1410fc090) and each object (0x1443dcb90) end with an int
    SUMMONED_REMOVE(763), // v271 (v265 734): send sites, 4 4
    SUMMONED_ATTACK_PV_P(764), // v271 (v265 735)
    SUMMONED_ACTION(767), // v271 (v265 738)

    SUMMONED_ACTION_CHANGE_REQUEST(UNVERIFIED_OP), // v232 671
    SUMMONED_ASSIST_ATTACK_DONE(768), // v271 (v265 739): 4 1
    SUMMONED_INTERACTION_REQUEST(770), // v271 (v265 741): 4 4 4 4

    SUMMONED_SKILL_ATTACK(769), // v271 (v265 740): 4 4 4 4 4 1

    SUMMONED_SECOND_ATOM_ATTACK_REQUEST(773), // v271 (v265 744): 4 4 1

    E_N_D__S_U_M_M_O_N_E_D(UNVERIFIED_OP), // v265 746; v271 746 is SUMMONED_REMOVE

    B_E_G_I_N__D_R_A_G_O_N(UNVERIFIED_OP), // v265 747; v271 747 is SUMMONED_ATTACK_PV_P
    DRAGON_UNK218_668(UNVERIFIED_OP), // v232 678
    DRAGON_UNK218_669(UNVERIFIED_OP), // v232 679
    DRAGON_MOVE(777), // v271 (v265 748): send-site alignment
    DRAGON_GLIDE(778), // v271 (v265 749): send-site alignment, 4
    E_N_D__D_R_A_G_O_N(UNVERIFIED_OP), // v265 750; v271 750 is SUMMONED_ACTION

    B_E_G_I_N__A_N_D_R_O_I_D(UNVERIFIED_OP), // v265 751; v271 751 is SUMMONED_ASSIST_ATTACK_DONE
    ANDROID_MOVE(781), // v271 (v265 752): send-site alignment, 4 + path
    ANDROID_ACTION_SET(782), // v271 (v265 753): send-site alignment, 1 1
    CLIENT_STATE_CHECK_REPLY(167), // v271 no handler in the export: 1 1 1 1, the answer to Out 40
    CLIENT_SESSION_TOKEN_REPORT(203), // v271 handler 0x1431f8b70 answers Out 73: 1 has value, string
    CLIENT_VERSION_REPORT(522), // v271 sent once after login: 4 major, 4 minor, 1 1 1 128 1 0 0
    CLIENT_INTEGRITY_REPORT(694), // v271 senders 0x14389d920, 0x14389eb60, 0x1438a01a0: 4 type; type 4 = 4 n, n x (4 id, string md5)
    SECURITY_MODULE_REPORT(704), // v271 sender 0x1414ca530: 4 type; type 0x44 = 8, 4 n, n x 48; 0x72 = 4 4
    CLIENT_OPTION_REPORT(736), // v271 4 option id, 4 value; id 0 is the key layout type
    COMBAT_POWER_REPORT(2032), // v271 8 value, the answer to Out 1419
    USER_HONOR_ITEM_USE_REQUEST(1170), // 272 0x145485cd0: item id and quantity
    MISSION_GUIDE_REQUEST(2033), // 272 0x141e2d850: 4 type 5 (a watched guide step met), 4 0, 4 quest, 4 step; 0x141e2cce0: 4 type 6 (skip the guide), 4 0, 4 quest
    ANDROID_LOOK_REQUEST(1214), // v271 sender 0x141c55920: 4 type; type 0 = 4 owner id, 4 own id
    LUXE_SAUNA_CHARGE_MP(1215), // 272.3 Luxe Sauna Maple Point window 1878, button 1001 (0x145dc5ad0): 4 count (3,000 MP, 720 ticks each); see LuxeSauna
    LUXE_SAUNA_CHARGE_COUPON(1216), // 272.3 Luxe Sauna coupon window 1879, button 1001 (0x145dc7ac0): 4 count of quest-ex 600190 useItemID (360 ticks each)
    LUXE_SAUNA_EXIT_LEVEL(1217), // 272.3 Luxe Sauna windows 1874/1875 (0x145dbd360, 0x145dc8590): 4 Auto-Exit level, 0 off; sent when it changes and as the window opens
    LUXE_SAUNA_ROOM_START(1218), // 272.3 Luxe Sauna Room field init (0x145dbc510): 4 level, 8 exp, 4 ticks left, 8 event end (FILETIME)
    LUXE_SAUNA_RESULT_SEEN(1221), // 272.3 field entry check 0x145dbcac0: empty; the result window of quest-ex 102967 (exist=1) was shown
    E_N_D__A_N_D_R_O_I_D(UNVERIFIED_OP), // v271 754 is SUMMONED_AREA_NOTICE
    SUMMONED_AREA_NOTICE(771), // v271 (v265 742): summon id, int, skill id, int, duration, 4 ints (area); GMS sends no reply

    B_E_G_I_N__F_O_X_M_A_N(UNVERIFIED_OP), // v271 755 is SUMMONED_END_NOTICE
    SUMMONED_END_NOTICE(772), // v271 (v265 743): summon id, when its duration from SUMMONED_AREA_NOTICE runs out; GMS sends no reply
    FOX_MAN_MOVE(UNVERIFIED_OP), // v265 756; v271 756 is SUMMONED_SECOND_ATOM_ATTACK_REQUEST
    FOX_MAN_ACTION_SET_USE_REQUEST(786), // v265 757
    E_N_D__F_O_X_M_A_N(775),

    QUICKSLOT_KEY_MAPPED_MODIFIED(788), // v271 (v265 759): sender 0x143813a80, 32 ints
    PASSIVE_SKILL_INFO_UPDATE(UNVERIFIED_OP), // v232 692
    UPDATE_CLIENT_ENVIRONMENT(UNVERIFIED_OP), // v232 693
    DIRECTION_NODE_COLLISION(798), // v271 (v232 696): the next op below USER_LASER_INFO_FOR_REMOTE; the client sends the node index (int) when a directionInfo scene walks the character onto it
    USER_LASER_INFO_FOR_REMOTE(799), // v271 (v265 769): send-site alignment, 4 4 1
    RETURN_TELEPORT_DEBUFF(UNVERIFIED_OP), // v232 698
    CHECK_PROCESS(UNVERIFIED_OP), // v232 699
    MEMO_IN_GAME_REQUEST(UNVERIFIED_OP), // v232 699
    EGO_EQUIP_GAUGE_COMPLETE_RETURN(807), // v265 777 // v232 700; v265 RE 0x143fe3530: empty, when the Zero weapon window's gauge runs out
    EGO_EQUIP_CREATE_UPGRADE_ITEM(UNVERIFIED_OP), // v232 701; v265 779 (0x143fe6a50: int type, after the 2803 confirm prompt), not bound
    EGO_EQUIP_CREATE_UPGRADE_ITEM_COST_REQUEST(810), // v265 780 // v232 702, IDB medium
    EGO_EQUIP_TALK_REQUEST(811), // v265 781 // v232 703; v265 RE 0x143fe10c0 button 0x3ef: empty
    EGO_EQUIP_CHECK_UPDATE_ITEM_REQUEST(812), // v271 by send-site alignment (high, same encode order), sender 0x14461beb0
    INHERITANCE_INFO_REQUEST(813), // v265 783 // v232 705; v265 RE 0x143fe10c0 button 0x3ee: empty
    INHERITANCE_UPGRADE_REQUEST(814), // v271 sender 0x14474e780 (= v265 0x144129590): 4 weapon, 1 1 1, 4, 1 a [4 4 4 4], 1
    MIRROR_READING_SELECT_BOOK_REQUEST(UNVERIFIED_OP), // v232 707
    LIKE_POINT(UNVERIFIED_OP), // v232 708
    USER10TH_STREAMING_URL_REQUEST(UNVERIFIED_OP), // v232 709
    USER_UPDATE_MAPLE_TV_SHOW_TIME(UNVERIFIED_OP), // v232 710
    REDUCE_DOT_DAMAGE_BASE_BUFF_REQUEST(UNVERIFIED_OP), // v232 711
    MIRROR_STUDY_COMPLETE(UNVERIFIED_OP), // v232 712

    MAPLE_GUIDES_REQUEST(818), // v271 sender 0x1459fd2d0: empty; GMS answers OPEN_URL with the Maple Guides page
    REQUEST_ARROW_PLATTER_OBJ(822), // v265 792 // *

    USER_TIME_EVENT_UI_OPEN_REQUEST(UNVERIFIED_OP), // v232 717
    USER_TIME_EVENT_RESULT_REQUEST(UNVERIFIED_OP), // v232 718
    USER_TIME_EVENT_COMPLETE_REQUEST(UNVERIFIED_OP), // v232 719
    USER_TIME_EVENT_PASSED_TIME_SET(UNVERIFIED_OP), // v232 720
    INVASION_SETTING_REQUEST(UNVERIFIED_OP), // v232 721
    // 272.3 0x143967ab0: int object id, int x, int y (the client boards first and waits for FIELD_ATTACK_RESULT_BOARD;
    // e.g. 5E 42 0F 00 99 08 00 00 D7 00 00 00 for Esfera Guardian's turret)
    USER_FIELD_ATTACK_OBJ_REQUEST_BOARDING(828), // v232 722
    USER_FIELD_ATTACK_OBJ_REQUEST_GET_OFF(829), // v232 723; 272.3 0x1439684c3: int object id, byte
    //MONSTER_BATTLE(714),
    BOSS_ARENA_MATCH_REQUEST(UNVERIFIED_OP), // v232 724
    BOSS_ARENA_MIGRATE_REQUEST(UNVERIFIED_OP), // v232 725
    MOB_USER_CONTROL_SKILL_Q_PUSH(UNVERIFIED_OP), // v232 726
    MOB_USER_CONTROL_SKILL_Q_POP(UNVERIFIED_OP), // v232 727
    MOB_USER_CONTROL_SKILL_FORCED_Q_POP(UNVERIFIED_OP), // v232 728
    PARTY_QUEST_RANKING_REQUEST(UNVERIFIED_OP), // v232 729
    ATTENDANCE_EVENT(UNVERIFIED_OP), // v232 730
    ATTENDANCE_EVENT_REWARD_REQ(UNVERIFIED_OP), // v232 731
    UI_ATTENDANCE_GHOST_CHANGE_REQ(UNVERIFIED_OP), // v232 732
    EVENT_UI_REQ(UNVERIFIED_OP), // v232 733
    ATTENDANCE_EVENT_SELECT_REWARD(UNVERIFIED_OP), // v232 734
    UNK_232_734(UNVERIFIED_OP), // v232 735

    USER_SET_CUSTOMIZE_EFFECT(845), // v265 815 // *
    USER_CUSTOMIZE_EFFECT_ITEM_MODIFY(846), // v265 816
    USER_GROWTH_HELPER_REQUEST(847), // v271 (v265 817): send-site alignment
    USER_CONTENTS_MAP_REQUEST(848), // v265 818
    USER_TIMER_REQ(849), // v265 819
    USER_MANNEQUIN(850), // v265 820
//    USER_BUFFER_FLY_REQ(730),

    USER_RUN_SCRIPT(853), // v271 (v265 823): Legion window senders 0x144f0a300 (0x344, types 17/19 unchanged)
    USER_SHADOW_MOMENTUM_REQUEST(854), // v265 824 // client 0x142e1e090: int skill, int
    EPIC_DUNGEON_ALTAR_REQUEST(1560), // v271 (v265 1488), send-site alignment; client 0x1423494d0: no body, standing on the High Mountain heal altar
    EPIC_DUNGEON_MORPH_REQUEST(1601), // v271 (v265 1529), send-site alignment; client 0x142689f50: no body, Tab on the Mitra skill bar (answer: Out 1274)
    TYNOS_FLARE_REQUEST(1602), // v271 (v265 1530), send-site alignment; client 0x1422bc4f0: no body, standing in Mitra's Flare (Out 2211)
    TYNOS_SPINE_DONE(1603), // v271 (v265 1531), send-site alignment; client 0x1422bcad0: int id, the delay of Out 2212 ended
    EPIC_DUNGEON_TIMER_DONE(1604), // v271 (v265 1532), send-site alignment; client 0x142349fb0: int id from Out 847 type 3
    TYNOS_ALTAR_REQUEST(1605), // v271 (v265 1533), send-site alignment; client 0x1422bc5d0: no body, touching the Tynos summoning altar
    EPIC_DUNGEON2_PROTO_SUIT_REQUEST(1841), // v271 (v265 1761), send-site alignment; client 0x141fdae20: int object id, Angler Proto-Suit terminal (849 object type 6)
    EPIC_DUNGEON2_FIELD_REQUEST(1845), // v271 (v265 1765), send-site alignment; client 0x142025060: no body, Angler Area 3 field (375)
    EPIC_DUNGEON2_OBJECT_REQUEST(1846), // v271 (v265 1766), send-site alignment; Angler fields/objects: int sub-op (18 hack, 19 str str, 22 int, 23 int, 32, 33), then by sub-op

    USER_NON_TARGET_FORCE_ATOM_ATTACK(852), // v271 (v265 822, run +13): sender 0x1453dc2b0; 835 (Orbital Flame hits): 4, 4, then the magic-attack body
    UI_SCRIPT_REQUEST(UNVERIFIED_OP), // v232 746
    CHECK_BOSS_PARTY_BY_SCRIPT(861), // v271 (v265 833): send-site alignment, 4 4 4
    TIDE_OF_BATTLE_INCREASE_STACK_REQUEST(UNVERIFIED_OP), // v232 748

    MOVE_TO_URSUS_WAITING_FIELD(UNVERIFIED_OP), // v232 752
    MONSTER_COLLECTION_COMPLETE_REWARD_REQ(862), // v271 (v265 834): send-site alignment; v232 753; IDB: the collection UI's sender (type, region, session, group, explore, -1, S, 1), next to EXPLORE's
    MONSTER_COLLECTION_EXPLORE_REQ(863), // v271 (v265 835): send-site alignment; v232 754
    MONSTER_COLLECTION_LAST_SEEN(651), // v271 sender 0x14496eb60, empty: the window showed quest-ex 18821's "lc"
    UNK227_748(UNVERIFIED_OP), // v232 755
    BOSS_TELEPORT_REQUEST(864), // v271 (v265 836): send-site alignment, 4 4 4 4

    UNK228_758(UNVERIFIED_OP), // v232 759

    UNION_RAID_RETREAT(UNVERIFIED_OP), // v265 837; v271 837 is USER_SHADOW_MOMENTUM_REQUEST

    STIGMA_DELIVERY_REQUEST(867), // v271 (v265 839): send-site alignment, 4 4 4; v265 RE high

    B_E_G_I_N__E_V_E_N_T__G_R_O_U_P(UNVERIFIED_OP), // v232 762
    INVITATION_ACCEPT_USER(UNVERIFIED_OP), // v232 763
    INVITATION_CANCEL_USER(UNVERIFIED_OP), // v232 764
    EVENT_GROUP_LEAVE(UNVERIFIED_OP), // v232 766
    B_E_G_I_N__E_V_E_N_T__G_R_O_U_P__P_A_C_K_E_T(UNVERIFIED_OP), // v232 766
    E_N_D__E_V_E_N_T__G_R_O_U_P__P_A_C_K_E_T(UNVERIFIED_OP), // v232 767
    E_N_D__E_V_E_N_T__G_R_O_U_P(UNVERIFIED_OP), // v232 768

    B_E_G_I_N__E_V_E_N_T__R_A_N_K_I_N_G(UNVERIFIED_OP), // v232 769
    EVENT_RANKING_OPEN(UNVERIFIED_OP), // v232 770
    EVENT_RANKING_HELP(UNVERIFIED_OP), // v232 771
    E_N_D__E_V_E_N_T__R_A_N_K_I_N_G(UNVERIFIED_OP), // v232 772

    B_E_G_I_N__A_F_R_E_E_C_A_T_V(UNVERIFIED_OP), // v232 773
    AFREECA_TV_BROAD_START(UNVERIFIED_OP), // v232 774
    AFREECA_TV_BROAD_STOP(UNVERIFIED_OP), // v232 775
    E_N_D__A_F_R_E_E_C_A_T_V(UNVERIFIED_OP), // v232 776

    USER_SURVEY_REQUEST(UNVERIFIED_OP), // v232 785
    NPS_INFO(UNVERIFIED_OP), // v232 786
    USER_FLAME_ORB_REQUEST(897), // v271 sender 0x1455b93f0 (Orbital Flame 12001020/12100020/12110020/12120006): 4, 4 skill, 1 slv, 2 dir, 4 4 pos, 1, 4, 1, 4 4 4 4, 1 1, 4 0, 4 dir, 4, 4 n, n x atom
    USER__SAD_RESULT_UI__CLOSE(UNVERIFIED_OP), // v232 788
    FREE_LOOK_CHANGE_REQUEST(UNVERIFIED_OP), // v232 789
    FREE_LOOK_CHANGE_UI_OPEN_FAILED(UNVERIFIED_OP), // v232 790
    USER_SMART_PHONE_CALL_REQUEST(UNVERIFIED_OP), // v232 791

    USER_JAGUAR_CHANGE_REQUEST(UNVERIFIED_OP), // v232 793
    FPS_LOG(UNVERIFIED_OP), // v232 794
    PACKET_MODIFY_LOG(UNVERIFIED_OP), // v232 795
    BATTLE_USER_AVATAR_SELECT(UNVERIFIED_OP), // v232 796
    BATTLE_USER_ATTACK(UNVERIFIED_OP), // v232 797
    BATTLE_USER_ATTACK_EXPIRE(UNVERIFIED_OP), // v232 798
    BATTLE_USER_ATTACK_POSITION(UNVERIFIED_OP), // v232 799
    BATTLE_USER_HIT(UNVERIFIED_OP), // v232 800
    BATTLE_USER_HIT_BY_MOB(UNVERIFIED_OP), // v232 801
    BATTLE_STAT_CORE_REQUEST(UNVERIFIED_OP), // v232 802
    BATTLE_USER_ALIVE(UNVERIFIED_OP), // v232 803
    USER_CONTENTS_BOOK_REQUEST(UNVERIFIED_OP), // v232 804
    PERFORMANCE_CLIENT_LOGIN(UNVERIFIED_OP), // v232 805
    PERFORMANCE_CLIENT_IN_FIELD(UNVERIFIED_OP), // v232 806
    PING_CHECK_REQUEST__CLIENT_TO_GAME(UNVERIFIED_OP), // v232 807
    PING__CLIENT_TO_GAME(UNVERIFIED_OP), // v232 808
    PLANT_POT_CLICK(UNVERIFIED_OP), // v232 809
    RANDOM_MISSION_REQUEST(UNVERIFIED_OP), // v232 810
    ITEM_COLLECTION_SET_FLAG(UNVERIFIED_OP), // v232 811
    ITEM_COLLECTION_CHECK_COMPLETE(UNVERIFIED_OP), // v232 812
    SELF_STAT_CHANGE_REQUEST(UNVERIFIED_OP), // v232 813
    CASH_BUFF_EVENT_CANCEL(UNVERIFIED_OP), // v232 814

    SURPRISE_MISSION_CLAIM_REWARD_REQUEST(UNVERIFIED_OP), // v232 816

    CREATE_PSYCHIC_LOCK(UNVERIFIED_OP), // v265 901; Kinesis psychic grab/areas are gone in v271 (no sender; GMS never sends 901)
    RESET_PATH_PSYCHIC_LOCK(UNVERIFIED_OP), // v265 902; Kinesis psychic grab/areas are gone in v271 (no sender; GMS never sends 902)
    RELEASE_PSYCHIC_LOCK(UNVERIFIED_OP), // v265 903; v271 903 is TELEMETRY_FIELD_ENTER_SINK // v232 823; v265 RE medium; 675 is a 24-byte client report in v265 (T: discard)
    CLIENT_LOG_REPORT(690), // 272 ~90 senders (0x1414180c0, 0x141701010, 0x143ca36b0 ...): int type, then that type's body; GMS answers none
    RESERVE_DAMAGE_PSYCHIC_LOCK(UNVERIFIED_OP), // v232 824
    CREATE_KINESIS_PSYCHIC_AREA(UNVERIFIED_OP), // v265 905; v271 905 is TELEMETRY_895_SINK // v232 825; v265 RE high
    DO_ACTIVE_PSYCHIC_AREA(UNVERIFIED_OP), // v232 826; psychic areas are gone in v271 (906 is a 4-byte report)
    DEBUFF_PSYCHIC_AREA(UNVERIFIED_OP), // v265 907; Kinesis psychic grab/areas are gone in v271 (no sender; GMS never sends 907)
    RELEASE_PSYCHIC_AREA(UNVERIFIED_OP), // v265 908; Kinesis psychic grab/areas are gone in v271 (no sender; GMS never sends 908)
    PSYCHIC_TORNADO_TICK(929), // v265 909 // v265 RE 0x1432cb590: 4 area key, at most once a second while a Psychic Tornado area lives
    //
    PSYCHIC_OVER_REQUEST(UNVERIFIED_OP), // v232 830; no v265 sender (Mental Overdrive PP is a server tick); 909 is the Psychic Tornado area tick (4 key, 0x1432cb590)
    DEC_PSYCHIC_POINT_REQUEST(UNVERIFIED_OP), // v265 910; Kinesis psychic grab/areas are gone in v271 (no sender; GMS never sends 910)
    TOUCH_ME_END_REQUEST(UNVERIFIED_OP), // v232 832
    BITE_ATTACK_RESPONSE(UNVERIFIED_OP), // v232 832
    SAVE_URSUS_SKILL(UNVERIFIED_OP), // v232 833
    GET_SAVED_URSUS_SKILL(UNVERIFIED_OP), // v232 834
    URSUS_SHOP_REQUEST(UNVERIFIED_OP), // v232 835
    URSUS_PARTY_MEMBER_LIST(UNVERIFIED_OP), // v232 835
    USER_KEY_DOWN_STEP_REQUEST(934), // v271 (v265 915): sender 0x1455e46b0, 4 skill 4 duration
    DAILY_GIFT_REQUEST(935), // v271 (v265 916): sender 0x144534ee0, 4
    // v271 skill windows (0x144b6aeb0, 0x144b94fe0, 0x144bacc40, 0x14473e2b0) send one of three right-click toggles, int skillId
    SKILL_COMMAND_LOCK_ARAN(936), // v271 (v265 917): command-lock list 0x14101d6b0 (Aran, Sia, DS/DA wings, Zero, Ark...), quest-ex 21770 index 0x14101d950
    SKILL_COMMAND_LOCK_ARK(937), // v271: right-click on/off for a fixed skill list (Magic Debris auto mode, 5311013, 11121018, 155141034, 162101012...); int skillId, state in quest-ex 1544
    SKILL_ACTION_TOGGLE(938), // 272 0x1410a7840: the toggle list (Double Jump "Action Customization", Shadow Jump...); answered by quest-ex 1544, SKILL_ON_OFF_EFFECT only for some
    SKILL_ANOTHER_MODE_REQUEST(939), // 272 0x1458e3730: Modal Shift popup pick (up/left/right), int mode skillId; read back from quest-ex 21770 "<owner>=<mode>" (0x1459ac810)
    SKILL_SELECT_REQUEST(708), // 272 0x142d8ef40 (271.5 In 699): 4 skill, 4 the skill picked in its Skill.wz skillSelect popup; GMS keeps it in quest-ex 21770 as <skill>=<pick> and answers that record alone (Shade Blade Imp - Direct 25101013, 3 picks on 271.5)
    BEAST_FORM_WING_OFF(UNVERIFIED_OP), // v232 840
    RESET_AIR_HIT_COUNT_REQUEST(UNVERIFIED_OP), // v232 841
    RW_ACTION_CANCEL(UNVERIFIED_OP), // v232 843
    RELEASE_RW_GRAB(943), // v271 (v265 923): send-site alignment, 4 4
    RW_CLEAR_CURRENT_ATTACK_REQUEST(UNVERIFIED_OP), // v232 845
    RW_MULTI_CHARGE_CANCEL_REQUEST(945), // v271 (v265 925): send-site alignment
    DIMENSIONAL_MIRROR_WARP_REQUEST(947), // v271 (v265 927): send-site alignment, 4 4
    FUNCTION_FOOTHOLD_MAN(UNVERIFIED_OP), // v232 851

    USER_SKILL_ALARM_REQUEST(1106), // 272 0x1433044f0: 4 type, then one entry (4 skill 4 slot 1 on 4 sequence), a slot (remove) or two entries (move); the same senders as 271.5's In 1086, answered by Out 600
    ADVENTURER_MARK_TARGET_GONE(1109), // v271 sender 0x1454f1090: 4 mark skill, 4 slv, 4 mob object id (the marked mob is gone); GMS answers SET_MOB_ADVENTURER_MARK unset + TEMPORARY_STAT_RESET
    SHOOT_OBJECT_CREATE_REQUEST(952), // v271 sender 0x14560a5f0 (v265 932): new leading int, a byte after the skill-use info; GMS answers Out 1425 (Wild Hunter's Wild Arrow Blast 33001000)

    SHOOT_OBJECT_EXPLODE_REQUEST(955), // v271 send site 0x145397a64 (user update): 4 n, n x 4 shoot object id (v265 933)

    LOADED_DICE_SELECTION_RESULT(UNVERIFIED_OP), // v232 861
    STACK_OVER_TIME_SKILL_INCREASE_REQUEST(1013), // v271 (v265 990): no literal send site in either client; same +4 as its neighbours

    SPOTLIGHT_STACK_REQUEST(969), // v265 947 // client 0x144f131d0 (byte on, int count), sent by the Superstar / Triple Color Spotlight counters

    UNION_ASSIGN_REQUEST(973), // v271 (v265 951): send-site alignment, 4 + board; 271.5 955, 272 0x3cd from the client
    UNION_STAT_REQUEST(975), // 272 0x141a9ec50 (and 0x141a9ee10, 0x141a9ef00, 0x141a9f100, 0x141aa07f0): int sub-type, int account id, int character id, body; (104), (103), (100)
    // HEXA Matrix and Union Artifacts: the reference tree's v265.3 values, checked against the client's read order
    PATHFINDER_CURSE_PICK_REQUEST(1144), // v271 (v265 1120): send-site alignment; int curse (arrow keys: 1-3) after Curse Enchant Force
    HEXA_SOL_JANUS_REQUEST(1145), // v271 (v265 1121): send-site alignment, 4
    SOL_HECATE_SKIN_REQUEST(673), // 272.3 0x14195bb80 / 0x14195bc10: 4 type (1 wear, 2 unlock), 4 skin id / family
    HEXA_SOL_HECATE_PACTUM_REQUEST(1146), // 272 0x1425fe9b0: 4 value, 4 slot; its 9 call sites pass slot 0 (Charon command), 1, 2 (bound skills)
    RP_DUNGEON_MOB_HIT(1148), // 272 0x1458cca10: 4 mob, 4 tick, 4 attack index (-1 body), 4 side, 1; sent instead of USER_HIT while the user plays an RP champion, with no damage: the server takes the HP
    HEXA_MATRIX_OPERATION(1150), // v271 (v265 1124): all 10 senders as v265
    HEXA_ERDA_CONVERSION(1151), // v271 (v265 1125): | 4 4
    ITEM_USE_COUNT_REQUEST(1152), // v271 only, sender 0x14298f3af: 4 item id, 4 count (the "how many?" box; Sol Erda energy)
    UNION_ARTIFACT_UPDATE_REQUEST(1153), // v271 (v265 1126): send-site alignment; type 7 on field entry // T value, client read order
    EQUIP_POLISH_REQUEST(1158), // 272 sender 0x142591420 (OutPacketInit 0x486): 4 ring slot, then the chosen row (0x140365dd0: 4 stone, 4 count, 4 rate, 8 mesos, 4 alt cost, 4 ring, 4 level, 4 target level)
    HEXA_FATE_SHUFFLE_REQUEST(1162), // v271.5 sender 0x1429BE000: 4 the Mille Aiguilles mode (24141001 / 24141002), then Fate Shuffle's effect (0x1429BE730; 1143 at 0x1429C1068 is Storm Rider 400031078). It was 1143, so Fate Shuffle failed
    CRYSTAL_ATTUNEMENT_SELECT_REQUEST(1164), // 272 sender 0x142d9fef0 (OutPacketInit 0x48c): 4 the skill picked with the arrow keys after Crystal Attunement 400021150, Crystalline Spirit 400021068 or Crystalline Essence 400021151; the client reads it back from quest-ex 1544 key 400021150 (0x1459b0c20)
    UNITY_SELECT_REQUEST(1165), // 272 sender 0x142da40a0 (OutPacketInit 0x48d): 4 the Riotous Heart form picked with the arrow keys after Unity 161121015 (161121005/161121014, HEXA 161141009/161141013); GMS keeps it in quest-ex 1544 as 161121015=<skill>, read back by 0x1459b1710 (no value = Riotous Heart)

    USER_SKILL_INFO(982), // v271 (v265 959): send-site alignment
    UNK227_869(UNVERIFIED_OP), // v232 877

    ACHIEVEMENT_REQUEST(986), // v265 962 // v265 RE: int type 6 load / 7 refresh / 0, 2 (+int); achievement StringPool messages

    // PROBABLY START 218 SKILLS
    GUIDE_FORCE_ATOM_FOR_REMOTE(988), // 272 0x143bf0c50/0x143bebbf0/0x143bf62d0/0x145a50c10: type 1 rect, 2 count+flip+rect, 3 two ints, 4 one int

    USER_TELEPORT_ROCK_ALLOWED_SETTING_REQUEST(UNVERIFIED_OP), // v232 885

    INCREASE_SKILL_STACK_REQUEST(997), // v271 (v265 973): GMS 978 = 4 stack, 4 skill, 4 -1 (4516x)
    CONTINUOUS_RING_REQUEST(998), // 272 sender 0x145a1dec0: 4 skill just used, 4 ring skill 80003341, 4 its level; only while CommonItemSkillContinuous's explicit int is 1, at most once a second; GMS answers every one with 80003342's stats (272 End Bosses x676)

    ANTI_MACRO_VIOLETTA_RESPONSE(UNVERIFIED_OP), // v232 897
    DIVINE_ECHO_EXPIRE_REQUEST(1010), // v265 985

    SEND_SUMMON_ATTACK_STATE_CHANGE(1011), // v265 986 // v232 899; v265 RE high (Dimensional Sword sender)
    UNK227_892(UNVERIFIED_OP), // v232 900
    INFERNO_SPHERE_FEATHER_COUNT(1007),

    CRYSTAL_BATTERY_CHARGE_REQUEST(1014), // 272: Illium's crystal asks for its next charge every second while not full: 4 Crystal Battery 152100010, 4 tick, 4 -1 (only Illium on GMS)
    LARA_STACK_OVER_TIME_SKILL_INCREASE_REQUEST(1015), // v271 (v265 992): send-site alignment, 4 4
    STACK_OVER_TIME_SKILL_NOTICE(1016), // 272 0x145a24380 (the stack-over-time loop, its only sender): 4 skill, then the -1 every stack request ends with; GMS never answers (Grazing Cut 41001001, 6-ch-full x4, bowmaster x6)
    HYPER_ROCK_PRICE_REQUEST(2004), // v271 sender 0x1459c8220, empty: the Hyper Teleport Rock rental window asks for its prices
    HYPER_ROCK_BUY_REQUEST(2005), // v271 sender 0x1426dac00: 4 option index
    SCENE_SKIP_REQUEST(1224), // v271 senders 0x1421bbc10/0x1421bbcf0: S the key from SET_IN_GAME_DIRECTION_MODE (GMS "skip_<id>")
    QUEST_EX_RUN_ACT(621), // v271 sender 0x145a7c770: 4 quest id; GMS answers quest-ex <id> "RunAct=1"
    CHARACTER_INFO_BACKGROUND_SET(296), // v271 sender 0x142bb4e60 (v265 289): 4 background id; GMS keeps it in quest 7295 (started, value = id)
    PROTECTED_TICK_REQUEST(2014), // v271 latency probe, sender 0x14199b080, empty, ~7/s while its flag is set; the client sends the next one only after Out 2959
    CHANNEL_ENTER_FLAG_ACK(2013), // v271 protected socket code 0x141968de0: 1 (01), the answer to Out 2958; no reply
    OPENED_RECORD_UPDATE(1236), // v271 senders 0x144d32ba0/0x144d330b0: 4 1, S reset time, S opened list ("-1" = none); GMS keeps quest-ex 102810 "resetTime=..;opened=.."
    USER_WEAPON_MOTION_CHANGE_REQUEST(1119), // v271 sender 0x1459e74b0 (Decoration Inventory weapon motion list 0x14464ffa0): 4 new motion, 4 previous; the client then sets quest-ex 27042 "use=<motion>" itself
    BOSS_UI_CURSOR_MOVE(1189), // v271 sender 0x14225ab30 (boss selection window): 4 npc, 4 row; GMS remembers it in quest-ex 68317 "cursor=<row>"
    MAPLE_PLANNER_MODIFIED(1173), // v271 Maple Planner: 4 request, 4 tab, then per request (0: 4 row; 1: [4 row] 4 quest; 5: 4 n, n x 4 checked row; 6: 4 n, n x 4 row type); GMS keeps quest-ex 39395/39396/39397
    QUEST_NAVIGATION_TARGET(2006), // v271 sender 0x1459c82a0: 1 on, 4 target map, 4 quest, [if on: 4 previous target map or 999999999]; GMS answers quest-ex 1951 "targetMapID=<map>;questID=<quest>"
    FIELD_BUFF_RULE_ACK(1180), // v271 sender: the Out 659 handler 0x145b50140: 4 a, 4 d, 4 on echoed; GMS answers with an empty Out 660
    QUEST_ALERT_SEEN(1177), // v271 sender 0x1427b3ae0, empty: quest-ex 1099 "qid" equals the quest shown; GMS clears 1099
    UI_OPTION_RECORD_SAVE(2039), // v271 sender 0x1423265b0: 1, 1, 4; GMS keeps them in quest-ex 102702 "0=;1=;2="
    QUEST_EX_7966_CLEAR(645), // v271 sender 0x1459f7aa0, empty; GMS answers quest-ex 7966 = ""
    NOTICE_SEEN(1057), // v271 sender 0x144577c10 (notice window closed), empty; GMS sets quest-ex 100603 noticeTime
    EXTRA_SYSTEM_ACK(1963), // v271: the reply opcode GMS names in EXTRA_SYSTEM_RESULT type 48: the 4 echoed bytes, 4, 4
    POTENTIAL_RPC_REQUEST(1960), // v271 (v265 1863, unsent there): the Enhance window's cube slot as an RPC call; senders
    // 0x1433e5530 etc. from 0x1433df8a0: 4 method, 2, B mask, [1: varint n, n x 4 cube slot] [2: 4 equip] [per method],
    // then B, 2 reply header (555), 4 call id; answered on OutHeader.POTENTIAL_RPC_RESULT
    REQUEST_STATUS_CHECK(1957), // v271 (v265 1860): sender 0x143106930 (4 id, 4 type, 1), reply handler 0x1431063a0 reads 4 id, 1; reply number unknown // T value: time pulse; answered with OutHeader.REQUEST_STATUS_CHECK
    USER_WORLD_MAP_TELEPORT_REQUEST(870), // v271 0x1459fc880 (world map double-click 0x1458b6a20, navigation 0x1426d5630): 4 field id, sets the request lock
    USER_OPEN_QUICK_MOVE_REQUEST(2001), // v265 1909 // v271 0x144a7c940: the Quick Move panel button, short = last SET_QUICK_MOVE_INFO flag; answer USER_OPEN_QUICK_MOVE
    USER_RETURN_TO_TOWN_REQUEST(2002), // v271 0x144912910: the To Town key after "Move to <town>?", no body
    BLACK_MAGE_COLOR_HIT_REPORT(1671), // v271 0x143167830: 4 colour (1 light / 2 dark); sent when a Black Mage phase 4 orb hits (seen on the driver), not by the NPC Chat key. No handler yet: what GMS does with it is unknown
    USER_QUICK_SLOT_MODIFIED(1156), // v271 (v265 1129): same layout, 63 game-setting keys // T value: game settings (int type, byte count, int key/value pairs)
    USER_MEDAL_MODIFIED(1120), // v265 1099 // v265 RE (ref): toggle medal display on/off
    USER_TITLE_MODIFIED(1121), // v265 1100 // v265 RE (ref): toggle title display on/off
    CASH_GACHAPON_SKIP_REQUEST(1123), // 272.3 0x14608e980: int box item id, byte Skip; sent when it differs from world-share 685 key skip/wonderBerrySkip (0x14608e930, key 0x1409b3fe0), takes the request lock
    USER_ITEM_EFFECT_SETTING_REQUEST(1124), // 272 0x145f5c1b0: Decoration Inventory Effect Settings, the 10 look effect flags (0x1407f2420), 1 each; holds the request lock until Out 1100
    USER_OUTFIT_PRESET_CHANGE_REQUEST(1138), // v271 by send-site alignment (high, same encode order), sender 0x1459abf90
    USER_OUTFIT_PRESET_TOGGLE_REQUEST(1139), // v265 1115 // client 0x1453a3bf0: byte (outfit window check box)
    USER_EQUIPMENT_PRESET_CHANGE_REQUEST(1140), // v265 1116 // client 0x1453a3eb0: int tick, byte preset 0..2
    TRACE_RESTORATION_STAR_CORE_REQUEST(2078), // 272 0x142588660: trace tab with a Star Core picked: 4 tick, 2 Etc slot, 2 trace
    BEAUTY_ALBUM_REQUEST(2072), // v271 Beauty Salon (0x144463140): 1 mode (BeautyAlbumMode), 1 album type, 1, per mode
    USER_BEAUTY_DATA_REQUEST(UNVERIFIED_OP), // v265 1215 (Beauty Album); its v265 senders (4 B1 4 ...) have no v271 counterpart
    UNKNOWN_OPCODE_202_SINK(204), // v271 (v265 202): bracket 203=201 / 205=203, byte // T: discard-only
    BULLET_BLAST_RELOAD_REQUEST(1018), // v271 (v265 994): send-site alignment, 4 1

    // Beast Tamer
    BEAST_TAMER_REGROUP_REQUEST(1032),
    DEMONIC_BLAST_KEYDOWN_COST(1037), // v265 1013

    CLIENT_SYNC_COOLTIME_REQUEST(1039), // v271 (v265 1015): sender 0x145b59130, 4 tick 4 n, n x (4 skill 4 ms left)
    V_BLESSING_UPDATE_REQUEST(1040), // v265 1016
    AURA_SKILL_UPDATE_REQUEST(1041), // v271 by send-site alignment (high, same encode order), sender 0x145b566d0

    UNK232_927(UNVERIFIED_OP), // v232 927; int + long, sent with the damage skin sync on field entry
    EMOTICON_REQUEST(1048), // v265 1024 // v232 929; IDB: the emoticon UI's two senders (1 type, 2 from, 2 to | 1 type, 4 id)
    GACHAPON_REQUEST(1247), // v265 1174 // v265 RE: Gachapierrot window 0x14409bae0 (1=0, 4 ticket) / 0x14409bdf0 (1=1); 1034 is a 2020 event UI
    UNK232_931(UNVERIFIED_OP), // v232 931; empty, every field entry

    UNK227_933(UNVERIFIED_OP), // v232 935

    REVENANT_FURY_UPDATE(1061), // v265 1037 // v232 937, IDB medium

    JUPITER_THUNDER_CREATE_REQUEST(1063), // v271 sender 0x14544e4d0 (refers to 400021094): 4 skill, 4 4 4, rect, 4
    JUPITER_THUNDER_UPDATE_REQUEST(1065), // v271 senders 0x142e03dc0/0x142e04fe0 (the remove 1046 is 0x142e06380): 4 n, n x 8 ints
    JUPTIER_THUNDER_UNK227_943(UNVERIFIED_OP), // v232 945
    JUPITER_THUNDER_REMOVE_REQUEST(1066), // v265 1042
    // END 218 SKILLS

    KAIN_DEATHBLESSING_REQUEST(1074), // v271 (v265 1050): send-site alignment, 4 4; v265 RE 0x144f39a70: int n, n x int mob (called from the skill dispatcher 0x144dcf2c0; medium)
    KAIN_STACK_OVER_TIME_SKILL_INCREASE_REQUEST(1075), // v271 sender 0x1454ca2f0 (Kain skill stack timer): 4 skill, 1 0; v232 953

    LARA_DRAGON_VEIN_READING_REQUEST(UNVERIFIED_OP), // v265 1062; gone in v271 with Dragon Vein Reading

    POTION_POT_USE_REQUEST(1248), // v265 1175 // v265 RE 0x14540d5d0: 4 tick, 2 slot, 4 pot item (5820000-5820999); drink from the pot
    POTION_POT_ADD_REQUEST(1249), // v265 1176 // v265 RE 0x14540d760: 4 tick, 2 slot, 4 potion item, 4 quantity (Potion Pot window)
    POTION_POT_OPTION_REQUEST(1250), // v265 1177 // v265 RE 0x1443f8750: 1 HP box, 1 MP box (client also keeps them under keys 5441/5442)
    POTION_POT_INCREASE_REQUEST(1251), // v271 by send-site alignment (high, same encode order), sender 0x1449f0800
    FAMILIAR_ADD_REQUEST(1252), // v271 (v265 1179): sender 0x145a18fa0, 4 tick, 2 slot, 4 item, 4 count
    FAMILIAR_SUMMON_REQUEST(1253), // v271 (v265 1180): 0x14551c4e0, one byte
    // v271 (v265 1182): 1 type; 0-5 as v265, 12 = 4 preset (select), 13 = 4 preset, B12 (that preset's familiars),
    // 14 = 1 slot, 4 badge (255 = none; current preset), 15 = Mystic Frontier (v265 12)
    FAMILIAR_EDIT_REQUEST(1254),
    FAMILIAR_SHOP_OPEN_REQUEST(1255), // v271 (v265 1183): empty (senders 0x1412c34b0 / 0x1464592f0)

    GUILD_BBS(1267), // v271 (v265 1195): literal 0x4d2 in the board senders 0x1418ccf00..0x1418ce1e0; v232 1001; v265 RE medium (types 0/1/2/4/5/6/8, mgp_newArticle UI); 1157 is a periodic 13-byte client report in v265 (T: no handler)
    USER_SKILL_USE_STAT_REPORT(1193), // 272 0x1460eb8d0, every 30 s: skills sent per attack/skill opcode; GMS answers none
    MONSTER_PARK_UI_REQUEST(721), // v271 (v265 703), send-site alignment; v265 RE 0x142195d90: B4 (1), B4, int (reference: extreme, type, index)
    MONSTER_PARK_EXTREME_ALTAR_REQUEST(1779), // v271 (v265 1706), send-site alignment; v265 RE 0x142488310: int altar value, sent after holding the NPC chat key on an enabled altar
    UNION_CHAMPION_REQUEST(1154), // 272 0x141a44110: OutPacketInit 0x482; int type (0 register 0x141a41150, 1 release, 2 rank up 0x141a43fc0), byte slot, [type 0: long], byte n + n x (byte has, [long]) (0x142b33140), [type 0: int charId, int]
    UNION_CHAMPION_RAID_REQUEST(1190), // v271 (v265 1154): send-site/ctx alignment; v265 RE: champion raid; type 0 from field script "clearchampioninfo" (0x14183f650), type 1 + int + byte = tag/replace member (0x1421e8410)
    ERDA_LINK_REQUEST(1331), // v265 1267 // v265 RE 0x14211dbb0 (type 0 activate) / 0x1421203b0 (type 1 enhance): B4 type, 4, 4 stone, B4 category, [type 0 cat 3/4: 4 ints] [type 1: 4 from, 4 to]
    IGNITIA_KEY_APPLY_REQUEST(1333), // 272 0x145f93de0: 2 Use slot, 4 Challenger Key id, 4 worn slot negated (11 = weapon)
    // v265 client reports / periodic packets with no server answer (log noise; discard-only)
    MOB_STATE_RESET_NOTICE(1365), // v271 (v265 1296): send-site alignment, 4
    UNKNOWN_OPCODE_760_SINK(789), // v271 (v265 760) // 0x144ebc6a0: 4 4 1 1, skill helper; v271 0x145474ee0 (about 60 callers): id, client tick, 2 bytes; not Quick Move
    UNKNOWN_OPCODE_678_SINK(693), // v271 (v265 678): bracket 680=674 / 685=679, 56 bytes // 0x14369d6f0: 14 x B4, mob code
    UNKNOWN_OPCODE_1026_SINK(1050), // v271 (v265 1026) // 0x144f341c0: empty
    UNKNOWN_OPCODE_263_SINK(268), // v271 (v265 263) // sender 0x1454424a0: the map of a character-data SET_FIELD is loaded; empty
    UNKNOWN_OPCODE_506_SINK(527), // v271 (v265 506) // 0x1455635e0: byte
    UNKNOWN_OPCODE_507_SINK(UNVERIFIED_OP), // v271 (v265 507) // 0x145563660: byte; 271.5 518, 272 number not verified
    UNKNOWN_OPCODE_1342_SINK(1414), // v271 (v265 1342) // 0x142e67390: empty, on map transitions
    UNKNOWN_OPCODE_1109_SINK(1131), // v271 (v265 1109) // 0x144f4ff70: byte
    UNKNOWN_OPCODE_212_SINK(212), // 0x1404a4080..: int type 0/1/3/4, int
    UNKNOWN_OPCODE_1930_SINK(1974), // 0x143471790 / 0x143481e70: empty (world list release)
    UNKNOWN_OPCODE_299_SINK(299), // 272 0x145fe95c0 (271.5 In 296): 4 item id 5010090 to 5010092, 0 when it goes off; sent with In 298; GMS answers nothing (4 requests)
    UNKNOWN_OPCODE_298_SINK(298), // 272 0x145fe95c0 (271.5 In 295): 4 item id 5010087 to 5010089, 0 when it goes off; GMS answers nothing (4 requests)
    UNKNOWN_OPCODE_438_SINK(438), // 272 0x143c51df0 (271.5 In 430): 4 skill (61111100 seen), 4 value, 1 flag, then -1; Kaiser, every 330 ms; GMS answers nothing (28 requests, no reply within 120 ms of any)
    UNKNOWN_OPCODE_572_SINK(572), // 272 0x145b56fa0 (271.5 In 563): empty, then -1; Kaiser, a burst every 30 ms, the first after an Advanced Tempest Blades (61120007) cast; GMS answers nothing (42 requests, no reply within 120 ms of any)
    AUTH_CODE_CHANGED_REPLY(923), // 272 0x1435f5620 (271.5 In 906): 4 int, sent about 2 ms after each AUTH_CODE_CHANGED (Out 35), which GMS sends after the 20-byte In 922 report; GMS answers nothing (41 requests on 272)
    UNKNOWN_OPCODE_941_SINK(941), // 272 0x1458d05b0 (271.5 In 923): empty, then -1; Aran in combat (19 requests, 271.5 and 272.3); GMS answers nothing (no reply within 150 ms of any)
    // v265 RE client telemetry, ignored
    TELEMETRY_CHAR_NAME_SINK(598), // v271 (v265 582): same bytes // 0x144f21c20: every 10 min, int charId, str name
    TELEMETRY_HARDWARE_SINK(790), // v271 (v265 761), +12 as its neighbours // 0x142c0d820: GPU name, driver, ...
    TELEMETRY_DISPLAY_SINK(791), // v271 (v265 762) // 0x142c0dd60: screen size, doubles
    TELEMETRY_FIELD_ENTER_SINK(920), // v271 (v265 893) // 0x1453038b0: int, long (field-enter timing)
    TELEMETRY_FIELD_POS_SINK(921), // v271 (v265 894) // 0x145303940: doubles, longs
    TELEMETRY_895_SINK(922), // v271 (v265 895): bracket, same 20-byte shape
    TELEMETRY_CLIENT_REPORT_SINK(1046), // v271 (v265 1022) // 0x145401ad0: CHAR_JOB / VER_CLIENT report
    TELEMETRY_RPCTEST_SINK(1962), // v271 (v265 1865); also a 13-byte periodic form // 0x142f64eb0: "/rpctest"
    // character snapshot log, sent as one burst by 0x1454093a0 (int reason 1..6): 1900 first, then the rest
    TELEMETRY_SNAPSHOT_START(1994), // v271 (v265 1900) // int reason, str
    TELEMETRY_SNAPSHOT_1892(1936), // 0x145453440: common head (str date, ints, str name, ...), then lists
    TELEMETRY_SNAPSHOT_1893(1937), // 0x145454f10
    TELEMETRY_SNAPSHOT_1894(1938), // 0x14552f670: link skills
    TELEMETRY_SNAPSHOT_1896(1940), // 0x145456360: hyper skills
    TELEMETRY_SNAPSHOT_1897(1941), // 0x1454546b0
    TELEMETRY_SNAPSHOT_1898(1942), // 0x145455670
    TELEMETRY_SNAPSHOT_1899(1943), // 0x145450960: equips ("expired" / date)
    TELEMETRY_SNAPSHOT_1901(1945), // 0x145458ac0
    TELEMETRY_SNAPSHOT_1904(UNVERIFIED_OP), // v265 1904; v271 1904 is BATTLE_RECORD_SKILL_DAMAGE_LOG // 0x14545b6b0: long, long, int
    TELEMETRY_SNAPSHOT_1905(UNVERIFIED_OP), // v265 1905; v271 1905 is E_N_D__B_A_T_T_L_E_R_E_C_O_R_D // 0x145453270: int reason, int, int, str, int
    CLIENT_LOAD_DONE_NOTICE(235), // v271 0x14398a5a0 (v265 232): empty, the login loader thread finished its four loads
    SELECT_WORLD_RESULT_ACK(236), // v271 0x1439c63a0 (v265 233): empty, end of the select-world result handler
    QUICK_LOGIN_REQUEST(218), // v271 0x1439acad0, new: empty, login screen opened; answered with QUICK_LOGIN
    LOGIN_FILE_LIST_REPORT_SINK(120), // 272 0x1416ffc70: 8 ints and a string, then hashed file entries; sent at the world pick next to 178, GMS answers none
    LOGIN_SCREEN_REPORT_SINK(219), // 272 0x143dca9e0, the login screen's version label: 4 1 1 4 1 Buf 4 ...; sometimes empty
    LOGIN_LOCALE_REPORT_SINK(240), // 272 0x141489120 / 0x14148c4c0 at the game server login: 1 flag, then 4 4 or a string ("en-US")
    QUICK_LOGIN_WORLD_CHANGE(2028), // v271 0x143a6c380: empty, Quick Login state dropped when another world is picked
    QUICK_LOGIN_CANCEL(2031), // v271 0x145a5fde0 (from 0x145b17e80): empty, Quick Login state dropped; no reply
    FIELD_INIT_NOTICE_789(819), // v271 (v265 789) // 0x14536c3b0: empty, first field entry after migrate (with 846)
    FIELD_INIT_NOTICE_846(874), // v271 (v265 846) // 0x14536c3b0: empty, right after 789
    UNION_OPEN_NOTICE(974), // v271 (v265 952) // 0x14537a6b0: empty, follows UNION_REQUEST from the info window / open-UI packet; 271.5 956, 272 0x3ce from the client
    ARAN_SKILL_AREA_NOTICE(549), // v271 (v265 530): send-site alignment; int skill, -1: sent with Aran attacks, no reply
    WEAPON_AURA_READY_NOTICE(950), // v271 (v265 930): empty: the aura wave timer is ready
    WEAPON_AURA_TRIGGER_NOTICE(951), // v271 (v265 931): int triggering skill; the wave follows as a shoot attack
    RIOTOUS_HEART_USE_NOTICE(958), // v271 0x143fa5320 (v265 938): int skill (Riotous Heart) while sword charges are left; no reply
    UNKNOWN_OPCODE_1855_SINK(1952), // v271 0x145ac7710 (v265 1855, unanswered there too): empty
    UNKNOWN_OPCODE_1871_SINK(1968), // v271 bracket 1923=1870 / 1925=1872 (v265 1871, unanswered there too): 18 bytes, periodic
    UNKNOWN_OPCODE_1915_SINK(2007), // v271 0x145a63bf0 (v265 1915): byte, before REQUEST_RELOGIN_COOKIE on exit
    USER_QUICK_MENU_LAYOUT(2011), // v271 0x145a160f0, the Quick Menu's Save: byte applyToAll, int 9, 9 x int icon kind
    UNKNOWN_OPCODE_1917_SINK(2012), // v271 0x145a163d0 (v265 1917): byte, field entry
    EXPIRED_TEMP_STAT_NOTICE(420), // v271 0x145b4d320: 160-byte expired local stat mask (bit = client stat index), 4 context
    UNKNOWN_OPCODE_1147_SINK(UNVERIFIED_OP), // was 1147; v271 1147 is DEMON_LASH_NEXT_SKILL // v271 0x145614d20: 4 skill, 4 context (Demon job/attack state)
    UNKNOWN_OPCODE_464_SINK(UNVERIFIED_OP), // was 464; v271 464 is USER_KEY_DOWN_AREA_MOVING // v271 0x145484660: 1 n, n x 1, 4 context
    UNKNOWN_OPCODE_1017_SINK(UNVERIFIED_OP), // was 1017; v271 1017 is DEMONIC_BLAST_KEYDOWN_COST // v271 0x145a08740: 4 4
    UNKNOWN_OPCODE_1957_SINK(UNVERIFIED_OP), // was 1957; v271 1957 is USER_OPEN_QUICK_MOVE_REQUEST // v271 0x144a7c940: 2 field value
    UNKNOWN_OPCODE_2022_SINK(2070), // v271 0x145ad3b20: 4
    BONUS_ATTACK_FAILED(1134), // v271 0x145600050: 4 skill, 4 arg (bonus-attack failure for 500001031/33/35); no reply; 271.5 1114, 272 0x46e from the client
    ENCHANT_EFFECT_REQUEST(1207), // v271 sender 0x145ac91b0: 1 success, after the client plays its enchant effect (cube, Soul Enchanter); GMS shows it to the map (ENCHANT_EFFECT)
    UNKNOWN_OPCODE_661_SINK(669), // v271 0x14545e590 (mob attack hit path 0x1453bb880): 4 0, 4 mob, 4, 4 attack index
    UNKNOWN_OPCODE_662_SINK(670), // v271 0x1453bb880: 4 mob, 4 index, 4, then rects; same hit path; 271.5 662, 272 0x29e from the client
    CORSAIR_DEATH_TRIGGER_SINK(984), // 272 0x144532880 (keydown 400051073): 1 0, 4; 0x144532a10 (400051081): 1 1, 4 0, 4 -1; 271.5 965
    UNKNOWN_OPCODE_848_SINK(865), // 272: no literal sender in the 272 or 271.5 export; 271.5 848 by bracket 847=864 / 849=866; 4 0, 4 3476 after Nautilus Assault
    USER_KEYDOWN_SKILL_STATE(676), // v271 start 0x1455d2ff0: 4 0, 4 skill, 4 x, 4 y; end 0x1455b86a0: 4 1, 4 skill, 4 reason; + the 4-byte tail
    UNKNOWN_OPCODE_1007_SINK(1027), // v271 0x145b99400: list report, up to ~950 bytes
    UNKNOWN_OPCODE_1063_SINK(1083), // v271 0x141ad39d0 and others: 4 type + ints, UI step/skip/done report
    SHOP_COLLECTOR_CHECK_REQUEST(1096), // v271 0x140c57120/0x140c56ab0: 4 + 8 + 8, the collector period it holds; sent again only after SHOP_COLLECTOR_INIT
    UNKNOWN_OPCODE_1098_SINK(1118), // v271 0x1454d2030: empty, at most once a second
    RP_DUNGEON_PING(1760), // 272 RP Dungeon field 0x142d27300 (+0x142d23990, 0x142d27c70): empty, at most once a minute
    UNKNOWN_OPCODE_1241_SINK(1241), // 272 0x1419068d0: 2 type 9, 8 meso, sent after a meso change while above 9,999,999 (other types 0x140fe2230/0x141c62c20); GMS answers none
    MOB_PATTERN_RUN_END_REQUEST(1761), // 4 mob, 4 run, 4 state (0 = the run ended), 1 trailing byte; answered by Out 953 with the same 13 bytes
    MOB_PATTERN_AREA_HIT_NOTICE(1763), // 272 0x142c97650 (271.5 In 1728): 4 mob, 4 template, 4 run key, 4 1, 1, 4 x, 4 y when the user's box meets a pattern area; GMS answers nothing (Limbo, 33)
    UNKNOWN_OPCODE_1772_SINK(1809), // v271 0x14198a0b0: 4 type (7 = field timer expired), 4
    UNKNOWN_OPCODE_1777_SINK(1814), // v271 0x141f3d240: 4 object id, 4 4 4
    UNKNOWN_OPCODE_1831_SINK(1875), // v271 0x1435d12c0: empty, sent with 1832 when a window closes
    UNKNOWN_OPCODE_1832_SINK(1876), // v271 0x1435d12c0: empty
    UNKNOWN_OPCODE_2006_SINK(2054), // v271 0x14531f9e0: empty
    FIELD_ENTER_INT_NOTICE(1235), // v271 0x14193ae60, new (no v265 sender): int = the client's MobPatternSystem hotfix version (pattern object +0x94; 0 = none), field entry and after Out 679; PatternHotfixHandler
    CLIENT_DEBUG_REPORT(1047), // v265 1023 // 0x142f50080 / 0x1431fa360: string (e.g. "[NIGHTLORD_SECRET_BOOK ForceAtom Invalid Pos ...")

    CASH_SHOP_SURPRISE_ITEM_OPEN(1272), // v271 (v265 1200): senders 0x14203fb10 / 0x145796cd0, long SN
    UNK232_1031(UNVERIFIED_OP), // v232 1031; 4 bytes (constant per client), every field entry

    FAMILIAR_MOVE(1296), // v271 (v265 1227): 0x145820290, 1 idx, 4 familiar, path (with key pads), same calls as v265
    FAMILIAR_ATTACK(1297), // v271 (v265 1228): 0x143443f70, 1 4 1 1 4 4 4 8 as v265
    FAMILIAR_SKILL(1298), // v271 (v265 1229): 0x143444680, 1 4 1 4 4 as v265

    SET_USER_CUSTOM_TITLE_REQUEST(1314), // 272 0x14330e660 (Custom Title window, SAVE): 4 title, 4 its Install slot, S text; 0x144c10730 (a title dragged onto the Custom Title): 4 Custom Title, 4 its slot, 4 title, 4 its slot; v271 1281
    UPDATE_USER_CUSTOM_TITLE_REQUEST(UNVERIFIED_OP), // v265 1249 (0x14413e990: int slot); v271 1249 is an empty request, sender not found
    SLASH_COMMAND(UNVERIFIED_OP), // v232 1071

    E_N_D__U_S_E_R(1308),

    B_E_G_I_N__F_I_E_L_D(1309),
    B_E_G_I_N__L_I_F_E_P_O_O_L(1310),


    B_E_G_I_N__M_O_B(1311),
    MOB_MOVE(1348), // v271 (v265 1279): sender writes as v265; path in the v271 grammar (MovementInfo)
    MOB_APPLY_CTRL(1349), // v271 (v265 1280): 4 4 4
    MOB_DROP_PICK_UP_REQUEST(UNVERIFIED_OP), // v232 1083
    MOB_HIT_BY_OBSTACLE(UNVERIFIED_OP), // v232 1084
    MOB_HIT_BY_OBSTACLE_ATOM(UNVERIFIED_OP), // v232 1085
    MOB_HIT_BY_MOB(1353), // v271 (v265 1284): send-site alignment, 4 4 4
    MOB_SELF_DESTRUCT(UNVERIFIED_OP), // v232 1087
    MOB_SELF_DESTRUCT_COLLISION_GROUP(UNVERIFIED_OP), // v232 1088

    MOB_ATTACK_MOB(1357), // v271 sender 0x143c0aaa0: 4 attacker, 4 char, 4 target, 1, 1, 8 damage, 1, 4, 4, 2, 2, 1 (MobAttackMobRequest)
    MOB_SKILL_DELAY_END(1358), // v271 (v265 1289): send-site alignment, 4 4 4 1 4 [4]
    MOB_TIME_BOMB_END(UNVERIFIED_OP), // v232 1092
    MOB_ESCORT_COLLISION(1360), // v271 (v265 1291): send-site alignment, 4 4
    MOB_REQUEST_ESCORT_INFO(UNVERIFIED_OP), // v232 1094
    MOB_ESCORT_STOP_END_REQUEST(UNVERIFIED_OP), // v232 1095
    MOB_AREA_ATTACK_DISEASE(1363), // v271 (v265 1294): send-site alignment, 4 4 4 4 4
    MOB_EXPLOSION_START(1364), // v271 (v265 1295): send-site alignment, 4 4 4
    MOB_LIFTING_END(UNVERIFIED_OP), // v232 1098
    DEMON_LASH_NEXT_SKILL(1167), // v265 1140 // client 0x14507a030/170/3b0 (Demon jobs): 4 next Demon Lash / Awakening slash id (0 = reset); client-side state, needs no reply
    MOB_FREEZE_EFFECT_ACK(1385), // v271 (v265 1316): send-site alignment, 4 1
    MOB_REQUEST(1386), // v271 (v265 1317): 4 mob, 4 subtype, ...; 0x0e = pattern use request (0x141fd62a0), answered by Out 1827 subtype 0x0e; MobPatternHandler
    MOB_UPDATE_FIXED_MOVE_DIR(UNVERIFIED_OP), // v232 1099
    MOB_CREATE_FIRE_WALK(1367), // v271 (v265 1298): send-site alignment, 4 4 4 2 2
    MOB_AFTER_DEAD_REQUEST(1368), // v271 (v232 1101): between CREATE_FIRE_WALK 1332 and CREATE_AFFECTED_AREA 1335, as in v232; 4 mob
    MOB_DAMAGE_SHARE_INFO(1370), // v271 0x143c2d6b0 (v265 1301): 4 mob, 1 whether the user is in the mob's damage share area (Mob.wz attack damageSharingTime)
    MOB_DOWN_RESPONSE(UNVERIFIED_OP), // v232 1104
    E_N_D__M_O_B(1355),

    B_E_G_I_N__N_P_C(1356), // *
    NPC_MOVE(1394), // v265 1322
    NPC_SPECIAL_ACTION(UNVERIFIED_OP), // v265 1323; v271 1323 is MOB_SKILL_DELAY_END
    E_N_D__N_P_C(1359),
    E_N_D__L_I_F_E_P_O_O_L(UNVERIFIED_OP), // v265 1325; v271 1325 is MOB_ESCORT_COLLISION

    B_E_G_I_N__D_R_O_P_P_O_O_L(1361),
    DROP_PICK_UP_REQUEST(1399), // v271 (v265 1327): bracket 1360=1323 / 1367=1330 with no gap; no plain sender in either client, layout as v265
    E_N_D__D_R_O_P_P_O_O_L(UNVERIFIED_OP), // v265 1328; v271 1328 is MOB_AREA_ATTACK_DISEASE

    B_E_G_I_N__R_E_A_C_T_O_R_P_O_O_L(UNVERIFIED_OP), // v265 1329; v271 1329 is MOB_EXPLOSION_START
    REACTOR_HIT(1402), // v271 (v265 1330): send-site alignment, 4 4 2 4
    REACTOR_CLICK(1403), // v271 (v265 1331): send-site alignment, 4
    REACTOR_RECT_IN_MOB(1404), // v271 (v265 1332): send-site alignment, 4 4
    REACTOR_UNK229_1136(UNVERIFIED_OP), // v232 1131
    REACTOR_KEY(1406), // v271 (v265 1334): send-site alignment, 4 4 2
    REACTOR_UNK208_1094(UNVERIFIED_OP), // v232 1133
    //REACTOR_UNK208_1095(1139),
    REACTOR_TOUCH(1407), // v271 sender 0x143ee08a0: 4 reactor object id, 2 (GMS: Midnight Chaser furniture search)
    REACTOR_GATHER(1409), // v271 (v265 1337): send-site alignment, 4; v265 RE 0x144ee0310: int reactor object id (sent from the user key handler 0x144dda480)
    E_N_D__R_E_A_C_T_O_R_P_O_O_L(1375),

    B_E_G_I_N__F_I_S_H_I_N_G_Z_O_N_E_P_O_O_L(UNVERIFIED_OP), // v232 1137
    FISHING_INFO(UNVERIFIED_OP), // v232 1138
    FISHING_END(UNVERIFIED_OP), // v232 1139
    E_N_D__F_I_S_H_I_N_G_Z_O_N_E_P_O_O_L(UNVERIFIED_OP), // v232 1140

    B_E_G_I_N__P_E_R_S_O_N_A_L__O_B_J_E_C_T(UNVERIFIED_OP), // v232 1141
    DECOMPOSER_REQUEST(UNVERIFIED_OP), // v232 1142
    E_N_D__P_E_R_S_O_N_A_L__O_B_J_E_C_T(UNVERIFIED_OP), // v232 1143

    B_E_G_I_N__E_V_E_N_T__F_I_E_L_D(UNVERIFIED_OP), // v232 1144
    EVENT_START(UNVERIFIED_OP), // v232 1145
    SNOW_BALL_HIT(UNVERIFIED_OP), // v232 1146
    SNOW_BALL_TOUCH(UNVERIFIED_OP), // v232 1147
    COCONUT_HIT(UNVERIFIED_OP), // v232 1148
    TOURNAMENT_MATCH_TABLE(UNVERIFIED_OP), // v232 1149
    PULLEY_HIT(UNVERIFIED_OP), // v232 1150
    E_N_D__E_V_E_N_T__F_I_E_L_D(UNVERIFIED_OP), // v232 1151

    B_E_G_I_N__M_O_N_S_T_E_R__C_A_R_N_I_V_A_L__F_I_E_L_D(UNVERIFIED_OP), // v232 1152
    M_CARNIVAL_REQUEST(UNVERIFIED_OP), // v232 1153
    E_N_D__M_O_N_S_T_E_R__C_A_R_N_I_V_A_L__F_I_E_L_D(UNVERIFIED_OP), // v232 1154

    B_E_G_I_N__D_E_F_E_N_S_E__F_I_E_L_D(UNVERIFIED_OP), // v232 1155
    DEFENSE_GAME_REQUEST(UNVERIFIED_OP), // v232 1156
    E_N_D__D_E_F_E_N_S_E__F_I_E_L_D(UNVERIFIED_OP), // v232 1157

    C_O_N_T_I_S_T_A_T_E(UNVERIFIED_OP), // v232 1169

    B_E_G_I_N__P_A_R_T_Y__M_A_T_C_H(UNVERIFIED_OP), // v232 1170
    INVITE_PARTY_MATCH(UNVERIFIED_OP), // v232 1171
    CANCEL_INVITE_PARTY_MATCH(UNVERIFIED_OP), // v232 1172
    PARTY_MEMBER_CANDIDATE_REQUEST(1445), // v271 (v265 1373): empty, party search "find members"; GMS answers Out 213
    URSUS_PARTY_MEMBER_CANDIDATE_REQUEST(UNVERIFIED_OP), // v232 1174
    PARTY_CANDIDATE_REQUEST(1447), // v271 (v265 1375): empty, party search "find a party"; GMS answers Out 216
    INTRUSION_FRIEND_CANDIDATE_REQUEST(UNVERIFIED_OP), // v232 1176
    INTRUSION_LOBBY_CANDIDATE_REQUEST(UNVERIFIED_OP), // v232 1177
    E_N_D__P_A_R_T_Y__M_A_T_C_H(UNVERIFIED_OP), // v232 1178

    REQUEST_FOOT_HOLD_MOVE(UNVERIFIED_OP), // v232 1180
    GATHER_REQUEST(1452), // v271 (v265 1380): send-site alignment, 4; v265 RE 0x144ec0550: int object id (user key handler 0x144dda480)
    GATHER_END_NOTICE(1453), // v271 (v265 1381): send-site alignment, 4; v265 RE 0x144ebfbd0: int (reactor oid), in the professions/herbalism effect code; follows GATHER_REQUEST 1380
    UNK221_1143(UNVERIFIED_OP), // v232 1183
    ACT_CHANGE_REACTOR_USE_REQUST(UNVERIFIED_OP), // v232 1184
    USER_ANTI_MACRO_BOMB_REQUEST(UNVERIFIED_OP), // v232 1185
    MAKE_ENTER_FIELD_PACKET_FOR_QUICK_MOVE(UNVERIFIED_OP), // v232 1186
    RUNE_STONE_USE_REQ(1455), // v271 (v265 1383): send-site alignment, 4 4
    RUNE_STONE_END_NOTICE(1456), // v271 (v265 1384): send-site alignment, same sequence; sent after the arrows
    RUNE_STONE_ARROW_INPUT(1457), // v271 (v265 1385): send-site alignment, 4 4
    OBSTACLE_ATOM_COLLISION(1458), // v271 (v265 1386): send-site alignment, 4 4 4 4 4; v265 RE medium
    TIMER_GAUGE_TIMEOUT(UNVERIFIED_OP), // v232 1191
    FALLING_CATCHER_HACK_CHECK(1460), // v265 1388 // v232 1192; v265 sender 0x142e536a0 (falling catcher update, after 456): byte caught, int n, n x int other users under it
    COOK_GAME_REQUEST(UNVERIFIED_OP), // v232 1193
    FPS_MODE_EXIT_REQUEST(1462), // v265 1390 // v265 RE 0x142fc6680: no body, ESC + "Forfeit the mission?" in the Eagle Hunt field
    MAKE_ENTER_FIELD_PACKET_FOR_MIRROR_DUNGEON(UNVERIFIED_OP), // v232 1195
    LEAVE_MIRROR_DUNGEON(UNVERIFIED_OP), // v232 1196
    PEACEMAKER_TRAVEL_CONTACT_COUNT(UNVERIFIED_OP), // v232 1197
    PEACEMAKER_EXPLOSION_CONTACT_COUNT(1467), // v265 1395 // v265 RE 0x144f180f0: 4 skill 4 4 B16 rect 4 4 (caller checks 400021077)

    ILLIUM_RESONANCE_LINK(1471), // 272 (271.5 1436): 4 skill, 2 2 beam start, 2 2 beam end, 4 n, n x 4 mob, 4 n, n x 4 char; once a second while Resonance is on, GMS answers EFFECT type 4


    B_E_G_I_N__R_H_Y_T_H_M_G_A_M_E(UNVERIFIED_OP), // v232 1194
    RHYTHM_GAME_HIT_NOTE(UNVERIFIED_OP), // v232 1195
    RHYTHM_GAME_START_REGION(UNVERIFIED_OP), // v232 1196
    //RHYTHM_GAME_END_REGION(1134),
    //RHYTHM_GAME_END_SPECIAL_ATTACK(1135),

    //RHYTHM_GAME_SELECT_MODE(1104),
    //RHYTHM_GAME_ATTACK_REQUEST(1105),
    RHYTHM_GAME_NPC_ACTION_REQUEST(UNVERIFIED_OP), // v232 1201
    //RHYTHM_GAME_EXIT_GAME(1119),
    E_N_D__R_H_Y_T_H_M_G_A_M_E(UNVERIFIED_OP), // v232 1203

    B_E_G_I_N__M_O_U_N_T_A_I_N_R_I_D_I_N_G(UNVERIFIED_OP), // v232 1204
    MOUNTAIN_RIDING_HP_INFO(UNVERIFIED_OP), // v232 1205
    MOUNTAIN_RIDING_MOB_INFO(UNVERIFIED_OP), // v232 1206
    E_N_D__M_O_U_N_T_A_I_N_R_I_D_I_N_G(UNVERIFIED_OP), // v232 1207

    B_E_G_I_N__P_I_R_A_N_H_A(UNVERIFIED_OP), // v232 1208
    PIRANHA_INFO(UNVERIFIED_OP), // v232 1209
    PIRANHA_DIE(UNVERIFIED_OP), // v232 1210
    PIRANHA_DAMAGE(UNVERIFIED_OP), // v232 1211
    PIRANHA_PREPARE(UNVERIFIED_OP), // v232 1212
    E_N_D__P_I_R_A_N_H_A(UNVERIFIED_OP), // v232 1213

    B_E_G_I_N__R_O_B_B_I_N_S(UNVERIFIED_OP), // v232 1214
    ROBBINS__INC_BOMB(UNVERIFIED_OP), // v232 1215
    ROBBINS__DEC_BOMB(UNVERIFIED_OP), // v232 1216
    ROBBINS__TOSS_BOMB(UNVERIFIED_OP), // v232 1217
    E_N_D__R_O_B_B_I_N_S(UNVERIFIED_OP), // v232 1218

    B_E_G_I_N__F_A_L_L_I_N_G_S_T_O_N_E(UNVERIFIED_OP), // v232 1219
    FALLING_STONE_INFO(UNVERIFIED_OP), // v232 1220
    FALLING_STONE_HP_INFO(UNVERIFIED_OP), // v232 1221
    FALLING_STONE_PREPARE(UNVERIFIED_OP), // v232 1222
    E_N_D__F_A_L_L_I_N_G_S_T_O_N_E(UNVERIFIED_OP), // v232 1223

    B_E_G_I_N__B_A_T_T_L_E_F_I_E_L_D(UNVERIFIED_OP), // v232 1224
    BATTLE_FIELD_DAMAGE(UNVERIFIED_OP), // v232 1225
    BATTLE_FIELD_SHEEP_REVIVAL_REQ(UNVERIFIED_OP), // v232 1226
    BATTLE_FIELD_SHEEP_REVIVE(UNVERIFIED_OP), // v232 1227
    E_N_D__B_A_T_T_L_E_F_I_E_L_D(UNVERIFIED_OP), // v232 1228

    B_E_G_I_N__B_O_S_S_A_R_E_N_A(UNVERIFIED_OP), // v232 1229
    BOSS_ARENA_SELECT_BOSS(UNVERIFIED_OP), // v232 1230
    BOSS_ARENA_SELECT_SKILL(UNVERIFIED_OP), // v232 1231
    BOSS_ARENA_SELECT_DIFFICULTY(UNVERIFIED_OP), // v232 1232
    BOSS_ARENA_SELECT_CONFIRM(UNVERIFIED_OP), // v232 1233
    E_N_D__B_O_S_S_A_R_E_N_A(UNVERIFIED_OP), // v232 1234

    B_E_G_I_N__C_A_T_A_P_U_L_T(UNVERIFIED_OP), // v232 1235
    CATAPULT__UPGRADE_SKILL(UNVERIFIED_OP), // v232 1236
    E_N_D__C_A_T_A_P_U_L_T(UNVERIFIED_OP), // v232 1237

    FIELD_ATTACK_OBJ_PUSH_ACT(UNVERIFIED_OP), // v232 1238
    FIELD_RESPAWN(UNVERIFIED_OP), // v232 1239

    B_E_G_I_N__S_O_U_L__D_U_N_G_E_O_N(UNVERIFIED_OP), // v232 1240
    SOUL_ITEM_USE(UNVERIFIED_OP), // v232 1241
    SOUL_ITEM_USE_VOTE(UNVERIFIED_OP), // v232 1242
    SOUL_DUNGEON_SUMM_SOUL_BOSS(UNVERIFIED_OP), // v232 1243
    E_N_D__S_O_U_L__D_U_N_G_E_O_N(UNVERIFIED_OP), // v232 1244

    B_E_G_I_N__S_P_A_C_E_M_O_O_N_R_A_B_B_I_T(UNVERIFIED_OP), // v232 1245
    SPACE_MOON_RABBIT_HIT_EFF(UNVERIFIED_OP), // v232 1246
    SPACE_MOON_RABBIT_DAMAGE(UNVERIFIED_OP), // v232 1247
    E_N_D__S_P_A_C_E_M_O_O_N_R_A_B_B_I_T(UNVERIFIED_OP), // v232 1248

    B_E_G_I_N__H_U_N_D_R_E_D_B_I_N_G_O(UNVERIFIED_OP), // v232 1249
    H_BINGO_CHECK_NUMBER(UNVERIFIED_OP), // v232 1250
    H_BINGO_CHECK_BINGO(UNVERIFIED_OP), // v232 1251
    E_N_D__H_U_N_D_R_E_D_B_I_N_G_O(UNVERIFIED_OP), // v232 1252

    B_E_G_I_N__T_Y_P_I_N_G_G_A_M_E(UNVERIFIED_OP), // v232 1253
    TYPING_GAME_CHECK_MSG(UNVERIFIED_OP), // v232 1254
    TYPING_GAME_WORD_MOB_ATTACK(UNVERIFIED_OP), // v232 1255
    TYPING_GAME_LEVEL_SELECT(UNVERIFIED_OP), // v232 1256
    TYPING_GAME_SKILL_ATTACK(UNVERIFIED_OP), // v232 1257
    TYPING_GAME_FIELD_OUT(UNVERIFIED_OP), // v232 1258
    E_N_D__T_Y_P_I_N_G_G_A_M_E(UNVERIFIED_OP), // v232 1259

    B_E_G_I_N__H_U_N_D_R_E_D_O_X_Q_UI_Z(UNVERIFIED_OP), // v232 1260
    H_OX_QUIZ_SELECTED(UNVERIFIED_OP), // v232 1261
    E_N_D__H_U_N_D_R_E_D_O_X_Q_UI_Z(UNVERIFIED_OP), // v232 1262

    B_E_G_I_N__S_T_A_R_P_L_A_N_E_T_R_P_S(UNVERIFIED_OP), // v232 1263
    S_P_RPS_GAME_USER_SELECT(UNVERIFIED_OP), // v232 1264
    S_P_RPS_GAME_ANSWER(UNVERIFIED_OP), // v232 1265
    S_P_RPS_GAME_LEAVE(UNVERIFIED_OP), // v232 1266
    E_N_D__S_T_A_R_P_L_A_N_E_T_R_P_S(UNVERIFIED_OP), // v232 1267

    B_E_G_I_N__S_I_D_E_S_C_R_O_L_L_F_L_Y_S_H_O_O_T_I_N_G(UNVERIFIED_OP), // v232 1268
    SSFS_HIT_USER(UNVERIFIED_OP), // v232 1269
    SSFS_LETHAL_ATTACK(UNVERIFIED_OP), // v232 1270
    SSFS_EXIT(UNVERIFIED_OP), // v232 1271
    SPECIAL_GAME_EXIT(873), // v271 (v265 845): exit-button UI 0x1446a0f50 (int type, int field type) and a confirm dialog 0x142721090 (type 12); v265 RE exit-button UI 0x1440710a0: int type (2 Legion raid, 3 Spirit Savior), int current map id
    MIDNIGHT_CHASER_REQUEST(1789), // v271 (v265 1716), send-site alignment; empty body, sent right after each USER_PORTAL_TELEPORT_REQUEST in the field; not a search, GMS answers nothing; 271.5 1753
    RP_DUNGEON_KEY_SETTING(1791), // 272 0x144f81790: 4 mode (1-4), 6 x 4 key slots (0 = empty); 0x144f96ab0: 4, n x 4
    RP_DUNGEON_PICK(1792), // 272 Champ Select 0x144f881e0: 4 (window+0x30c, the champion picked, Inferred)
    RP_DUNGEON_SELECT(1799), // 272 0x144f996b0: a value (0x141b5deb0), then 4; Select / confirm (Inferred)
    ACTOR_RPC_ALT(1773), // v271 (v265 1700): same body as USER_ACTOR_RPC; the client picks it when its other actor channel is unset
    SPIRIT_SAVIOR_REQUEST(1701), // v271 (v265 1630), send-site alignment; v265 RE 0x143108b60 (Spirit Savior field, mouse-up): empty body
    // 272.3 sender 0x143964a10 (a field attack object's action, sent by its rider): int object id, int rider char id,
    // int action (5, 4 on the last shot), byte; v271 notes read the first int as "type 1"
    ESFERA_GUARDIAN_REQUEST(1520),
    RANHEIM_DEFENSE_LAUNCH_REQUEST(1770), // v271 (v265 1697): int launcher 0-5 (harvest key on a Light Magic Launcher)
    RANHEIM_DEFENSE_SHOT_REQUEST(1771), // v271 (v265 1698): int launcher (its shot landed)
    HUNGRY_MUTO_DELIVER(1724), // v271 sender 0x143420650 (v265 1653): int x, int y, repeated while the player stands in Muto's goal area
    FIELD_GIMMICK_HIT(1655), // 272 0x14352bd20 OutPacketInit(0x677); v271 0x14310d4a0 (erdaLoss 0x143129820 / erdaGain 0x14312a680 when their time is up and the user is in the rect): int (GMS: 450001401), int 1, int type, int id, int char id; 271.5 1620
    ERDA_SPECTRUM_COLLECTOR_REQUEST(1673), // v271 0x143194370: empty; harvest key in the erdaCollector rect, sent only with state 2 and charge >= 1; 271.5 1638
    ERDA_SPECTRUM_LASER_REQUEST(1674), // v271 0x143196280 / 0x143196500: int char id, int 1 press / 0 release, int skill id (80002685); 271.5 1639
    ERDA_SPECTRUM_CLUSTER_REQUEST(1675), // v271 0x143195540 / 0x143195680 (state 3 only): int side (1 left rect, 0 right rect), int count, count x int mob object id; 271.5 1640
    SPIRIT_SAVIOR_POLL(1698), // v271 (v265 1627), send-site alignment; v265 RE 0x1431090d0 (Spirit Savior, every 1000 ms): int, int (meaning unknown)
    ZERO_STAT_REPORT(2056), // v271 (v265 1949): Zero only (job 10000/101xx): byte (0 on field entry, 1 when it changes), int from CharacterStat +0x73; no GMS reply
    ARKARIUM_SCREEN_CRACK_ACK(1742), // v271 Arkarium field 0x142d01360 / 0x142d013e0: byte 1 when the warning timer ends; byte 2, byte, byte when the crack timer ends
    KALOS_FIELD_REQUEST(1741), // v271 Kalos fields (0x142d02a50, 0x142da6320, 0x142f7f5c0, ...): int type, int sub, body
    GUARDIAN_ANGEL_SLIME_CRYSTAL_DROP(1735), // v271 gauge window 0x142f6ea50: int value, int x, int y (Crystal Drop during the Guardian Wave)
    GUARDIAN_ANGEL_SLIME_WAVE_RESULT(1738), // v271 0x141c6c9f0: int count, int value (the Guardian Wave reached a gate)
    GUARDIAN_ANGEL_SLIME_REQUEST(1739), // v271 0x141c5c000 callers: int type; 4 spot used, 5 launcher, 7 aim, 9 launch, 12 crystal hit, 14 gauge used
    SEREN_RAY_OF_LIGHT_END(1681), // v271 Seren phase 2 0x142d8acf0: int start tick, int now tick, int key (from SEREN_RAY_OF_LIGHT)
    LIMBO_FIELD_REQUEST(1834), // v271 Limbo fields (0x141f98070, 0x141fa3200, 0x1427a0f70, ...): int type; 0 = int (0 entered an erosion area, 1 still in it), 1 = Spirit Purification (int skill, int x, int y)
    KALING_SEASON_PICK_REQUEST(1744), // v271 Kaling's Four Seasons hub (GMS): int sub; 0 = int season (0 Spring, 1 Summer, 2 Fall), 1 = byte ready, 2 = start
    KALING_FIELD_REQUEST(1743), // v271 (v265 1672): send-site alignment, as v265; v265 RE Kaling field: int sub; 1 = black flame trigger (0x142499ba0: int id, int value), 0x3ed = shock-zone stun (0x14245fed0)
    KALING_ELECTRIC_REQUEST(1746), // v271 (v265 1675): send-site alignment, as v265; v265 RE Taowu's field (0x1424622b0 family): int sub; 2 = zone spots, 4 = byte Taowu in current + 16-byte rect (0x1424643b0), 5 = int mini coil key (0x142461da0), 8 = int char id (0x142464130), 12 = byte flag [+ x, y] (0x142464260)
    FIELD_SKILL_REQUEST(1747), // v271 (v265 1676): send-site alignment, 4 4 1 as v265; v265 RE field skill 100028 (Dark Cloud, 0x142b860e0/0x142b863e0): int sub (0 = boss in cloud, 3 = boss heads for cloud), int key, int mob object id, byte
    E_N_D__S_I_D_E_S_C_R_O_L_L_F_L_Y_S_H_O_O_T_I_N_G(UNVERIFIED_OP), // v232 1272

    B_E_G_I_N__G_H_O_S_T_P_A_R_K(UNVERIFIED_OP), // v232 1273
    GHOST_PARK_USE_RUNE_REQ(UNVERIFIED_OP), // v232 1274
    GHOST_PARK_RUNE_HEAL_REQ(UNVERIFIED_OP), // v232 1275
    GHOST_PARK_HIT_BULLET(UNVERIFIED_OP), // v232 1276
    E_N_D__G_H_O_S_T_P_A_R_K(UNVERIFIED_OP), // v232 1277

    B_E_G_I_N__F_I_E_L_D__U_R_U_S(UNVERIFIED_OP), // v232 1278
    URSUS_SAVE_DEADLY_USER(UNVERIFIED_OP), // v232 1279
    E_N_D__F_I_E_L_D__U_R_U_S(UNVERIFIED_OP), // v232 1280

    FIELD_SKILL_USE_REQUEST(UNVERIFIED_OP), // v232 1281
    FIELD_WEATHER_MSG(UNVERIFIED_OP), // v232 1282
    FIELD_STAT_QR_EX_DAY(UNVERIFIED_OP), // v232 1283

    B_E_G_I_N__P_O_L_O_F_R_I_T_O_B_O_U_N_T_Y_H_U_N_T_I_N_G(UNVERIFIED_OP), // v232 1284
    POLO_FRITO_BOUNTY_HUNTING_REQUEST(UNVERIFIED_OP), // v232 1285
    RAIL_RUSH_END_REQUEST(UNVERIFIED_OP), // v232 1286
    E_N_D__P_O_L_O_F_R_I_T_O_B_O_U_N_T_Y_H_U_N_T_I_N_G(UNVERIFIED_OP), // v232 1287

    B_E_G_I_N__P_O_L_O_F_R_I_T_O_T_O_W_N_D_E_F_E_N_S_E(UNVERIFIED_OP), // v232 1287
    POLO_FRITO_TOWN_DEFENSE_REQUEST(UNVERIFIED_OP), // v232 1288
    E_N_D__P_O_L_O_F_R_I_T_O_T_O_W_N_D_E_F_E_N_S_E(UNVERIFIED_OP), // v232 1289

    B_E_G_I_N__P_O_L_O_F_R_I_T_O_C_O_U_R_T_S_H_I_P_D_A_N_C_E(UNVERIFIED_OP), // v232 1318
    POLLO_FRITTO_COURTSHIP_DANCE_RESULT(UNVERIFIED_OP), // v232 1319
    E_N_D__P_O_L_O_F_R_I_T_O_C_O_U_R_T_S_H_I_P_D_A_N_C_E(UNVERIFIED_OP), // v232 1320

    VERUS_HILLA_RED_THREAD_CATCH(1374), // v271 (v265 1305): send-site alignment, 4 4 4 2 2 1
    VERUS_HILLA_SOUL_ALTAR_REQUEST(1559), // v271 (v265 1487): send-site alignment, 4; v265 RE (boss-mech): 0x1440ee040 from the VH field class, int 9

    LOTUS_FOOTHOLD_OBJECT_FALL_ACK(UNVERIFIED_OP), // v232 1292

    B_E_G_I_N__B_O_S_S__D_E_M_I_A_N__F_L_Y_I_N_G_S_W_O_R_D(UNVERIFIED_OP), // v232 1321
    DEMIAN_OBJECT_MAKE_ENTER_ACK(1580), // v271 (v265 1508): send-site alignment, 4 1 [4 ...]; v265 RE 0x142fb1110 (reply to out 2012): int sword oid, byte 0 / byte 1 + int + (2 2 B8); no handler
    DEMIAN_OBJECT_NODE_END(1581), // v271 (v265 1509): send-site alignment, 4 2 2 B8 B8; v265 RE high
    DEMIAN_OBJECT_ERR__RECREATE(UNVERIFIED_OP), // v232 1324
    E_N_D__B_O_S_S__D_E_M_I_A_N__F_L_Y_I_N_G_S_W_O_R_D(UNVERIFIED_OP), // v232 1325
    E_N_D__F_I_E_L_D(UNVERIFIED_OP), // v232 1301

    // Lucid begins here somewhere
    LUCID_UNK212_1302(1585), // v271 (v265 1513): send-site alignment (no body); v265 RE (boss-mech): no body, from the Lucid dragon object 0x143018610
    LUCID_STATUE_USE_REQUEST(1586), // v271 (v265 1514): send-site alignment, 1; v265 RE (boss-mech): byte 1, from the Trumpet Statue object 0x14349db30
    LUCID_WELCOME_BARRAGE_END_REQUEST(1587), // v271 (v265 1515): send-site alignment (no body); v265 RE (boss-mech): no body, phase 2 object 0x14302d100 / 0x143030500

    CHECK_S_P_W_CREATE_NEW_CHARACTER(UNVERIFIED_OP), // v232 1317
    SET_S_P_W(UNVERIFIED_OP), // v232 1318

    PAPULATUS_LASER_TOUCH(1591), // v271 sender 0x14367ab30 (0x614, no body) after its laser hit check; v232 1334
    PAPULATUS_TWEEZER_GRAB(1593), // v271 sender 0x14367ab30 (0x616): int tweezer index, int x; v232 1335
    MOB_HP_DISPLAY_REQUEST(1595), // 272 0x143a888e0: 4 mob object id, sent when the client first shows a boss; GMS answers its MobHPTag field effect and MOB_HP_INDICATOR for that mob, to the sender
    ILLUMINANT_CLUSTER_REQUEST(1727), // 272 0x1438e3d70 (Up arrow on a Map.wz illuminantCluster object, Sellas): 4 char id, S object name ("illuminant1"); GMS answers ILLUMINANT_CLUSTER_RESULT to the map 50 ms later
    DOJANG_FLOOR_CLEAR_TIME_REPORT(1729), // 272 0x1439c67a0: 4 minutes, 4 seconds of the run so far, sent once when the floor's clear-check mob 9300216 is in the map; it is not known on GMS, the client expects no answer
    BOSS_DEBUFF_WINDOW_REQUEST(1730), // 272 0x1439c6db0: 4 mob template id, 4 mob object id, sent when a boss shows its debuff icons (Papulatus); it is not known on GMS, the client expects no answer
    USER_STATE_REFRESH_REQUEST(1136), // 272 0x145b73510 (271.5 In 1115): 4 character id (the player's own in GMS), then -1; a client timer asks at most every 500 ms; GMS answers nothing that ties to it (its own buff updates follow on their own timers; Erel Light, Ren, Mercedes, GMS 272.3)
    CLIENT_ITEM_LIST_STATE_REPORT_1084(1084), // 272 0x146086c90/0x146086f60/0x146086fe0 (271.5 In 1064): a name string, a byte and lists, 35 to 1075 bytes, in a burst after a map change; a 4 byte form (int 3) follows the Continuous Ring request; no GMS reply is tied to it
    MOB_STATUS_EXPIRY_REQUEST(1389), // 272 0x14405af20 (271.5 In 1354): 4 mob object id; the client sends it when one of the mob's status entries has under 300 ms left (checked each tick, at most 10 times per entry, 120 ms apart); GMS answers nothing directly, its MOB_STAT_SET / MOB_STAT_RESET for the mob come on the server's own timers
    BOSS_INTRO_SKIP_REQUEST(1780), // 272 0x142eec3e0 (271.5 In 1744): empty, the player pressing Skip in a boss entry cutscene, at most every 200 ms; GMS answers the first press with FIELD_EFFECT ScreenOverlay + Out BOSS_INTRO_SKIP_BUTTON 2, the second with the skip direction events + BOSS_INTRO_SKIP_BUTTON 3 (Guardian Angel Slime)
    FIELD_ENTER_STATE_REPORT(1764), // 272 0x145fd9e50 (271.5 In 1729): 4 type; types 3 to 6, 10 and 11 add a block (24 to 216 bytes) built by 0x145fd9ef0; sent from 0x142dbfc40 on every field entry; no GMS reply
    PAPULATUS_TWEEZER_RELEASE(1594), // v271 sender 0x14367b0f0 (0x617): int tweezer index, from the grabbed state's timeout; v232 1336

    WILL_INFECTION_HIT(1598), // v271 (v265 1526): send-site alignment, 4 4 4 4 4; v265 RE high

    // Castle Column
    CASTLE_COLUMN_PLACE(UNVERIFIED_OP), // v232 1345
    CASTLE_COLUMN_PLACE_2(UNVERIFIED_OP), // v232 1346
    CASTLE_COLUMN_RETREAT(UNVERIFIED_OP), // v232 1347
    // Castle Column

    // Will begins here somewhere
    WILL_MOONLIGHT_REQUEST(1635), // v271 (v265 1563): send-site alignment (no body); v265 RE medium (willLunarPowerBuff)
    WILL_EYE_ORB_HIT(1636), // v271 (v265 1564): send-site alignment (no body); v265 RE medium (hit box, same field class)
    WILL_WEB_HIT(1637), // v271 (v265 1565): send-site alignment, 4 1 4

    B_E_G_I_N__B_L_A_C_K__M_A_G_E(UNVERIFIED_OP), // v232 1402
    BLACK_MAGE_ORB_HIT(UNVERIFIED_OP), // v232 1403
    E_N_D__B_L_A_C_K__M_A_G_E(UNVERIFIED_OP), // v232 1404

    MONSTER_PYRAMID_REQUEST(UNVERIFIED_OP), // v232 1427

    USER_SECOND_ATOM_COMMAND_REQUEST(1718), // v271 (v265 1647): send-site alignment
    USER_SECOND_ATOM_REMOVE_REQUEST(1719), // v271 (v265 1648): send-site alignment
    USER_SECOND_ATOM_COLLISION_REQUEST(1720), // v271 (v265 1649): send-site alignment

    GOLLUX_MINI_MAP_UPDATE_REQUEST(UNVERIFIED_OP), // v232 1476
    GOLLUX_UNK223_1419(UNVERIFIED_OP), // v232 1477
    GOLLUX_MINI_MAP_LEAVE_REQUEST(UNVERIFIED_OP), // v232 1478

    VOYAGE_COMPLETE_REQUEST(1879), // v265 1780 // v265 RE 0x1430d23d0/0x1430d2440: byte 0/1, from the Sailing UI (UIWindowBT.img/Sailing)

    B_E_G_I_N__C_A_S_H_S_H_O_P(1850), // *
    CASH_SHOP_CHARGE_PARAM_REQUEST(UNVERIFIED_OP), // v232 1512
    CASH_SHOP_QUERY_CASH_REQUEST(1913), // v271 (v265 1814): sender 0x14203a020, empty
    CASH_SHOP_CASH_ITEM_REQUEST(1914), // v271 (v265 1815): 1 type first; types 2..0x34 as v265 (senders compared), higher ones moved
    CASH_SHOP_CHECK_COUPON_REQUEST(1915), // v271 (v265 1816): sender 0x142038f70, 1 0, S code, 1 flag; result on 2703 sub-type 16 / 18
    CASH_SHOP_MEMBER_SHOP_REQUEST(UNVERIFIED_OP), // v232 1517
    CASH_SHOP_GIFT_MATE_INFO_REQUEST(UNVERIFIED_OP), // v232 1518
    CASH_SHOP_SEARCH_LOG(UNVERIFIED_OP), // v232 1519
    CASH_SHOP_COODINATION_REQUEST(UNVERIFIED_OP), // v232 1520
    CASH_SHOP_CHECK_MILEAGE_REQUEST(UNVERIFIED_OP), // v232 1521
    CASH_SHOP_NAVER_USAGE_INFO_REQUEST(UNVERIFIED_OP), // v232 1522
    MVP_DAILY_PACK_REQUEST(UNVERIFIED_OP), // v232 1523
    MVP_SPECIAL_PACK_REQUEST(UNVERIFIED_OP), // v232 1524

    CASH_SHOP_ACTION(1917), // v271 (v265 1819): sender 0x1420eda50, 1 4 S
    CASH_SHOP_SN_TEXT_REQUEST(1916), // v271 (v265 1818): sender 0x142036cc0 (priced commodity + two texts), 4 sn S S; meaning unknown
    CASH_SHOP_LOOK_REQUEST(1918), // v272.3 client 0x14239f988 builds 0x77e (verified; v271.5 1874 0x752, v265 1820): v271.5 0x14202f9d0 `4 1, look` (locks the window) / 0x14202fb40 `4 2, ...`
    CASH_SHOP_BEAUTY_DATA_REQUEST(1922), // v271.5 1878 (0x1403e36cc): int coupon, int cached data type, 8-byte catalog version // v272.3: verified (272.3 client 0x140403da6 builds 0x782 where v271.5 built 1878)
    CASH_SHOP_BEAUTY_CATALOG_REQUEST(1923), // v271.5 1879 (0x1403e3601): 8-byte catalog version // v272.3: verified (272.3 client 0x140403cdd builds 0x783 where v271.5 built 1879)
    CASH_SHOP_BUTTON_PRESS(UNVERIFIED_OP), // v232 1530
    E_N_D__C_A_S_H_S_H_O_P(UNVERIFIED_OP), // v232 1531

    UNK216_1471(UNVERIFIED_OP), // v232 1532
    UNK227_1500(UNVERIFIED_OP), // v232 1533

    B_E_G_I_N__R_A_I_S_E(UNVERIFIED_OP), // v232 1536
    RAISE_REFRESH(1932), // v232 1537; 272 0x144f24570 (271.5 In 1888): 4 raise item id, sent on opening its window; GMS answers the item quest's record
    RAISE_UI_STATE(1933), // v232 1538; 272 0x144f22940 (271.5 In 1889): 4 raise item id, 1 flag (1 on open, 0 from the window's destructor); GMS answers nothing
    RAISE_INC_EXP(1934), // v232 1539; 272 0x144f282d0 (271.5 In 1890): 4 raise item id, 2 slot, 4 item id, 4 quest id; GMS answers the quest record + the item taken
    RAISE_ADD_PIECE(1935), // v232 1540; 272 0x144f2a3e0 (271.5 In 1891): 4 raise item id, 2 slot, 4 item id, 4; no GMS sample, no handler
    E_N_D__R_A_I_S_E(UNVERIFIED_OP), // v232 1541

    SEND_MATE_MAIL(UNVERIFIED_OP), // v232 1542
    REQUEST_GUILD_BOARD_AUTH_KEY(UNVERIFIED_OP), // v232 1543
    REQUEST_CONSULT_AUTH_KEY(UNVERIFIED_OP), // v232 1544
    REQUEST_CLASS_COMPETITION_AUTH_KEY(UNVERIFIED_OP), // v232 1545
    REQUEST_WEB_BOARD_AUTH_KEY(UNVERIFIED_OP), // v232 1546
    IRBOX_EVENT(UNVERIFIED_OP), // v232 1547

    B_E_G_I_N__I_T_E_M_U_P_G_R_A_D_E(UNVERIFIED_OP), // v232 1547; *
    GOLD_HAMMER_REQUEST(UNVERIFIED_OP), // v232 1548; 1836 is the UIWindow2 "raise" UI (4 2 4 4), not the hammer
    GOLD_HAMMER_COMPLETE(UNVERIFIED_OP), // v232 1549; 1843/1844 are the ClothingBox dialog
    E_N_D__I_T_E_M_U_P_G_R_A_D_E(UNVERIFIED_OP), // v232 1550

    B_E_G_I_N__B_A_T_T_L_E_R_E_C_O_R_D(1893),
    BATTLE_RECORD_ON_OFF_REQUEST(1947), // v265 1850
    BATTLE_RECORD_SKILL_DAMAGE_LOG(1948), // v265 1851
    E_N_D__B_A_T_T_L_E_R_E_C_O_R_D(1949), // v265 1852

    B_E_G_I_N__F_A_R_M(UNVERIFIED_OP), // v232 1575
    INSERT_FARM_OBJECT(UNVERIFIED_OP), // v232 1576
    DELETE_FARM_OBJECT(UNVERIFIED_OP), // v232 1577
    INSERT_FARM_TILE(UNVERIFIED_OP), // v232 1578
    DELETE_FARM_TILE(UNVERIFIED_OP), // v232 1579
    TRANSFER_FARM_FIELD(UNVERIFIED_OP), // v232 1580
    BUY_FARM_OBJECT(UNVERIFIED_OP), // v232 1581
    SEL_FARM_OBJECT(UNVERIFIED_OP), // v232 1582
    MY_HOUSE_UPGRADE(UNVERIFIED_OP), // v232 1582
    FARM_ADMIN_COMMAND(UNVERIFIED_OP), // v232 1583
    REQUEST_QUEST_COMPLETE(UNVERIFIED_OP), // v232 1584
    CHECK_FARM_NAME(UNVERIFIED_OP), // v232 1585
    REQUEST_INTERACT_OBJECT(UNVERIFIED_OP), // v232 1586
    REQUEST_CONSUME_OBJECT(UNVERIFIED_OP), // v232 1587
    REQUEST_CLICK_NPC(UNVERIFIED_OP), // v232 1588
    REQUEST_RANDOM_FARM(UNVERIFIED_OP), // v232 1589
    REQUEST_FARM_VISIT(UNVERIFIED_OP), // v232 1590
    REQUEST_ADD_FARM_FRIEND(UNVERIFIED_OP), // v232 1591
    FARM_IN_GAME_FRIEND_REQUEST(UNVERIFIED_OP), // v232 1592
    REQUEST_DELETE_FARM_FRIEND(UNVERIFIED_OP), // v232 1593
    REQUEST_ADD_BLACK_LIST(UNVERIFIED_OP), // v232 1594
    REQUEST_DELETE_BLACK_LIST(UNVERIFIED_OP), // v232 1595
    UNK228_1604(UNVERIFIED_OP), // v232 1596
    REQUEST_FARM_INFO_UI(UNVERIFIED_OP), // v232 1597
    CHECK_FARM_NAME_BY_CONSUME(UNVERIFIED_OP), // v232 1598
    REQUEST_AUTO_HARVEST(UNVERIFIED_OP), // v232 1599
    REQUEST_SOUL_RECHARGE(UNVERIFIED_OP), // v232 1600
    REQUEST_TRANSFER_FARM_BY_NAME(UNVERIFIED_OP), // v232 1601
    MY_FARM_MONSTER_REQUEST(UNVERIFIED_OP), // v232 1602
    FARM_MONSTER_COMBINE(UNVERIFIED_OP), // v232 1603
    FARM_MONSTER_SET_NAME_REQUEST(UNVERIFIED_OP), // v232 1604
    FARM_MONSTER_CARE(UNVERIFIED_OP), // v232 1605
    FARM_MONSTER_PLAY(UNVERIFIED_OP), // v232 1606
    FARM_MONSTER_RELEASE(UNVERIFIED_OP), // v232 1607
    FARM_MONSTER_SEARCH_REQUEST(UNVERIFIED_OP), // v232 1608
    FARM_MONSTER_POS_RECODE(UNVERIFIED_OP), // v232 1609
    // FARM_MONSTER_LOCKER_REQUEST(1618),
    FARM_MONSTER_LIFE_EXTEND(UNVERIFIED_OP), // v232 1611
    PHOTO_UPDATE(UNVERIFIED_OP), // v232 1612
    PHOTO_GET_REQUEST(UNVERIFIED_OP), // v232 1613
    MY_HOME_SEND_NOTICE_REQUEST(UNVERIFIED_OP), // v232 1612
    MY_HOME_LOAD_MAIN_LOG_REQUEST(UNVERIFIED_OP), // v232 1613
    MY_HOME_DELETE_LOG_REQUEST(UNVERIFIED_OP), // v232 1614
    FARM_WHISPER(UNVERIFIED_OP), // v232 1615
    FARM_GROUP_MESSAGE(UNVERIFIED_OP), // v232 1616

    WORLD_MAP_BOOKMARK_UPDATE_REQUEST(1951), // v271 (v265 1854): sender 0x1458c33d0, 4 count, count x 4 field id (the list is read back from quest-ex 7697 / 7698, keys 0-29)

    XENON_CORE_INC_REQUEST(UNVERIFIED_OP), // v232 1618; *
    REQUEST_FARM_FRIEND_RECOMMEND(UNVERIFIED_OP), // v232 1619
    FARM_REQUEST_IN_GAME_INFO_SET(UNVERIFIED_OP), // v232 1620
    FARM_REQUEST_IN_GAME_INFO_MOD(UNVERIFIED_OP), // v232 1621
    REQUEST_FARM_FRIEND_INFO(UNVERIFIED_OP), // v232 1622
    REQUEST_FARM_TODAY(UNVERIFIED_OP), // v232 1623
    UNK232_1624(UNVERIFIED_OP), // v232 1624; int + zeros, once after login
    REQUEST_FIRST_ENTER_REWARD(2052), // v232 1627; 272 0x144f5b930: the gift (0x1407fe480, mask 0), then 1 = claim, 2 = refuse
    UNK227_1591(UNVERIFIED_OP), // v232 1628
    CHECK_ADMIN_ACCOUNT_LOG(UNVERIFIED_OP), // v232 1629
    E_N_D__F_A_R_M(UNVERIFIED_OP), // v232 1630


    CHARACTER_LIST_REQUEST(UNVERIFIED_OP), // v232 1629
    COPY_CHARACTER_TO_TEST_REQUEST(UNVERIFIED_OP), // v232 1629

    VOYAGE_REQUEST(2053), // v265 1942 // v232 1630, IDB high

    REWARD_REQUEST(UNVERIFIED_OP), // v232 1641

    CASH_SHOP_TUTORIAL_DONE(UNVERIFIED_OP), // v232 1655

    MVP_BENEFIT_REQUEST(1174), // v271 senders 0x1422e7e40 0x1422ea120: 4 [4 4 4 4]; "MVP Benefits are unavailable in Cross World Areas"
    NO(4000),
    ;

    private static List<InHeader> spam = Arrays.asList(
            SELECT_WORLD, // can carry a relogin cookie; the handler logs it shortened
            UPDATE_CLIENT_ENVIRONMENT,
            WVS_SET_UP_STEP,
            SECURITY_PACKET,
            PRIVATE_SERVER_PACKET,
            MOB_MOVE,
            USER_MOVE,
            USER_HIT,
            USER_EMOTION,
            PASSIVE_SKILL_INFO_UPDATE,
            USER_CHANGE_STAT_REQUEST,
            SUMMONED_MOVE,
            USER_TEMPORARY_STAT_UPDATE_REQUEST,
            USER_CALC_DAMAGE_STAT_SET_REQUEST,
            MOB_APPLY_CTRL,
            USER_REQUEST_INSTANCE_TABLE,
            USER_QUEST_REQUEST,
            CHECK_LOGIN_AUTH_INFO,
            NPC_MOVE,
            FAMILIAR_MOVE,
            PET_MOVE,
            ALIVE_ACK,
            PING_CHECK_ACK,
            OBSTACLE_ATOM_COLLISION,
            USER_COMPLETE_COMBO_KILL_COUNT_CHECK,
            USER_COMPLETE_MULTI_KILL_COUNT_CHECK,
            USER_COMPLETE_MULTI_KILL_CHECK,
            USER_CHAT,
            XENON_CORE_OVERLOAD,
            MOB_SKILL_DELAY_END,
            MOB_FREEZE_EFFECT_ACK,
            DEMON_LASH_NEXT_SKILL,
            ANDROID_MOVE,
            DRAGON_MOVE,
            STACK_OVER_TIME_SKILL_INCREASE_REQUEST,
            MOD_SPECTRA_ENERGY,
            MOB_LIFTING_END,
            SKILL_PET_MOVE,
            MY_HOME_DELETE_LOG_REQUEST,
            INFERNO_SPHERE_FEATHER_COUNT,
            FOX_MAN_MOVE,
            SPAM_HEADER,
            EGO_EQUIP_CREATE_UPGRADE_ITEM_COST_REQUEST,
            USER_WIND_ENERGY_REQUEST,
            FARM_REQUEST_IN_GAME_INFO_SET,
            USER_TIMER_REQ,
            EXTRA_SYSTEM_ACK,
            TELEMETRY_SNAPSHOT_START, TELEMETRY_SNAPSHOT_1892, TELEMETRY_SNAPSHOT_1893, TELEMETRY_SNAPSHOT_1894,
            TELEMETRY_SNAPSHOT_1896, TELEMETRY_SNAPSHOT_1897, TELEMETRY_SNAPSHOT_1898, TELEMETRY_SNAPSHOT_1899,
            TELEMETRY_SNAPSHOT_1901, TELEMETRY_SNAPSHOT_1904, TELEMETRY_SNAPSHOT_1905,
            ARAN_SKILL_AREA_NOTICE, WEAPON_AURA_READY_NOTICE, WEAPON_AURA_TRIGGER_NOTICE,
            USER_CHANGE_STAT_REQUEST_BY_ITEM_OPTION, ANDROID_ACTION_SET, UNKNOWN_OPCODE_661_SINK, MOB_PATTERN_RUN_END_REQUEST
    );

    private short value;
    private final static Map<Short, InHeader> opToHeaderMap = new HashMap<>();

    static {
        for (InHeader ih : values()) {
            if (ih.value != UNVERIFIED_OP) {
                opToHeaderMap.put(ih.getValue(), ih);
            }
        }
    }

    InHeader(int op) {
        this.value = (short) op;
    }

    public short getValue() {
        return value;
    }

    public static InHeader getInHeaderByOp(int op) {
        return opToHeaderMap.getOrDefault((short) op, null);
    }

    public static boolean isSpamHeader(InHeader inHeaderByOp) {
        return spam.contains(inHeaderByOp);
    }

    public boolean isAlwaysShowExceptions() {
        switch (this) {
            case USER_TRANSFER_CHANNEL_REQUEST:
            case MIGRATE_IN:
            case CREATE_NEW_CHARACTER:
            case DELETE_CHARACTER:
            case CHECK_SPW_REQUEST:
            case SELECT_WORLD:
            case USER_CHARACTER_INFO_REQUEST:
                return true;
        }
        return false;
    }

    public boolean isIgnoreShowExceptions() {
        switch (this) {
            case USER_MELEE_ATTACK:
            case USER_SHOOT_ATTACK:
            case USER_MAGIC_ATTACK:
            case SUMMONED_HIT:
            case SUMMONED_ATTACK:
            case MOB_MOVE:
            case USER_MOVE:
            case USER_FORCE_ATOM_COLLISION:
                return true;
        }
        return false;
    }

    public static void main(String[] args) {
        File file = new File(ServerConstants.DIR + "\\src\\main\\java\\net\\swordie\\ms\\handlers\\header\\InHeader.java");
        int change = -2;
        InHeader checkOp = null;
        try (Scanner s = new Scanner(file)) {
            while (s.hasNextLine()) {
                String line = s.nextLine();
                if (line.contains(",") && line.contains("(")) {
                    String[] split = line.split("[()]");
                    String name = split[0];
                    if (!Util.isNumber(split[1])) {
                        org.apache.logging.log4j.LogManager.getLogger(InHeader.class).info(line);
                        continue;
                    }
                    int val = Integer.parseInt(split[1]);
                    InHeader ih = Arrays.stream(InHeader.values()).filter(o -> o.toString().equals(name.trim())).findFirst().orElse(null);
                    if (ih != null) {
                        InHeader start = B_E_G_I_N__C_A_S_H_S_H_O_P;
                        if (ih.ordinal() >= start.ordinal() && ih.ordinal() < B_E_G_I_N__I_T_E_M_U_P_G_R_A_D_E.ordinal()) {
                            if (line.contains("*")) {
                                checkOp = ih;
                            }
                            val += change;
                            org.apache.logging.log4j.LogManager.getLogger(InHeader.class).info(String.format("%s(%d), %s", name, val, start == ih ? " // *" : ""));
                        } else {
                            org.apache.logging.log4j.LogManager.getLogger(InHeader.class).info(line);
                        }
                    } else {
                        org.apache.logging.log4j.LogManager.getLogger(InHeader.class).info(line);
                    }
                } else {
                    org.apache.logging.log4j.LogManager.getLogger(InHeader.class).info(line);
                }
            }
        } catch (FileNotFoundException e) {
            org.apache.logging.log4j.LogManager.getLogger(InHeader.class).error("InHeader.main", e);
        }
        if (checkOp != null) {
            org.apache.logging.log4j.LogManager.getLogger(InHeader.class).error(String.format("Current op (%s) contains a * (= updated). Be sure to check for overlap.", checkOp));
        }
    }
}
