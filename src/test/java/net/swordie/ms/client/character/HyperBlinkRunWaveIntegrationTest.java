package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.events.TeraBlinkSummons;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.field.Field;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/** A run's wave size reaches the hat's spawner (a monster's copy reads its drops from the disposable database). */
public class HyperBlinkRunWaveIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int RUN_WAVE = 5;
    private static final int LEVEL = 120;

    private static BurningEventData view(Map<String, String> rules) {
        return BurningEventData.load().with(RunOverrides.of(rules, Map.of(), null));
    }

    @Test
    public void runWaveSizeReachesSpawner() {
        GameDataAssume.dats();
        HyperBlinkMissions.WaveRules rules = HyperBlinkMissions.WaveRules.of(
                TeraBlinkSummons.of(view(Map.of("tera.wave.size", Integer.toString(RUN_WAVE)))));
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setLevel(LEVEL);
        Field hat = new Field(HyperBlink.FIELD) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }

            @Override
            public List<Char> getChars() {
                return List.of(chr);
            }
        };
        HyperBlinkMissions.Waves waves = HyperBlinkMissions.begin(hat, HyperBlinkMissions.ELITE_BOSS_QUEST, rules);
        try {
            HyperBlinkMissions.refill(hat, waves);
            assertEquals(RUN_WAVE, waves.alive.size());
            assertEquals("each one spawned in the hat", RUN_WAVE, waves.alive.stream()
                    .filter(m -> hat.getLifeByObjectID(m.getObjectId()) == m).count());
        } finally {
            HyperBlinkMissions.stop(hat, waves);
        }
    }
}
