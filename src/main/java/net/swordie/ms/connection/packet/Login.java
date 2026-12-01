package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.ReservedDeletion;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.ServerStatus;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.QuickStart;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.BeautyModule;
import net.swordie.ms.client.character.BurningCounts;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.MaxSlotsModule;
import net.swordie.ms.client.character.keys.CustomKeyRecords;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.LoginType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import java.util.Set;
import java.util.TreeMap;

/**
 * Created by Sjonnie on 2/28/2017.
 */
public class Login {

    private static final Comparator<Char> LOCATION_COMPARATOR = (Char c1, Char c2) -> {
        int res;
        int c1id = c1.getId();
        int c1loc = c1.getLocation();
        int c2id = c2.getId();
        int c2loc = c2.getLocation();
        if (c1loc == c2loc) {
            res = Integer.compare(c1id, c2id);
        } else {
            res = Integer.compare(c1loc, c2loc);
        }
        return res;
    };

    // login hello: trailing byte in the login port's combined version-check block
    private static final byte HELLO_TRAIL_TYPE = 5;
    // no-data hotfix marker (the client deletes any Data.wz it has)
    private static final byte HOTFIX_NO_DATA = 1;

    // CLogin::OnCheckPasswordResult
    private static final int PASSWORD_CHANNEL_KEY = 0xFF;
    private static final byte PASSWORD_LOGIN_MODE = 2;
    private static final long PASSWORD_REFERENCE_TIME = 130908999600000000L;

    // sentinel: -1 where the client reads a signed int/byte as "none"
    private static final int NONE = -1;
    private static final byte NONE_BYTE = -1;
    /** 272 0x143dea1a0: a latest world of 0xFE selects nothing (GMS sends it to a login that has never played). */
    private static final int NO_LATEST_WORLD = 0xFE;

    // world list groups (0 = no title, 1 = Normal/Interactive, 2 = Reboot/Heroic, 4 = Seasonal)
    private static final int WORLD_GROUP_UNTITLED = 0;
    private static final int WORLD_GROUP_NORMAL = 1;
    /** The Heroic list group, the one a Heroic world is listed under. */
    private static final int WORLD_GROUP_HEROIC = 2;
    /** 272: GMS files its Quanah World (40) and the other event worlds (42, 55, 56) under group 4 */
    private static final int WORLD_GROUP_EVENT = 4;
    // world list state (v271 0x1439b8be0 files worlds by it: 1, 2, 0); a world without one isn't listed
    private static final int WORLD_LISTED = 1;
    /** 272: GMS lists its Challenger worlds (48, 49, 52, 54) with state 0, event type 1 and target 0 */
    private static final int WORLD_LISTED_CHALLENGER = 0;
    private static final int CHALLENGER_WORLD_EVENT = 1;
    private static final int CHALLENGER_WORLD_TARGET = 0;

    // CLogin::OnSelectWorldButton: U+2700 in UTF-8, required marker
    private static final byte[] CHANNEL_SELECT_MARKER = {(byte) 0xE2, (byte) 0x9C, (byte) 0x80};

    // CLogin::OnSelectWorldResult
    private static final int CHANNEL_GROUP_EXTRAS = 3;
    private static final int CHANNEL_GROUP = 1;
    private static final int EXTRA_CHANNEL_GROUP = 2;
    /** Quanah World, GMS v272 SELECT_WORLD_RESULT: one slot. */
    private static final int LEAP_WORLD_SLOTS = 1;
    private static final int MAX_LOGIN_VIEWS = 5;

    // CLogin::OnSelectCharacterResult
    private static final byte SELECT_CHAR_RETRY_LIMIT = 20;
    private static final int SELECT_CHAR_RETRY_INTERVAL = 1000;
    private static final int XOR_PAYLOAD_LENGTH = 4;

    // CLogin::OnCreateNewCharacterResult
    private static final int CREATE_CHAR_GMS_TRAIL = 1;

    // someChannelInfoResult placeholder values
    private static final int CHANNEL_INFO_ID = 21;


    /**
     * The unencrypted hello, prefixed with its length. The login port repeats the version block and adds the
     * combined version (major * 100 + minor) the client checks before it logs in.
     */
    public static OutPacket sendConnect(byte[] siv, byte[] riv, boolean isChannel) {
        OutPacket body = new OutPacket();
        String minor = isChannel ? ServerConstants.MINOR_VERSION : ServerConstants.MINOR_VERSION + ":0";
        body.encodeShort(ServerConstants.VERSION);
        body.encodeString(minor);
        body.encodeArr(siv);
        body.encodeArr(riv);
        body.encodeByte(ServerConstants.LOCALE);
        if (isChannel) {
            // connection type: 4 makes the client run its protected game-server hook (connect and close)
            body.encodeByte(net.swordie.ms.ServerSettings.getInt("test.channelHelloType", 4));
        } else {
            body.encodeByte(false); // unknown, GMS sends 0
            body.encodeByte(true); // has extended version block
            body.encodeShort(ServerConstants.VERSION);
            body.encodeString(minor);
            body.encodeArr(siv);
            body.encodeArr(riv);
            body.encodeByte(ServerConstants.LOCALE);
            int fullVersion = ServerConstants.VERSION * 100 + Integer.parseInt(ServerConstants.MINOR_VERSION);
            body.encodeInt(fullVersion);
            body.encodeInt(fullVersion);
            body.encodeInt(0); // unknown, GMS sends 0
            body.encodeByte(true); // version-check flag
            body.encodeByte(false); // unknown, GMS sends 0
            body.encodeByte(HELLO_TRAIL_TYPE);
            body.encodeByte(0);
        }
        byte[] data = body.getData();
        OutPacket outPacket = new OutPacket();
        outPacket.encodeShort(data.length);
        outPacket.encodeArr(data);
        return outPacket;
    }

