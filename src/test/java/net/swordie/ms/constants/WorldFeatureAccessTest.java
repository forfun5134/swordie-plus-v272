package net.swordie.ms.constants;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.World;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.settings.WorldFeatureService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Game code reads a world's settings through an owner that names its world; an owner in no world reads the server's own
 * settings instead of failing, and never another world's.
 */
public class WorldFeatureAccessTest {
    private static final int SCANIA = WorldId.Scania.getVal();
    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    private static final int UNKNOWN = WorldId.Kradia.getVal();
    private static final int ACCOUNT = 301;
    private static final int CHARACTER = 401;
    private static final int HENESYS = 100000000;
    private static final int BOSS_MAP = 280030000;
    private static final Feature LIVE = Feature.MOB_SPAWN_RATE;

    @Before
    public void twoWorlds() {
        FeatureOverrides.setWorld(BERA, Map.of(LIVE, 150));
        FeatureOverrides.setWorld(KRONOS, Map.of(LIVE, 175));
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    private static Account account(int worldId) {
        return new Account(ACCOUNT, worldId);
    }

    /** A character as loaded at login: its account says the world, and it has no client or map yet. */
    private static Char character(int worldId) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(CHARACTER);
        chr.setAccount(account(worldId));
        return chr;
    }

    private static Client client(int worldId) {
        Client client = new Client(null, new byte[4], new byte[4]);
        client.setWorldId((byte) worldId);
        return client;
    }

    private static Field map(WorldId world) {
        Field field = new Field(HENESYS);
        field.setChannelInstance(new Channel(world, 1));
        return field;
    }

    /** A boss or party quest map: copied for the instance alone, so it belongs to no channel. */
    private static Field instanceMap(Instance instance) {
        Field field = new Field(BOSS_MAP);
        field.setInstance(instance);
        return field;
    }

    private static Party party(WorldId worldId) {
        World world = mock(World.class);
        when(world.getWorldId()).thenReturn(worldId);
        Party party = new Party();
        party.setWorld(world);
        return party;
    }

    @Test
    public void eachOwnerReadsItsOwnWorld() {
        assertEquals(150, ServerFeatures.forWorld(BERA).getInt(LIVE));
        assertEquals(175, ServerFeatures.forWorld(KRONOS).getInt(LIVE));
        assertEquals(Feature.AUTO_LOOT.getDefaultValue(), ServerFeatures.forWorld(BERA).get(Feature.AUTO_LOOT));
        assertEquals(ServerFeatures.forWorld(BERA), ServerFeatures.forAccount(account(BERA)));
        assertEquals(ServerFeatures.forWorld(KRONOS), ServerFeatures.forAccount(account(KRONOS)));
        assertEquals("before it has a client or a map", ServerFeatures.forWorld(KRONOS),
                ServerFeatures.forCharacter(character(KRONOS)));
        assertEquals(ServerFeatures.forWorld(KRONOS), ServerFeatures.forField(map(WorldId.Kronos)));

        Char chr = character(BERA);
        chr.setClient(client(BERA));
        chr.setField(map(WorldId.Bera));
        assertEquals(ServerFeatures.forWorld(BERA), ServerFeatures.forCharacter(chr));
        assertThrows("a world's snapshot holds no shared settings", IllegalArgumentException.class,
                () -> ServerFeatures.forWorld(BERA).get(Feature.AUTOSAVE_MINUTES));
    }

    @Test
    public void scaniaIsAWorldLikeAnyOther() {
        FeatureOverrides.setWorld(SCANIA, Map.of(LIVE, 200));
        assertEquals(200, ServerFeatures.forAccount(account(SCANIA)).getInt(LIVE));
        assertEquals(200, ServerFeatures.forCharacter(character(SCANIA)).getInt(LIVE));
        assertEquals(150, ServerFeatures.forAccount(account(BERA)).getInt(LIVE));
    }

    @Test
    public void aCharactersAccountNamesItsWorld() {
        Char chr = character(BERA);
        chr.setClient(client(KRONOS));
        assertEquals("a client of another world", ServerFeatures.forWorld(BERA), ServerFeatures.forCharacter(chr));

        chr.setClient(client(BERA));
        chr.setField(map(WorldId.Kronos));
        assertEquals("a map of another world", ServerFeatures.forWorld(BERA), ServerFeatures.forCharacter(chr));

        chr.setField(new Field(HENESYS));
        assertEquals("a map without a channel", ServerFeatures.forWorld(BERA), ServerFeatures.forCharacter(chr));
    }

