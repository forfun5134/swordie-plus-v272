package net.swordie.ms.world.field;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * GenesisPass.apply sends what GMS v272 sent once the pass was confirmed, in GMS's order (the pass in
 * Cash slot 3, character 13115878 of world 52).
 */
public class GenesisPassApplyTest {
    private static final int GMS_CHARACTER = 13115878;
    private static final int GMS_SLOT = 3;

    /** String.wz Cash.img 5681478 name */
    private static final String PASS_NAME = "Genesis Pass";

    @Rule
    public StandInDatabase database = new StandInDatabase();

    private final List<String> sent = new ArrayList<>();
    private String previousName;
    private static final int[] RECORDS = {GenesisPass.RECORD, GenesisPass.PLUS_RECORD};
    private final Map<Integer, QuestInfo> previousRecords = new HashMap<>();

    @Before
    public void name() {
        previousName = StringData.getItemStrings().put(GenesisPass.ITEM, PASS_NAME);
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        for (int record : RECORDS) {
            QuestInfo info = new QuestInfo();
            info.setQuestID(record);
            previousRecords.put(record, QuestData.getBaseQuests().put(record, info));
        }
    }

    @After
    public void restore() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        previousRecords.forEach((record, info) -> {
            if (info == null) {
                QuestData.getBaseQuests().remove(record);
            } else {
                QuestData.getBaseQuests().put(record, info);
            }
        });
        if (previousName == null) {
            StringData.getItemStrings().remove(GenesisPass.ITEM);
        } else {
            StringData.getItemStrings().put(GenesisPass.ITEM, previousName);
        }
    }

    private Char character() {
        World world = new World(WorldId.Challenger, "Challengers-Heroic", 0, "", 100, 100, 0, 0, false,
                WorldType.Reboot);
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public void write(OutPacket outPacket) {
                byte[] data = outPacket.getData();
                sent.add(line(outPacket.getHeader(), HexFormat.ofDelimiter(" ").withUpperCase()
                        .formatHex(data, 2, data.length)));
            }
        };
        chr.setId(GMS_CHARACTER);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setAccount(new Account(1, WorldId.Challenger.getVal()));
        return chr;
    }

    private static String line(OutHeader header, String hex) {
        return line(header.getValue(), hex);
    }

    private static String line(int op, String hex) {
        return op + " " + hex;
    }

    @Test
    public void applyWritesGmsPacketsInGmsOrder() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse("2026-11-18T03:23:40Z"), ZoneOffset.UTC));
        Char chr = character();
        Item pass = new Item(GenesisPass.ITEM, GMS_SLOT, 0, FileTime.MAX_TIME(), InvType.CASH, true, Item.Type.ITEM);
        pass.setQuantity(1);
        chr.getInventoryByType(InvType.CASH).addItem(pass);
        assertFalse(GenesisPass.applied(chr));

        assertTrue(GenesisPass.apply(chr, GenesisPass.ITEM));

        assertEquals(List.of(
                line(OutHeader.MESSAGE, "0D 03 90 01 00 10 00 70 61 73 73 49 74 65 6D 3D 35 36 38 31 34 37 38"),
                line(OutHeader.MESSAGE, "0D 03 90 01 00 23 00 70 61 73 73 55 73 65 3D 32 36 31 31 31 38 30 33 32 33 3B 70"
                        + " 61 73 73 49 74 65 6D 3D 35 36 38 31 34 37 38"),
                line(OutHeader.MESSAGE, "0D C9 29 09 00 0C 00 43 49 44 3D 31 33 31 31 35 38 37 38"),
                line(OutHeader.MESSAGE, "0D C9 29 09 00 13 00 43 49 44 3D 31 33 31 31 35 38 37 38 3B 57 49 44 3D 35 32"),
                line(OutHeader.MESSAGE, "0D C9 29 09 00 1E 00 43 49 44 3D 31 33 31 31 35 38 37 38 3B 63 61 6E 53 74 61 72"
                        + " 74 3D 31 3B 57 49 44 3D 35 32"),
                line(OutHeader.MESSAGE, "20 0F 00 00 00 10 00 70 61 73 73 49 74 65 6D 3D 35 36 38 31 34 37 38"),
                line(OutHeader.INVENTORY_OPERATION, "00 00 00 00 00 00 00"),
                line(OutHeader.INVENTORY_OPERATION, "00 00 00 00 00 00 00"),
                line(OutHeader.INVENTORY_OPERATION, "00 00 01 00 00 00 00 03 05 03 00"),
                line(OutHeader.EFFECT, "08 01 46 B1 56 00 FF FF FF FF 00 FF FF FF FF"),
                line(OutHeader.PASS_WINDOW_244, "00 00 00 00"),
                line(OutHeader.MESSAGE, "0C 06 00 00 00 27 00 59 6F 75 20 75 73 65 64 20 75 70 20 31 20 47 65 6E 65 73 69"
                        + " 73 20 50 61 73 73 20 69 74 65 6D 2E 20 28 43 61 73 68 29"),
                line(OutHeader.MESSAGE, "0B CE 00 " + HexFormat.ofDelimiter(" ").withUpperCase().formatHex(
                        GenesisPass.appliedLine().getBytes(StandardCharsets.US_ASCII)))), sent);
        assertNull(chr.getInventoryByType(InvType.CASH).getItemByItemID(GenesisPass.ITEM));
        assertTrue(GenesisPass.applied(chr));
    }

    @Test
    public void nothingWithoutThePass() {
        Char chr = character();
        assertFalse(GenesisPass.apply(chr, GenesisPass.ITEM));
        assertTrue(sent.isEmpty());
    }

    @Test
    public void theCashShopRefusesThePassBeforeTheGenesisLine() {
        Char chr = character();

        assertEquals(GenesisPass.PURCHASE_REFUSAL, GenesisPass.cashShopRefusal(chr, GenesisPass.PASS_SN));
        assertNull("another commodity is none of the pass's business",
                GenesisPass.cashShopRefusal(chr, 130000122));
    }

    @Test
    public void theCashShopSellsThePassToAQualifiedCharacter() {
        Char chr = character();
        chr.getAvatarData().getCharacterStat().setLevel(255);
        chr.getQuestManager().addQuest(new Quest(GenesisPass.AFTER_DESTINED_BATTLE, QuestStatus.Completed));

        assertNull(GenesisPass.cashShopRefusal(chr, GenesisPass.PASS_SN));
    }

    @Test
    public void theTracesOfVonLeonStillQualify() {
        Char chr = character();
        chr.getAvatarData().getCharacterStat().setLevel(255);
        chr.getQuestManager().addQuest(new Quest(GenesisPass.TRACES_OF_VON_LEON, QuestStatus.Started));

        assertNull(GenesisPass.cashShopRefusal(chr, GenesisPass.PASS_SN));
    }

    /** Event List 6/0: the row opens the pass window, and with no records yet it writes nothing else. */
    @Test
    public void thePassRowOpensItsWindow() {
        Char chr = character();

        GenesisPass.open(chr);

        assertEquals(List.of(line(OutHeader.PASS_WINDOW_244, "00 00 00 00")), sent);
    }

    /** Event List 6/1: the Plus row opens window 1792. */
    @Test
    public void thePlusRowOpensWindow1792() {
        Char chr = character();

        GenesisPass.openPlus(chr);

        assertEquals(List.of(line(OutHeader.OPEN_UI, "00 07 00 00")), sent);
    }

    /** After a relog the client has neither record nor the keyed one, so opening the window re-sends them first. */
    @Test
    public void openingAnAppliedPassReSendsItsRecords() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse("2026-11-18T03:23:40Z"), ZoneOffset.UTC));
        Char chr = character();
        Item pass = new Item(GenesisPass.ITEM, GMS_SLOT, 0, FileTime.MAX_TIME(), InvType.CASH, true, Item.Type.ITEM);
        pass.setQuantity(1);
        chr.getInventoryByType(InvType.CASH).addItem(pass);
        assertTrue(GenesisPass.apply(chr, GenesisPass.ITEM));
        sent.clear();

        GenesisPass.open(chr);

        assertEquals(4, sent.size());
        assertTrue(sent.get(0).startsWith(OutHeader.MESSAGE.getValue() + " "));
        assertTrue(sent.get(1).startsWith(OutHeader.MESSAGE.getValue() + " "));
        assertTrue("the keyed record carries passItem", sent.get(2).contains("70 61 73 73 49 74 65 6D 3D 35 36 38 31 34 37 38"));
        assertEquals(line(OutHeader.PASS_WINDOW_244, "00 00 00 00"), sent.get(3));
        sent.clear();

        GenesisPass.openPlus(chr);

        assertEquals(line(OutHeader.OPEN_UI, "00 07 00 00"), sent.get(sent.size() - 1));
    }
}