    public static OutPacket sendAliveReq() {
        return new OutPacket(OutHeader.ALIVE_REQ.getValue()); // GMS v271: empty, answered by an empty ALIVE_ACK
    }

    // Sent right after the hello, in this order (login port: all but FILE_CHECK_LIST; channel port: all but
    // SECURITY_PACKET).

    public static OutPacket sendSecurityPacket() {
        OutPacket outPacket = new OutPacket(OutHeader.SECURITY_PACKET);
        outPacket.encodeShort(0); // security data length
        outPacket.encodeShort(0); // secondary length
        outPacket.encodeByte(false); // unknown, GMS sends 0
        return outPacket;
    }

    public static OutPacket sendServerValues() {
        return ServerValues.serverValues();
    }

    public static OutPacket sendServerEnvironment() {
        return ServerValues.serverEnvironment();
    }

    public static OutPacket sendWzCheckList() {
        return ClientFileLists.wzCheckList();
    }

    public static OutPacket sendFileCheckList() {
        return ClientFileLists.fileCheckList();
    }

    public static OutPacket sendSecurityCodePacket() {
        OutPacket outPacket = new OutPacket(OutHeader.SECURITY_PACKET_CODE);
        outPacket.encodeByte(true); // security code enabled
        outPacket.encodeByte(false); // unknown, GMS sends 0
        return outPacket;
    }

    public static OutPacket sendSecurityCodePacketAttach() {
        return new OutPacket(OutHeader.SECURITY_PACKET_CODE_ATTACH);
    }

    /**
     * Answer to SPECIAL_LOGIN_AUTH_REQUEST (CLogin::OnCheckPasswordResult).
     */
    public static OutPacket checkPasswordResult(LoginType result, User user) {
        OutPacket outPacket = new OutPacket(OutHeader.CHECK_PASSWORD_RESULT);

        outPacket.encodeByte(result.getValue());
        outPacket.encodeString(""); // error message
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        if (result == LoginType.Success) {
            outPacket.encodeString(user.getName());
            outPacket.encodeLong(user.getId());
            outPacket.encodeInt(user.getId());
            outPacket.encodeByte(false); // unknown, GMS sends 0
            outPacket.encodeInt(user.getAccountType().getVal());
            outPacket.encodeInt(user.getAge());
            outPacket.encodeByte(!user.hasCensoredNxLoginID());
            // v271 reads exactly one string here
            outPacket.encodeString(user.hasCensoredNxLoginID()
                    ? user.getCensoredNxLoginID() : user.getName());
            outPacket.encodeInt(PASSWORD_CHANNEL_KEY);
            outPacket.encodeByte(PASSWORD_LOGIN_MODE);
            outPacket.encodeByte(false); // chat block
            outPacket.encodeLong(0); // chat block date
            outPacket.encodeLong(PASSWORD_REFERENCE_TIME);
            outPacket.encodeInt(user.getCharacterSlots());
            outPacket.encodeString("");
            outPacket.encodeInt(0); // v271: new int, unknown
            JobConstants.encode(outPacket);
            outPacket.encodeByte(user.getGradeCode());
            outPacket.encodeByte(true); // account active
            outPacket.encodeFT(user.getCreationDate() == null ? FileTime.currentTime() : user.getCreationDate());
        }

        return outPacket;
    }

    /**
     * The last played character on the login screen; null = none.
     */
    public static OutPacket quickLogin(Char chr) {
        OutPacket outPacket = new OutPacket(OutHeader.QUICK_LOGIN);

        outPacket.encodeByte(chr != null);
        if (chr != null) {
            outPacket.encodeString(chr.getName());
            outPacket.encodeInt(chr.getLevel());
            outPacket.encodeShort(chr.getJob());
            outPacket.encodeLong(chr.getShownCombatPower());
            chr.rebuildAvatarLook();
            BurningModule.syncDisplay(chr); // a run's burn shows the run's levels in the list entry
            chr.getAvatarData().encode(outPacket);
        }

        return outPacket;
    }

    /** The world world select selects, the last played record's; GMS sends it between the list end and QUICK_LOGIN. */
    public static OutPacket latestConnectedWorld(QuickStart.Records qs) {
        OutPacket outPacket = new OutPacket(OutHeader.LATEST_CONNECTED_WORLD);
        outPacket.encodeInt(qs != null && qs.last().isSet() ? qs.last().world() : NO_LATEST_WORLD);
        return outPacket;
    }

