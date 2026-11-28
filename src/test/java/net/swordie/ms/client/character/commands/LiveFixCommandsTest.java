package net.swordie.ms.client.character.commands;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.UIType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** !fp with no argument, !openui with a name, and !dropitem (a real player drop, so reactor item events fire). */
public class LiveFixCommandsTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int PAPULATUS_PIECE = 4031179;
    private ItemInfo oldInfo;

    @Before public void data() {
        db.answer("SELECT GREATEST(", List.of(0L));
        db.answer("SELECT ch.id FROM characters ch JOIN accounts", List.of(101));
        db.answer("SELECT (SELECT COALESCE(SUM(pending),0)", List.of(0, 0));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        oldInfo = ItemData.getItems().get(PAPULATUS_PIECE);
        ItemInfo info = new ItemInfo();
        info.setItemId(PAPULATUS_PIECE);
        info.setInvType(InvType.ETC);
        info.setSlotMax(100);
        ItemData.addItemInfo(info);
    }

    @After public void restore() {
        FeatureOverrides.clear();
        if (oldInfo == null) ItemData.getItems().remove(PAPULATUS_PIECE); else ItemData.addItemInfo(oldInfo);
    }

    @Test public void fpWithoutAnArgumentPrintsItsUsage() {
        Char chr = mock(Char.class);
        AdminCommands.FP.execute(chr, new String[]{"fp"});
        verify(chr).chatMessage(any(), contains("!findportal <id/name>"));
    }

    @Test public void openUiTakesANumberOrAName() {
        assertEquals(Integer.valueOf(1306), AdminCommands.OpenUI.uiId("1306"));
        assertEquals(Integer.valueOf(UIType.SAILING.getVal()), AdminCommands.OpenUI.uiId("sailing"));
        assertEquals(Integer.valueOf(UIType.SAILING.getVal()), AdminCommands.OpenUI.uiId("SAILING"));
        assertNull(AdminCommands.OpenUI.uiId("nonsense"));
    }

    @Test public void openUiWithAnUnknownNameListsTheNamesInsteadOfThrowing() {
        Char chr = mock(Char.class);
        AdminCommands.OpenUI.execute(chr, new String[]{"openui", "nonsense"});
        verify(chr).chatMessage(contains("boss"));
        verify(chr, never()).write(any(OutPacket.class));
        AdminCommands.OpenUI.execute(chr, new String[]{"openui"});
        verify(chr, times(2)).chatMessage(contains("boss"));
    }

    @Test public void openUiWithANameWritesThatWindow() {
        Char chr = mock(Char.class);
        AdminCommands.OpenUI.execute(chr, new String[]{"openui", "sailing"});
        verify(chr).write(argThat((OutPacket p) -> p.getHeader() == OutHeader.OPEN_UI.getValue()));
    }

    private static final class FloorField extends Field {
        private final FieldInfo info;
        FloorField(int id) {
            super(id);
            info = new FieldInfo(id) {
                @Override public Foothold findFootHoldBelow(Position pos) {
                    return new Foothold(1, 0, 0, -500, 0, 500, 0, 0, 0, 0);
                }
            };
        }
        @Override public FieldInfo getInfo() { return info; }
    }

    /** Records what is dropped in it, like a reactor that takes an item. */
    private static final class TakesDrops extends InstanceHelper {
        final List<Item> taken = new ArrayList<>();
        @Override public void onItemDropped(Char chr, Item item, int quantity, Position at,
                                            net.swordie.ms.life.drop.Drop drop) {
            taken.add(item);
        }
    }

    @Test public void dropItemDropsTheItemLikeAClientDropAndFiresTheItemDroppedEvent() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setUserId(301);
        chr.setUser(new User());
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) { }
        };
        client.setWorldId((byte) chr.getAccount().getWorldId());
        client.setChr(chr);
        chr.setClient(client);
        chr.setField(new FloorField(100000000));
        chr.setPosition(new Position(0, -10));
        var helper = new TakesDrops();
        Instance instance = new Instance(chr);
        instance.setInstanceHelper(helper);
        chr.setInstance(instance);
        Item piece = new Item(PAPULATUS_PIECE, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.ETC, false, Item.Type.ITEM);
        piece.setQuantity(7);
        chr.getEtcInventory().getItems().add(piece);

        AdminCommands.DropItem.execute(chr, new String[]{"dropitem", String.valueOf(PAPULATUS_PIECE), "2"});

        assertEquals("two left the stack", 5, piece.getQuantity());
        assertEquals(1, helper.taken.size());
        assertEquals(PAPULATUS_PIECE, helper.taken.get(0).getItemId());

        AdminCommands.DropItem.execute(chr, new String[]{"dropitem", String.valueOf(PAPULATUS_PIECE), "5"});
        assertNull("the rest of the stack goes too", chr.getEtcInventory().getItemByItemID(PAPULATUS_PIECE));
        assertEquals(2, helper.taken.size());

        AdminCommands.DropItem.execute(chr, new String[]{"dropitem", String.valueOf(PAPULATUS_PIECE)});
        assertEquals("nothing left to drop", 2, helper.taken.size());
    }
}
