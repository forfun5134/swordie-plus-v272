package net.swordie.ms.handlers.user;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.MonsterCollection;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.MonsterCollectionData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionGroup;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionRegion;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionSession;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A group claim as GMS answers it (271 Monster Collection UI.txt 20:41:04.096, region 10 page 1 row 0): the claim
 * record message, then the result with the box, then the gain effect.
 */
public class MonsterCollectionClaimOrderTest {
    private static final int REGION = 10, PAGE = 1, GROUP = 0, PAGE_RECORD = 202;
    private static final int TRIFLING_EXPLORATION_BOX = 2434929;
    private static final int FIRST_MOB = 9_910_000, MOBS_PER_GROUP = 5;
    private static final String GMS_RECORD = "28 CA 00 00 00 0C 00 47 3A 31 30 3A 31 3A 30 3A 30 3D 31";
    private static final String GMS_RESULT = "00 00 00 00 01 00 00 00 71 27 25 00 01 00 00 00";

    private Map<Integer, List<MonsterCollectionMobInfo>> slots;
    private Map<Integer, MobCollectionRegion> regions;
    private MobCollectionRegion previousRegion;

    @Before
    public void fakePage() throws Exception {
        slots = field("monsterInfo");
        regions = field("mobCollectionRegions");
        previousRegion = regions.get(REGION);
        MobCollectionRegion region = new MobCollectionRegion();
        region.setRegionId(REGION);
        MobCollectionSession session = new MobCollectionSession();
        session.setSessionId(PAGE);
        session.setRecordId(PAGE_RECORD);
        region.addSession(session);
        MobCollectionGroup group = new MobCollectionGroup();
        group.setGroupId(GROUP);
        group.setRecordId(PAGE_RECORD);
        group.setRewardId(TRIFLING_EXPLORATION_BOX);
        group.setRewardCount(1);
        session.addGroup(group);
        for (int position = 0; position < MOBS_PER_GROUP; position++) {
            group.addMob(FIRST_MOB + position, 0, position);
            slots.put(FIRST_MOB + position, List.of(new MonsterCollectionMobInfo(FIRST_MOB + position, REGION, PAGE,
                    GROUP, position, position, 0)));
        }
        regions.put(REGION, region);
        ItemInfo box = new ItemInfo();
        box.setItemId(TRIFLING_EXPLORATION_BOX);
        ItemData.addItemInfo(box);
    }

    @After
    public void restore() {
        for (int position = 0; position < MOBS_PER_GROUP; position++) {
            slots.remove(FIRST_MOB + position);
        }
        if (previousRegion == null) {
            regions.remove(REGION);
        } else {
            regions.put(REGION, previousRegion);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(String name) throws Exception {
        Field field = MonsterCollectionData.class.getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(null);
    }

    private static Char collector(List<Item> given) {
        Char chr = new Char() {
            @Override
            public boolean canHold(Item item) {
                return true;
            }

            @Override
            public void addItemToInventory(Item item) {
                given.add(item);
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setAccount(new Account(1, WorldId.Scania.getVal()));
        MonsterCollection mc = new MonsterCollection();
        Set<Integer> mobs = new HashSet<>();
        for (int position = 0; position < MOBS_PER_GROUP; position++) {
            mobs.add(FIRST_MOB + position);
        }
        mc.setMobs(mobs);
        mc.setMonsterCollectionRewards(new HashSet<>());
        chr.getAccount().setMonsterCollection(mc);
        mc.init(chr);
        return chr;
    }

    private static List<OutPacket> listen(Char chr) {
        List<OutPacket> sent = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        return sent;
    }

    private static InPacket groupClaim() {
        ByteBuffer request = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN);
        request.putInt(0).putInt(REGION).putInt(PAGE).putInt(GROUP).putInt(0);
        return new InPacket(request.array());
    }

    private static String body(OutPacket packet) {
        byte[] data = packet.getData();
        OutPacket copy = new OutPacket();
        copy.encodeArr(Arrays.copyOfRange(data, 2, data.length));
        return PacketBytes.hex(copy);
    }

    private static int indexOf(List<OutPacket> sent, OutHeader header) {
        for (int i = 0; i < sent.size(); i++) {
            if (sent.get(i).getHeader() == header.getValue()) {
                return i;
            }
        }
        return -1;
    }

    @Test
    public void theClaimRecordGoesBeforeTheResult() {
        List<Item> given = new ArrayList<>();
        Char chr = collector(given);
        List<OutPacket> sent = listen(chr);

        UserHandler.handleMonsterCollectionCompleteRewardReq(chr, groupClaim());

        assertEquals(1, given.size());
        assertEquals(TRIFLING_EXPLORATION_BOX, given.get(0).getItemId());
        int record = indexOf(sent, OutHeader.MESSAGE);
        int result = indexOf(sent, OutHeader.MONSTER_COLLECTION_RESULT);
        assertTrue("record sent", record >= 0);
        assertTrue("result sent", result >= 0);
        assertTrue("record before result", record < result);
        assertEquals(GMS_RECORD, body(sent.get(record)));
        assertEquals(GMS_RESULT, body(sent.get(result)));
    }
}
