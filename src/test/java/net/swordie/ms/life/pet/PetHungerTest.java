package net.swordie.ms.life.pet;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.hex;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Pet hunger as GMS runs it: 2026-11-08 0859 Channel 1.txt 09:04:24.095 to 09:05:18.204 and 2026-11-08 0800 Channel 1.txt 08:20:25.698 to 08:21:32.833. */
public class PetHungerTest {

    private static final int PET_ID = 5000001;
    private static final long START = 1_000_000L;

    private static PetItem petItem(int fullness, int closeness) {
        PetItem item = new PetItem();
        item.setItemId(PET_ID);
        item.setId(PET_ID);
        item.setQuantity(1);
        item.setInvType(InvType.CASH);
        item.setBagIndex(3);
        item.setRepleteness((byte) fullness);
        item.setTameness((short) closeness);
        return item;
    }

    private static Char owner(PetItem item, List<OutPacket> sent) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        Field field = mock(Field.class);
        when(field.getId()).thenReturn(100000000);
        chr.setField(field);
        Pet pet = new Pet(PET_ID, chr.getId());
        pet.setItem(item);
        chr.addPet(pet);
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

    @Test
    public void aPetLosesOneFullnessOnItsTimer() {
        List<OutPacket> sent = new ArrayList<>();
        PetItem item = petItem(40, 10);
        Char chr = owner(item, sent);

        PetHunger.tick(chr, START);
        assertEquals(0, sent.size());
        long due = chr.getPets().get(0).getNextHungerAt() - START;
        assertTrue(due >= 30_000 && due <= 90_000 && due % 5_000 == 0);

        PetHunger.tick(chr, START + due - 1);
        assertEquals(0, sent.size());

        PetHunger.tick(chr, START + due);
        assertEquals(1, sent.size());
        assertEquals(39, item.getRepleteness());
        assertEquals(10, item.getTameness());
        String refresh = hex(sent.get(0)).replace(" ", "");
        assertEquals(hex(WvsContext.inventoryRefresh((short) 3, item)).replace(" ", "").length(), refresh.length());
        assertTrue(refresh, refresh.startsWith("9600" + "00" + "00" + "02000000" + "00" + "03" + "05" + "0300" + "00" + "05" + "0300"));
    }

    @Test
    public void fullnessStopsAtOneThenComesBackAtFiveForOneCloseness() {
        PetItem item = petItem(2, 10);
        PetHunger.getHungry(item);
        assertEquals(1, item.getRepleteness());
        assertEquals(10, item.getTameness());
        PetHunger.getHungry(item);
        assertEquals(5, item.getRepleteness());
        assertEquals(9, item.getTameness());
    }

    @Test
    public void closenessNeverGoesBelowZero() {
        PetItem item = petItem(1, 0);
        PetHunger.getHungry(item);
        assertEquals(5, item.getRepleteness());
        assertEquals(0, item.getTameness());
    }
}
