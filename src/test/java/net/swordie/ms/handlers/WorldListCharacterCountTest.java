package net.swordie.ms.handlers;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;

/** World select shows each world's character count of the login, as GMS sends it in each world's entry. */
public class WorldListCharacterCountTest {
    private static final int HEADER = 2;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private int nextCharId = 1;

    @Test
    public void eachWorldCarriesTheLoginsCharactersInThatWorld() {
        User user = new User("countTest");
        Set<Account> accounts = new HashSet<>();
        accounts.add(account(user, WorldId.Scania2, 1));
        accounts.add(account(user, WorldId.Kronos, 8));
        user.setAccounts(accounts);
        World scania = new World(WorldId.Scania2, "Scania", 1, "", WorldType.Normal);
        World bera = new World(WorldId.Bera, "Bera", 1, "", WorldType.Normal);
        World kronos = new World(WorldId.Kronos, "Kronos", 1, "", WorldType.Reboot);

        List<OutPacket> list = LoginHandler.worldInformation(user, List.of(scania, bera, kronos));

        assertEquals(gmsHead(0x13, "Scania", "00000000" + "00000000", 1), head(list.get(0), "Scania"));
        assertEquals(gmsHead(0x01, "Bera", "00000000" + "00000000", 0), head(list.get(1), "Bera"));
        assertEquals(gmsHead(0x2D, "Kronos", "00000000" + "01000000", 8), head(list.get(2), "Kronos"));
    }

    @Test
    public void aLoginWithoutAnAccountInTheWorldShowsNone() {
        World bera = new World(WorldId.Bera, "Bera", 1, "", WorldType.Normal);

        List<OutPacket> list = LoginHandler.worldInformation(null, List.of(bera));

        assertEquals(gmsHead(0x01, "Bera", "00000000" + "00000000", 0), head(list.get(0), "Bera"));
    }

    private Account account(User user, WorldId world, int characters) {
        Account acc = new Account(user, world.getVal());
        for (int i = 0; i < characters; i++) {
            Char chr = new Char();
            chr.setAvatarData(new AvatarData());
            chr.getAvatarData().setCharacterStat(new CharacterStat(true));
            chr.setId(nextCharId);
            chr.getAvatarData().getCharacterStat().setName("Count" + nextCharId++);
            acc.addCharacter(chr);
        }
        return acc;
    }

    /** GMS's entry up to the channel count: id, name, event and type ints, six flag bytes, no event text. */
    private static String gmsHead(int id, String name, String types, int characters) {
        return String.format("%02X", id) + String.format("%02X00", name.length()) + hex(name.getBytes(StandardCharsets.US_ASCII))
                + types + "00".repeat(6) + "0000" + String.format("%02X000000", characters) + "00" + "FFFFFFFF";
    }

    private static String head(OutPacket packet, String name) {
        int length = 1 + 2 + name.length() + 8 + 6 + 2 + 4 + 1 + 4;
        return hex(Arrays.copyOfRange(packet.getData(), HEADER, HEADER + length));
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }
}
