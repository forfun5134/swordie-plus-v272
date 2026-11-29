package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.events.TeraBlinkSummons;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * Back in the hat (a new instance each visit) with a fight mission under way: its door or its waves come back once,
 * and nothing comes back once the mission is met (a monster's copy reads its drops from the disposable database).
 */
public class HyperBlinkResumeIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int LEVEL = 200;
    private static final int RUN_DOOR_HITS = 40;

    private Field hat;

    @After
    public void stopWaves() {
        HyperBlinkMissions.Waves waves = hat == null ? null : HyperBlinkMissions.waves(hat);
        if (waves != null) {
            HyperBlinkMissions.stop(hat, waves);
        }
    }

    private static Optional<TeraBlinkSummons> run() {
        return Optional.of(TeraBlinkSummons.of(BurningEventData.load().with(
                RunOverrides.of(Map.of("tera.wave.door_hp", Integer.toString(RUN_DOOR_HITS)), Map.of(), null))));
    }

    private Char inHat(int questId, Map<String, String> record) {
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setLevel(LEVEL);
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(questId, new Quest(questId, QuestStatus.Started));
        record.forEach((key, value) -> chr.getScriptManager().setQRValue(questId, key, value));
        hat = new Field(HyperBlink.FIELD) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }

            @Override
            public List<Char> getChars() {
                return List.of(chr);
            }
        };
        return chr;
    }

    private List<Mob> doors() {
        return hat.getMobs().stream().filter(m -> m.getTemplateId() == HyperBlinkMissions.DOOR).toList();
    }

    @Test
    public void theDoorComesBackOnceWithTheRunsHp() {
        GameDataAssume.dats();
        Char chr = inHat(HyperBlinkMissions.DOOR_QUEST, Map.of("95", "2", "final", "0", "step", "1"));
        HyperBlinkMissions.resume(chr, hat, run());
        HyperBlinkMissions.resume(chr, hat, run());
        List<Mob> doors = doors();
        assertEquals(1, doors.size());
        assertEquals(RUN_DOOR_HITS, doors.get(0).getMaxHp());
        assertEquals(RUN_DOOR_HITS, doors.get(0).getHp());
    }

    @Test
    public void aBrokenDoorStaysBroken() {
        GameDataAssume.dats();
        Char chr = inHat(HyperBlinkMissions.DOOR_QUEST, Map.of("door", "1", "final", "0", "step", "1"));
        HyperBlinkMissions.resume(chr, hat, run());
        assertEquals(0, doors().size());
    }

    @Test
    public void theWavesComeBackOnce() {
        GameDataAssume.dats();
        Char chr = inHat(HyperBlinkMissions.ELITE_BOSS_QUEST, Map.of("step", "1"));
        HyperBlinkMissions.resume(chr, hat, Optional.empty());
        HyperBlinkMissions.Waves waves = HyperBlinkMissions.waves(hat);
        assertNotNull(waves);
        assertEquals(HyperBlinkMissions.ELITE_BOSS_QUEST, waves.questId);
        HyperBlinkMissions.resume(chr, hat, Optional.empty());
        assertSame(waves, HyperBlinkMissions.waves(hat));
    }

    @Test
    public void aMetEliteBringsNoWaves() {
        GameDataAssume.dats();
        Char chr = inHat(HyperBlinkMissions.ELITE_MONSTER_QUEST, Map.of("step", "1", "eliteMob", "1"));
        HyperBlinkMissions.resume(chr, hat, Optional.empty());
        assertNull(HyperBlinkMissions.waves(hat));
    }
}
