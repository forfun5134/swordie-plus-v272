package net.swordie.ms.client.character.commands;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import net.swordie.ms.world.World;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** !getitem, !giveitem and !proitem on a full tab say so instead of throwing. */
public class GetItemFullTabTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int PIECE = 4031179;
    private static final int OTHER_PIECE = 4031180;
    private final Map<Integer, ItemInfo> old = new HashMap<>();

    @Before public void data() {
        db.answer("SELECT GREATEST(", List.of(0L));
        db.answer("SELECT ch.id FROM characters ch JOIN accounts", List.of(101));
        db.answer("SELECT (SELECT COALESCE(SUM(pending),0)", List.of(0, 0));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        for (int id : new int[]{PIECE, OTHER_PIECE}) {
            old.put(id, ItemData.getItems().get(id));
            ItemInfo info = new ItemInfo();
            info.setItemId(id);
            info.setInvType(InvType.ETC);
            info.setSlotMax(100);
            ItemData.addItemInfo(info);
        }
    }

    @After public void restore() {
        FeatureOverrides.clear();
        old.forEach((id, info) -> {
            if (info == null) ItemData.getItems().remove(id); else ItemData.addItemInfo(info);
        });
    }

    private Char playerWithFullEtcTab() {
        Char base = WorldTestUtil.player(WorldType.Normal);
        base.setUserId(301);
        base.setUser(new User());
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) { }
        };
        client.setWorldId((byte) base.getAccount().getWorldId());
        client.setChr(base);
        base.setClient(client);
        base.getEtcInventory().setSlots(1);
        Item filler = new Item(OTHER_PIECE, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.ETC, false, Item.Type.ITEM);
        filler.setQuantity(1);
        base.getEtcInventory().getItems().add(filler);
        Char chr = spy(base);
        client.setChr(chr);
        return chr;
    }

    @Test public void getItemOnAFullTabSaysSoAndGivesNothing() {
        Char chr = playerWithFullEtcTab();

        AdminCommands.GetItem.execute(chr, new String[]{"getitem", String.valueOf(PIECE), "5"});

        assertNull(chr.getEtcInventory().getItemByItemID(PIECE));
        verify(chr).chatMessage(eq(ChatType.WorldName), contains("Etc tab is full"));
    }

    @Test public void getItemWithRoomStillGivesIt() {
        Char chr = playerWithFullEtcTab();
        chr.getEtcInventory().setSlots(2);

        AdminCommands.GetItem.execute(chr, new String[]{"getitem", String.valueOf(PIECE), "5"});

        assertEquals(5, chr.getEtcInventory().getItemByItemID(PIECE).getQuantity());
        verify(chr, never()).chatMessage(eq(ChatType.WorldName), contains("tab is full"));
    }

    @Test public void givingAnotherCharacterNamesThemInTheMessage() {
        Char gm = playerWithFullEtcTab();
        Char target = playerWithFullEtcTab();
        doReturn("Target").when(target).getName();
        Item piece = ItemData.getItemDeepCopy(PIECE);

        assertFalse(AdminCommands.giveIfRoom(gm, target, piece));

        assertNull(target.getEtcInventory().getItemByItemID(PIECE));
        verify(gm).chatMessage(eq(ChatType.WorldName), contains("Target's Etc tab is full"));
    }

    @Test public void giveItemReachesAnOnlinePlayerOnAnotherChannel() {
        Char gm = playerWithFullEtcTab();
        Char target = playerWithFullEtcTab();
        target.getEtcInventory().setSlots(2);
        doReturn("Friend").when(target).getName();
        World world = mock(World.class);
        when(world.getCharByName("Friend")).thenReturn(target);
        doReturn(world).when(gm).getWorld();

        AdminCommands.GiveItem.execute(gm, new String[]{"giveitem", "Friend", String.valueOf(PIECE), "3"});

        assertEquals(3, target.getEtcInventory().getItemByItemID(PIECE).getQuantity());
        verify(gm).chatMessage(contains("Gave item " + PIECE));
    }

    @Test public void giveItemToAnUnknownNameSaysSo() {
        Char gm = playerWithFullEtcTab();
        World world = mock(World.class);
        doReturn(world).when(gm).getWorld();

        AdminCommands.GiveItem.execute(gm, new String[]{"giveitem", "Nobody", String.valueOf(PIECE), "1"});

        verify(gm).chatMessage(eq(ChatType.WorldName), contains("No online character named Nobody"));
    }
}
