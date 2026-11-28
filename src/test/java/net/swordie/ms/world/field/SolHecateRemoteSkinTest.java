package net.swordie.ms.world.field;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SolHecateSkins;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Other players see the Sol Hecate skin a player wears: Out 1247 (char id, skin id) after that player's enter, to a
 * player coming into the field for each one there wearing a skin, and to the field when a player wears another.
 */
public class SolHecateRemoteSkinTest {

    private static final int FIELD_ID = 100000000;
    private static final int WEARER_ID = 0x120;
    private static final int OTHER_ID = 0x121;
    /** Zephyr, first colour: family 2 */
    private static final int ZEPHYR = 6;
    private static final int ZEPHYR_FAMILY = 2;

    @Rule
    public StandInDatabase database = new StandInDatabase();

    @Before
    public void needsTheSkinData() {
        var skin = SolHecateSkins.catalog().skins().get(ZEPHYR);
        Assume.assumeTrue("needs Etc.wz SolHekateSkin.img (-Dtest.fullDats=true)",
                skin != null && skin.family() == ZEPHYR_FAMILY);
    }

    private static Field field() {
        FieldInfo info = new FieldInfo(FIELD_ID);
        info.setTown(true);
        return new Field(FIELD_ID) {
            @Override
            public FieldInfo getInfo() {
                return info;
            }

            @Override
            public void execUserEnterScript(Char chr) {
            }
        };
    }

    private static Char recording(int id, List<Packet> packets) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setId(id);
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                packets.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.setUser(new User());
        chr.getAccount().setUnion(new Union());
        AvatarLook look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        chr.getAvatarData().getCharacterStat().setHp(50); // the skin window refuses the dead
        if (chr.getQuestManager() == null) {
            chr.setQuestManager(new QuestManager(chr));
        }
        return chr;
    }

    private static void wear(Char chr, int skin) {
        chr.getQuestManager().setHiddenRecord(SolHecateSkins.RECORD, "owned=" + ZEPHYR_FAMILY + ";equip=" + skin);
    }

    private static void enter(Field field, Char chr) {
        chr.setField(field);
        field.addChar(chr);
        field.spawnLifesForChar(chr);
    }

    /** The (char id, skin id) of each Out 1247 sent. */
    private static List<List<Integer>> skins(List<Packet> packets) {
        List<List<Integer>> res = new ArrayList<>();
        for (Packet p : packets) {
            if (p.getHeader() == OutHeader.REMOTE_SOL_HECATE_SKIN.getValue()) {
                ByteBuffer b = ByteBuffer.wrap(p.getData()).order(ByteOrder.LITTLE_ENDIAN);
                b.position(2);
                assertEquals(10, p.getData().length);
                res.add(List.of(b.getInt(), b.getInt()));
            }
        }
        return res;
    }

    @Test
    public void aWearerComingInShowsTheSkinToThoseThere() {
        Field field = field();
        List<Packet> seen = new ArrayList<>();
        enter(field, recording(OTHER_ID, seen));
        Char wearer = recording(WEARER_ID, new ArrayList<>());
        wear(wearer, ZEPHYR);
        seen.clear();
        enter(field, wearer);
        assertEquals(List.of(List.of(WEARER_ID, ZEPHYR)), skins(seen));
    }

    @Test
    public void aPlayerComingInIsShownTheWearersThere() {
        Field field = field();
        Char wearer = recording(WEARER_ID, new ArrayList<>());
        wear(wearer, ZEPHYR);
        enter(field, wearer);
        List<Packet> seen = new ArrayList<>();
        enter(field, recording(OTHER_ID, seen));
        assertEquals(List.of(List.of(WEARER_ID, ZEPHYR)), skins(seen));
    }

    @Test
    public void theDefaultSkinIsNotSentOnEnter() {
        Field field = field();
        Char plain = recording(WEARER_ID, new ArrayList<>());
        enter(field, plain);
        List<Packet> seen = new ArrayList<>();
        enter(field, recording(OTHER_ID, seen));
        assertEquals(List.of(), skins(seen));
    }

    @Test
    public void wearingAnotherTellsTheFieldButNotTheWearer() {
        Field field = field();
        List<Packet> own = new ArrayList<>();
        Char wearer = recording(WEARER_ID, own);
        wear(wearer, 0);
        enter(field, wearer);
        List<Packet> seen = new ArrayList<>();
        enter(field, recording(OTHER_ID, seen));
        seen.clear();
        own.clear();
        SolHecateSkins.handleRequest(wearer, SolHecateSkins.REQUEST_EQUIP, ZEPHYR);
        assertEquals(List.of(List.of(WEARER_ID, ZEPHYR)), skins(seen));
        assertEquals(List.of(), skins(own));
        // back to the default: the others are told too, so their copy drops the old skin
        seen.clear();
        SolHecateSkins.handleRequest(wearer, SolHecateSkins.REQUEST_EQUIP, 0);
        assertEquals(List.of(List.of(WEARER_ID, 0)), skins(seen));
        // wearing the same again sends nothing
        seen.clear();
        SolHecateSkins.handleRequest(wearer, SolHecateSkins.REQUEST_EQUIP, 0);
        assertEquals(List.of(), skins(seen));
    }
}
