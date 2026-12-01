package net.swordie.ms.client.character.home;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ActorPacket;
import net.swordie.ms.handlers.header.OutHeader;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

import static net.swordie.ms.connection.packet.WvsContext.encodeHousingIntList;

/**
 * The v271 client's Housing actors, as easy-setup/quest-status/evidence/home-protocol.md reads them: class hashes,
 * property slots (after AActor's 1-19) and the wire types the client's serializers use.
 */
public final class HomeActors {

    public static final int CONTROLLER_HASH = 0x146936de; // AHousingController
    public static final int FIELD_STATE_HASH = 0xb732ff66; // AHousingFieldState
    public static final int FURNITURE_HASH = 0x16278dab; // AHousingFurniture
    // the functional furniture classes, AHousingObjects too (their slots 20-28 are AHousingObject's)
    public static final int CHAIR_HASH = 0xfc0acd9d; // AHousingChair
    public static final int MANNEQUIN_HASH = 0x655b7c4e; // AHousingMannequin
    public static final int PUNCHING_GAME_HASH = 0xad06041d; // AHousingPunchingGame
    public static final int PWD_GAME_HASH = 0x93c7ef61; // AHousingPwdGame
    public static final int VENDING_MACHINE_HASH = 0x887b969b; // AHousingVendingMachine

    // AHousingController
    private static final int CONTROLLER_TEMPLATE_ID = 20;
    private static final int CONTROLLER_NAME = 21;
    private static final int CONTROLLER_FIELD_STATE = 22;
    private static final int CONTROLLER_FURNITURE_LIST = 23;
    private static final int CONTROLLER_UNLOCK_INVENTORY = 24;
    private static final int CONTROLLER_SELECTED_CATEGORIES = 25;
    /**
     * m_UnlockInventory's slot: m_FurnitureList (23) takes one more for its element, as FurnitureInstance registers
     * no members (0x1402542f0, unlike pair's first/second), so 25. The Build window lists a Construction template
     * only when its key is in this list (0x1460fadd0 searches controller +0x2d0) and aborts with none.
     */
    public static final int UNLOCK_INVENTORY_SLOT = 25;
    // AHousingFieldState
    private static final int FIELD_STATE_OBJECT_STATES = 20;
    private static final int FIELD_STATE_LIGHT_MODE = 23;
    private static final int FIELD_STATE_LIT_FURNITURE_COUNT = 24;
    private static final int FIELD_STATE_LIGHT_COLOR = 25;
    private static final int FIELD_STATE_DARK_COLOR = 26;
    private static final int GMS_LIGHT_MODE = 2;
    private static final int FIELD_STATE_NAME = 27;
    private static final int FIELD_STATE_CHARACTER_NAME = 28;
    // AHousingObject, then AHousingFurniture
    private static final int OBJECT_SN = 20;
    private static final int OBJECT_STATE = 21;
    private static final int OBJECT_GRID_KEY = 22;
    private static final int OBJECT_GRID_POSITION = 23;
    private static final int OBJECT_FURNITURE_ID = 24;
    private static final int OBJECT_FLIP = 25;
    private static final int OBJECT_CONTROLLER = 28;
    private static final int FURNITURE_FIELD_STATE = 29;
    /**
     * AHousingChair's seat list (+0x3a0; element 0x148dad9c0: int, int, no registered members): the class's only
     * property of its own (registration indices 11-20, as AHousingFurniture's), so 29 if PrivateRecord takes one slot. test.homeChairSlot moves it for a test.
     */
    private static final int CHAIR_SEATS = 29;

    /*
     * Arrays are replicated as the client's array layout reads them (0x1467768f0): varint element count, then each
     * changed element member as u16 (element index * members per element + member index + 1) and its value, ended by
     * u16 0. So an empty array is 00 00 00 (as Lynn's empty FocusBuffList). An array property also takes one slot per
     * element member after its own: AHousingFieldState's ObjectStateList (20, members first/second) puts LightMode at
     * 23 and CharacterName at 28, which the client confirmed.
     */

    /** The byte before an object stream (as USER_ACTOR_REPLICATION's). */
    private static final byte OBJECT_STREAM = 0x0B;
    private static final int SHORT_STRING_MAX = 15;
    private static final byte RPC_CALLS = 9;

