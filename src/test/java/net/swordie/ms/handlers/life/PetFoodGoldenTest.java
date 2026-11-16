package net.swordie.ms.handlers.life;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.life.pet.Pet;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.client.character.quest.QuestManager;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/** Pet food from the inventory feeds one pet and answers as GMS does. */
public class PetFoodGoldenTest {

    private static final int OWNER_ID = 13328616;
    private static final int SMALL_SPIRIT = 5002066;
    private static final long SMALL_SPIRIT_SN = 553953000L;
    private static final int PET_FOOD = 2120000;

    static Char owner(List<OutPacket> sent) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(OWNER_ID);
        chr.setQuestManager(new QuestManager(chr));
        chr.setField(mock(Field.class));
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
        return chr;
    }

    private static Pet smallSpirit(int level, int closeness, int fullness) {
        PetItem pi = new PetItem();
        pi.setItemId(SMALL_SPIRIT);
        pi.setId(SMALL_SPIRIT_SN);
        pi.setCash(true);
        pi.setInvType(InvType.CASH);
        pi.setBagIndex(1);
        pi.setDateExpire(FileTime.MAX_TIME());
        pi.setDateDead(FileTime.MAX_TIME());
        pi.setName("Small Spirit");
        pi.setLevel((byte) level);
        pi.setTameness((short) closeness);
        pi.setRepleteness((byte) fullness);
        pi.setPetSkill(1);
        pi.setActiveState((byte) 1);
        pi.setPetHue(-1);
        pi.setGiantRate((short) 100);
        Pet pet = new Pet(SMALL_SPIRIT, OWNER_ID);
        pet.setIdx(0);
        pet.setItem(pi);
        return pet;
    }

    private static Item food(int quantity) {
        Item item = new Item(PET_FOOD, 25, -1, FileTime.MAX_TIME(), InvType.CONSUME, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        return item;
    }

    /** Bosses 20261023.txt 17:28:47.009-.055: fullness 33 to 63, closeness 1 to 2 and level 2, food 12055 to 12054. */
    @Test
    public void aHungryPetIsFedAndLevelsUp() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = owner(sent);
        Pet pet = smallSpirit(1, 1, 33);

        PetHandler.feedPet(chr, pet, food(12055), true);

        assertEquals(4, sent.size());
        assertBytes("9600 00 00 02000000 00 03 05 0100 00 05 0100"
                + "03 52534C00 01 E8A6042100000000 008005BB46E61702 FFFFFFFF 01"
                + "536D616C6C20537069726974000000000000000000 02 0200 3F 008005BB46E61702"
                + "0000 0100 00000000 0000 01 FFFFFFFF 6400 0000 00000000", sent.get(0));
        assertBytes("6304 E860CB00 00000000 02 01 00000000", sent.get(1));
        assertBytes("9600 01 00 01000000 00 01 02 1900 162F0000", sent.get(2));
        assertBytes("EE04 09 00 00000000 FFFFFFFF", sent.get(3));
    }

    /** 2026-11-09 2146 Channel 1.txt 21:56:32.124-.269: a full pet refuses the food, which is used up all the same. */
    @Test
    public void aFullPetRefusesTheFood() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = owner(sent);
        Pet pet = smallSpirit(2, 2, 100);

        PetHandler.feedPet(chr, pet, food(95), true);

        assertEquals(2, sent.size());
        assertBytes("6304 E860CB00 00000000 02 00 00000000", sent.get(0));
        assertBytes("9600 01 00 01000000 00 01 02 1900 5E000000", sent.get(1));
        assertEquals(100, pet.getItem().getRepleteness());
    }
}
