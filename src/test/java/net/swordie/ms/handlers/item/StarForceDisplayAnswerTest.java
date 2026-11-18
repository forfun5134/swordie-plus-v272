package net.swordie.ms.handlers.item;

import net.swordie.ms.client.*;
import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.*;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.*;
import net.swordie.ms.mockutil.*;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.*;
import net.swordie.ms.world.field.Field;
import org.junit.*;
import java.nio.*;
import java.util.*;
import static org.junit.Assert.*;

public class StarForceDisplayAnswerTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private EquipItemInfo oldEquip;
    private final List<Packet> sent = new ArrayList<>();

    @Before public void setup() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.STAR_FORCE_ALWAYS_SUCCEEDS, false));
        oldEquip = ItemData.getEquips().get(1002000);
        var info = new EquipItemInfo();
        info.setItemId(1002000); info.setrLevel((short) 140); info.setTuc((short) 7);
        info.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        ItemData.getEquips().put(1002000, info);
    }

    @After public void restore() {
        if (oldEquip == null) ItemData.getEquips().remove(1002000); else ItemData.getEquips().put(1002000, oldEquip);
        FeatureOverrides.clear();
    }

    private Char player(WorldType type) {
        Char chr = WorldTestUtil.player(type); chr.setSkills(Set.of()); chr.setUser(new User());
        chr.getAvatarData().getCharacterStat().setMoney(20_000_000);
        var field = new Field(100000000); field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        Client c = new Client(null, new byte[4], new byte[4]) {
            @Override public World getWorld() { return chr.getWorld(); }
            @Override public void write(Packet packet) { sent.add(packet); }
        };
        c.setWorldId((byte) chr.getAccount().getWorldId()); c.setChr(chr); chr.setClient(c);
        return chr;
    }

    private void placeGear(Char chr, int slotsLeft) {
        Equip e = ItemData.getEquipDeepCopy(1002000, false);
        e.setId(701); e.setBagIndex(1); e.setInvType(InvType.EQUIP);
        e.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        e.setTuc((short) slotsLeft);
        chr.getEquipInventory().getItems().add(e);
    }

    private void askDisplay(Char chr) {
        // item position, safeguard, special-item flag, mode
        var b = ByteBuffer.allocate(10).order(ByteOrder.LITTLE_ENDIAN).putInt(1).put((byte) 0).put((byte) 0).putInt(0);
        ItemHandlerModule.displayEnchantHyperUpgrade(chr.getClient(), new InPacket(b.array()), chr);
    }

    private static int sub(Packet packet) { return packet.getData()[2]; }

    @Test public void interactiveItemWithSlotsLeftGetsNoDisplayReply() {
        Char chr = player(WorldType.Normal); placeGear(chr, 7);
        askDisplay(chr);
        assertEquals(List.of(), sent);
    }

    @Test public void interactiveItemWithoutSlotsLeftGetsTheDisplay() {
        Char chr = player(WorldType.Normal); placeGear(chr, 0);
        askDisplay(chr);
        assertEquals(1, sent.size());
        assertEquals(EquipmentEnchantType.HyperUpgradeDisplay.getVal(), sub(sent.get(0)));
    }

    @Test public void heroicItemWithSlotsLeftStillGetsTheDisplay() {
        Char chr = player(WorldType.Reboot); placeGear(chr, 7);
        askDisplay(chr);
        assertEquals(1, sent.size());
        assertEquals(EquipmentEnchantType.HyperUpgradeDisplay.getVal(), sub(sent.get(0)));
    }
}