    // AHousingController's RPCs (0x145f14e30)
    /** server: the Build window's Apply (int template, varint count, (int part key, int item) pairs). */
    public static final int RPC_SET_CONSTRUCTION_INFO = 51;
    /** server: long FurnitureSN, int grid key, int x, int y, bool flip (a furniture from storage placed). */
    public static final int RPC_INSTALL_FURNITURE = 50;
    /** server: long FurnitureSN (sell / discard a stored furnishing). */
    public static final int RPC_DELETE_FURNITURE = 52;
    /** server, no arguments: every placed furnishing back to storage. */
    public static final int RPC_STORE_ALL_FURNITURE = 54;
    // AHousingObject's RPCs
    /** server, no arguments: put the furniture back in storage. */
    public static final int RPC_MOVE_TO_INVENTORY = 50;
    /** server: int grid key, int x, int y, bool flip (Place Furnishing's move / flip). */
    public static final int RPC_UPDATE_FURNITURE_STATUS = 52;
    /**
     * multicast: the same four, OnUpdateFurnitureStatus (sent by the server's 0x145dc63c0): what moves the furniture
     * on the clients; the GridKey / GridPosition / bFlip properties alone only moved the selection box.
     */
    public static final int RPC_ON_UPDATE_FURNITURE_STATUS = 51;

    public static byte[] furnitureStatusArgs(int gridKey, int x, int y, boolean flip) {
        return java.nio.ByteBuffer.allocate(13).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(gridKey).putInt(x)
                .putInt(y).put((byte) (flip ? 1 : 0)).array();
    }
    /** client: TArray of 0x78-byte shopping entries (0x145e50b40, elements 0x145ee0dd0). */
    public static final int RPC_SET_SHOPPING_INFO = 55;
    /** server: Start Shopping, the pack key (zigzag-length ASCII), e.g. LithCafeSmall (v272.3 client, 2026-11-22). */
    public static final int RPC_REQUEST_SHOPPING = 56;
    public static final int RPC_COLLECT_SHOPPING = 57;
    /** client: five fields (0x145dd62e0): container, array, int, container, container, each led by a varint count. */
    public static final int RPC_SET_COLLECTION_INFO = 61;
    /**
     * server: claim a Collection tab reward, the collection's wide name and int reward index (GMS 272.3 client,
     * capture SenaMeushi-first-rebuild 2026-11-23: "Henesys", 0).
     */
    public static final int RPC_REQUEST_COLLECTION_REWARD = 62;
    /** multicast: a furnishing newly registered in a collection (wide collection name, int item id; GMS 272.3). */
    public static final int RPC_COLLECTION_ADDED = 63;
    /** server, no arguments: the client calls it on its own controller when the house loads. */
    public static final int RPC_REQUEST_SHOPPING_AND_COLLECTION_INFO = 66;

    /** A named part of the house and its state (Construction's part options: roof, wallFront, tile ...). */
    public record ObjectState(String name, int state) {
    }

    /** One placed piece of furniture. */
    public record Furniture(int objectId, int classHash, long sn, int itemId, int gridKey, int x, int y,
                            boolean flip, int sitSlots, int state) {
    }

    private HomeActors() {
    }

