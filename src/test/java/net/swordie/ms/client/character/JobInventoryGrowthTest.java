package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The tabs a job advancement grows, against GMS v272 (gms-1111-v272-lethe-friend 1928 Channel 1, 19:28:34.002). */
public class JobInventoryGrowthTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final List<OutPacket> sent = new ArrayList<>();

    private Char newCharacter(int job) {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.setAccount(new Account(201, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(job);
        return chr;
    }

    @Test
    public void aNewCharacterStartsAtFortyEight() {
        assertEquals(48, Inventory.START_SLOTS);
        assertEquals(48, newCharacter(19000).getConsumeInventory().getSlots());
    }

    @Test
    public void letheFirstJobGrowsEveryTabToFiftyTwo() {
        Char chr = newCharacter(19200);
        JobInventoryGrowth.onAdvance(chr, 19200);
        assertEquals(4, sent.size());
        assertBytes("A100" + "0134", sent.get(0));
        assertBytes("A100" + "0234", sent.get(1));
        assertBytes("A100" + "0334", sent.get(2));
        assertBytes("A100" + "0434", sent.get(3));
        assertEquals(52, chr.getInventoryByType(InvType.INSTALL).getSlots());
    }

    @Test
    public void letheSecondJobGrowsUseAndEtcToFiftySix() {
        Char chr = newCharacter(19210);
        chr.growInventories();
        assertEquals(6, sent.size());
        assertBytes("A100" + "0238", sent.get(4));
        assertBytes("A100" + "0438", sent.get(5));
        assertEquals(52, chr.getInventoryByType(InvType.EQUIP).getSlots());
        assertEquals(56, chr.getInventoryByType(InvType.ETC).getSlots());
    }

    @Test
    public void aTabIsNeverShrunk() {
        Char chr = newCharacter(19200);
        chr.getInventoryByType(InvType.EQUIP).setSlots(64);
        JobInventoryGrowth.onAdvance(chr, 19200);
        assertEquals(64, chr.getInventoryByType(InvType.EQUIP).getSlots());
        assertEquals(3, sent.size());
    }

    /** Bucanneer 2.txt: Pirates grow to 60 at the 1st job and 72 at the 2nd; Bishop 2.txt: Magicians only Use and Etc. */
    @Test
    public void classesGrowTheirOwnTabs() {
        assertEquals(Map.of(InvType.EQUIP, 72, InvType.CONSUME, 72, InvType.INSTALL, 72, InvType.ETC, 72),
                JobInventoryGrowth.sizesFor(510));
        assertEquals(Map.of(InvType.CONSUME, 52, InvType.ETC, 52), JobInventoryGrowth.sizesFor(200));
        assertTrue(JobInventoryGrowth.sizesFor(230).isEmpty());
    }
}
