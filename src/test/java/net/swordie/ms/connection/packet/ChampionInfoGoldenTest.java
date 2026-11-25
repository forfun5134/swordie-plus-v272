package net.swordie.ms.connection.packet;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.ChampionInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

/** UNION_CHAMPION_INFO parts for a Champion raid member. */
public class ChampionInfoGoldenTest {
    private static final int SLOT = 3;

    @Rule
    public StandInDatabase db = new StandInDatabase(); // a character's data reads its account's records

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    @Test
    public void partsWithoutCharacterData() {
        // a mock can't be encoded as CharacterData: parts 1-6 only
        List<OutPacket> parts = ContentPacket.championInfoAll(SLOT, mock(Char.class), FeatureOverrides.worldValues(Map.of()));
        assertBytes("8D02 01000000 00000000 03000000 01010101", parts.get(0));
        assertBytes("8D02 02000000 00000000 03000000 00", parts.get(1));
        assertBytes("8D02 03000000 00000000 03000000 00", parts.get(2));
        assertBytes("8D02 04000000 00000000 03000000 00000000 000000", parts.get(3));
        assertBytes("8D02 05000000 00000000 03000000 00000000", parts.get(4));
        assertBytes("8D02 06000000 00000000 03000000 00000000 0000", parts.get(5));
    }

    /**
     * A member is loaded with the owner's account (CharDao.byAccount) but isn't attached to it: its CharacterData
     * uses the owner's world's settings and is the same as the attached character's.
     */
    @Test
    public void anUnattachedMemberGetsItsCharacterDataFromTheOwnersWorld() {
        GameDataAssume.wz();
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        FeatureValues owners = ServerFeatures.forWorld(WorldId.Bera.getVal());
        Char member = member();
        member.setLoadedAccount(new Account(201, WorldId.Bera.getVal()));

        List<OutPacket> parts = ContentPacket.championInfoAll(SLOT, member, owners);

        assertEquals("every part, CharacterData included", ChampionInfo.Part.values().length, parts.size());
        Char attached = member();
        Account account = new Account(201, WorldId.Bera.getVal());
        attached.setAccount(account);
        byte[] unattachedData = parts.get(0).getData();
        byte[] attachedData = ContentPacket.championInfo(ChampionInfo.of(ChampionInfo.Part.CharacterData, SLOT,
                attached, ServerFeatures.forCharacter(attached))).getData();
        assertEquals(attachedData.length, unattachedData.length);
        // the character data carries the current time (little-endian FILETIMEs): only their low halves may differ
        for (int i = 0; i < attachedData.length; i++) {
            if (attachedData[i] != unattachedData[i]) {
                assertTrue("byte " + i + " differs outside the time", inCurrentTime(attachedData, i));
            }
        }
    }

    /** Whether byte i is in the low half of a FILETIME within a day of now (local or UTC clock). */
    private static boolean inCurrentTime(byte[] data, int i) {
        long now = (System.currentTimeMillis() + 11_644_473_600_000L) * 10_000L;
        long day = 864_000_000_000L;
        for (int start = Math.max(0, i - 3); start <= i && start + 8 <= data.length; start++) {
            long time = ByteBuffer.wrap(data, start, 8).order(ByteOrder.LITTLE_ENDIAN).getLong();
            if (Math.abs(time - now) < day) {
                return true;
            }
        }
        return false;
    }

    /** A character with no account, client or map. */
    private static Char member() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.getAvatarData().getCharacterStat().setName("Champion");
        return chr;
    }
}
