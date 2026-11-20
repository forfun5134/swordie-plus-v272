package net.swordie.ms.life.mob.skill;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.mockutil.EveryPath;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.config.Configurator;
import org.junit.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Every mob skill as a status on a character (MobSkillModule.applyEffect), with and without the monster it came from:
 * each yes/no, roll and the character's status resistance (none or some) is tried both ways (every path), and every
 * call made goes into one digest. Pinned before applyEffect's cases were split.
 */
public class MobDiseasePinTest {

    private static final int PATHS_PER_SKILL = 4096;
    private static final int RESISTANCE = 40;
    private static final int OTHER_SKILL = 120;

    static String pin() throws Exception {
        EveryPath[] paths = new EveryPath[1];
        paths[0] = new EveryPath(invocation -> {
            String name = invocation.getMethod().getName();
            EveryPath p = paths[0];
            if (name.equals("getSkillStatIntValue") && invocation.getArgument(0) instanceof MobSkillStat stat) {
                return stat.ordinal() + 1;
            }
            if (name.equals("getTotalStat")) {
                return p.decide() ? RESISTANCE : 0;
            }
            if (name.equals("getAffectedOtherSkills")) {
                return List.of(new int[]{OTHER_SKILL, 1}, new int[]{0, 1});
            }
            if (name.equals("getMobSkillInfoByIdAndLevel")) {
                return p.decide() ? null : p.valueOf(MobSkillInfo.class);
            }
            return EveryPath.USUAL;
        });
        Char chr = (Char) paths[0].valueOf(Char.class);
        Mob source = Mockito.mock(Mob.class, Mockito.withSettings().stubOnly().defaultAnswer(paths[0]));
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String dumpPath = System.getenv("DISEASE_PIN_DUMP");
        StringBuilder dump = dumpPath == null ? null : new StringBuilder();
        int runs = 0;
        try (MockedStatic<SkillData> skills = Mockito.mockStatic(SkillData.class, paths[0]);
             MockedStatic<Util> util = Mockito.mockStatic(Util.class, invocation ->
                     invocation.getMethod().getName().equals("succeedProp")
                             ? paths[0].answer(invocation) : Answers.CALLS_REAL_METHODS.answer(invocation))) {
            for (MobSkillID id : MobSkillID.values()) {
                for (Mob from : new Mob[]{null, source}) {
                    for (boolean asDisease : new boolean[]{false, true}) {
                        MobSkill ms = new MobSkill();
                        if (asDisease) {
                            ms.setDisease(id.getVal());
                        } else {
                            ms.setSkillID(id.getVal());
                        }
                        ms.setLevel(1);
                        runs += paths[0].explore(id + " " + (from != null) + " " + asDisease, PATHS_PER_SKILL,
                                () -> { }, () -> MobSkillModule.applyEffect(chr, ms, from), digest, dump);
                    }
                }
            }
        }
        if (dumpPath != null) {
            Files.writeString(Path.of(dumpPath), dump);
        }
        return runs + " " + HexFormat.of().formatHex(digest.digest());
    }

    @Test
    public void everyDiseasePathCallsAsBefore() throws Exception {
        String logger = MobSkillModule.class.getName();
        Level level = LogManager.getLogger(logger).getLevel();
        Configurator.setLevel(logger, Level.OFF);
        try {
            assertEquals(PIN, pin());
        } finally {
            Configurator.setLevel(logger, level);
        }
    }

    private static final String PIN = "6792 b2cd6f2f8f37c211b1b4379980cd30392877ac1d7d1c8b1424198ea796ecfdb8";
}
