package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.mock;

/** What other players (and the !remote copy) get when a character uses a skill. */
public class RemoteViewTest {
    private static final int ROILING_SOUL = 51121006;
    private static final int OWNER_ID = 0x1234;
    private static final int COPY_ID = 0x539;
    private static final int ID_BYTES = 4;
    private static final int OPCODE_BYTES = 2;

    @Test
    public void skillUseEffectMatchesGms() {
        // GMS, another player's Mihile casting Roiling Soul (Full Clear Lucid and Will Easy Mode.txt 15:49:58.079)
        assertBytes("B304 2E330D00 01 6E0B0C03 18010000 1E000000 FFFFFFFF",
                UserRemote.effect(0x0D332E, Effect.skillUse(ROILING_SOUL, 280, 30, 0)));
    }

    @Test
    public void copyGetsTheOwnersBuffs() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.putCharacterStatValue(CharacterTemporaryStat.Speed, new Option(10, ROILING_SOUL, 30000));
        OutPacket owner = UserRemote.setTemporaryStat(OWNER_ID, tsm, (short) 0);
        OutPacket copy = UserRemote.setTemporaryStat(COPY_ID, tsm, (short) 0);
        byte[] o = owner.getData();
        byte[] c = copy.getData();
        Assert.assertEquals(COPY_ID, (c[2] & 0xFF) | (c[3] & 0xFF) << 8);
        Assert.assertArrayEquals(Arrays.copyOfRange(o, OPCODE_BYTES + ID_BYTES, o.length),
                Arrays.copyOfRange(c, OPCODE_BYTES + ID_BYTES, c.length));
        OutPacket empty = UserRemote.setTemporaryStat(COPY_ID, new TemporaryStatManager(mock(Char.class)), (short) 0);
        Assert.assertNotEquals(empty.getData().length, c.length);
    }
}
