package net.swordie.ms.mockutil;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;

/**
 * Use inside StandInDatabase: a real world with no channels/timers and an empty auction read. The player's account is
 * in that world, so its world settings are that world's.
 */
public final class WorldTestUtil {
    private WorldTestUtil() {}
    public static Char player(WorldType type) {
        return player(type, WorldId.Bera);
    }
    public static Char player(WorldType type, WorldId id) {
        return player(new World(id, "test", 0, "", 100, 100, 0, 0, false, type));
    }
    /** Another character of the same world (give it its own id). */
    public static Char player(World world) {
        Char chr = new Char() {
            @Override public World getWorld() { return world; }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new net.swordie.ms.client.character.quest.QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.getAvatarData().getCharacterStat().setName("HeroicTest");
        Account account = new Account(201, world.getWorldId().getVal());
        chr.setAccount(account);
        return chr;
    }
}