    /** 272: the account id the login result carries, then a string GMS leaves empty. */
    public static OutPacket loginAccountId(int accountId) {
        OutPacket outPacket = new OutPacket(OutHeader.LOGIN_ACCOUNT_ID);
        outPacket.encodeInt(accountId);
        outPacket.encodeString("");
        return outPacket;
    }

    public static OutPacket sendLoginTime() {
        OutPacket outPacket = new OutPacket(OutHeader.USER_GET_TIME_RESULT);
        outPacket.encodeFT(FileTime.currentTime());
        return outPacket;
    }

    public static OutPacket sendJobValues() {
        OutPacket outPacket = new OutPacket(OutHeader.LOGIN_JOB_VALUES);
        JobConstants.encode(outPacket);
        return outPacket;
    }

    /**
     * The account's Custom key layout for character creation (client 0x1439c90f0): the QR values of the key records
     * 532-535, then of the quick slot record 537. The client keeps them and offers Custom in the creation key dialog.
     */
    public static OutPacket customKeySetting(Map<Integer, String> records) {
        OutPacket outPacket = new OutPacket(OutHeader.CUSTOM_KEY_SETTING);
        for (int id : CustomKeyRecords.KEY_RECORD_IDS) {
            outPacket.encodeString(records.getOrDefault(id, ""));
        }
        outPacket.encodeString(records.getOrDefault(CustomKeyRecords.QUICKSLOT_RECORD, ""));
        return outPacket;
    }

