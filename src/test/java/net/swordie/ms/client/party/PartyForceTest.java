package net.swordie.ms.client.party;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** A party member's Arcane and Sacred Force come from the character's stored totals. */
public class PartyForceTest {

    private static void set(Char chr, String field, Object value) throws ReflectiveOperationException {
        Field f = Char.class.getDeclaredField(field);
        f.setAccessible(true);
        f.set(chr, value);
    }

    @Test
    public void memberCarriesStoredForces() throws ReflectiveOperationException {
        Char chr = MockUtil.createChar();
        chr.setId(7);
        chr.setUser(new User());
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setName("Tester");
        set(chr, "arcaneForce", 1350);
        set(chr, "sacredForce", 740);
        Party party = new Party();
        party.setId(1);
        party.addPartyMember(chr);
        OutPacket out = new OutPacket();
        party.encodeMember(out, party.getPartyLeader());
        int offset = 4 + 4 + 2 + "Tester".length() + 6 * 4 + 3;
        ByteBuffer data = ByteBuffer.wrap(out.getData()).order(ByteOrder.LITTLE_ENDIAN);
        Assert.assertEquals(1350, data.getInt(offset));
        Assert.assertEquals(740, data.getInt(offset + 4));
    }
}
