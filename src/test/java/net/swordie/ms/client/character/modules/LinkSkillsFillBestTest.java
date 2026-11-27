package net.swordie.ms.client.character.modules;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** The @menu link helper: a preset filled with the account's best links, then used. */
public class LinkSkillsFillBestTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int[] OTHER_JOBS = {212, 312, 412, 512, 2112, 2218, 2312, 2412, 2512, 2712, 3112, 3122, 3212,
            3612, 5112, 6112, 6412, 6512};

    private final List<Packet> sent = new ArrayList<>();

    private static Char other(int id, int job, int level) {
        Char c = new Char();
        c.setId(id);
        CharacterStat stat = new CharacterStat("Other" + id, job);
        stat.setLevel(level);
        AvatarData data = new AvatarData();
        data.setCharacterStat(stat);
        c.setAvatarData(data);
        return c;
    }

    private Char hero() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(112);
        chr.getAvatarData().getCharacterStat().setLevel(200);
        chr.setUserId(301);
        chr.setUser(new User());
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.getAccount().addCharacter(chr);
        return chr;
    }

    @Test public void bestLinksTakeTheHighestLevelOfEachUpToTwelveWithoutTheOwnClass() {
        Char chr = hero();
        int id = 500;
        for (int job : OTHER_JOBS) {
            chr.getAccount().addCharacter(other(id++, job, 210));
        }
        chr.getAccount().addCharacter(other(id++, 2312, 120));
        chr.getAccount().addCharacter(other(id, 112, 250));

        Map<Integer, Integer> levels = LinkSkillsModule.levels(chr, LinkSkillsModule.sources(chr));
        int own = LinkSkillsModule.ownDisplay(chr);
        long lent = levels.keySet().stream().filter(d -> d != own).count();
        assertTrue("the account lends more than a preset holds", lent > LinkSkillsModule.MAX_SLOTS);

        List<Integer> best = LinkSkillsModule.bestLinks(chr);

        assertEquals(LinkSkillsModule.MAX_SLOTS, best.size());
        assertFalse("the own class's link is never in a preset", best.contains(own));
        for (int i = 1; i < best.size(); i++) {
            assertTrue("highest first", levels.get(best.get(i - 1)) >= levels.get(best.get(i)));
        }
        int lowestTaken = levels.get(best.get(best.size() - 1));
        levels.forEach((d, lv) -> {
            if (d != own && !best.contains(d)) {
                assertTrue("a left-out link is no better than the ones taken", lv <= lowestTaken);
            }
        });
    }

    @Test public void fillBestPutsThemInThePresetAndUsesIt() {
        Char chr = hero();
        chr.getAccount().addCharacter(other(500, 212, 210));
        chr.getAccount().addCharacter(other(501, 2412, 210));
        assertEquals(0, LinkSkillsModule.appliedPreset(chr));

        assertNull(LinkSkillsModule.fillBest(chr, 1));

        assertEquals(1, LinkSkillsModule.appliedPreset(chr));
        assertEquals(LinkSkillsModule.bestLinks(chr), LinkSkillsModule.presetLinks(chr, 1));
        assertEquals(2, LinkSkillsModule.presetLinks(chr, 1).size());
        assertFalse("the window is told", sent.isEmpty());

        assertNull(LinkSkillsModule.applyPreset(chr, 0));
        assertEquals(0, LinkSkillsModule.appliedPreset(chr));
        assertNotNull(LinkSkillsModule.fillBest(chr, LinkSkillsModule.PRESETS));
    }
}
