package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.vmatrix.MatrixSlot;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.DBChar;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class CharEncoderReadOnlyTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    @Test
    public void encodingTheCharacterDataTwiceSendsTheSameLengthAndAddsNoQuestRecord() {
        GameDataAssume.wz();
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Char chr = Mockito.spy(new Char());
        Mockito.doReturn(null).when(chr).getVessel();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.getAvatarData().getCharacterStat().setName("ReadOnly");
        chr.getAvatarData().getCharacterStat().setJob(112);
        chr.setAccount(new Account(201, WorldId.Bera.getVal()));
        List<MatrixSlot> slots = new ArrayList<>();
        for (int i = 0; i < GameConstants.MAX_NODE_SLOTS; i++) {
            slots.add(new MatrixSlot(chr, i));
        }
        chr.setMatrixSlots(slots);

        int first = encode(chr).length;
        int second = encode(chr).length;

        assertNull(chr.getQuestManager().getQuestById(QuestConstants.VOYAGES));
        assertEquals(first, second);
    }

    private static byte[] encode(Char chr) {
        OutPacket out = new OutPacket();
        CharEncoder.encode(chr, out, DBChar.All);
        return out.getData();
    }
}