    public static OutPacket setClientKey(long clientKey) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_CLIENT_KEY);
        outPacket.encodeLong(clientKey);
        return outPacket;
    }

    public static OutPacket setPhysicalWorldAttach(String local) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_PHYSICAL_WORLD_ATTACH);
        outPacket.encodeString(local);
        return outPacket;
    }

    public static OutPacket clientAlive() {
        return new OutPacket(OutHeader.CLIENT_ALIVE);
    }

    /**
     * Login screen background (Map.wz\Obj\login.img\WorldSelect tag).
     */
    public static OutPacket setLoginBackground(String tag) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_MAP_TAGGED_OBJECT_VISIBLE_LOGIN);
        outPacket.encodeString(tag);
        return outPacket;
    }

    public static OutPacket sendAuthServer(boolean useAuthServer) {
        OutPacket outPacket = new OutPacket(OutHeader.AUTH_SERVER.getValue());
        outPacket.encodeByte(useAuthServer);
        return outPacket;
    }

    /** Out 62 HOTFIX with size -1: no hotfix; the client deletes any Data.wz it has. */
    public static OutPacket sendHotfix(byte[] data) {
        OutPacket outPacket = new OutPacket(OutHeader.HOTFIX.getValue());
        outPacket.encodeByte(HOTFIX_NO_DATA);
        return outPacket;
    }

    /**
     * Out 62 HOTFIX packets for a Data.wz the client should write and apply. The client reads a packed size and the
     * file hash (first 4 bytes of its SHA-1, as In APPLY_HOTFIX sends it), then 0x10000 bytes per packet; packets
     * after the first carry only bytes. data == null: size 0, the client applies the Data.wz it already has.
     */
    public static List<OutPacket> hotfixPackets(byte[] data, int hash) {
        List<OutPacket> packets = new ArrayList<>();
        OutPacket first = new OutPacket(OutHeader.HOTFIX.getValue());
        if (data == null) {
            first.encodeArr(Util.toPackedInt(0));
            packets.add(first);
            return packets;
        }
        int chunk = 0x10000;
        first.encodeArr(Util.toPackedInt(data.length));
        first.encodeInt(hash);
        first.encodeArr(java.util.Arrays.copyOfRange(data, 0, Math.min(chunk, data.length)));
        packets.add(first);
        for (int off = chunk; off < data.length; off += chunk) {
            OutPacket next = new OutPacket(OutHeader.HOTFIX.getValue());
            next.encodeArr(java.util.Arrays.copyOfRange(data, off, Math.min(off + chunk, data.length)));
            packets.add(next);
        }
        return packets;
    }

    public static OutPacket sendWorldInformation(World world, int charCount, Set<Tuple<Position, String>> stringInfos) {
        int id = world.getWorldId().getVal();
        return sendWorldInformation(world, charCount, stringInfos, ChallengerWorld.isChallengerWorld(id),
                ChallengerWorld.isLeapTarget(id));
    }

    public static OutPacket sendWorldInformation(World world, int charCount, Set<Tuple<Position, String>> stringInfos,
                                                 boolean challenger, boolean leapWorld) {
        // CLogin::OnWorldInformation
        OutPacket outPacket = new OutPacket(OutHeader.WORLD_INFORMATION);

        outPacket.encodeByte(world.getWorldId().getVal());
        // if ^ is >= 0, always true
        outPacket.encodeString(world.getName());
        outPacket.encodeInt(challenger ? CHALLENGER_WORLD_EVENT : 0); // world event type
        // GMS sends 0 for its Quanah World though it plays as Heroic
        outPacket.encodeInt(world.isReboot() && !leapWorld ? 1 : 0);
        outPacket.encodeByte(false); // bNormal (0 or >1 = recommended)
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(world.getWorldState());
        outPacket.encodeByte(leapWorld); // v272 fourth flag byte: 1 in Quanah World
        outPacket.encodeByte(0); // v271: no optional 8-byte metadata block (nonzero: 8 bytes follow)
        outPacket.encodeByte(0); // enum for small emblem to the right (1~3)
        // the v265 client crashes on selecting a world that has event text: the buffed channel notice can't go here
        outPacket.encodeString("");
        outPacket.encodeInt(charCount);
        outPacket.encodeByte(world.isCharCreateBlock());
        outPacket.encodeInt(challenger ? CHALLENGER_WORLD_TARGET : NONE); // no world-change target
        outPacket.encodeByte(world.getChannels().size());
        for (Channel c : world.getChannels()) {
            outPacket.encodeString(c.getName());
            outPacket.encodeInt(c.getGaugePx());
            outPacket.encodeByte(c.getWorldId().getVal());
            outPacket.encodeByte(c.getChannelId());
            outPacket.encodeByte(c.isAdultChannel());
        }
        if (stringInfos == null) {
            outPacket.encodeShort(0); // no string infos
        } else {
            outPacket.encodeShort(stringInfos.size());
            for (Tuple<Position, String> stringInfo : stringInfos) {
                outPacket.encodePosition(stringInfo.getLeft());
                outPacket.encodeString(stringInfo.getRight());
            }
        }
        encodeChannelGroups(outPacket, world.getChannels().size(), !leapWorld);

        return outPacket;
    }

    /**
     * The end of a world's entry: 0, the group data flag, then one (id, group) per channel counting down: 1 for a
     * channel and 2 for the three entries after the last channel that every world but Quanah has.
     */
    static void encodeChannelGroups(OutPacket outPacket, int channels, boolean extraEntries) {
        int entries = channels + (extraEntries ? CHANNEL_GROUP_EXTRAS : 0);
        outPacket.encodeInt(0);
        outPacket.encodeByte(true); // has world group data
        outPacket.encodeInt(entries);
        for (int id = entries - 1; id >= 0; id--) {
            outPacket.encodeByte(id);
            outPacket.encodeShort(id >= channels ? EXTRA_CHANNEL_GROUP : CHANNEL_GROUP);
        }
    }

    /**
     * End of the world list. The trailing lists name the world to preselect and its last played character.
     */
    public static OutPacket sendWorldInformationEnd(int worldId, int lastCharId) {
        QuickStart.Entry last = lastCharId > 0 ? new QuickStart.Entry(worldId, 0, lastCharId) : QuickStart.Entry.NONE;
        return sendWorldInformationEnd(worldId, new QuickStart.Records(last, QuickStart.Entry.NONE));
    }

    public static OutPacket sendWorldInformationEnd(int worldId, QuickStart.Records qs) {
        return sendWorldInformationEnd(worldId, qs, WorldType.Normal);
    }

    public static OutPacket sendWorldInformationEnd(int worldId, QuickStart.Records qs, WorldType type) {
        return sendWorldInformationEnd(worldId, qs, Map.of(worldId, worldGroup(type)));
    }

    /** The list end for every world the server runs, each under its own group, in the order of {@link #listOrder}. */
    public static OutPacket sendWorldInformationEnd(int worldId, QuickStart.Records qs, Collection<World> worlds) {
        return sendWorldInformationEnd(worldId, qs, worlds, ChallengerWorld::isLeapTarget);
    }

    public static OutPacket sendWorldInformationEnd(int worldId, QuickStart.Records qs, Collection<World> worlds,
                                                    IntPredicate leapTarget) {
        return sendWorldInformationEnd(worldId, qs, worlds, leapTarget,
                id -> ServerFeatures.forWorld(id).getInt(ServerFeatures.Feature.WORLD_LIST_POSITION));
    }

    static OutPacket sendWorldInformationEnd(int worldId, QuickStart.Records qs, Collection<World> worlds,
                                             IntPredicate leapTarget, IntUnaryOperator listPosition) {
        Map<Integer, Integer> groups = new LinkedHashMap<>();
        Map<Integer, Integer> positions = new LinkedHashMap<>();
        for (World world : worlds) {
            int id = world.getWorldId().getVal();
            groups.put(id, leapTarget.test(id) ? WORLD_GROUP_EVENT : worldGroup(world.getWorldType()));
            positions.put(id, listPosition.applyAsInt(id));
        }
        return sendWorldInformationEnd(worldId, qs, listOrder(groups, positions));
    }

    /**
     * World select's order. Without list positions (world_list_position 0) it is GMS's: Heroic, Interactive, then
     * Seasonal, GMS_WORLD_ORDER inside a group and other worlds after it by id. Worlds with a position come first
     * inside their group, lowest first, and a group with one goes where its lowest is, so a group stays under one
     * heading; groups without one follow in GMS's order.
     *
     * @param groups    world -> its list group
     * @param positions world -> its list position, 0 for none
     * @return world -> group, in display order
     */
    static Map<Integer, Integer> listOrder(Map<Integer, Integer> groups, Map<Integer, Integer> positions) {
        Map<Integer, Integer> groupPosition = new LinkedHashMap<>();
        groups.forEach((id, group) -> {
            int position = positions.getOrDefault(id, 0);
            if (position > 0) {
                groupPosition.merge(group, position, Math::min);
            }
        });
        Comparator<Map.Entry<Integer, Integer>> order = Comparator
                .comparingInt((Map.Entry<Integer, Integer> e) -> groupPosition.getOrDefault(e.getValue(),
                        Integer.MAX_VALUE))
                .thenComparingInt(e -> groupRank(e.getValue()))
                .thenComparingInt(e -> {
                    int position = positions.getOrDefault(e.getKey(), 0);
                    return position > 0 ? position : Integer.MAX_VALUE;
                })
                .thenComparingInt(e -> gmsListPosition(e.getKey()));
        Map<Integer, Integer> ordered = new LinkedHashMap<>();
        groups.entrySet().stream().sorted(order).forEach(e -> ordered.put(e.getKey(), e.getValue()));
        return ordered;
    }

    /** GMS v272's world select order (NA worlds, the NA Challenger World, then EU) */
    private static final List<Integer> GMS_WORLD_ORDER = List.of(45, 70, 52, 46, 54, 19, 1, 48, 30, 49, 40, 42);

    static int gmsListPosition(int worldId) {
        int i = GMS_WORLD_ORDER.indexOf(worldId);
        return i >= 0 ? i : GMS_WORLD_ORDER.size() + worldId;
    }

    static int groupRank(int group) {
        return group == WORLD_GROUP_HEROIC ? 0 : group == WORLD_GROUP_NORMAL ? 1 : 2;
    }

    private static int worldGroup(WorldType type) {
        return type == WorldType.Reboot ? WORLD_GROUP_HEROIC : WORLD_GROUP_NORMAL;
    }

    private static boolean isChallengerHeroic(World world) {
        int id = world.getWorldId().getVal();
        return world.isReboot() && ChallengerWorld.isChallengerWorld(id) && ChallengerWorld.isClientChallengerWorld(id);
    }

    /** The world's types in the character login; GMS sends the same three as in its world select. */
    public static LoginWorldType loginWorldType(World world) {
        if (world == null) {
            return LoginWorldType.NORMAL;
        }
        return isChallengerHeroic(world) ? LoginWorldType.CHALLENGER_HEROIC
                : world.isReboot() ? LoginWorldType.HEROIC : LoginWorldType.NORMAL;
    }

    static LoginWorldType worldSelectType(World world, boolean leapWorld) {
        return leapWorld ? LoginWorldType.QUANAH : loginWorldType(world);
    }

    private static OutPacket sendWorldInformationEnd(int worldId, QuickStart.Records qs, Map<Integer, Integer> groups) {
        OutPacket outPacket = new OutPacket(OutHeader.WORLD_INFORMATION);

        outPacket.encodeByte(NONE_BYTE); // world list terminator

        outPacket.encodeByte(false); // advertisements
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(true); // has quick-start data
        outPacket.encodeInt(NONE); // default quick-start world
        outPacket.encodeInt(NONE); // default quick-start channel
        outPacket.encodeInt(NONE); // default quick-start char
        encodeQuickStart(outPacket, qs, worldId, 0, false);
        outPacket.encodeByte(true); // has last-played data
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        encodeQuickStart(outPacket, qs, worldId, 0, true);

        // world -> list group (1 Normal = Interactive, 2 Reboot = Heroic, 4 Seasonal title). The client sizes a
        // one-world list without room for a group title, so its title and "?" overflow the box; group 0 draws none.
        // GMS sends these by world id; the list below carries the display order
        boolean titled = groups.size() > 1;
        outPacket.encodeInt(groups.size());
        new TreeMap<>(groups).forEach((id, group) -> {
            outPacket.encodeInt(id);
            outPacket.encodeInt(titled ? group : WORLD_GROUP_UNTITLED);
        });

        // the worlds world select lists, in order (v271 0x143a6d430: a group heading where the group changes)
        outPacket.encodeInt(groups.size());
        groups.keySet().forEach(outPacket::encodeInt);

        // GMS leaves its event worlds (Quanah 40 among them) out of this table
        List<Integer> stated = groups.entrySet().stream().filter(e -> e.getValue() != WORLD_GROUP_EVENT)
                .map(Map.Entry::getKey).sorted().toList();
        outPacket.encodeInt(stated.size());
        stated.forEach(id -> {
            outPacket.encodeInt(id);
            outPacket.encodeInt(ChallengerWorld.isChallengerWorld(id) ? WORLD_LISTED_CHALLENGER : WORLD_LISTED);
        });

        // group -> its world count; v271 0x143a7ff40 (a world's group popup) gives up for a group missing here
        Map<Integer, Integer> groupSizes = new LinkedHashMap<>();
        // counted under the group sent above (0 for a one-world list), or the group popup finds its group missing
        groups.values().forEach(group -> groupSizes.merge(titled ? group : WORLD_GROUP_UNTITLED, 1, Integer::sum));
        outPacket.encodeInt(groupSizes.size());
        groupSizes.forEach((group, size) -> {
            outPacket.encodeInt(group);
            outPacket.encodeInt(size);
        });

        return outPacket;
    }

    /**
     * One Quick Start record: (world, channel index, character id) and, for the target record, the favourite flag.
     * The target is the favourite if there is one, else the last played character.
     */
    private static void encodeQuickStart(OutPacket outPacket, QuickStart.Records qs, int defWorld, int defChannel,
                                         boolean lastPlayed) {
        QuickStart.Entry e = qs == null ? QuickStart.Entry.NONE : lastPlayed ? qs.last() : qs.target();
        boolean set = e.isSet();
        outPacket.encodeInt(set ? e.world() : defWorld);
        outPacket.encodeInt(set ? e.channel() : defChannel);
        outPacket.encodeInt(set ? e.charId() : 0);
        if (!lastPlayed) {
            outPacket.encodeByte(qs != null && set && qs.favourite().isSet());
        }
    }

    public static OutPacket viewChannelResult(LoginType type, int worldId) {
        OutPacket outPacket = new OutPacket(OutHeader.SELECT_WORLD_BUTTON);

        outPacket.encodeByte(type.getValue());
        // the client needs this marker (U+2700 in UTF-8); an empty string crashes it on selecting a world
        outPacket.encodeShort(CHANNEL_SELECT_MARKER.length);
        outPacket.encodeArr(CHANNEL_SELECT_MARKER);
        outPacket.encodeInt(worldId);
        outPacket.encodeInt(NONE); // no previous world

        return outPacket;
    }

    public static OutPacket sendAccountInfo(User user) {
        OutPacket outPacket = new OutPacket(OutHeader.ACCOUNT_INFO_RESULT);

        outPacket.encodeByte(0); // succeed
        outPacket.encodeString("");

        outPacket.encodeLong(user.getId()); // v271: new long first, as in the login result
        outPacket.encodeInt(user.getId());
        outPacket.encodeByte(user.getGradeCode());
        outPacket.encodeInt(user.getAccountType().getVal());

        outPacket.encodeInt(user.getVipGrade());
        outPacket.encodeByte(user.getPurchaseExp());
        outPacket.encodeString(user.getName());
        outPacket.encodeByte(user.getnBlockReason());
        outPacket.encodeByte(0); // ?
        outPacket.encodeLong(user.getChatUnblockDate());
        outPacket.encodeString(user.getCensoredNxLoginID());

        outPacket.encodeLong(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeLong(0); // unknown, GMS sends 0
        outPacket.encodeString(""); //v25 = CInPacket::DecodeStr(iPacket_1, &nAge);
        outPacket.encodeInt(0); // new 228, unknown
        outPacket.encodeInt(0); // v271: panel mode (0 = normal)

        outPacket.encodeString("");

        JobConstants.encode(outPacket);

        outPacket.encodeByte(false); // bIsBeginningUser
        // v271: the int that followed is gone
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(true); // account info complete

        return outPacket;
    }

    public static OutPacket sendServerStatus(byte worldId) {
        OutPacket outPacket = new OutPacket(OutHeader.SERVER_STATUS.getValue());
        World world = Server.getInstance().getWorldById(worldId);
        if (world != null && !world.isFull()) {
            outPacket.encodeByte(world.getStatus().getValue());
        } else {
            outPacket.encodeByte(ServerStatus.BUSY.getValue());
        }
        outPacket.encodeByte(0); // ?

        return outPacket;
    }

    /** The characters waiting for deletion: id and reservation time. */
    static void encodeWaitingForDeletion(OutPacket outPacket, Map<Integer, Long> waiting) {
        outPacket.encodeInt(waiting.size());
        waiting.forEach((charId, reserved) -> {
            outPacket.encodeInt(charId);
            outPacket.encodeLong(ReservedDeletion.toFileTime(reserved));
        });
    }

    /** The slot block of the character list: GMS sends the slot count twice. */
    /** Quanah's one slot; a World Leap into a full Quanah adds one (GMS Mover, Precautions during World Transfer 3). */
    static int leapWorldSlots(int characters) {
        return Math.max(LEAP_WORLD_SLOTS, characters);
    }

    /**
     * @param characters the login's characters in the world
     * @return the character slots a login has in a world: Quanah's and a Challenger World's own count (GMS: 5),
     * else the login's own slots or the world's character slots, whichever is more
     */
    public static int characterSlots(User user, int worldId, int characters) {
        int worldSlots = ChallengerWorld.isLeapTarget(worldId) ? leapWorldSlots(characters)
                : ChallengerWorld.characterSlots(worldId);
        return worldSlots < 0 ? MaxSlotsModule.characterSlots(user, ServerFeatures.forWorld(worldId), characters)
                : worldSlots;
    }

    /**
     * @return how many characters a login can make in a world: Quanah and the Challenger Worlds keep their own rules
     * (ChallengerWorld.creationBlocker), elsewhere the login's own slots or the world's character slots
     */
    public static int creationLimit(User user, int worldId) {
        if (ChallengerWorld.isLeapTarget(worldId) || ChallengerWorld.characterSlots(worldId) >= 0) {
            return ServerConstants.MAX_CHARACTERS;
        }
        return MaxSlotsModule.characterSlots(user, ServerFeatures.forWorld(worldId), 0);
    }

    static void encodeCharacterSlots(OutPacket outPacket, int slots) {
        outPacket.encodeByte(false); // bQuerySSNOnCreateNewCharacter
        outPacket.encodeInt(slots);
        outPacket.encodeInt(0); // buying char slots
        outPacket.encodeByte(true); // can create characters
        outPacket.encodeByte(true); // has extra slot info
        outPacket.encodeInt(slots);
        outPacket.encodeInt(0); // premium slots
        outPacket.encodeInt(NONE); // nEventNewCharJob
    }

    public static OutPacket selectWorldResult(User user, Account account, byte code, World world, int channelId,
                                              boolean burningEventBlock, QuickStart.Records quickStart) {
        OutPacket outPacket = new OutPacket(OutHeader.SELECT_WORLD_RESULT);

        int worldId = world.getWorldId().getVal();
        outPacket.encodeByte(code);
        outPacket.encodeString(""); // error message
        outPacket.encodeByte(false); // unknown, GMS sends 0
        // the client's clock until it enters the game; picks whether it offers Burning
        outPacket.encodeFT(BurningModule.getLoginClock(account));
        outPacket.encodeInt(worldId);
        outPacket.encodeInt(channelId - 1);
        boolean leapWorld = ChallengerWorld.isLeapTarget(worldId);
        worldSelectType(world, leapWorld).encode(outPacket);
        outPacket.encodeInt(account.getTrunk().getSlotCount());
        outPacket.encodeByte(burningEventBlock); // true blocks the Event/EventEx/EventHyper/EventHyper2 Burning offers
        outPacket.encodeByte(false);

        encodeWaitingForDeletion(outPacket, ReservedDeletion.pending(account));

        List<Char> chars = new ArrayList<>(account.getCharacters());
        chars.sort(LOCATION_COMPARATOR);
        outPacket.encodeInt(chars.size());
        for (Char chr : chars) {
            // order of chars
            outPacket.encodeInt(chr.getId());
        }

        outPacket.encodeByte(chars.size());
        for (Char chr : chars) {
            chr.getShownCombatPower(); // fills the entry's combat power
            chr.rebuildAvatarLook();
            BurningModule.syncDisplay(chr); // a run's burn shows the run's levels in the list entry
            chr.getAvatarData().encode(outPacket, BeautyModule.selectLook(chr));
        }

        encodeCharacterSlots(outPacket, characterSlots(user, worldId, chars.size()));
        outPacket.encodeByte(true); // unknown flag
        outPacket.encodeByte(false); // character removed from the deletion queue
        BurningCounts.of(account).encode(outPacket);
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(MAX_LOGIN_VIEWS);
        outPacket.encodeByte(true); // has extra data
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeInt(0); // v271 reads one int here (v265: this and an int 1)

        encodeQuickStart(outPacket, quickStart, worldId, channelId - 1, false);
        encodeQuickStart(outPacket, quickStart, worldId, channelId - 1, true);

        // character select theme; above 1 the client also needs it unlocked in the string above, else shows 0.
        // The coupon selects the theme it unlocks, so the selected id is also the unlocked one.
        int theme = QuickStart.loadTheme(user);
        outPacket.encodeString(theme > 1 ? String.valueOf(theme) : ""); // account quest 607 value
        outPacket.encodeInt(theme);
        outPacket.encodeByte(0); // v271
        outPacket.encodeString(""); // v271

        outPacket.encodeInt(0); // unknown, GMS sends 0

        return outPacket;
    }

    public static OutPacket checkDuplicatedIDResult(String name, byte code) {
        OutPacket outPacket = new OutPacket(OutHeader.CHECK_DUPLICATED_ID_RESULT);

        outPacket.encodeString(name);
        outPacket.encodeByte(code);

        return outPacket;
    }

    public static OutPacket createNewCharacterResult(LoginType type, Char chr, boolean returnToCharSelect) {
        OutPacket outPacket = new OutPacket(OutHeader.CREATE_NEW_CHARACTER_RESULT);

        outPacket.encodeByte(type.getValue());
        if (type == LoginType.Success) {
            outPacket.encodeInt(chr.getAccount().getWorldId());
            chr.getAvatarData().encode(outPacket);
            // 0: the client enters the game with the new character (SELECT_CHARACTER_AFTER_CREATE); else char select
            outPacket.encodeByte(returnToCharSelect);
            // v271 (0x1439ca2f0): one more int, kept with the new character's id
            outPacket.encodeInt(CREATE_CHAR_GMS_TRAIL);
        } else {
            outPacket.encodeByte(returnToCharSelect);
        }

        return outPacket;
    }

    public static OutPacket sendAuthResponse(int response) {
        OutPacket outPacket = new OutPacket(OutHeader.PRIVATE_SERVER_PACKET);

        outPacket.encodeInt(response);

        return outPacket;
    }

    public static OutPacket selectCharacterResult(LoginType type) {
        return selectCharacterResult(type, (byte) 0, 0, 0, null);
    }

    public static OutPacket selectCharacterResult(LoginType loginType, byte errorCode, int port, int characterId, World world) {
        OutPacket outPacket = new OutPacket(OutHeader.SELECT_CHARACTER_RESULT);

        outPacket.encodeByte(loginType.getValue());
        outPacket.encodeString("");
        outPacket.encodeByte(errorCode);

        if (loginType == LoginType.Success) {
            outPacket.encodeArr(GameConstants.SERVER_IP);
            outPacket.encodeShort(ClientSocket.clientPort(port));
            var rnd = java.util.concurrent.ThreadLocalRandom.current();
            outPacket.encodeInt(characterId);
            loginWorldType(world).encode(outPacket);
            outPacket.encodeInt(rnd.nextInt()); // GMS: a per-login value here, not the character id
            outPacket.encodeByte(false); // bAuthenCode
            outPacket.encodeInt(0); // ulArgument
            outPacket.encodeByte(false); // unknown, GMS sends 0
            outPacket.encodeByte(SELECT_CHAR_RETRY_LIMIT);
            outPacket.encodeInt(SELECT_CHAR_RETRY_INTERVAL);
            outPacket.encodeByte(false); // unknown, GMS sends 0
            outPacket.encodeByte(false); // unknown, GMS sends 0
            outPacket.encodeLong(0); // unknown, GMS sends 0
            // GMS: a key, the length (4) and 4 bytes the client XOR-decodes with the key (0x1439cb280)
            outPacket.encodeInt(rnd.nextInt());
            outPacket.encodeInt(XOR_PAYLOAD_LENGTH);
            outPacket.encodeInt(rnd.nextInt());
        }

        return outPacket;
    }

    /** The deletion is reserved: character id, result 0, the server's time and the reservation time as FILETIMEs. */
    public static OutPacket reservedDeleteCharacterResult(int charId, long reservedEpochMillis) {
        return reservedDeleteCharacterResult(charId, System.currentTimeMillis(), reservedEpochMillis);
    }

    static OutPacket reservedDeleteCharacterResult(int charId, long nowEpochMillis, long reservedEpochMillis) {
        OutPacket outPacket = new OutPacket(OutHeader.RESERVED_DELETE_CHARACTER_RESULT);

        outPacket.encodeInt(charId);
        outPacket.encodeByte(LoginType.Success.getValue());
        outPacket.encodeLong(ReservedDeletion.toFileTime(nowEpochMillis));
        outPacket.encodeLong(ReservedDeletion.toFileTime(reservedEpochMillis));

        return outPacket;
    }

    /** The character is out of the deletion wait again: character id, result 0. */
    public static OutPacket reservedDeleteCancelResult(int charId, LoginType loginType) {
        OutPacket outPacket = new OutPacket(OutHeader.RESERVED_DELETE_CHARACTER_CANCEL_RESULT);

        outPacket.encodeInt(charId);
        outPacket.encodeByte(loginType.getValue());

        return outPacket;
    }

    public static OutPacket sendDeleteCharacterResult(int charId, LoginType loginType) {
        OutPacket outPacket = new OutPacket(OutHeader.DELETE_CHARACTER_RESULT);

        outPacket.encodeInt(charId);
        outPacket.encodeByte(loginType.getValue());

        return outPacket;
    }

    public static OutPacket sendAuthInfoRequest() {
        OutPacket outPacket = new OutPacket(OutHeader.AUTH_INFO_REQUEST);

        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0

        return outPacket;
    }

    public static OutPacket someChannelInfoResult() {
        OutPacket outPacket = new OutPacket(OutHeader.SOME_CHANNEL_REQUEST_RESULT);

        int size = 0;
        outPacket.encodeInt(size);
        for (int i = 0; i < size; i++) {
            outPacket.encodeInt(WORLD_GROUP_NORMAL); // channel type
            outPacket.encodeInt(CHANNEL_INFO_ID); // channel category id
            outPacket.encodeInt(WORLD_GROUP_NORMAL); // enabled
            outPacket.encodeString("All");
        }

        return outPacket;
    }

    /** GMS v272: the login id (the one LOGIN_ACCOUNT_ID carries), then the world. */
    public static OutPacket setPhysicalWorldId(int loginId, int worldId) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_PHYSICAL_WORLD_ID);

        outPacket.encodeInt(loginId);
        outPacket.encodeInt(worldId);

        return outPacket;
    }
}
