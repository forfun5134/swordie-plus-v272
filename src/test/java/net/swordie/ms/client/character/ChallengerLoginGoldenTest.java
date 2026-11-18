package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.QuickStart;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.Login;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.LoginType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/** GMS v272 login packets of a Challenger World character (Challenger-Heroic, world 52, 2026-11-11). */
public class ChallengerLoginGoldenTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int CHAR_ID = 13038413;
    private static final int LETHE = 19000;
    private static final int HEADER = 2;

    @After
    public void clearSettings() {
        FeatureOverrides.clear();
    }

    @Test
    public void characterBurningMatchesGmsForAChallengerHyperBurningMax() {
        CharacterStat cs = new CharacterStat(false);
        cs.setJob(LETHE);
        cs.setLevel(1);
        cs.setBurningType(BurningModule.TYPE_HYPER_CHALLENGER);
        cs.setBurningStartLevel(BurningWindows.of(BurningWindows.Kind.HYPER_CHALLENGER).minLevel());
        assertBytes("D201" + "014DF3C600" + "00" + "00701E7D543BDB01" + "007A9B2BF2CEDD01" + "0B000000" + "04010000"
                        + "04000000" + "64" + "00".repeat(24),
                BurningModule.characterBurning(1, CHAR_ID, cs, LocalDateTime.of(2026, 11, 12, 3, 28)));
    }

    /** 2026-11-11 2233 Login 22:34:21.931, right before CHARACTER_BURNING for the Quanah World Leap Lethe. */
    @Test
    public void burningCountsMatchGmsAfterTheQuanahWorldLeapCharacterIsSet() {
        assertBytes("1B00" + "00000000".repeat(5) + "01000000" + "00000000" + "01" + "00000000" + "00000000",
                new BurningCounts(0, 0, 1, true).packet());
    }

    /**
     * 1117-evening Create Char Burning Max Hayato 18:14:41.787: a new Hayato set Hyper Burning MAX (type 5) in the
     * Challenger World: the event's window, Lv. 10-260, and its season in the stat block's last string.
     */
    @Test
    public void characterBurningNamesTheSeasonOfAHyperBurningMax() {
        CharacterStat cs = new CharacterStat(false);
        cs.setJob(4001);
        cs.setLevel(10);
        cs.setBurningType(BurningModule.TYPE_HYPER_MAX);
        assertBytes("D201" + "01" + "E621C800" + "00" + "00006E466F66DD01" + "007A0A88F1B8DD01" + "0A000000"
                        + "04010000" + "04000000" + "05" + "00".repeat(14) + "0600" + "323032363036" + "00".repeat(8),
                BurningModule.characterBurning(1, 13115878, cs, LocalDateTime.of(2026, 11, 18, 2, 14)));
    }

    /** gms-1115-v272-bowmaster 1353 Login 13:55:46.946: after a Hyper Burning MAX is set, its types' bits 5 and 6. */
    @Test
    public void burningCountsMarkTheHyperTypesOnceHyperBurningMaxIsUsed() {
        assertBytes("1B00" + "00000000" + "00000000" + "01000000" + "00000000" + "00000000" + "01000000" + "00000000"
                        + "01" + "00000000" + "60000000",
                new BurningCounts(0, 1, 1, true).packet());
    }

    @Test
    public void afterItsWindowTheFlameKeepsTheWideWindow() {
        CharacterStat cs = new CharacterStat(false);
        cs.setJob(LETHE);
        cs.setLevel(100);
        cs.setBurningType(BurningModule.TYPE_HYPER_CHALLENGER);
        cs.setBurningStartLevel(11);
        assertEquals(null, BurningModule.displayTimes(cs, LocalDateTime.of(2027, 3, 10, 0, 0)));
    }

    @Test
    public void theDialogsType100IsTheChallengerHyperBurningMax() {
        assertEquals(BurningModule.TYPE_HYPER_CHALLENGER, BurningModule.typeOfClient(100));
    }

    private static World challengerHeroic() {
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.of(Feature.CHALLENGER_WORLD, true));
        return new World(WorldId.Challenger, "Challenger", 1, "", WorldType.Reboot);
    }

    private static String hex(byte[] data, int from, int to) {
        return HexFormat.of().withUpperCase().formatHex(Arrays.copyOfRange(data, from, to));
    }

    private static byte[] selectWorld(Account acc) {
        return Login.selectWorldResult(null, acc, (byte) 0, challengerHeroic(), 1, false,
                new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE)).getData();
    }

    @Test
    public void theChallengerHeroicWorldIsSelectedAsGmsSelectsIt() {
        byte[] data = selectWorld(new Account(null, 1));
        String clock = hex(data, HEADER + 4, HEADER + 12);
        assertEquals("1300" + "00" + "0000" + "00" + clock + "34000000" + "00000000" + "07000000".repeat(3),
                hex(data, 0, HEADER + 32));
    }

    @Test
    public void theChallengerHeroicCharacterLoginCarriesTheSameWorldType() {
        byte[] data = Login.selectCharacterResult(LoginType.Success, (byte) 0, 8585, CHAR_ID, challengerHeroic())
                .getData();
        int types = HEADER + 4 + 4 + 2 + 4;
        assertEquals("4DF3C600" + "07000000".repeat(3), hex(data, types - 4, types + 12));
    }

    @Test
    public void theWorldSelectCountsTheAccountsQuanahWorldLeapCharacters() {
        Account acc = new Account(null, 1);
        assertEquals("00000000".repeat(7), burnCounts(selectWorld(acc)));
        Char quanah = MockUtil.createChar();
        quanah.setId(CHAR_ID);
        quanah.setAccount(acc);
        quanah.setQuestManager(new QuestManager(quanah));
        AvatarLook look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        quanah.getAvatarData().setAvatarLook(look);
        quanah.getAvatarData().getCharacterStat().setBurningType(BurningModule.TYPE_HYPER_CHALLENGER);
        acc.getCharacters().add(quanah);
        assertEquals(1, BurningModule.challengerHyperCharacters(acc));
        assertEquals("00000000".repeat(5) + "01000000" + "00000000", burnCounts(selectWorld(acc)));
    }

    /** The seven ints after the event job and its two flags; GMS v272's 6th turns 1 once the account has a type-100 burn. */
    private static String burnCounts(byte[] packet) {
        String all = HexFormat.of().withUpperCase().formatHex(packet);
        Matcher m = Pattern.compile("FFFFFFFF0100((?:[0-9A-F]{8}){7})01(?:00000000){3}05000000").matcher(all);
        assertEquals(true, m.find());
        return m.group(1);
    }

    @Test
    public void aChallengerWorldIsListedAsGmsListsIt() {
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.of(Feature.CHALLENGER_WORLD, true));
        World challenger = new World(WorldId.Challenger, "Challenger", 1, "", WorldType.Reboot);
        byte[] data = Login.sendWorldInformation(challenger, 0, null).getData();
        String name = HexFormat.of().withUpperCase().formatHex("Challenger".getBytes(StandardCharsets.US_ASCII));
        String gmsHead = "34" + "0A00" + name + "01000000" + "01000000" + "00".repeat(13) + "00000000";
        byte[] head = Arrays.copyOfRange(data, HEADER, HEADER + gmsHead.length() / 2);
        assertEquals(gmsHead, HexFormat.of().withUpperCase().formatHex(head));
    }

    /** 2026-11-11 2226 Login 22:26:51.691: GMS's Quanah World entry up to its channel list (no event, type 0, leap flag). */
    @Test
    public void theQuanahWorldIsListedAsGmsListsIt() {
        World quanah = new World(WorldId.Quanah, "Quanah", 1, "", WorldType.Reboot);
        byte[] data = Login.sendWorldInformation(quanah, 0, null, false, true).getData();
        String name = HexFormat.of().withUpperCase().formatHex("Quanah".getBytes(StandardCharsets.US_ASCII));
        String gmsHead = "28" + "0600" + name + "00000000" + "00000000" + "000000" + "01" + "0000" + "0000" + "00000000"
                + "00" + "FFFFFFFF";
        assertEquals(gmsHead, hex(data, HEADER, HEADER + gmsHead.length() / 2));
    }

    @Test
    public void theWorldListEndFilesTheQuanahWorldUnderTheEventGroupAsGmsDoes() {
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.of(Feature.CHALLENGER_WORLD, true));
        World bera = new World(WorldId.Bera, "Bera", 1, "", WorldType.Normal);
        World quanah = new World(WorldId.Quanah, "Quanah", 1, "", WorldType.Reboot);
        String all = HexFormat.of().withUpperCase().formatHex(Login.sendWorldInformationEnd(1,
                new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE),
                List.of(quanah, challengerHeroic(), bera), id -> id == WorldId.Quanah.getVal()).getData());
        String groups = "03000000" + "01000000" + "01000000" + "34000000" + "02000000" + "28000000" + "04000000";
        String order = "03000000" + "01000000" + "34000000" + "28000000";
        String states = "02000000" + "01000000" + "01000000" + "34000000" + "00000000";
        assertEquals(true, all.contains(groups + order + states));
    }
}
