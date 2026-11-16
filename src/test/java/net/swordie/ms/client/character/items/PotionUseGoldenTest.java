package net.swordie.ms.client.character.items;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.SpecStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.util.FileTime;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/** A potion used from the inventory: the stack goes down first, then one stat change carries all the recovery and answers the request. */
public class PotionUseGoldenTest {

    private static final int HP_POTION = 2000026;
    private static final int ELIXIR = 2000005;

    private static Item potion(int itemId, int slot, int quantity, Map<SpecStat, Integer> spec) {
        ItemInfo ii = new ItemInfo();
        ii.setItemId(itemId);
        ii.setSpecStats(new HashMap<>(spec));
        ItemData.addItemInfo(ii);
        Item item = new Item(itemId, slot, -1, FileTime.MAX_TIME(), InvType.CONSUME, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        return item;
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

    private static Char withHpMp(int hp, int maxHp, int mp, int maxMp) {
        Char chr = new Char() {
            @Override
            public int getMaxHP() {
                return maxHp;
            }

            @Override
            public int getMaxMP() {
                return maxMp;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setMaxHp(maxHp);
        cs.setHp(hp);
        cs.setMaxMp(maxMp);
        cs.setMp(mp);
        return chr;
    }

    /** Blade Master Skills.txt 14:42:45.159: 2000026 from slot 11, 399 left, HP 14758. */
    @Test
    public void anHpPotionAnswersWithTheStackThenItsHp() {
        Char chr = withHpMp(8758, 20000, 1000, 1000);
        Item item = potion(HP_POTION, 11, 400, Map.of(SpecStat.hp, 6000));
        List<OutPacket> sent = listen(chr);

        chr.useStatChangeItem(item, true);

        assertEquals(2, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 01 02 0B00 8F010000", sent.get(0));
        assertBytes("A400 01 00 01 0004000000000000 A6390000 00 00", sent.get(1));
    }

    /** Full Clear Lucid and Will Easy Mode.txt 15:16:41.873: 2000005 from slot 3, 539 left, HP 69363 and MP 103390. */
    @Test
    public void anElixirSendsHpAndMpInOneAnswer() {
        Char chr = withHpMp(1000, 69363, 1000, 103390);
        Item item = potion(ELIXIR, 3, 540, Map.of(SpecStat.hpR, 100, SpecStat.mpR, 100));
        List<OutPacket> sent = listen(chr);

        chr.useStatChangeItem(item, true);

        assertEquals(2, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 01 02 0300 1B020000", sent.get(0));
        assertBytes("A400 01 00 01 0014000000000000 F30E0100 DE930100 00 00", sent.get(1));
    }
}
