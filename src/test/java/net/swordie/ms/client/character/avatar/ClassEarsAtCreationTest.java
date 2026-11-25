package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;

/**
 * A new character gets its class's ears from the client's job table (272.1 0x1407f7c30), and its character list entry
 * carries them: the list draws the ears from that int (0x1407f9390), not from the job.
 */
public class ClassEarsAtCreationTest {

    private static final Map<Integer, EarStyle> CREATED = new LinkedHashMap<>();

    static {
        CREATED.put(2002, EarStyle.Elf); // Mercedes
        CREATED.put(15000, EarStyle.Flora); // Illium
        CREATED.put(15001, EarStyle.Flora2); // Ark
        CREATED.put(15002, EarStyle.Flora2); // Adele
        CREATED.put(15003, EarStyle.Flora2); // Khali
        CREATED.put(0, EarStyle.Normal);
        CREATED.put(2001, EarStyle.Normal); // Evan
    }

    @Before
    public void bera() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    private static Char created(int job) {
        Account account = new Account(0, WorldId.Bera.getVal()) {
            private final Set<Char> characters = new HashSet<>();

            @Override
            public Set<Char> getCharacters() {
                return characters;
            }
        };
        return new Char(account, "Ears", 0, 0, job, (short) 0, (byte) 1, (byte) 0, 20000, 30000, new int[0]);
    }

    private static byte[] listEntry(Char chr) {
        OutPacket out = new OutPacket();
        chr.getAvatarData().encode(out);
        return out.getData();
    }

    @Test
    public void theDefaultFollowsTheClientTable() {
        int[][] rows = {
                {2002, 1}, {2300, 1}, {2312, 1},
                {15000, 2}, {15200, 2}, {15212, 2},
                {15001, 3}, {15500, 3}, {15512, 3},
                {15002, 3}, {15100, 3}, {15112, 3},
                {15003, 3}, {15400, 3}, {15412, 3},
                {0, 0}, {2001, 0}, {2200, 0}, {14000, 0}, {15999, 0}, {16000, 0},
        };
        for (int[] row : rows) {
            assertEquals("job " + row[0], row[1], EarStyle.defaultEar(row[0]).ordinal());
        }
    }

    @Test
    public void creationSetsTheClassEars() {
        CREATED.forEach((job, ear) -> assertEquals("job " + job, ear,
                created(job).getAvatarData().getAvatarLook().getEarStyle()));
    }

    @Test
    public void theCharacterListCarriesTheEars() {
        CREATED.forEach((job, ear) -> {
            if (ear == EarStyle.Normal) {
                return;
            }
            Char chr = created(job);
            byte[] sent = listEntry(chr);
            chr.getAvatarData().getAvatarLook().setEarStyle(EarStyle.Normal);
            byte[] human = listEntry(chr);
            assertEquals("job " + job, human.length, sent.length);
            int at = 0;
            while (sent[at] == human[at]) {
                at++;
            }
            assertEquals("job " + job, ear.ordinal(), ByteBuffer.wrap(sent).order(ByteOrder.LITTLE_ENDIAN).getInt(at));
            assertEquals("job " + job, 0, ByteBuffer.wrap(human).order(ByteOrder.LITTLE_ENDIAN).getInt(at));
        });
    }
}