    @Test
    public void unknownWorldsAndMissingOwnersReadTheServersOwnSettings() {
        FeatureValues server = ServerFeatures.forServer();
        assertNotEquals(ServerFeatures.forWorld(BERA), server);
        assertEquals(server, ServerFeatures.forWorld(UNKNOWN));
        assertEquals("world 0 is not a default", server, ServerFeatures.forWorld(SCANIA));
        assertEquals(server, ServerFeatures.forAccount(account(UNKNOWN)));
        assertEquals(server, ServerFeatures.forCharacter(character(UNKNOWN)));
        assertEquals(server, ServerFeatures.forAccount(null));
        assertEquals(server, ServerFeatures.forCharacter(null));
        assertEquals(server, ServerFeatures.forField(null));
        Char withoutAccount = character(BERA);
        withoutAccount.setAccount(null);
        assertEquals(server, ServerFeatures.forCharacter(withoutAccount));
        assertEquals(server, ServerFeatures.forField(new Field(HENESYS)));
    }

    @Test
    public void instanceMapsReadTheWorldOfWhoMadeThem() {
        Char creator = character(KRONOS);
        creator.setClient(client(KRONOS));
        Field solo = instanceMap(new Instance(creator));
        assertEquals(ServerFeatures.forWorld(KRONOS), ServerFeatures.forField(solo));
        Field partyQuest = instanceMap(new Instance(party(WorldId.Bera)));
        assertEquals(ServerFeatures.forWorld(BERA), ServerFeatures.forField(partyQuest));

        Char inside = character(KRONOS);
        inside.setClient(client(KRONOS));
        inside.setField(solo);
        assertEquals(ServerFeatures.forWorld(KRONOS), ServerFeatures.forCharacter(inside));
        Char member = character(BERA);
        member.setField(partyQuest);
        assertEquals(ServerFeatures.forWorld(BERA), ServerFeatures.forCharacter(member));
        Char visitor = character(BERA);
        visitor.setField(solo);
        assertEquals("an instance map of another world", ServerFeatures.forWorld(BERA),
                ServerFeatures.forCharacter(visitor));
    }

    @Test
    public void scaniaInstancesAreScaniaNotADefault() {
        FeatureOverrides.setWorld(SCANIA, Map.of(LIVE, 200));
        Field solo = instanceMap(new Instance(character(SCANIA)));
        assertEquals(200, ServerFeatures.forField(solo).getInt(LIVE));
        Field partyQuest = instanceMap(new Instance(party(WorldId.Scania)));
        assertEquals(200, ServerFeatures.forField(partyQuest).getInt(LIVE));
        Char member = character(SCANIA);
        member.setField(partyQuest);
        assertEquals(200, ServerFeatures.forCharacter(member).getInt(LIVE));
        assertEquals(175, ServerFeatures.forField(instanceMap(new Instance(character(KRONOS)))).getInt(LIVE));
    }

    @Test
    public void instancesWithoutAWorldAreRefused() {
        FeatureOverrides.setWorld(SCANIA, Map.of(LIVE, 200));
        Char withoutAccount = character(BERA);
        withoutAccount.setAccount(null);
        assertThrows("world 0 has settings here, but is never assumed", IllegalArgumentException.class,
                () -> new Instance(withoutAccount));
        Char otherClient = character(BERA);
        otherClient.setClient(client(KRONOS));
        assertThrows(IllegalStateException.class, () -> new Instance(otherClient));
        assertThrows("a disbanded party is in no world", IllegalStateException.class,
                () -> new Instance(new Party()));
        assertThrows(IllegalArgumentException.class, () -> new Instance((Party) null));
    }

    @Test
    public void mapsWhoseChannelAndInstanceDisagreeReadTheChannelsWorld() {
        Field agreeing = map(WorldId.Kronos);
        agreeing.setInstance(new Instance(character(KRONOS)));
        assertEquals(ServerFeatures.forWorld(KRONOS), ServerFeatures.forField(agreeing));

        Field disagreeing = map(WorldId.Bera);
        disagreeing.setInstance(new Instance(character(KRONOS)));
        assertEquals(ServerFeatures.forWorld(BERA), ServerFeatures.forField(disagreeing));
        assertEquals("neither a channel nor an instance", ServerFeatures.forServer(),
                ServerFeatures.forField(new Field(HENESYS)));
    }

    @Test
    public void installedOnceAndOverridesRestoreThePrevious() {
        WorldFeatureService installed = ServerFeatures.getWorldFeatures();
        assertThrows(IllegalStateException.class, () -> ServerFeatures.installWorldFeatures(installed));

        FeatureOverrides.clear();

        assertThrows("nothing was installed before the overrides", IllegalStateException.class,
                ServerFeatures::getWorldFeatures);
        assertEquals(ServerFeatures.forServer(), ServerFeatures.forWorld(BERA));
        assertEquals(ServerFeatures.forServer(), ServerFeatures.forAccount(account(BERA)));
    }
}
