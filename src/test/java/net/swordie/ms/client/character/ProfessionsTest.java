package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import org.junit.After;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Gathering and crafting share the day's fatigue and the world's cap; the profession levels follow Skill.wz. */
public class ProfessionsTest {

    private final List<OutPacket> sent = new ArrayList<>();

    @After
    public void clock() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private Char gatherer(boolean heroic) {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-12-01T20:00:00Z"), ZoneOffset.UTC));
        World world = mock(World.class);
        when(world.isReboot()).thenReturn(heroic);
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        return chr;
    }

    @Test
    public void gatheringSpendsTheDaysFatigueWithoutAStatPacket() {
        Char chr = gatherer(false);
        Professions.spendFatigue(chr, Professions.GATHER_FATIGUE);
        Professions.spendFatigue(chr, Professions.GATHER_FATIGUE);
        assertEquals(2 * Professions.GATHER_FATIGUE, chr.getStat(Stat.fatigue));
        assertTrue(sent.isEmpty());
    }

    @Test
    public void gatheringStopsAtTheWorldsCap() {
        Char chr = gatherer(false);
        chr.addMakingFatigue(SkillConstants.MAKING_FATIGUE_DAILY_CAP - 1);
        assertTrue(Professions.hasFatigueRoom(chr));
        Professions.spendFatigue(chr, Professions.GATHER_FATIGUE);
        assertFalse(Professions.hasFatigueRoom(chr));

        Char heroic = gatherer(true);
        heroic.addMakingFatigue(SkillConstants.MAKING_FATIGUE_DAILY_CAP);
        assertTrue(Professions.hasFatigueRoom(heroic));
    }

    private static int wzTopLevel(int skill) throws IOException {
        String xml = Files.readString(Path.of(ServerConstants.WZ_DIR, "Skill.wz", skill / 10000 + ".img.xml"));
        String levels = xml.substring(xml.indexOf("name=\"level\""));
        Matcher m = Pattern.compile("<imgdir name=\"(\\d+)\">").matcher(levels);
        int top = 0;
        while (m.find()) {
            top = Math.max(top, Integer.parseInt(m.group(1)));
        }
        return top;
    }

    @Test
    public void learnedLevelsFollowSkillWz() throws IOException {
        GameDataAssume.wz();
        assertEquals(wzTopLevel(SkillConstants.HERBALISM_SKILL), Professions.maxLevel(SkillConstants.HERBALISM_SKILL));
        assertEquals(wzTopLevel(SkillConstants.MINING_SKILL), Professions.maxLevel(SkillConstants.MINING_SKILL));
        for (int skill : new int[]{SkillConstants.SMITHING_CRAFT_SKILL, SkillConstants.ACCESSORY_CRAFT_SKILL,
                SkillConstants.ALCHEMY_CRAFT_SKILL}) {
            assertEquals(wzTopLevel(skill), Professions.CRAFT_MASTER_LEVEL);
        }
    }

    @Test
    public void onlyTheFiveProfessionsHaveLevels() {
        assertTrue(Professions.isProfessionSkill(SkillConstants.ALCHEMY_CRAFT_SKILL));
        assertFalse(Professions.isProfessionSkill(SkillConstants.ALCHEMY_CRAFT_SKILL + 1));
    }
}
