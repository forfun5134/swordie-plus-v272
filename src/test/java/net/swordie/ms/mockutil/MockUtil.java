package net.swordie.ms.mockutil;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.enums.WorldId;

public class MockUtil {

    public static Char createChar() {
        var chr = new Char();

        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));

        return chr;
    }

    /** A character whose clears and records can be written: an id, a name, a level and an account in Scania. */
    public static Char createPlayer(int id, int accountId, String name, int level) {
        var chr = createChar();
        chr.setId(id);
        chr.getAvatarData().getCharacterStat().setName(name);
        chr.getAvatarData().getCharacterStat().setLevel(level);
        var account = new Account(accountId, WorldId.Scania.getVal());
        chr.setAccount(account);
        return chr;
    }

}
