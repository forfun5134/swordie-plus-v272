package net.swordie.ms.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.jobs.adventurer.pirate.Pirate;
import net.swordie.ms.client.jobs.adventurer.BeastTamer;
import net.swordie.ms.client.jobs.adventurer.thief.Shadower;
import net.swordie.ms.client.jobs.adventurer.archer.Pathfinder;
import net.swordie.ms.client.jobs.anima.Lara;
import net.swordie.ms.client.jobs.cygnus.BlazeWizard;
import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.client.jobs.resistance.Xenon;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.client.jobs.common.OzSkillHandler;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.EveryPath;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * A character stepping into each kind of area, player-made (every skill handleCharInside names, at two options, owned
 * by the character or another) and monster-made (each boss case and the generic one): each yes/no and missing skill
 * data or monster is tried both ways (every path), and every call made goes into one digest. Pinned before
 * handleCharInside was split.
 */
public class AffectedAreaInsidePinTest {

    private static final int PATHS_PER_AREA = 4096;
    private static final int OPTIONS = 2;
    private static final int OTHER_MOB = 8800000;

    private static final List<Integer> AREA_SKILLS = List.of(0, Zero.TIME_DISTORTION, BlazeWizard.BURNING_CONDUIT,
            Kanna.BELLFLOWER_BARRIER, Kanna.BLOSSOM_BARRIER, BeastTamer.CHAMP_CHARGE_CAT_FINISHER, Shadower.SHADOW_VEIL,
            Xenon.TEMPORAL_POD, Xenon.HYPOGRAM_FIELD_FUSION, Xenon.HYPOGRAM_FIELD_SUPPORT, Pirate.PIRATES_BANNER,
            Kanna.SPIRITS_DOMAIN, Pathfinder.OBSIDIAN_BARRIER_BURST, Pathfinder.OBSIDIAN_BARRIER_TORRENT,
            OzSkillHandler.RING_OF_RESTRAINT, BattleMage.PARTY_SHIELD, Lara.MANIFESTATION_SUNLIGHT_FILLED_GROUND_ACTIVE_1,
            Lara.MANIFESTATION_WIND_SWING_ACTIVE_1, Lara.ARBOR_AWAY_1);

    private static final List<Integer> MOBS = List.of(BossConstants.NORMAL_CRIMSON_QUEEN_WRATHFUL,
            BossConstants.CHAOS_CRIMSON_QUEEN_WRATHFUL, BossConstants.CHAOS_CRIMSON_QUEEN_JOYOUS, OTHER_MOB);

    static String pin() throws Exception {
        EveryPath[] paths = new EveryPath[1];
        paths[0] = new EveryPath(invocation -> {
            String name = invocation.getMethod().getName();
            EveryPath p = paths[0];
            if (name.equals("getValue") && invocation.getArguments().length > 0
                    && invocation.getArgument(0) instanceof SkillStat stat) {
                return stat.ordinal() + 1;
            }
            if (name.equals("getLifeByObjectID")) {
                return p.decide() ? p.valueOf(Mob.class) : null;
            }
            if (name.equals("getMobSkillInfoByIdAndLevel") || name.equals("getSkillInfoOrLog")
                    || name.equals("getSkillByMobSkillInfo")) {
                return p.decide() ? null : p.valueOf(invocation.getMethod().getReturnType());
            }
            if (name.equals("getId")) {
                return invocation.getMock() == p.valueOf(Char.class) ? 1 : 2;
            }
            return EveryPath.USUAL;
        });
        Char chr = (Char) paths[0].valueOf(Char.class);
        Char other = Mockito.mock(Char.class, Mockito.withSettings().stubOnly().defaultAnswer(paths[0]));
        Field field = (Field) paths[0].valueOf(Field.class);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String dumpPath = System.getenv("AREA_PIN_DUMP");
        StringBuilder dump = dumpPath == null ? null : new StringBuilder();
        int runs = 0;
        try (MockedStatic<SkillData> skills = Mockito.mockStatic(SkillData.class, paths[0])) {
            for (int skill : AREA_SKILLS) {
                for (int option = 0; option <= OPTIONS; option += OPTIONS) {
                    for (Char owner : List.of(chr, other)) {
                        AffectedArea aa = new AffectedArea(0);
                        aa.setField(field);
                        aa.setSkillID(skill);
                        aa.setSlv(1);
                        aa.setOption(option);
                        aa.setOwner(owner);
                        runs += paths[0].explore(skill + " " + option + " " + (owner == chr), PATHS_PER_AREA,
                                () -> { }, () -> aa.handleCharInside(chr), digest, dump);
                    }
                }
            }
            for (int mob : MOBS) {
                for (int skill : List.of(0, MobSkillID.AreaForce.getVal())) {
                    AffectedArea aa = new AffectedArea(0);
                    aa.setField(field);
                    aa.setAaType((byte) 1);
                    aa.setMobOwnerTID(mob);
                    aa.setSkillID(skill);
                    aa.setSlv(1);
                    runs += paths[0].explore("mob " + mob + " " + skill, PATHS_PER_AREA, () -> { },
                            () -> aa.handleCharInside(chr), digest, dump);
                }
            }
        }
        if (dumpPath != null) {
            Files.writeString(Path.of(dumpPath), dump);
        }
        return runs + " " + HexFormat.of().formatHex(digest.digest());
    }

    @Test
    public void everyAreaPathCallsAsBefore() throws Exception {
        assertEquals(PIN, pin());
    }

    // re-pinned: a monster's area its own skills don't name falls back to the attack whose disease it is
    private static final String PIN = "196 43823de83e0b0d79269b93d3e44cb1b362fd08c7091a58ca0401a6625f91dd9b";
}