    /** FIELD_ACTOR_REPLICATION: the field's actor channel, no character id (CField +0xac80, 0x146685770). */
    public static OutPacket fieldActors(byte[] objects) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_ACTOR_REPLICATION);
        outPacket.encodeByte(OBJECT_STREAM);
        outPacket.encodeArr(objects);
        return outPacket;
    }

    /** FIELD_ACTOR_REPLICATION with byte 9: one RPC call (u16 length of the rest, int object, u16 index, args). */
    public static OutPacket fieldActorRpc(int objectId, int rpcIndex, byte[] args) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_ACTOR_REPLICATION);
        outPacket.encodeByte(RPC_CALLS);
        outPacket.encodeShort(4 + 2 + args.length);
        outPacket.encodeInt(objectId);
        outPacket.encodeShort(rpcIndex);
        outPacket.encodeArr(args);
        return outPacket;
    }

    private static void beginActor(OutPacket out, int objectId, int classHash, int ownerUserId, int ownerCharId,
                                   byte role) {
        ActorPacket.beginObject(out, objectId, classHash);
        ActorPacket.encodeObjectRef(out, 1, 0);
        ActorPacket.encodeStandaloneSlots(out);
        ActorPacket.encodeActorBase(out, ownerUserId, ownerCharId, role);
    }

    public static void encodeFieldState(OutPacket out, int objectId, int ownerUserId, int ownerCharId,
                                        List<ObjectState> states, String ownerName) {
        encodeFieldState(out, objectId, ownerUserId, ownerCharId, states, ownerName, null);
    }

    /** As above, sending only the field state slots listed (all when null), for tests. */
    public static void encodeFieldState(OutPacket out, int objectId, int ownerUserId, int ownerCharId,
                                        List<ObjectState> states, String ownerName, java.util.Set<Integer> slots) {
        encodeFieldState(out, objectId, ownerUserId, ownerCharId, states, ownerName, slots,
                FIELD_STATE_OBJECT_STATES, FIELD_STATE_CHARACTER_NAME);
    }

    /** As above, writing the list and the owner name at the given slots (tests of the slot numbering). */
    public static void encodeFieldState(OutPacket out, int objectId, int ownerUserId, int ownerCharId,
                                        List<ObjectState> states, String ownerName, java.util.Set<Integer> slots,
                                        int listSlot, int nameSlot) {
        encodeFieldState(out, objectId, ownerUserId, ownerCharId, states, ownerName, slots, listSlot, nameSlot, false);
    }

    /** Include the documented but formerly omitted field-state properties for an opt-in initialization test. */
    public static void encodeFieldState(OutPacket out, int objectId, int ownerUserId, int ownerCharId,
                                        List<ObjectState> states, String ownerName, java.util.Set<Integer> slots,
                                        int listSlot, int nameSlot, boolean fullState) {
        encodeFieldState(out, objectId, ownerUserId, ownerCharId, states, ownerName, slots, listSlot, nameSlot,
                fullState, 0);
    }

    /**
     * litCount: the lights switched on in the house. GMS 272.3 (packet capture 2026-11-22, recording-lighting) sends
     * the field state's lighting with it: LightMode 2 (slot 23), the lit furniture count (24, which a light's switch
     * updates), the light colour (25: 1, 1, 1) and the house's colour while lights are on (26: 0.3, 0.3, 0.3, the
     * darkening). Without 23-26 the house never darkens.
     */
    public static void encodeFieldState(OutPacket out, int objectId, int ownerUserId, int ownerCharId,
                                        List<ObjectState> states, String ownerName, java.util.Set<Integer> slots,
                                        int listSlot, int nameSlot, boolean fullState, int litCount) {
        beginActor(out, objectId, FIELD_STATE_HASH, ownerUserId, ownerCharId, ActorPacket.ROLE_SIMULATED);
        if (slots == null || slots.contains(FIELD_STATE_OBJECT_STATES)) {
            out.encodeShort(listSlot);
            // TArray<pair<str15, int>>: element members "first", "second" (0x145ea1f60)
            encodeVarInt(out, states.size());
            for (int i = 0; i < states.size(); i++) {
                out.encodeShort(i * 2 + 1);
                encodeShortString(out, states.get(i).name());
                out.encodeShort(i * 2 + 2);
                out.encodeInt(states.get(i).state());
            }
            out.encodeShort(0);
        }
        if (slots == null || slots.contains(FIELD_STATE_LIGHT_MODE)) {
            out.encodeShort(FIELD_STATE_LIGHT_MODE);
            out.encodeInt(GMS_LIGHT_MODE);
            out.encodeShort(FIELD_STATE_LIT_FURNITURE_COUNT);
            out.encodeInt(litCount);
            out.encodeShort(FIELD_STATE_LIGHT_COLOR);
            for (int i = 0; i < 3; i++) {
                out.encodeInt(Float.floatToIntBits(1f));
            }
            out.encodeShort(FIELD_STATE_DARK_COLOR);
            for (int i = 0; i < 3; i++) {
                out.encodeInt(Float.floatToIntBits(0.3f));
            }
        }
        if (fullState) {
            out.encodeShort(FIELD_STATE_NAME);
            encodeWideShortString(out, "");
        }
        if (slots == null || slots.contains(FIELD_STATE_CHARACTER_NAME)) {
            out.encodeShort(nameSlot);
            encodeShortString(out, ownerName);
        }
        ActorPacket.endObject(out);
    }

    public static void encodeController(OutPacket out, int objectId, int ownerUserId, int ownerCharId, byte role,
                                        int templateId, int fieldStateId) {
        encodeController(out, objectId, ownerUserId, ownerCharId, role, templateId, fieldStateId, null);
    }

    /** As above, sending only the controller slots listed (all when null), for tests. */
    public static void encodeController(OutPacket out, int objectId, int ownerUserId, int ownerCharId, byte role,
                                        int templateId, int fieldStateId, java.util.Set<Integer> slots) {
        encodeController(out, objectId, ownerUserId, ownerCharId, role, templateId, fieldStateId, slots, 0);
    }

    /** As above, writing each slot {@code shift} higher (tests of the slot numbering). */
    public static void encodeController(OutPacket out, int objectId, int ownerUserId, int ownerCharId, byte role,
                                        int templateId, int fieldStateId, java.util.Set<Integer> slots, int shift) {
        encodeController(out, objectId, ownerUserId, ownerCharId, role, templateId, fieldStateId,
                slots, shift, false, "", List.of(), UNLOCK_INVENTORY_SLOT, List.of());
    }

    /** Include the documented controller name and empty furniture list for a diagnostic initialization test. */
    public static void encodeController(OutPacket out, int objectId, int ownerUserId, int ownerCharId, byte role,
                                        int templateId, int fieldStateId, java.util.Set<Integer> slots, int shift,
                                        boolean fullState, String houseName, List<Integer> unlocked,
                                        int unlockSlot, List<Instance> furniture) {
        encodeController(out, objectId, ownerUserId, ownerCharId, role, templateId, fieldStateId, slots, shift,
                fullState, houseName, unlocked, unlockSlot, furniture, List.of());
    }

    /** As above with the house's Construction picks (slot 27, as GMS sends them with the house). */
    public static void encodeController(OutPacket out, int objectId, int ownerUserId, int ownerCharId, byte role,
                                        int templateId, int fieldStateId, java.util.Set<Integer> slots, int shift,
                                        boolean fullState, String houseName, List<Integer> unlocked,
                                        int unlockSlot, List<Instance> furniture, List<int[]> picks) {
        beginActor(out, objectId, CONTROLLER_HASH, ownerUserId, ownerCharId, role);
        if (slots == null || slots.contains(CONTROLLER_TEMPLATE_ID)) {
            out.encodeShort(CONTROLLER_TEMPLATE_ID + shift);
            out.encodeInt(templateId);
        }
        if (fullState) {
            out.encodeShort(CONTROLLER_NAME + shift);
            encodeWideShortString(out, houseName);
        }
        if (slots == null || slots.contains(CONTROLLER_FIELD_STATE)) {
            ActorPacket.encodeObjectRef(out, CONTROLLER_FIELD_STATE + shift, fieldStateId);
        }
        if (furniture != null && !furniture.isEmpty()) {
            encodeFurnitureList(out, CONTROLLER_FURNITURE_LIST + shift, furniture);
        } else if (fullState && (slots == null || !slots.contains(CONTROLLER_FURNITURE_LIST))) {
            out.encodeShort(CONTROLLER_FURNITURE_LIST + shift);
            encodeVarInt(out, 0);
            out.encodeShort(0);
        }
        // the lists' slots depend on m_FurnitureList's element member count (not read yet): sent only when asked
        for (int slot : new int[]{CONTROLLER_FURNITURE_LIST, CONTROLLER_UNLOCK_INVENTORY,
                CONTROLLER_SELECTED_CATEGORIES}) {
            if (slots != null && slots.contains(slot)) {
                out.encodeShort(slot + shift);
                encodeVarInt(out, 0);
                out.encodeShort(0); // no elements
            }
        }
        if (!unlocked.isEmpty()) {
            encodeHousingIntList(out, unlockSlot + shift, unlocked);
        }
        if (!picks.isEmpty()) {
            encodeConstructionPicks(out, CONTROLLER_CONSTRUCTION_PICKS + shift, picks);
        }
        ActorPacket.endObject(out);
    }

    /**
     * The controller's Construction picks (slot 27): per part group {grid key, item}, the item being the option shown
     * (the first option's when none was picked). GMS 272.3 capture SenaMeushi-first-rebuild (2026-11-23): sent with
     * the house, and again as an update when the Build window's Apply changes parts of the same template.
     */
    public static final int CONTROLLER_CONSTRUCTION_PICKS = 27;

    private static void encodeConstructionPicks(OutPacket out, int slot, List<int[]> picks) {
        out.encodeShort(slot);
        encodeVarInt(out, picks.size());
        for (int i = 0; i < picks.size(); i++) {
            out.encodeShort(i + 1); // no registered members: one handle per element
            out.encodeInt(picks.get(i)[0]);
            out.encodeInt(picks.get(i)[1]);
        }
        out.encodeShort(0);
    }

    /** An update of the controller's Construction picks. */
    public static void encodeConstructionPicksUpdate(OutPacket out, int controllerId, List<int[]> picks) {
        ActorPacket.beginObject(out, controllerId, CONTROLLER_HASH);
        encodeConstructionPicks(out, CONTROLLER_CONSTRUCTION_PICKS, picks);
        ActorPacket.endObject(out);
    }

    /** An update of the field state's ObjectStateList (slot 20): the house's named objects and their states. */
    public static void encodeObjectStatesUpdate(OutPacket out, int fieldStateId, List<ObjectState> states) {
        ActorPacket.beginObject(out, fieldStateId, FIELD_STATE_HASH);
        out.encodeShort(FIELD_STATE_OBJECT_STATES);
        encodeVarInt(out, states.size());
        for (int i = 0; i < states.size(); i++) {
            out.encodeShort(i * 2 + 1);
            encodeShortString(out, states.get(i).name());
            out.encodeShort(i * 2 + 2);
            out.encodeInt(states.get(i).state());
        }
        out.encodeShort(0);
        ActorPacket.endObject(out);
    }

    /**
     * One FurnitureInstance, as m_FurnitureList holds them (serializer 0x145ee0ed0, 0x138 bytes in memory): long SN,
     * int +0xc (the grid key: the client counts an instance as placed when it isn't 0, 0x1460e3adc), int +8 (the
     * FurnitureID, i.e. the item id, whose icon the windows draw: 0 crashes the client), int x, int y, int +0x18, byte +0x1c (flip), str255 +0x20, int item id (+0x128, looked
     * up to its furniture data), byte +0x130. The storage window lists the instances that aren't placed.
     */
    public record Instance(long sn, int itemId, boolean placed, int template, int gridKey, int x, int y,
                           boolean flip) {
    }

    private static void encodeFurnitureList(OutPacket out, int slot, List<Instance> list) {
        out.encodeShort(slot);
        encodeVarInt(out, list.size());
        for (int i = 0; i < list.size(); i++) {
            Instance f = list.get(i);
            out.encodeShort(i + 1); // no registered members (0x1402542f0): one handle per element
            out.encodeLong(f.sn());
            out.encodeInt(f.placed() ? f.gridKey() : 0);
            out.encodeInt(f.itemId()); // FurnitureID: looked up for the icon (0x14612ba30), null throws E_POINTER
            out.encodeInt(f.placed() ? f.x() : 0);
            out.encodeInt(f.placed() ? f.y() : 0);
            out.encodeInt(0);
            out.encodeByte(f.placed() && f.flip());
            encodeVarInt(out, 0); // str255: empty
            out.encodeInt(f.itemId());
            out.encodeByte(0);
        }
        out.encodeShort(0);
    }

    /** An update of the controller's m_FurnitureList. */
    public static void encodeFurnitureListUpdate(OutPacket out, int controllerId, List<Instance> list) {
        ActorPacket.beginObject(out, controllerId, CONTROLLER_HASH);
        encodeFurnitureList(out, CONTROLLER_FURNITURE_LIST, list);
        ActorPacket.endObject(out);
    }

    /** Updates the Build window's blueprint keys and owned Construction item IDs. */
    public static void encodeUnlockInventory(OutPacket out, int controllerId, List<Integer> unlocked) {
        ActorPacket.beginObject(out, controllerId, CONTROLLER_HASH);
        encodeHousingIntList(out, UNLOCK_INVENTORY_SLOT, unlocked);
        ActorPacket.endObject(out);
    }

    /** An update of a placed furniture's GridKey, GridPosition and bFlip (as UpdateFurnitureStatus_Server sets). */
    public static void encodeFurnitureStatus(OutPacket out, int objectId, int classHash, int gridKey, int x, int y,
                                             boolean flip) {
        ActorPacket.beginObject(out, objectId, classHash);
        out.encodeShort(OBJECT_GRID_KEY);
        out.encodeInt(gridKey);
        out.encodeShort(OBJECT_GRID_POSITION);
        out.encodeInt(x);
        out.encodeInt(y);
        out.encodeShort(OBJECT_FLIP);
        out.encodeByte(flip);
        ActorPacket.endObject(out);
    }

    /** An update of a furniture's State (slot 21): which of its item's states/N it shows (a lamp on or off ...). */
    public static void encodeFurnitureState(OutPacket out, int objectId, int classHash, int state) {
        ActorPacket.beginObject(out, objectId, classHash);
        out.encodeShort(OBJECT_STATE);
        out.encodeInt(state);
        ActorPacket.endObject(out);
    }

    /** An update of a chair's seat list (slot 29), sent when a character sits down or gets up (encodeSeat). */
    public static void encodeChairSeats(OutPacket out, int objectId, int[] seats) {
        ActorPacket.beginObject(out, objectId, CHAIR_HASH);
        out.encodeShort(ServerSettings.getInt("test.homeChairSlot", CHAIR_SEATS));
        encodeVarInt(out, seats.length);
        for (int i = 0; i < seats.length; i++) {
            encodeSeat(out, i, seats[i]);
        }
        out.encodeShort(0);
        ActorPacket.endObject(out);
    }

    /**
     * One seat of a chair's seat list as GMS 272.3 writes it (recording-sitting, sitting-gms): u16 element index + 1,
     * the sitting character's id (0 when free; the exports blank the GMS character's id, so sitting reads 0 there too),
     * then int -1. The server sent 0 as the last int before: the character sat but wasn't drawn.
     */
    private static void encodeSeat(OutPacket out, int index, int charId) {
        out.encodeShort(index + 1);
        out.encodeInt(charId);
        out.encodeInt(-1);
    }

    public static void encodeFurniture(OutPacket out, Furniture f, int ownerUserId, int ownerCharId, byte role,
                                       int controllerId, int fieldStateId) {
        encodeFurniture(out, f, ownerUserId, ownerCharId, role, controllerId, fieldStateId, 0, false);
    }

    /**
     * As above, writing each slot {@code shift} higher (tests of the slot numbering). The controller reference (28)
     * is always written (test.homeNoControllerRef leaves it out); AHousingFurniture's field state reference (29) only
     * when {@code withRefs}: with both, before the house map loaded, the client read past the end of the furniture.
     * PrivateRecord (27) is the same 8-byte record type as PublicRecord (0x2a8, 0x2b0), so 28 is the controller.
     */
    public static void encodeFurniture(OutPacket out, Furniture f, int ownerUserId, int ownerCharId, byte role,
                                       int controllerId, int fieldStateId, int shift, boolean withRefs) {
        beginActor(out, f.objectId(), f.classHash(), ownerUserId, ownerCharId, role);
        out.encodeShort(OBJECT_SN + shift);
        out.encodeLong(f.sn());
        out.encodeShort(OBJECT_STATE + shift);
        out.encodeInt(f.state());
        out.encodeShort(OBJECT_GRID_KEY + shift);
        out.encodeInt(f.gridKey());
        out.encodeShort(OBJECT_GRID_POSITION + shift);
        out.encodeInt(f.x());
        out.encodeInt(f.y());
        out.encodeShort(OBJECT_FURNITURE_ID + shift);
        out.encodeInt(f.itemId());
        out.encodeShort(OBJECT_FLIP + shift);
        out.encodeByte(f.flip());
        if (!ServerSettings.getBoolean("test.homeNoControllerRef", false)) {
            // m_pHousingController: the object registers itself on its grid through it (0x1460b4810 finds the grid
            // by GridKey in the controller's +0x3b8 map); without it Place Furnishing doesn't see the furniture
            ActorPacket.encodeObjectRef(out, OBJECT_CONTROLLER + shift, controllerId);
        }
        int seatMode = ServerSettings.getInt("test.homeChairSeats", 1);
        if (f.classHash() == CHAIR_HASH && f.sitSlots() > 0 && seatMode == 2) {
            // as below, but each int as its own element member (handles i*2+1, i*2+2)
            out.encodeShort(ServerSettings.getInt("test.homeChairSlot", CHAIR_SEATS) + shift);
            encodeVarInt(out, f.sitSlots());
            for (int i = 0; i < f.sitSlots(); i++) {
                out.encodeShort(i * 2 + 1);
                out.encodeInt(0);
                out.encodeShort(i * 2 + 2);
                out.encodeInt(0);
            }
            out.encodeShort(0);
        }
        if (f.classHash() == CHAIR_HASH && f.sitSlots() > 0 && seatMode == 1) {
            // AHousingChair's seats (its own property after AHousingObject's 20-28): one (encodeSeat, GMS bytes)
            // per info/sitSlots entry. With none the client finds no free seat and says the furnishing is
            // already in use (0x1461406d0).
            out.encodeShort(ServerSettings.getInt("test.homeChairSlot", CHAIR_SEATS) + shift);
            encodeVarInt(out, f.sitSlots());
            for (int i = 0; i < f.sitSlots(); i++) {
                encodeSeat(out, i, 0);
            }
            out.encodeShort(0);
        }
        if (withRefs) {
            if (f.classHash() == FURNITURE_HASH) {
                ActorPacket.encodeObjectRef(out, FURNITURE_FIELD_STATE + shift, fieldStateId);
            }
        }
        ActorPacket.endObject(out);
    }

    /**
     * A grid's key, as the client makes it from a GridName (0x1460ae430): the first 4 bytes of the SHA-1 of the name in
     * UTF-16LE, read as a little-endian int.
     */
    public static int gridKey(String gridName) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-1").digest(gridName.getBytes(StandardCharsets.UTF_16LE));
            return (d[0] & 0xFF) | (d[1] & 0xFF) << 8 | (d[2] & 0xFF) << 16 | (d[3] & 0xFF) << 24;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * The client's varint (0x1407a9a70): the value times 2 xor its sign bit, then 7 bits per byte, low first, 0x80 on
     * all but the last.
     */
    public static void encodeVarInt(OutPacket out, int value) {
        int z = (value << 1) ^ (value >>> 31);
        while ((z & ~0x7F) != 0) {
            out.encodeByte((z & 0x7F) | 0x80);
            z >>>= 7;
        }
        out.encodeByte(z);
    }

    /**
     * One wide-string property of an actor, as GMS 272.3 renames a Home (packet capture 2026-11-22): the field state's
     * slot 27 and the controller's slot 21, then six zero bytes.
     */
    public static byte[] nameUpdate(int objectId, int classHash, int slot, String name) {
        OutPacket out = new OutPacket();
        ActorPacket.beginObject(out, objectId, classHash);
        out.encodeShort(slot);
        encodeVarInt(out, name.length());
        for (int i = 0; i < name.length(); i++) {
            out.encodeShort(name.charAt(i));
        }
        out.encodeArr(new byte[6]);
        return out.getData();
    }

    /** A length-prefixed UTF-16LE string of at most 15 code units, as wstr16 in the v271 client. */
    static void encodeWideShortString(OutPacket out, String s) {
        String value = s == null ? "" : s;
        int length = Math.min(value.length(), SHORT_STRING_MAX);
        encodeVarInt(out, length);
        for (int i = 0; i < length; i++) {
            out.encodeShort(value.charAt(i));
        }
    }

    /** A string of at most 15 bytes (CharacterName, ObjectStateList names: 0x145ee0150). */
    private static void encodeShortString(OutPacket out, String s) {
        byte[] b = (s == null ? "" : s).getBytes(StandardCharsets.US_ASCII);
        int n = Math.min(b.length, SHORT_STRING_MAX);
        encodeVarInt(out, n);
        for (int i = 0; i < n; i++) {
            out.encodeByte(b[i]);
        }
    }
}
